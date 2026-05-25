package com.pbg.tp

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.pbg.tp.TaskAdapter
import com.pbg.tp.databinding.ActivityMemberTaskBinding
import com.pbg.tp.model.Task
import com.pbg.tp.model.User

class MemberTaskActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMemberTaskBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var taskAdapter: TaskAdapter

    private lateinit var projectId: String
    private lateinit var targetUid: String
    private lateinit var targetName: String

    // 닉네임 맵
    private var userNicknameMap = mutableMapOf<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMemberTaskBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        projectId = intent.getStringExtra("PROJECT_ID") ?: run { finish(); return }
        targetUid = intent.getStringExtra("TARGET_UID") ?: run { finish(); return }
        targetName = intent.getStringExtra("TARGET_NAME") ?: "팀원"

        binding.tvMemberNameTitle.text = "${targetName}님의 업무 목록"
        binding.toolbar.setNavigationOnClickListener { finish() }

        setupRecyclerView()

        binding.btnAddTask.setOnClickListener {
            val intent = Intent(this, TaskAddActivity::class.java)
            intent.putExtra("PROJECT_ID", projectId)
            intent.putExtra("TARGET_UID", targetUid)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        loadMemberInfoAndTasks()
    }

    private fun setupRecyclerView() {
        // ⭐ [수정] 초기화 시 mutableListOf() 전달
        taskAdapter = TaskAdapter(
            tasks = mutableListOf(),
            onTaskChecked = { task, isChecked ->
                updateTaskStatus(task, isChecked)
            },
            onItemClick = { task ->
                val intent = Intent(this, TaskDetailActivity::class.java)
                intent.putExtra("TASK_ID", task.documentId)
                intent.putExtra("PROJECT_ID", projectId)
                startActivity(intent)
            }
        )

        binding.rvMemberTasks.apply {
            layoutManager = LinearLayoutManager(this@MemberTaskActivity)
            adapter = taskAdapter
        }

        // ⭐ [추가] 스와이프 삭제 및 드래그 이동 기능 연결
        val itemTouchHelper = ItemTouchHelper(simpleItemTouchCallback)
        itemTouchHelper.attachToRecyclerView(binding.rvMemberTasks)
    }

    // ⭐ [추가] ItemTouchHelper 콜백 구현
    private val simpleItemTouchCallback = object : ItemTouchHelper.SimpleCallback(
        ItemTouchHelper.UP or ItemTouchHelper.DOWN, // 드래그 방향
        ItemTouchHelper.LEFT // 스와이프 방향 (왼쪽으로 밀기)
    ) {
        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ): Boolean {
            // 순서 변경 (UI 상에서만 반영됨)
            val fromPos = viewHolder.adapterPosition
            val toPos = target.adapterPosition
            taskAdapter.moveItem(fromPos, toPos)
            return true
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
            // 스와이프 시 삭제
            val position = viewHolder.adapterPosition
            // 어댑터에서 먼저 제거하고 해당 Task 객체를 받아옴
            val deletedTask = taskAdapter.removeItem(position)
            // Firestore에서 실제 삭제 요청
            deleteTaskFromFirestore(deletedTask)
        }

        // ⭐ 스와이프 시 빨간 배경과 아이콘 그리기
        override fun onChildDraw(
            c: Canvas, recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder,
            dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean
        ) {
            val itemView = viewHolder.itemView
            val background = ColorDrawable(Color.RED) // 빨간색 배경

            // 쓰레기통 아이콘 (안드로이드 기본 리소스 사용)
            val deleteIcon = ContextCompat.getDrawable(this@MemberTaskActivity, android.R.drawable.ic_menu_delete)

            // 아이콘이 null이 아닐 때만 그림
            if (deleteIcon != null) {
                val iconMargin = (itemView.height - deleteIcon.intrinsicHeight) / 2

                if (dX < 0) { // 왼쪽으로 스와이프 중일 때만 그리기
                    // 배경 범위 설정
                    background.setBounds(
                        itemView.right + dX.toInt(),
                        itemView.top,
                        itemView.right,
                        itemView.bottom
                    )

                    // 아이콘 위치 설정
                    deleteIcon.setBounds(
                        itemView.right - iconMargin - deleteIcon.intrinsicWidth,
                        itemView.top + iconMargin,
                        itemView.right - iconMargin,
                        itemView.bottom - iconMargin
                    )

                    background.draw(c)
                    deleteIcon.draw(c)
                }
            }
            super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive)
        }
    }

    // ⭐ [추가] Firestore에서 업무 삭제 함수
    private fun deleteTaskFromFirestore(task: Task) {
        db.collection("projects").document(projectId)
            .collection("tasks").document(task.documentId)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "업무가 삭제되었습니다.", Toast.LENGTH_SHORT).show()
                // 삭제 로그 저장
                saveActivityLog(task.title, "삭제")

                // 삭제 후 진행률 재계산 등을 위해 목록 다시 로드 (선택 사항)
                // loadMemberTasks()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "삭제 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                // 실패 시 UI 복구를 위해 목록 다시 로드
                loadMemberTasks()
            }
    }

    private fun loadMemberInfoAndTasks() {
        db.collection("users").document(targetUid).get()
            .addOnSuccessListener { document ->
                val user = document.toObject(com.pbg.tp.model.User::class.java)
                val nickname = user?.nickname ?: targetName

                targetName = nickname
                binding.tvMemberNameTitle.text = "${nickname}님의 업무"

                userNicknameMap[targetUid] = nickname
                taskAdapter.userNicknameMap = userNicknameMap

                loadMemberTasks()
            }
            .addOnFailureListener {
                loadMemberTasks()
            }
    }

    private fun loadMemberTasks() {
        db.collection("projects").document(projectId).collection("tasks")
            .whereEqualTo("workerUid", targetUid)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val tasks = querySnapshot.documents.mapNotNull { document ->
                    document.toObject(Task::class.java)?.copy(documentId = document.id)
                }

                updateProgressUI(tasks)
                taskAdapter.updateTasks(tasks)

                binding.tvMemberRoleCount.text = "총 ${tasks.size}개"
            }
            .addOnFailureListener {
                Toast.makeText(this, "업무 로드 실패", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateTaskStatus(task: Task, isChecked: Boolean) {
        val newStatus = if (isChecked) "DONE" else "TODO"

        db.collection("projects").document(projectId)
            .collection("tasks").document(task.documentId)
            .update("status", newStatus)
            .addOnSuccessListener {
                val action = if (isChecked) "완료" else "취소"
                saveActivityLog(task.title, action)
                loadMemberTasks()
            }
            .addOnFailureListener {
                Toast.makeText(this, "상태 변경 실패: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // 로그 저장 함수 (액션 내용을 파라미터로 받도록 수정)
    private fun saveActivityLog(taskTitle: String, action: String) {
        val message = "${targetName}님이 '$taskTitle' 작업을 ${action}했습니다."

        val logData = hashMapOf(
            "content" to message,
            "timestamp" to System.currentTimeMillis()
        )

        db.collection("logs").add(logData)
    }

    private fun updateProgressUI(tasks: List<Task>) {
        if (tasks.isEmpty()) {
            binding.pbMemberProgress.progress = 0
            binding.tvProgressPercent.text = "0%"
            return
        }

        val totalTasks = tasks.size
        val completedTasks = tasks.count { it.isDone }
        val progress = ((completedTasks.toFloat() / totalTasks.toFloat()) * 100).toInt()

        binding.pbMemberProgress.progress = progress
        binding.tvProgressPercent.text = "$progress%"
    }
}