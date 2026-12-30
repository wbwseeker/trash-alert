package app.trashalert.data

import java.time.LocalDate

data class PickupWithType(
    val dateId: String,
    val date: LocalDate,
    val typeId: String,
    val typeName: String,
    val requiresPutOut: Boolean,
    val color: Int,
)
