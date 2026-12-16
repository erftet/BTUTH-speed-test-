package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeedTestDao {
    @Query("SELECT * FROM test_results ORDER BY timestamp DESC")
    fun observeTestResults(): Flow<List<TestResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestResult(entity: TestResultEntity): Long

    @Query("DELETE FROM test_results WHERE id = :id")
    suspend fun deleteTestResultById(id: Long)

    @Query("DELETE FROM test_results")
    suspend fun deleteAllTestResults()

    @Query("SELECT * FROM custom_servers ORDER BY createdAt DESC")
    fun observeCustomServers(): Flow<List<CustomServerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomServer(entity: CustomServerEntity)

    @Query("DELETE FROM custom_servers WHERE id = :id")
    suspend fun deleteCustomServerById(id: String)
}
