package space.sawn.reminder.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import space.sawn.reminder.data.DoseStatus
import space.sawn.reminder.data.MedicationEntity
import space.sawn.reminder.data.MedicationOptions
import space.sawn.reminder.data.ReminderRepository
import space.sawn.reminder.data.ScheduleConfig
import space.sawn.reminder.data.ThemePreference
import space.sawn.reminder.data.TodayDose
import space.sawn.reminder.data.todayDoses

data class ReminderUiState(
    val medications: List<MedicationEntity> = emptyList(),
    val doses: List<TodayDose> = emptyList(),
    val now: Instant = Instant.now(),
    val showMedicationNames: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val showCompanion: Boolean = false,
    val loaded: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderViewModel(private val repository: ReminderRepository) : ViewModel() {
    private val ticker = flow {
        while (true) {
            emit(Instant.now())
            delay(30_000)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, Instant.now())

    private val today = ticker.map { LocalDate.now() }.distinctUntilChanged()
    private val records = today.flatMapLatest { date ->
        val start = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        repository.observeDoseRecords(start, end)
    }

    private val displayPreferences = combine(
        repository.showMedicationNames,
        repository.themePreference,
        repository.showCompanion,
    ) { showNames, theme, showCompanion -> Triple(showNames, theme, showCompanion) }

    val uiState = combine(
        repository.medications,
        records,
        ticker,
        displayPreferences,
    ) { medications, doseRecords, now, (showNames, themePreference, showCompanion) ->
        val zone = ZoneId.systemDefault()
        ReminderUiState(
            medications = medications,
            doses = todayDoses(medications, doseRecords, LocalDate.now(), zone),
            now = now,
            showMedicationNames = showNames,
            themePreference = themePreference,
            showCompanion = showCompanion,
            loaded = true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderUiState())

    fun saveMedication(
        id: Long,
        name: String,
        dose: String,
        times: List<LocalTime>,
        schedule: ScheduleConfig,
        options: MedicationOptions,
    ) {
        viewModelScope.launch { repository.saveMedication(id, name, dose, times, schedule, options) }
    }

    fun setEnabled(medication: MedicationEntity, enabled: Boolean) {
        viewModelScope.launch { repository.setEnabled(medication, enabled) }
    }

    fun delete(medication: MedicationEntity) {
        viewModelScope.launch { repository.delete(medication) }
    }

    fun markDose(dose: TodayDose, status: DoseStatus) {
        viewModelScope.launch {
            repository.markDose(dose.medication.id, dose.scheduledFor.toInstant().toEpochMilli(), status)
        }
    }

    fun setShowMedicationNames(show: Boolean) {
        viewModelScope.launch { repository.setShowMedicationNames(show) }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { repository.setThemePreference(theme) }
    }

    fun setShowCompanion(show: Boolean) {
        viewModelScope.launch { repository.setShowCompanion(show) }
    }

    fun rescheduleAll() {
        viewModelScope.launch { repository.rescheduleAll() }
    }
}

class ReminderViewModelFactory(private val repository: ReminderRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(ReminderViewModel::class.java))
        @Suppress("UNCHECKED_CAST")
        return ReminderViewModel(repository) as T
    }
}
