package com.airdropfarmer.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.airdropfarmer.app.data.local.TaskMethod
import com.airdropfarmer.app.data.local.TaskStatus
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.CheckInHistory
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import com.airdropfarmer.app.data.local.entity.FarmingTask
import com.airdropfarmer.app.data.repository.AirdropRepository
import com.airdropfarmer.app.worker.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TasksUiState(
    val projects: List<AirdropProject> = emptyList(),
    val projectNames: Map<Long, String> = emptyMap(),
    val tasks: List<FarmingTask> = emptyList(),
    val schedules: List<CheckInSchedule> = emptyList(),
    val history: List<CheckInHistory> = emptyList(),
    val selectedMethod: TaskMethod? = null,
    val showCompletedTasks: Boolean = true
)

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val repository: AirdropRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val methodFilterFlow = MutableStateFlow<TaskMethod?>(null)
    private val showCompletedFlow = MutableStateFlow(true)

    val uiState: StateFlow<TasksUiState> = combine(
        repository.projects,
        repository.tasks,
        repository.schedules,
        repository.history,
        combine(methodFilterFlow, showCompletedFlow) { m, sc -> m to sc }
    ) { projects, tasks, schedules, history, (method, showCompleted) ->
        val filteredTasks = tasks.filter { task ->
            (method == null || task.method == method) &&
                (showCompleted || task.status != TaskStatus.COMPLETED)
        }
        TasksUiState(
            projects = projects,
            projectNames = projects.associate { it.id to it.name },
            tasks = filteredTasks,
            schedules = schedules,
            history = history,
            selectedMethod = method,
            showCompletedTasks = showCompleted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TasksUiState()
    )

    fun setMethodFilter(method: TaskMethod?) {
        methodFilterFlow.value = if (methodFilterFlow.value == method) null else method
    }

    fun toggleShowCompleted() {
        showCompletedFlow.value = !showCompletedFlow.value
    }

    fun saveTask(task: FarmingTask) {
        viewModelScope.launch {
            val savedId = repository.saveTask(task)
            task.deadlineMillis?.let { deadline ->
                if (deadline > System.currentTimeMillis()) {
                    reminderScheduler.scheduleDeadlineAlert(100_000L + savedId, task.title, deadline, 24)
                }
            }
        }
    }

    fun toggleTaskCompleted(task: FarmingTask) {
        viewModelScope.launch {
            val isNowDone = task.status != TaskStatus.COMPLETED
            repository.updateTask(
                task.copy(
                    status = if (isNowDone) TaskStatus.COMPLETED else TaskStatus.PENDING,
                    completedAtMillis = if (isNowDone) System.currentTimeMillis() else null
                )
            )
        }
    }

    fun cycleTaskStatus(task: FarmingTask) {
        viewModelScope.launch {
            val next = when (task.status) {
                TaskStatus.PENDING -> TaskStatus.IN_PROGRESS
                TaskStatus.IN_PROGRESS -> TaskStatus.COMPLETED
                TaskStatus.COMPLETED -> TaskStatus.PENDING
                TaskStatus.SKIPPED -> TaskStatus.PENDING
            }
            repository.updateTask(
                task.copy(
                    status = next,
                    completedAtMillis = if (next == TaskStatus.COMPLETED) System.currentTimeMillis() else null
                )
            )
        }
    }

    fun deleteTask(task: FarmingTask) {
        viewModelScope.launch { repository.deleteTask(task) }
    }

    fun saveSchedule(schedule: CheckInSchedule, projectName: String) {
        viewModelScope.launch {
            val savedId = repository.saveSchedule(schedule)
            reminderScheduler.scheduleCheckIn(schedule.copy(id = savedId), projectName)
        }
    }

    fun toggleScheduleEnabled(schedule: CheckInSchedule, projectName: String) {
        viewModelScope.launch {
            val updated = schedule.copy(isEnabled = !schedule.isEnabled)
            repository.updateSchedule(updated)
            reminderScheduler.scheduleCheckIn(updated, projectName)
        }
    }

    fun completeCheckIn(schedule: CheckInSchedule, projectName: String, note: String = "") {
        viewModelScope.launch {
            repository.completeCheckIn(schedule, note)
            val intervalMs = schedule.customIntervalHours.coerceAtLeast(1L) * 3_600_000L
            reminderScheduler.scheduleCheckIn(
                schedule.copy(nextDueMillis = System.currentTimeMillis() + intervalMs),
                projectName
            )
        }
    }

    fun deleteSchedule(schedule: CheckInSchedule) {
        viewModelScope.launch {
            reminderScheduler.cancelCheckIn(schedule.id)
            repository.deleteSchedule(schedule)
        }
    }
}
