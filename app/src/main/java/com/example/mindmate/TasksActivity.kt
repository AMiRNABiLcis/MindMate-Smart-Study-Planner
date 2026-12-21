package com.example.mindmate

import android.os.Bundle
import android.widget.ArrayAdapter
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

class TasksActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTasksBinding
    private val taskRepository: TaskRepository by lazy { RoomTaskRepository(AppDatabase.get(this).taskDao()) }
    private val subjectRepository: SubjectRepository by lazy { RoomSubjectRepository(AppDatabase.get(this).subjectDao()) }
    private lateinit var adapter: TaskAdapter
    private var subjectId = -1L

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
                    taskRepository.update(
                        task.copy(isDone = done, status = if (done) "Done" else "Pending")
                    )
                }
            },
            onEdit = ::showEditDialog,
            onDelete = ::confirmDelete
        )
        binding.rvTasks.layoutManager = LinearLayoutManager(this)
        binding.rvTasks.adapter = adapter

        binding.spPriority.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, priorities)
        binding.spPriority.setSelection(1) // Medium
        binding.spStatus.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, statuses)

        binding.btnBack.setOnClickListener { finish() }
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

    // Tabs switch without the screen slide animation
    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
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
        lifecycleScope.launch {
            val taskId = taskRepository.add(
                subjectId = subjectId,
                title = title,
                priority = priority,
                dueDate = null
            )
            if (status == "Done") {
                taskRepository.update(
                    Task(
                        id = taskId,
                        subjectId = subjectId,
                        title = title,
                        priority = priority,
                        status = "Done",
                        isDone = true
                    )
                )
            }
            binding.etTaskTitle.text.clear()
            binding.spPriority.setSelection(1)
            binding.spStatus.setSelection(0)
        }
    }

    private fun confirmDelete(task: Task) {
        AlertDialog.Builder(this)
            .setTitle("Delete task?")
            .setMessage("\"${task.title}\" will be removed.")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch { taskRepository.delete(task) }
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
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad / 2, pad, 0)
            addView(input, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(spPriority, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(spStatus, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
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
                lifecycleScope.launch {
                    taskRepository.update(
                        task.copy(
                            title = newTitle,
                            priority = spPriority.selectedItem as String,
                            status = newStatus,
                            isDone = newStatus == "Done"
                        )
                    )
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
