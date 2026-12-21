package com.example.mindmate

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mindmate.data.AppDatabase
import com.example.mindmate.data.RoomSubjectRepository
import com.example.mindmate.data.RoomTaskRepository
import com.example.mindmate.data.SubjectRepository
import com.example.mindmate.data.Task
import com.example.mindmate.data.TaskRepository
import com.example.mindmate.databinding.ActivityTasksBinding
import kotlinx.coroutines.launch
import java.util.Calendar

class TasksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTasksBinding
    private val taskRepository: TaskRepository by lazy { RoomTaskRepository(AppDatabase.get(this).taskDao()) }
    private val subjectRepository: SubjectRepository by lazy { RoomSubjectRepository(AppDatabase.get(this).subjectDao()) }
    private lateinit var adapter: TaskAdapter
    private var subjectId = -1L
    private var selectedDueDate: Long? = null

    private val priorities = listOf("High", "Medium", "Low")
    private val statuses = listOf("Pending", "In Progress", "Done")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTasksBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        subjectId = intent.getLongExtra("subject_id", -1L)
        if (subjectId == -1L) {
            finish()
            return
        }

        adapter = TaskAdapter(
            onToggle = { task, done ->
                lifecycleScope.launch {
                    val updated = task.copy(isDone = done, status = if (done) "Done" else "Pending")
                    taskRepository.update(updated)
                    if (done) {
                        ReminderScheduler.cancelReminder(this@TasksActivity, ReminderScheduler.taskWorkName(task.id))
                    } else if (updated.dueDate != null) {
                        ReminderScheduler.scheduleReminder(
                            context = this@TasksActivity,
                            uniqueWorkName = ReminderScheduler.taskWorkName(updated.id),
                            title = "Task Due: ${updated.title}",
                            message = "Reminder for your ${updated.priority} priority task.",
                            triggerAtMillis = updated.dueDate
                        )
                    }
                }
            },
            onEdit = ::showEditDialog,
            onDelete = ::confirmDelete
        )
        binding.rvTasks.layoutManager = LinearLayoutManager(this)
        binding.rvTasks.adapter = adapter

        binding.spPriority.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, priorities)
        binding.spPriority.setSelection(1)
        binding.spStatus.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, statuses)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnDueDate.setOnClickListener {
            pickDueDate(selectedDueDate) { picked ->
                selectedDueDate = picked
                binding.btnDueDate.text = picked?.let {
                    "Due: ${ScheduleLogic.formatDateMillis(it)}"
                } ?: getString(R.string.set_due_date)
            }
        }
        binding.btnDueDate.setOnLongClickListener {
            selectedDueDate = null
            binding.btnDueDate.text = getString(R.string.set_due_date)
            true
        }
        binding.btnAddTask.setOnClickListener { addTask() }
        binding.tabOverview.setOnClickListener { finish() }
        binding.tabNotes.setOnClickListener { showNotesDialog(subjectId) }

        val userId = UserSessionManager(this).getUserEmail().trim().lowercase()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                subjectRepository.observeWithTasks(userId).collect { list ->
                    val item = list.firstOrNull { it.subject.id == subjectId }
                    if (item == null) {
                        finish()
                        return@collect
                    }
                    val subject = item.subject
                    val tasks = item.tasks
                    val pct = if (tasks.isEmpty()) 0 else tasks.count { it.isDone } * 100 / tasks.size
                    binding.tvSubjectHeader.text = "${subject.name}   $pct%"
                    adapter.submitList(tasks)
                }
            }
        }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun pickDueDate(current: Long?, onSelected: (Long?) -> Unit) {
        val cal = Calendar.getInstance().apply {
            current?.let { timeInMillis = it }
        }
        DatePickerDialog(
            this,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, day, 23, 59, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                onSelected(picked.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun addTask() {
        val title = binding.etTaskTitle.text.toString().trim()
        val titleError = Validators.validateTaskTitle(title)
        if (titleError != null) {
            binding.etTaskTitle.error = titleError
            return
        }
        val status = binding.spStatus.selectedItem as String
        val priority = binding.spPriority.selectedItem as String
        val dueDate = selectedDueDate
        lifecycleScope.launch {
            val taskId = taskRepository.add(
                subjectId = subjectId,
                title = title,
                priority = priority,
                dueDate = dueDate
            )
            if (status == "Done") {
                taskRepository.update(
                    Task(
                        id = taskId,
                        subjectId = subjectId,
                        title = title,
                        priority = priority,
                        status = "Done",
                        isDone = true,
                        dueDate = dueDate
                    )
                )
            } else if (dueDate != null) {
                ReminderScheduler.scheduleReminder(
                    context = this@TasksActivity,
                    uniqueWorkName = ReminderScheduler.taskWorkName(taskId),
                    title = "Task Due: $title",
                    message = "Reminder for your $priority priority task.",
                    triggerAtMillis = dueDate
                )
            }
            binding.etTaskTitle.text.clear()
            binding.spPriority.setSelection(1)
            binding.spStatus.setSelection(0)
            selectedDueDate = null
            binding.btnDueDate.text = getString(R.string.set_due_date)
        }
    }

    private fun confirmDelete(task: Task) {
        AlertDialog.Builder(this)
            .setTitle("Delete task?")
            .setMessage("\"${task.title}\" will be removed.")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    taskRepository.delete(task)
                    ReminderScheduler.cancelReminder(this@TasksActivity, ReminderScheduler.taskWorkName(task.id))
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditDialog(task: Task) {
        val pad = (16 * resources.displayMetrics.density).toInt()
        val input = EditText(this).apply { setText(task.title) }
        val spPriority = Spinner(this).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, priorities)
            setSelection(priorities.indexOf(task.priority).coerceAtLeast(0))
        }
        val spStatus = Spinner(this).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, statuses)
            setSelection(statuses.indexOf(task.status).coerceAtLeast(0))
        }
        var dialogDueDate = task.dueDate
        val btnDialogDueDate = Button(this).apply {
            text = dialogDueDate?.let { "Due: ${ScheduleLogic.formatDateMillis(it)}" } ?: "Set Due Date (Optional)"
            isAllCaps = false
            setOnClickListener {
                pickDueDate(dialogDueDate) { picked ->
                    dialogDueDate = picked
                    text = picked?.let { "Due: ${ScheduleLogic.formatDateMillis(it)}" } ?: "Set Due Date (Optional)"
                }
            }
            setOnLongClickListener {
                dialogDueDate = null
                text = "Set Due Date (Optional)"
                true
            }
        }
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
            addView(input, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(spPriority, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(spStatus, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(btnDialogDueDate, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        AlertDialog.Builder(this)
            .setTitle("Edit task")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val newTitle = input.text.toString().trim()
                val titleError = Validators.validateTaskTitle(newTitle, "Title can't be empty")
                if (titleError != null) {
                    Toast.makeText(this, titleError, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val newStatus = spStatus.selectedItem as String
                val updated = task.copy(
                    title = newTitle,
                    priority = spPriority.selectedItem as String,
                    status = newStatus,
                    isDone = newStatus == "Done",
                    dueDate = dialogDueDate
                )
                lifecycleScope.launch {
                    taskRepository.update(updated)
                    if (updated.isDone || dialogDueDate == null) {
                        ReminderScheduler.cancelReminder(this@TasksActivity, ReminderScheduler.taskWorkName(updated.id))
                    } else {
                        ReminderScheduler.scheduleReminder(
                            context = this@TasksActivity,
                            uniqueWorkName = ReminderScheduler.taskWorkName(updated.id),
                            title = "Task Due: ${updated.title}",
                            message = "Reminder for your ${updated.priority} priority task.",
                            triggerAtMillis = dialogDueDate!!
                        )
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
