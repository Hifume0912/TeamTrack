package com.pbg.tp

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Menu
import android.view.MenuItem
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.pbg.tp.databinding.ActivityTaskDetailBinding
import com.pbg.tp.model.Task
import com.pbg.tp.model.User
import java.text.SimpleDateFormat
import java.util.*

class TaskDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTaskDetailBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var taskId: String
    private lateinit var projectId: String

    private var originalTitle: String = ""
    private var originalContent: String = ""

    private var memberMap = mutableMapOf<String, String>()
    private var memberNames = mutableListOf<String>()
    private var currentWorkerUid: String? = null

    // ⭐ [추가] 선택된 파일 정보를 임시로 저장할 변수
    private var tempFileUrl: String = ""
    private var tempFileName: String = ""

    // 이미지 선택기 (갤러리)
    private val imagePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { processLocalFile(it) } // ⭐ 서버 업로드 대신 로컬 처리 함수 호출
    }

    // 파일 선택기 (문서)
    private val filePickerLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { processLocalFile(it) } // ⭐ 서버 업로드 대신 로컬 처리 함수 호출
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTaskDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 1. 툴바 설정
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.toolbar.title = "업무 리스트 상세"

        db = FirebaseFirestore.getInstance()
        // Storage 초기화 코드 삭제됨

        taskId = intent.getStringExtra("TASK_ID") ?: ""
        projectId = intent.getStringExtra("PROJECT_ID") ?: ""

        if (taskId.isEmpty()) { finish(); return }

        loadProjectMembers()
        setupListeners()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_task_detail, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_delete -> {
                showDeleteDialog()
                true
            }
            android.R.id.home -> {
                checkChangesAndFinish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun setupListeners() {
        binding.tvDetailDueDate.setOnClickListener { showDatePicker() }
        binding.layoutAttachment.setOnClickListener { showAttachmentDialog() }
        binding.btnDetailSave.setOnClickListener { updateTask() }
    }

    // ⭐ [수정] 파일을 서버에 올리지 않고, 정보만 가져와서 임시 저장하는 함수
    private fun processLocalFile(uri: Uri) {
        val fileName = getFileName(uri) ?: "unknown_file"

        // 파일의 실제 경로(URI)를 문자열로 변환하여 임시 변수에 저장
        tempFileUrl = uri.toString()
        tempFileName = fileName

        // 화면에 파일 이름 표시
        updateAttachmentUI(fileName)

        Toast.makeText(this, "파일이 선택되었습니다. 수정 완료를 눌러 저장하세요.", Toast.LENGTH_SHORT).show()
    }

    // UI에 첨부파일 이름 표시
    private fun updateAttachmentUI(fileName: String) {
        // layoutAttachment 내부의 텍스트뷰를 찾아 변경 (XML 구조에 따라 인덱스 주의)
        val container = binding.layoutAttachment.getChildAt(0) as? android.view.ViewGroup
        val textView = container?.getChildAt(1) as? TextView
        textView?.text = fileName
        textView?.setTextColor(getColor(android.R.color.black))
    }

    // URI에서 파일 이름 추출
    private fun getFileName(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index != -1) result = cursor.getString(index)
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != -1) {
                result = result?.substring(cut!! + 1)
            }
        }
        return result
    }

    private fun showAttachmentDialog() {
        val options = arrayOf("파일에서 가져오기", "사진에서 가져오기")
        AlertDialog.Builder(this)
            .setTitle("첨부파일 추가")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> filePickerLauncher.launch("*/*")
                    1 -> imagePickerLauncher.launch("image/*")
                }
            }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun loadProjectMembers() {
        db.collection("projects").document(projectId)
            .get()
            .addOnSuccessListener { document ->
                val project = document.toObject(com.pbg.tp.model.Project::class.java)
                val memberUids = project?.memberUids ?: emptyList()

                if (memberUids.isEmpty()) {
                    loadTaskDetail()
                    return@addOnSuccessListener
                }

                var membersLoadedCount = 0
                memberUids.forEach { uid ->
                    db.collection("users").document(uid)
                        .get()
                        .addOnSuccessListener { userDocument ->
                            val user = userDocument.toObject(User::class.java)
                            if (user != null) {
                                val name = user.nickname.ifEmpty { "사용자($uid)" }
                                memberMap[uid] = name
                                memberNames.add(name)
                            }
                            membersLoadedCount++
                            if (membersLoadedCount == memberUids.size) {
                                setupAssigneeSpinner()
                                loadTaskDetail()
                            }
                        }
                        .addOnFailureListener {
                            membersLoadedCount++
                            if (membersLoadedCount == memberUids.size) {
                                setupAssigneeSpinner()
                                loadTaskDetail()
                            }
                        }
                }
            }
            .addOnFailureListener {
                loadTaskDetail()
            }
    }

    private fun setupAssigneeSpinner() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            memberNames
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerDetailAssignee.adapter = adapter
    }

    private fun loadTaskDetail() {
        db.collection("projects").document(projectId).collection("tasks").document(taskId)
            .get()
            .addOnSuccessListener { document ->
                val task = document.toObject(Task::class.java)
                if (task != null) {
                    binding.etDetailTitle.setText(task.title)
                    binding.etDetailContent.setText(task.content)

                    // Task 모델의 dueDateString 사용
                    binding.tvDetailDueDate.text = if(task.dueDateString.isNotEmpty()) task.dueDateString else "마감일 선택"

                    if (task.status == "DONE") binding.rbDetailDone.isChecked = true
                    else binding.rbDetailTodo.isChecked = true

                    originalTitle = task.title
                    originalContent = task.content
                    currentWorkerUid = task.workerUid

                    val workerName = memberMap[task.workerUid]
                    if (workerName != null) {
                        val position = memberNames.indexOf(workerName)
                        if (position >= 0) {
                            binding.spinnerDetailAssignee.setSelection(position)
                        }
                    }

                    // ⭐ [추가] 기존에 저장된 첨부파일이 있으면 표시
                    if (task.attachmentName.isNotEmpty()) {
                        updateAttachmentUI(task.attachmentName)

                        // 클릭 시 알림 (로컬 파일이라 다른 기기에서는 안 열릴 수 있음)
                        binding.layoutAttachment.setOnClickListener {
                            Toast.makeText(this, "저장된 경로: ${task.attachmentUrl}", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    Toast.makeText(this, "업무를 찾을 수 없습니다.", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "데이터 로드 실패", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        val datePickerDialog = DatePickerDialog(this,
            { _, year, monthOfYear, dayOfMonth ->
                val selectedCalendar = Calendar.getInstance()
                selectedCalendar.set(year, monthOfYear, dayOfMonth)
                val sdf = SimpleDateFormat("yyyy.MM.dd", Locale.KOREA)
                binding.tvDetailDueDate.text = sdf.format(selectedCalendar.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.show()
    }

    // ⭐ [수정] 업무 수정 기능 (파일 정보 포함 저장)
    private fun updateTask() {
        val newTitle = binding.etDetailTitle.text.toString().trim()
        val newContent = binding.etDetailContent.text.toString().trim()

        if (newTitle.isEmpty()) {
            Toast.makeText(this, "업무 제목을 입력해 주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        val newStatus = if (binding.rbDetailDone.isChecked) "DONE" else "TODO"
        var newDueDate = binding.tvDetailDueDate.text.toString()
        if (newDueDate == "마감일 선택") newDueDate = ""

        val selectedName = binding.spinnerDetailAssignee.selectedItem?.toString() ?: ""
        val newWorkerUid = memberMap.entries.find { it.value == selectedName }?.key ?: currentWorkerUid

        val updates = hashMapOf<String, Any>(
            "title" to newTitle,
            "content" to newContent,
            "dueDate" to newDueDate,
            "status" to newStatus,
            "workerUid" to (newWorkerUid ?: "")
        )

        // ⭐ 새로 선택한 파일이 있다면 업데이트 목록에 추가
        if (tempFileName.isNotEmpty() && tempFileUrl.isNotEmpty()) {
            updates["attachmentName"] = tempFileName
            updates["attachmentUrl"] = tempFileUrl
        }

        db.collection("projects").document(projectId).collection("tasks").document(taskId)
            .update(updates)
            .addOnSuccessListener {
                Toast.makeText(this, "업무가 수정되었습니다.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "수정 실패: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun showDeleteDialog() {
        AlertDialog.Builder(this)
            .setTitle("삭제 하시겠습니까?")
            .setMessage("삭제한 항목은 복구가 불가합니다.")
            .setPositiveButton("삭제") { _, _ -> deleteTask() }
            .setNegativeButton("취소", null)
            .show()
    }

    private fun deleteTask() {
        db.collection("projects").document(projectId).collection("tasks").document(taskId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "업무가 삭제되었습니다.", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "삭제 실패: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun checkChangesAndFinish() {
        val currentTitle = binding.etDetailTitle.text.toString()
        val currentContent = binding.etDetailContent.text.toString()

        if (currentTitle != originalTitle || currentContent != originalContent) {
            AlertDialog.Builder(this)
                .setTitle("뒤로 돌아가시겠습니까?")
                .setMessage("입력한 내용은 복구가 불가합니다.")
                .setPositiveButton("확인") { _, _ -> finish() }
                .setNegativeButton("취소", null)
                .show()
        } else {
            finish()
        }
    }
}