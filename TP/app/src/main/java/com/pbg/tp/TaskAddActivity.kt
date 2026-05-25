package com.pbg.tp

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.ActivityTaskAddBinding
import com.pbg.tp.model.Project
import com.pbg.tp.model.Task
import com.pbg.tp.model.User
import java.text.SimpleDateFormat
import java.util.*

class TaskAddActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTaskAddBinding
    private lateinit var db: FirebaseFirestore
    private var projectId: String = ""

    private var memberMap = mutableMapOf<String, String>()
    private var memberNames = mutableListOf<String>()
    private var initialWorkerUid: String? = null

    // 선택된 마감일을 저장할 변수
    private var selectedDueDate: String = ""

    // 업무 분야 목록
    private var domainList = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTaskAddBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        projectId = intent.getStringExtra("PROJECT_ID") ?: ""
        initialWorkerUid = intent.getStringExtra("TARGET_UID")

        if (projectId.isEmpty()) {
            Toast.makeText(this, "잘못된 접근입니다.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // 데이터 로드 (분야 + 멤버)
        loadProjectData()

        // 저장 버튼 리스너
        binding.btnSaveTask.setOnClickListener {
            saveTask()
        }

        // ⭐ [필수] 날짜 선택 버튼 리스너
        binding.btnSelectDate.setOnClickListener {
            showDatePicker()
        }
    }

    // 날짜 선택 다이얼로그
    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val datePickerDialog = DatePickerDialog(this,
            { _, year, monthOfYear, dayOfMonth ->
                val selectedCalendar = Calendar.getInstance()
                selectedCalendar.set(year, monthOfYear, dayOfMonth)

                val sdf = SimpleDateFormat("yyyy.MM.dd", Locale.getDefault())
                selectedDueDate = sdf.format(selectedCalendar.time)

                // 화면에 표시
                binding.tvDueDate.text = selectedDueDate
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.show() // ⭐ .show()가 있어야 창이 뜹니다.
    }

    // 프로젝트 정보(분야, 멤버) 로드
    private fun loadProjectData() {
        db.collection("projects").document(projectId).get()
            .addOnSuccessListener { document ->
                val project = document.toObject(Project::class.java)

                // 1. 분야(Domain) 스피너 설정
                domainList = project?.selectedDomains?.toMutableList() ?: mutableListOf("기타")
                val domainAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, domainList)
                domainAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.spinnerTaskDomain.adapter = domainAdapter

                // 2. 멤버 스피너 설정 로직 호출
                val memberUids = project?.memberUids ?: emptyList()
                loadMembers(memberUids)
            }
    }

    // 멤버 정보 상세 로드
    private fun loadMembers(memberUids: List<String>) {
        if (memberUids.isEmpty()) return

        var count = 0
        memberUids.forEach { uid ->
            db.collection("users").document(uid).get().addOnSuccessListener {
                val user = it.toObject(User::class.java)
                if (user != null) {
                    val name = user.nickname.ifEmpty { "사용자" }
                    memberMap[uid] = name
                    memberNames.add(name)
                }
                count++
                if (count == memberUids.size) setupAssigneeSpinner()
            }
        }
    }

    private fun setupAssigneeSpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, memberNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerAssignee.adapter = adapter

        initialWorkerUid?.let { uid ->
            val name = memberMap[uid]
            if (name != null) binding.spinnerAssignee.setSelection(memberNames.indexOf(name))
        }
    }

    private fun saveTask() {
        val title = binding.etTaskTitle.text.toString().trim()
        val content = binding.etTaskContent.text.toString().trim()
        val authorUid = Firebase.auth.currentUser?.uid ?: ""

        if (title.isEmpty()) {
            Toast.makeText(this, "제목을 입력하세요.", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedName = binding.spinnerAssignee.selectedItem?.toString() ?: ""
        val workerUid = memberMap.entries.find { it.value == selectedName }?.key ?: authorUid
        val selectedDomain = binding.spinnerTaskDomain.selectedItem?.toString() ?: ""

        val newTask = Task(
            projectId = projectId,
            title = title,
            content = content,
            workerUid = workerUid,
            status = "TODO",
            dueDate = selectedDueDate, // 선택된 날짜 저장
            createdAt = System.currentTimeMillis(),
            taskDomain = selectedDomain
        )

        db.collection("projects").document(projectId).collection("tasks").add(newTask)
            .addOnSuccessListener {
                Toast.makeText(this, "업무가 추가되었습니다.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "추가 실패: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}