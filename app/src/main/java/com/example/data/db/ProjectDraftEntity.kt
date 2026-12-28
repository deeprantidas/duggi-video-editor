package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "project_drafts")
data class ProjectDraftEntity(
    @PrimaryKey val id: String,
    val title: String,
    val lastEditedMs: Long,
    val durationMs: Long,
    val aspectRatioLabel: String,
    val clipCount: Int,
    val thumbnailResId: Int? = null,
    val thumbnailUri: String? = null,
    val payloadJson: String,
)
