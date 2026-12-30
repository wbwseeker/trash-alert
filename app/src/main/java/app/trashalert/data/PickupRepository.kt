package app.trashalert.data

import android.content.Context
import app.trashalert.notifications.AlarmScheduler
import app.trashalert.notifications.rescheduleAllUpcoming
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class PickupRepository(private val context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val typeDao = db.pickupTypeDao()
    private val dateDao = db.pickupDateDao()
    private val settingsRepository = SettingsRepository(context)

    fun observeTypes(): Flow<List<PickupType>> = typeDao.observeAll()

    suspend fun getTypesOnce(): List<PickupType> = typeDao.getAll()

    fun observeUpcoming(): Flow<List<PickupWithType>> =
        dateDao.observeAll().map { all -> all.filter { it.date >= LocalDate.now() } }

    fun observeAllDates(): Flow<List<PickupWithType>> = dateDao.observeAll()

    suspend fun addType(name: String, requiresPutOut: Boolean, color: Int) {
        typeDao.insert(PickupType(name = name, requiresPutOut = requiresPutOut, color = color))
    }

    suspend fun updateType(type: PickupType) {
        typeDao.update(type)
        // requiresPutOut may have changed; re-schedule every future date under this type
        // with fresh notification text.
        val notificationTime = settingsRepository.getNotificationTimeOnce()
        val today = LocalDate.now().toEpochDay()
        dateDao.getUpcoming(today)
            .filter { it.typeId == type.id }
            .forEach { AlarmScheduler.schedule(context, it, notificationTime) }
    }

    suspend fun canDeleteType(typeId: String): Boolean = typeDao.dateCountForType(typeId) == 0

    suspend fun deleteType(type: PickupType) {
        typeDao.delete(type)
    }

    suspend fun addDate(typeId: String, date: LocalDate): Boolean {
        val newDate = PickupDate(typeId = typeId, date = date)
        val rowId = dateDao.insert(newDate)
        if (rowId == -1L) return false
        val notificationTime = settingsRepository.getNotificationTimeOnce()
        dateDao.getById(newDate.id)?.let { AlarmScheduler.schedule(context, it, notificationTime) }
        return true
    }

    suspend fun updateDate(dateId: String, typeId: String, date: LocalDate): Boolean {
        val rowsUpdated = dateDao.update(PickupDate(id = dateId, typeId = typeId, date = date))
        if (rowsUpdated == 0) return false
        AlarmScheduler.cancel(context, dateId)
        val notificationTime = settingsRepository.getNotificationTimeOnce()
        dateDao.getById(dateId)?.let { AlarmScheduler.schedule(context, it, notificationTime) }
        return true
    }

    suspend fun addDatesBulk(rows: List<CsvImportRow>): Int {
        val notificationTime = settingsRepository.getNotificationTimeOnce()
        var insertedCount = 0
        rows.forEach { row ->
            val newDate = PickupDate(typeId = row.typeId, date = row.date)
            val rowId = dateDao.insert(newDate)
            if (rowId != -1L) {
                insertedCount++
                dateDao.getById(newDate.id)?.let { AlarmScheduler.schedule(context, it, notificationTime) }
            }
        }
        return insertedCount
    }

    suspend fun deleteDate(pickup: PickupWithType) {
        AlarmScheduler.cancel(context, pickup.dateId)
        dateDao.delete(PickupDate(id = pickup.dateId, typeId = pickup.typeId, date = pickup.date))
    }

    suspend fun setNotificationTime(time: java.time.LocalTime) {
        settingsRepository.setNotificationTime(time)
        rescheduleAllUpcoming(context)
    }

    fun observeNotificationTime(): Flow<java.time.LocalTime> = settingsRepository.notificationTime
}
