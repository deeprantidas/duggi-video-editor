package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.model.BuiltInLutPresets
import com.example.model.CubeLut3D
import com.example.model.CubeLutParser
import com.example.model.SavedLutPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Stores imported .cube LUT files and metadata strictly on-device inside app-private storage.
 * Zero network calls, zero paid APIs, zero cloud media uploads.
 */
class CubeLutStore(private val context: Context) {

    private val lutDir: File = File(context.filesDir, "luts").apply { mkdirs() }
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val memoryCache = mutableMapOf<String, CubeLut3D>()

    fun loadAllPresets(): List<SavedLutPreset> {
        return BuiltInLutPresets.metadata + loadCustomMetadata()
    }

    fun getLutById(id: String?): CubeLut3D? {
        if (id == null) return null
        BuiltInLutPresets.getLut(id)?.let { return it }
        memoryCache[id]?.let { return it }
        val meta = loadCustomMetadata().firstOrNull { it.id == id } ?: return null
        val fileName = meta.fileName ?: return null
        val file = File(lutDir, fileName)
        if (!file.exists()) return null
        val parsed = file.inputStream().use { CubeLutParser.parse(it, meta.name) }
        return if (parsed is CubeLutParser.ParseResult.Success) {
            memoryCache[id] = parsed.lut
            parsed.lut
        } else null
    }

    suspend fun importCubeLut(uri: Uri): Result<SavedLutPreset> = withContext(Dispatchers.IO) {
        try {
            val displayName = resolveDisplayName(uri)
                .removeSuffix(".cube")
                .removeSuffix(".CUBE")
                .trim()
                .take(28)
                .ifBlank { "Custom LUT" }

            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(IllegalArgumentException("Could not read selected file."))

            if (bytes.size > 16 * 1024 * 1024) {
                return@withContext Result.failure(IllegalArgumentException("LUT file too large (max 16 MB)."))
            }

            val parsed = bytes.inputStream().use { CubeLutParser.parse(it, displayName) }
            if (parsed is CubeLutParser.ParseResult.Error) {
                return@withContext Result.failure(IllegalArgumentException(parsed.message))
            }
            val lut = (parsed as CubeLutParser.ParseResult.Success).lut
            val id = "custom_lut_${UUID.randomUUID()}"
            val fileName = "$id.cube"
            File(lutDir, fileName).writeBytes(bytes)

            val preset = SavedLutPreset(
                id = id,
                name = lut.title.take(28).ifBlank { displayName },
                fileName = fileName,
                size = lut.size,
                isBuiltIn = false,
                accentStartArgb = 0xFF00E5FFL,
                accentEndArgb = 0xFFFF4D6DL,
                addedAtMs = System.currentTimeMillis(),
            )
            memoryCache[id] = lut
            val updated = loadCustomMetadata() + preset
            saveCustomMetadata(updated)
            Result.success(preset)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteCustomLut(id: String) {
        val current = loadCustomMetadata()
        val target = current.firstOrNull { it.id == id }
        if (target?.fileName != null) {
            runCatching { File(lutDir, target.fileName).delete() }
        }
        memoryCache.remove(id)
        saveCustomMetadata(current.filterNot { it.id == id })
    }

    private fun resolveDisplayName(uri: Uri): String {
        var name = "Custom LUT"
        try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = c.getString(idx) ?: name
                }
            }
        } catch (_: Exception) {}
        return name
    }

    private fun loadCustomMetadata(): List<SavedLutPreset> {
        val raw = prefs.getString(KEY_SAVED_LUTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    if (id.isBlank()) continue
                    add(
                        SavedLutPreset(
                            id = id,
                            name = o.optString("name", "Custom LUT"),
                            fileName = o.optString("fileName").takeIf { it.isNotBlank() },
                            size = o.optInt("size", 17),
                            isBuiltIn = false,
                            accentStartArgb = o.optLong("accentStartArgb", 0xFF00E5FFL),
                            accentEndArgb = o.optLong("accentEndArgb", 0xFFFF4D6DL),
                            addedAtMs = o.optLong("addedAtMs", 0L),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveCustomMetadata(items: List<SavedLutPreset>) {
        val arr = JSONArray()
        items.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("fileName", p.fileName ?: "")
                    put("size", p.size)
                    put("accentStartArgb", p.accentStartArgb)
                    put("accentEndArgb", p.accentEndArgb)
                    put("addedAtMs", p.addedAtMs)
                },
            )
        }
        prefs.edit().putString(KEY_SAVED_LUTS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "cutflow_prefs"
        private const val KEY_SAVED_LUTS = "saved_cube_luts_json"
    }
}
