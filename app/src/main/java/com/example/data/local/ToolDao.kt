package com.example.data.local

import androidx.room.*
import com.example.data.model.ToolConfig
import com.example.data.model.ValidationSession
import kotlinx.coroutines.flow.Flow

@Dao
interface ToolDao {
    @Query("SELECT * FROM tool_configs ORDER BY id ASC")
    fun getAllTools(): Flow<List<ToolConfig>>

    @Query("SELECT * FROM tool_configs WHERE id = :id")
    suspend fun getToolById(id: Long): ToolConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTool(tool: ToolConfig): Long

    @Update
    suspend fun updateTool(tool: ToolConfig)

    @Delete
    suspend fun deleteTool(tool: ToolConfig)

    @Query("SELECT COUNT(*) FROM tool_configs")
    suspend fun getToolCount(): Int
}

@Dao
interface ValidationSessionDao {
    @Query("SELECT * FROM validation_sessions ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<ValidationSession>>

    @Query("SELECT * FROM validation_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): ValidationSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ValidationSession): Long

    @Query("DELETE FROM validation_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)

    @Query("DELETE FROM validation_sessions")
    suspend fun clearAllSessions()
}
