package com.example.mindmate

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mindmate.data.AppDatabase
import com.example.mindmate.data.RoomSubjectRepository
import com.example.mindmate.data.Subject
import com.example.mindmate.data.SubjectRepository
import com.example.mindmate.databinding.ActivityEditSubjectBinding
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class EditSubjectActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditSubjectBinding
    private val subjectRepository: SubjectRepository by lazy { RoomSubjectRepository(AppDatabase.get(this).subjectDao()) }
    private var current: Subject? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditSubjectBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        val subjectId = intent.getLongExtra("subject_id", -1L)
        if (subjectId == -1L) {
            finish()
            return
        }

        val userId = UserSessionManager(this).getUserEmail().trim().lowercase()

        lifecycleScope.launch {
            val list = subjectRepository.observeWithTasks(userId).firstOrNull()
            val subject = list?.firstOrNull { it.subject.id == subjectId }?.subject
            if (subject == null) {
                finish()
                return@launch
            }
            current = subject
            // After rotation, keep what the user was typing
            if (savedInstanceState == null) {
                binding.etSubjectName.setText(subject.name)
                binding.etStudyGoal.setText(subject.studyGoal.toString())
            }
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnCancel.setOnClickListener { finish() }
        binding.btnSave.setOnClickListener { saveChanges() }
    }

    private fun saveChanges() {
        val subject = current ?: return
        val name = binding.etSubjectName.text.toString().trim()
        val goalText = binding.etStudyGoal.text.toString()

        val nameError = Validators.validateSubjectName(name)
        if (nameError != null) {
            binding.etSubjectName.error = nameError
            return
        }
        val goalError = Validators.validateStudyGoal(goalText)
        if (goalError != null) {
            binding.etStudyGoal.error = goalError
            return
        }
        val goal = goalText.trim().toInt()

        lifecycleScope.launch {
            subjectRepository.update(subject.copy(name = name, studyGoal = goal))
            Toast.makeText(this@EditSubjectActivity, "Saved", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
