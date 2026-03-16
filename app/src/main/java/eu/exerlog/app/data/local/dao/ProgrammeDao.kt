package eu.exerlog.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import eu.exerlog.app.data.local.entity.ProgrammeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgrammeDao {

    @Query("SELECT * FROM programmes ORDER BY name ASC")
    fun getAll(): Flow<List<ProgrammeEntity>>

    @Query("SELECT * FROM programmes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProgrammeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(programmes: List<ProgrammeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(programme: ProgrammeEntity)

    @Query("DELETE FROM programmes WHERE id = :id")
    suspend fun delete(id: String)
}
