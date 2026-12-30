package app.trashalert.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PickupTypeDao {
    @Query("SELECT * FROM pickup_type ORDER BY name")
    fun observeAll(): Flow<List<PickupType>>

    @Query("SELECT * FROM pickup_type ORDER BY name")
    suspend fun getAll(): List<PickupType>

    @Query("SELECT COUNT(*) FROM pickup_date WHERE typeId = :typeId")
    suspend fun dateCountForType(typeId: String): Int

    @Insert
    suspend fun insert(type: PickupType): Long

    @Update
    suspend fun update(type: PickupType)

    @Delete
    suspend fun delete(type: PickupType)
}
