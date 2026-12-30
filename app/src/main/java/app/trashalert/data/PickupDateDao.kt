package app.trashalert.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

private const val JOIN_QUERY = """
    SELECT
        pickup_date.id AS dateId,
        pickup_date.date AS date,
        pickup_type.id AS typeId,
        pickup_type.name AS typeName,
        pickup_type.requiresPutOut AS requiresPutOut,
        pickup_type.color AS color
    FROM pickup_date
    INNER JOIN pickup_type ON pickup_type.id = pickup_date.typeId
"""

@Dao
interface PickupDateDao {
    @Query("$JOIN_QUERY WHERE pickup_date.date >= :today ORDER BY pickup_date.date")
    suspend fun getUpcoming(today: Long): List<PickupWithType>

    @Query("$JOIN_QUERY ORDER BY pickup_date.date")
    fun observeAll(): Flow<List<PickupWithType>>

    @Query("$JOIN_QUERY WHERE pickup_date.id = :dateId")
    suspend fun getById(dateId: String): PickupWithType?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(date: PickupDate): Long

    @Update(onConflict = OnConflictStrategy.IGNORE)
    suspend fun update(date: PickupDate): Int

    @Delete
    suspend fun delete(date: PickupDate)
}
