package app.trashalert.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "pickup_type")
data class PickupType(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val requiresPutOut: Boolean,
    val color: Int,
)
