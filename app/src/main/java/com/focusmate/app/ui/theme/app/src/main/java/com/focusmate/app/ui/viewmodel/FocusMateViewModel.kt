package com.focusmate.app.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusmate.app.FocusMateApplication
import com.focusmate.app.data.local.entity.FocusSessionEntity
import com.focusmate.app.data.local.entity.StudyTaskEntity
import com.focusmate.app.data.repository.FocusMateRepository
import com.focusmate.app.data.repository.InstalledAppInfo
import com.focusmate.app.service.ActiveFocusState
import com.focusmate.app.service.BlockerPermissionStatus
import com.focusmate.app.service.FocusSessionService
import com.focusmate.app.service.FocusSessionStateHolder
import com.focusmate.app.service.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DashboardSummary(
    val todayMinutes: Int = 0,
    val todayCompletedTasks: Int = 0,
    val currentStreakDays: Int = 0,
    val weeklyMinutesByDay: List<Pair<String, Int>> = emptyList()
)

class FocusMateViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as FocusMateApplication).repository
    private val prefs = application.getSharedPreferences("focusmate_prefs", Context.MODE_PRIVATE)

    val tasks: StateFlow<List<StudyTaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<FocusSessionEntity>> = repository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedPackages: StateFlow<Set<String>> = repository.blockedPackageNames
        .combine(MutableStateFlow(Unit)) { list, _ -> list.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val focusState: StateFlow<ActiveFocusState> = FocusSessionStateHolder.state

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionHelper.inspect(application))
    val permissions: StateFlow<BlockerPermissionStatus> = _permissions.asStateFlow()

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    val dashboardSummary: StateFlow<DashboardSummary> = combine(tasks, sessions) { taskList, sessionList ->
        val today = LocalDate.now()
        val todayKey = today.toString()
        val todayMinutes = sessionList.filter { it.dateKey == todayKey }.sumOf { it.actualMinutes }
        val todayCompletedTasks = taskList.count { task ->
            task.isCompleted && task.completedAtMillis != null &&
                Instant.ofEpochMilli(task.completedAtMillis).atZone(ZoneId.systemDefault()).toLocalDate() == today
        }
        val activeDates = sessionList.map { it.dateKey }.toSet()
        val streak = FocusMateRepository.calculateCurrentStreak(activeDates, today)
        val weekly = (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            val label = day.dayOfWeek.name.take(3)
            val mins = sessionList.filter { it.dateKey == day.toString() }.sumOf { it.actualMinutes }
            label to mins
        }
        DashboardSummary(
            todayMinutes = todayMinutes,
            todayCompletedTasks = todayCompletedTasks,
            currentStreakDays = streak,
            weeklyMinutesByDay = weekly
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardSummary())

    init {
        viewModelScope.launch {
            repository.blockedPackageNames.collect { pkgs ->
                FocusSessionStateHolder.updateBlockedPackages(pkgs.toSet())
            }
        }
        refreshInstalledApps()
    }

    fun toggleDarkMode() {
        val next = !_isDarkMode.value
        _isDarkMode.value = next
        prefs.edit().putBoolean("dark_mode", next).apply()
    }

    fun refreshPermissions() {
        _permissions.value = PermissionHelper.inspect(getApplication())
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = repository.loadLaunchableApps()
        }
    }

    fun saveTask(title: String, subject: String, deadlineMillis: Long?, existing: StudyTaskEntity? = null) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val entity = existing?.copy(
                title = cleanTitle,
                subject = subject.trim().ifEmpty { "General" },
                deadlineEpochMillis = deadlineMillis
            ) ?: StudyTaskEntity(
                title = cleanTitle,
                subject = subject.trim().ifEmpty { "General" },
                deadlineEpochMillis = deadlineMillis
            )
            repository.saveTask(entity)
        }
    }

    fun deleteTask(task: StudyTaskEntity) {
        viewModelScope.launch { repository.deleteTask(task) }
    }

    fun toggleTaskCompletion(task: StudyTaskEntity) {
        viewModelScope.launch { repository.toggleTaskCompletion(task) }
    }

    fun toggleAppBlocked(app: InstalledAppInfo, blocked: Boolean) {
        viewModelScope.launch {
            repository.setAppBlocked(app.packageName, app.appName, blocked)
        }
    }

    fun startFocusSession(minutes: Int, enableBlocker: Boolean, linkedTaskTitle: String?) {
        val context = getApplication<Application>()
        val intent = Intent(context, FocusSessionService::class.java).apply {
            action = FocusSessionService.ACTION_START
            putExtra(FocusSessionService.EXTRA_DURATION_MINUTES, minutes)
            putExtra(FocusSessionService.EXTRA_ENABLE_BLOCKER, enableBlocker)
            putExtra(FocusSessionService.EXTRA_TASK_TITLE, linkedTaskTitle)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    fun pauseFocusSession() = sendServiceAction(FocusSessionService.ACTION_PAUSE)
    fun resumeFocusSession() = sendServiceAction(FocusSessionService.ACTION_RESUME)
    fun completeSessionEarly() = sendServiceAction(FocusSessionService.ACTION_COMPLETE_EARLY)
    fun stopFocusSession() = sendServiceAction(FocusSessionService.ACTION_STOP)

    private fun sendServiceAction(action: String) {
        val context = getApplication<Application>()
        context.startService(Intent(context, FocusSessionService::class.java).setAction(action))
    }
}
