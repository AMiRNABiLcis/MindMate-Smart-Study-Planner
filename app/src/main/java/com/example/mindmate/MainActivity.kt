package com.example.mindmate

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color(0xFFF8F9FA)
            ) {
                AppMainScreen()
            }
        }
    }
}

private sealed class ScreenDestination {
    data object Home : ScreenDestination()
    data object Subjects : ScreenDestination()
    data object Tasks : ScreenDestination()
    data object Schedule : ScreenDestination()
    data object Chat : ScreenDestination()
    data object Profile : ScreenDestination()
    data object AddSubject : ScreenDestination()
    data object MyInformation : ScreenDestination()
    data class SubjectDetails(val subjectId: Long) : ScreenDestination()
}

private val backStackSaver = listSaver<SnapshotStateList<ScreenDestination>, String>(
    save = { stack ->
        stack.map {
            when (it) {
                ScreenDestination.Home -> "home"
                ScreenDestination.Subjects -> "subjects"
                ScreenDestination.Tasks -> "tasks"
                ScreenDestination.Schedule -> "schedule"
                ScreenDestination.Chat -> "chat"
                ScreenDestination.Profile -> "profile"
                ScreenDestination.AddSubject -> "add"
                ScreenDestination.MyInformation -> "info"
                is ScreenDestination.SubjectDetails -> "subject:${it.subjectId}"
            }
        }
    },
    restore = { saved ->
        saved.map {
            when (it) {
                "subjects" -> ScreenDestination.Subjects
                "tasks" -> ScreenDestination.Tasks
                "schedule" -> ScreenDestination.Schedule
                "chat" -> ScreenDestination.Chat
                "profile" -> ScreenDestination.Profile
                "add" -> ScreenDestination.AddSubject
                "info" -> ScreenDestination.MyInformation
                "home" -> ScreenDestination.Home
                else -> ScreenDestination.SubjectDetails(it.removePrefix("subject:").toLong())
            }
        }.toMutableStateList()
    }
)

@Composable
fun AppMainScreen(
    vm: AppViewModel = viewModel(
        factory = AppViewModel.Factory(androidx.compose.ui.platform.LocalContext.current.applicationContext as android.app.Application)
    )
) {
    val context = LocalContext.current
    val appContext = context.applicationContext as android.app.Application
    val chatVm: ChatViewModel = viewModel(
        factory = ChatViewModel.Factory(
            app = appContext,
            onStartFocus = {
                withContext(Dispatchers.Main) {
                    FocusTimerController.get(appContext).apply {
                        bind(vm.userId)
                        selectMode(TimerMode.FOCUS)
                        start()
                    }
                    context.startActivity(
                        Intent(context, FocusActivity::class.java)
                            .putExtra(FocusActivity.EXTRA_USER_ID, vm.userId)
                    )
                }
            }
        )
    )
    val backStack = rememberSaveable(saver = backStackSaver) {
        mutableStateListOf<ScreenDestination>(ScreenDestination.Home)
    }
    val currentScreen = backStack.last()

    val subjectModels by vm.subjectModels.collectAsState()
    val subjectsWithTasks by vm.subjectsWithTasks.collectAsState()
    val progress by vm.progress.collectAsState()
    val focusToday by vm.focusToday.collectAsState()
    val studySessions by vm.studySessions.collectAsState()
    val chatState by chatVm.state.collectAsState()
    var userName by remember { mutableStateOf(vm.userName) }

    fun navigateTo(destination: ScreenDestination) {
        if (backStack.lastOrNull() != destination) backStack.add(destination)
    }

    fun selectBottomTab(tab: ScreenDestination) {
        backStack.clear()
        backStack.add(ScreenDestination.Home)
        if (tab != ScreenDestination.Home) backStack.add(tab)
    }

    fun navigateBack() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    fun openTasks(subjectId: Long) {
        context.startActivity(
            Intent(context, TasksActivity::class.java)
                .putExtra("subject_id", subjectId)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        )
    }

    fun editSubject(subjectId: Long) {
        context.startActivity(
            Intent(context, EditSubjectActivity::class.java)
                .putExtra("subject_id", subjectId)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
    }

    fun openFocus() {
        context.startActivity(
            Intent(context, FocusActivity::class.java)
                .putExtra(FocusActivity.EXTRA_USER_ID, vm.userId)
        )
    }

    fun logout() {
        vm.logout()
        context.startActivity(
            Intent(context, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
    }

    BackHandler(enabled = backStack.size > 1) { navigateBack() }

    val openSubject: (SubjectModel) -> Unit = { navigateTo(ScreenDestination.SubjectDetails(it.id)) }

    Scaffold(
        bottomBar = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp),
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomBarItem(
                        iconRes = R.drawable.home,
                        label = "Home",
                        isSelected = currentScreen == ScreenDestination.Home
                    ) { selectBottomTab(ScreenDestination.Home) }

                    BottomBarItem(
                        iconRes = R.drawable.subjects,
                        label = "Subjects",
                        isSelected = currentScreen == ScreenDestination.Subjects ||
                                currentScreen == ScreenDestination.AddSubject ||
                                currentScreen is ScreenDestination.SubjectDetails
                    ) { selectBottomTab(ScreenDestination.Subjects) }

                    BottomBarItem(
                        iconRes = R.drawable.tasks,
                        label = "Tasks",
                        isSelected = currentScreen == ScreenDestination.Tasks
                    ) { selectBottomTab(ScreenDestination.Tasks) }

                    BottomBarItem(
                        iconRes = R.drawable.ic_schedule,
                        label = "Schedule",
                        isSelected = currentScreen == ScreenDestination.Schedule
                    ) { selectBottomTab(ScreenDestination.Schedule) }

                    BottomBarItem(
                        iconRes = R.drawable.ic_ai_chat,
                        label = "AI",
                        isSelected = currentScreen == ScreenDestination.Chat
                    ) { selectBottomTab(ScreenDestination.Chat) }

                    BottomBarItem(
                        iconRes = R.drawable.profile,
                        label = "Profile",
                        isSelected = currentScreen == ScreenDestination.Profile ||
                                currentScreen == ScreenDestination.MyInformation
                    ) { selectBottomTab(ScreenDestination.Profile) }
                }
            }
        },
        containerColor = Color(0xFFF8F9FA)
    ) { innerPadding ->
        val screenModifier = Modifier.padding(innerPadding)
        when (val screen = currentScreen) {
            ScreenDestination.Home -> HomeContent(
                userName = userName,
                subjectsList = subjectModels,
                completedTasks = progress.first,
                totalTasks = progress.second,
                focusSessionsToday = focusToday,
                onFocusClick = { openFocus() },
                onScheduleClick = { navigateTo(ScreenDestination.Schedule) },
                onAiChatClick = { navigateTo(ScreenDestination.Chat) },
                onProfileClick = { navigateTo(ScreenDestination.Profile) },
                onAddSubjectClick = { navigateTo(ScreenDestination.AddSubject) },
                onSeeAllClick = { navigateTo(ScreenDestination.Subjects) },
                onSubjectClick = openSubject,
                modifier = screenModifier
            )

            ScreenDestination.Subjects -> SubjectsContent(
                subjectsList = subjectModels,
                onAddSubjectClick = { navigateTo(ScreenDestination.AddSubject) },
                onSubjectClick = openSubject,
                onBackClick = { navigateBack() },
                modifier = screenModifier
            )

            ScreenDestination.AddSubject -> AddSubjectScreen(
                modifier = screenModifier,
                onBackClick = { navigateBack() },
                onSaveSubject = { subjectName, tasks ->
                    vm.addSubject(subjectName, tasks)
                    if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
                    if (backStack.lastOrNull() != ScreenDestination.Subjects) {
                        backStack.add(ScreenDestination.Subjects)
                    }
                }
            )

            is ScreenDestination.SubjectDetails -> {
                val data = subjectsWithTasks.firstOrNull { it.subject.id == screen.subjectId }
                SubjectDetailsScreen(
                    data = data,
                    onBack = { navigateBack() },
                    onEdit = { editSubject(screen.subjectId) },
                    onDelete = {
                        data?.let { vm.deleteSubject(it.subject) }
                        navigateBack()
                    },
                    onViewTasks = { openTasks(screen.subjectId) },
                    onNotes = { context.showNotesDialog(screen.subjectId) },
                    modifier = screenModifier
                )
            }

            ScreenDestination.Tasks -> TasksHubScreen(
                subjectsWithTasks = subjectsWithTasks,
                onToggleTask = { task, done ->
                    vm.toggleTaskDone(task, done)
                    if (done) {
                        ReminderScheduler.cancelReminder(context, ReminderScheduler.taskWorkName(task.id))
                    } else if (task.dueDate != null) {
                        ReminderScheduler.scheduleReminder(
                            context = context,
                            uniqueWorkName = ReminderScheduler.taskWorkName(task.id),
                            title = "Task Due: ${task.title}",
                            message = "Reminder for your ${task.priority} priority task.",
                            triggerAtMillis = task.dueDate
                        )
                    }
                },
                onUpdateTask = { task ->
                    vm.updateTask(task)
                    if (task.isDone || task.dueDate == null) {
                        ReminderScheduler.cancelReminder(context, ReminderScheduler.taskWorkName(task.id))
                    } else {
                        ReminderScheduler.scheduleReminder(
                            context = context,
                            uniqueWorkName = ReminderScheduler.taskWorkName(task.id),
                            title = "Task Due: ${task.title}",
                            message = "Reminder for your ${task.priority} priority task.",
                            triggerAtMillis = task.dueDate
                        )
                    }
                },
                onDeleteTask = { task ->
                    vm.deleteTask(task)
                    ReminderScheduler.cancelReminder(context, ReminderScheduler.taskWorkName(task.id))
                },
                modifier = screenModifier
            )

            ScreenDestination.Schedule -> ScheduleScreen(
                userName = userName,
                subjectsWithTasks = subjectsWithTasks,
                sessions = studySessions,
                onScheduleSession = { subjectId, startTime, endTime ->
                    vm.addStudySession(subjectId, startTime, endTime)
                },
                onUpdateStatus = { session, status ->
                    vm.updateStudySessionStatus(session, status)
                },
                modifier = screenModifier
            )

            ScreenDestination.Chat -> ChatScreen(
                state = chatState,
                onSendMessage = { chatVm.sendMessage(it) },
                onConfirmAction = { chatVm.confirmPendingAction(it) },
                onClearChat = { chatVm.clearChat() },
                onBackClick = { navigateBack() },
                modifier = screenModifier.consumeWindowInsets(innerPadding).imePadding()
            )

            ScreenDestination.Profile -> ProfileScreen(
                name = userName,
                email = vm.userEmail,
                onMyInformation = { navigateTo(ScreenDestination.MyInformation) },
                onLogout = { logout() },
                modifier = screenModifier
            )

            ScreenDestination.MyInformation -> MyInformationScreen(
                name = userName,
                email = vm.userEmail,
                onSaveName = { vm.updateName(it); userName = it.trim() },
                onBack = { navigateBack() },
                modifier = screenModifier
            )
        }
    }
}
