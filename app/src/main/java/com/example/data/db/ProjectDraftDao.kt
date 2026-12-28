package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDraftDao {
    @Query("SELECT * FROM project_drafts ORDER BY lastEditedMs DESC")
    fun observeAllDrafts(): Flow<List<ProjectDraftEntity>>

    @Query("SELECT * FROM project_drafts WHERE id = :id LIMIT 1")
    suspend fun getDraftById(id: String): ProjectDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: ProjectDraftEntity)

    @Query("DELETE FROM project_drafts WHERE id = :id")
    suspend fun deleteDraftById(id: String)
}
