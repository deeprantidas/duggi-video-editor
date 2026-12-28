const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validDraftPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Summer Reel Cut",
    aspectRatio: "RATIO_9_16",
    durationMs: 12000,
    clipCount: 3,
    localMediaCount: 2,
    overlayCount: 2,
    captionWordCount: 14,
    filterPreset: "CINEMATIC",
    filterIntensity: 0.85,
    originalVolume: 0.8,
    muteAudio: false,
    estimatedBpm: 120,
    audioPolish: {
      autoDuckEnabled: true,
      duckLevel: 0.22,
      videoDenoiseEnabled: true,
      voiceOverDenoiseEnabled: false,
      voiceTexture: "STUDIO_BROADCAST",
    },
    clipTitles: ["Intro", "Sunset Walk", "Outro"],
    overlayLabels: ["VIBE CHECK", "✨"],
    channelHandle: "@dailyvlogger",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read, list, create, update, or delete drafts", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ref = unauthDb.collection("users").doc(ALICE_UID).collection("drafts").doc("draft_1");
  await assertFails(ref.get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("drafts").get());
  await assertFails(ref.set(validDraftPayload(ALICE_UID)));
  await assertFails(ref.delete());
});

test("Authenticated owner can create, read, list, update metadata, and delete own draft", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("drafts");
  const docRef = col.doc("draft_abc-123");

  // Empty list query succeeds (no existing() access in allow list)
  await assertSucceeds(col.orderBy("updatedAt", "desc").limit(25).get());

  // Create metadata-only draft (no @DocumentId `id` field)
  await assertSucceeds(docRef.set(validDraftPayload(ALICE_UID)));

  // Read & list
  await assertSucceeds(docRef.get());
  await assertSucceeds(col.orderBy("updatedAt", "desc").limit(25).get());

  // Partial update preserves immutable userId & createdAt
  await assertSucceeds(
    docRef.update({
      title: "Summer Reel Final",
      durationMs: 14500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete own draft
  await assertSucceeds(docRef.delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("drafts")
      .doc("bob_draft")
      .set(validDraftPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDoc = aliceDb.collection("users").doc(BOB_UID).collection("drafts").doc("bob_draft");
  await assertFails(bobDoc.get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("drafts").get());
  await assertFails(bobDoc.update({ title: "Hijacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDoc.delete());
});

test("Schema validation rejects extra fields, raw binary keys, future timestamps, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("drafts");

  // Extra @DocumentId `id` key rejected
  await assertFails(
    col.doc("bad_id_field").set(validDraftPayload(ALICE_UID, { id: "bad_id_field" }))
  );

  // Uploading raw media binary / ghost field rejected
  await assertFails(
    col.doc("bad_binary").set(validDraftPayload(ALICE_UID, { rawVideoBytes: "base64..." }))
  );

  // Spoofed owner userId rejected
  await assertFails(
    col.doc("bad_owner").set(validDraftPayload(ALICE_UID, { userId: BOB_UID }))
  );

  // Future timestamp rejected
  await assertFails(
    col
      .doc("future_ts")
      .set(validDraftPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Invalid duckLevel rejected
  await assertFails(
    col.doc("bad_duck").set(
      validDraftPayload(ALICE_UID, {
        audioPolish: {
          autoDuckEnabled: true,
          duckLevel: 0.99,
          videoDenoiseEnabled: false,
          voiceOverDenoiseEnabled: false,
          voiceTexture: "NATURAL",
        },
      })
    )
  );

  // Oversized clipTitles list (>30) rejected
  await assertFails(
    col
      .doc("too_many_clips")
      .set(validDraftPayload(ALICE_UID, { clipTitles: Array(31).fill("Clip") }))
  );

  // Oversized channelHandle (>40 chars) rejected
  await assertFails(
    col
      .doc("bad_handle")
      .set(validDraftPayload(ALICE_UID, { channelHandle: "@" + "a".repeat(45) }))
  );

  // Immutable createdAt mutation rejected
  const validRef = col.doc("immutable_test");
  await assertSucceeds(validRef.set(validDraftPayload(ALICE_UID)));
  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
