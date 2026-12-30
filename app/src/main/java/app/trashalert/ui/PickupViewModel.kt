package app.trashalert.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.trashalert.data.CsvImportOutcome
import app.trashalert.data.PickupRepository
import app.trashalert.data.PickupType
import app.trashalert.data.PickupWithType
import app.trashalert.data.parseCsv
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

class PickupViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PickupRepository(application)

    val upcoming: StateFlow<List<PickupWithType>> = repository.observeUpcoming()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDates: StateFlow<List<PickupWithType>> = repository.observeAllDates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val types: StateFlow<List<PickupType>> = repository.observeTypes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationTime: StateFlow<LocalTime?> = repository.observeNotificationTime()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun addDate(typeId: String, date: LocalDate, onResult: (success: Boolean) -> Unit = {}) {
        viewModelScope.launch { onResult(repository.addDate(typeId, date)) }
    }

    fun updateDate(dateId: String, typeId: String, date: LocalDate, onResult: (success: Boolean) -> Unit = {}) {
        viewModelScope.launch { onResult(repository.updateDate(dateId, typeId, date)) }
    }

    fun deleteDate(pickup: PickupWithType) {
        viewModelScope.launch { repository.deleteDate(pickup) }
    }

    fun addType(name: String, requiresPutOut: Boolean, color: Int) {
        viewModelScope.launch { repository.addType(name, requiresPutOut, color) }
    }

    fun updateType(type: PickupType) {
        viewModelScope.launch { repository.updateType(type) }
    }

    fun deleteType(type: PickupType, onBlocked: () -> Unit) {
        viewModelScope.launch {
            if (repository.canDeleteType(type.id)) {
                repository.deleteType(type)
            } else {
                onBlocked()
            }
        }
    }

    fun setNotificationTime(time: LocalTime) {
        viewModelScope.launch { repository.setNotificationTime(time) }
    }

    fun importCsv(uri: Uri, onResult: (CsvImportOutcome?) -> Unit) {
        viewModelScope.launch {
            val content = withContext(Dispatchers.IO) {
                try {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.use { it.readText() }
                } catch (e: Exception) {
                    null
                }
            }
            if (content == null) {
                onResult(null)
                return@launch
            }
            val parsed = parseCsv(content, repository.getTypesOnce())
            val insertedCount = if (parsed.rows.isNotEmpty()) repository.addDatesBulk(parsed.rows) else 0
            val skippedDuplicates = parsed.rows.size - insertedCount
            onResult(CsvImportOutcome(insertedCount, skippedDuplicates, parsed.errors))
        }
    }
}
