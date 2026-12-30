package app.trashalert.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

@Entity(
    tableName = "pickup_date",
    foreignKeys = [
        ForeignKey(
            entity = PickupType::class,
            parentColumns = ["id"],
            childColumns = ["typeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["typeId", "date"], unique = true)],
)
data class PickupDate(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val typeId: String,
    val date: LocalDate,
)
