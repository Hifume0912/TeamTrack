package com.pbg.tp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.ActivityMainBinding

// 어댑터 Import
import com.pbg.tp.ActivityLogAdapter
import com.pbg.tp.ProjectAdapter
import com.pbg.tp.TaskAdapter

// 모델 Import
import com.pbg.tp.model.ActivityLog
import com.pbg.tp.model.Project
import com.pbg.tp.model.Task
import com.pbg.tp.model.User

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: FirebaseFirestore
    private val currentUserUid = Firebase.auth.currentUser?.uid
    private var myNickname: String = "회원"

    // 현재 선택된 탭 (기본값: 홈)
    private var currentTabId = R.id.nav_home

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        // 로그인 확인
        if (currentUserUid == null) {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return
        }

        // 1. 닉네임 로드
        fetchMyNickname()

        // 2. 하단 네비게이션 설정 (수정됨)
        setupBottomNavigation()

        // 3. 초기 데이터 로드 (홈 화면)
        loadHomeData()

        // 4. 버튼 리스너 연결
        binding.btnViewProject.setOnClickListener {
            // '프로젝트' 탭으로 이동
            moveToTab(R.id.nav_projects)
        }

        binding.fabMainAdd.setOnClickListener {
            startActivity(Intent(this, ProjectAddActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        if (currentUserUid != null && currentTabId == R.id.nav_home) {
            loadHomeData() // 홈 탭일 때만 데이터 새로고침
        }
    }

    // ⭐ [수정] 하단 네비게이션 설정 (프래그먼트 전환 로직 추가)
    private fun setupBottomNavigation() {
        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            currentTabId = item.itemId // 현재 탭 ID 저장

            when (item.itemId) {
                R.id.nav_home -> {
                    // 홈 탭 클릭 시: 스크롤뷰 보이기 + 프래그먼트 컨테이너 숨기기
                    binding.nestedScrollView.visibility = View.VISIBLE
                    binding.fragmentContainer.visibility = View.GONE
                    // 데이터 최신화
                    loadHomeData()
                    // 스크롤 맨 위로
                    binding.nestedScrollView.scrollTo(0, 0)
                    true
                }
                R.id.nav_projects -> {
                    // 프로젝트 탭 클릭 시: 스크롤뷰 숨기기 + 프래그먼트 보이기
                    binding.nestedScrollView.visibility = View.GONE
                    binding.fragmentContainer.visibility = View.VISIBLE
                    replaceFragment(ProjectFragment())
                    true
                }
                R.id.nav_notifications -> {
                    // 알림 탭 클릭 시
                    binding.nestedScrollView.visibility = View.GONE
                    binding.fragmentContainer.visibility = View.VISIBLE
                    replaceFragment(NotificationFragment())
                    true
                }
                R.id.nav_mypage -> {
                    // 마이페이지 탭 클릭 시
                    binding.nestedScrollView.visibility = View.GONE
                    binding.fragmentContainer.visibility = View.VISIBLE
                    replaceFragment(MyPageFragment())
                    true
                }
                else -> false
            }
        }
        // 가운데 빈 공간 클릭 방지
        binding.bottomNavigationView.menu.findItem(R.id.nav_placeholder).isEnabled = false
    }

    // 프래그먼트 교체 함수
    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    // 외부에서 탭 이동 시키는 함수
    fun moveToTab(menuItemId: Int) {
        binding.bottomNavigationView.selectedItemId = menuItemId
    }

    private fun fetchMyNickname() {
        currentUserUid?.let { uid ->
            db.collection("users").document(uid).get().addOnSuccessListener {
                val user = it.toObject(User::class.java)
                if (user != null && user.nickname.isNotEmpty()) {
                    myNickname = user.nickname
                }
            }
        }
    }

    // --- 데이터 로드 함수들 (홈 화면용) ---

    private fun loadHomeData() {
        loadMySummary()
        loadActiveProjects()
        loadDueSoonTasks()
        loadRecentUpdates()
    }

    private fun loadMySummary() {
        db.collectionGroup("tasks")
            .whereEqualTo("workerUid", currentUserUid)
            .get()
            .addOnSuccessListener { documents ->
                val myTasks = documents.toObjects(Task::class.java)
                if (myTasks.isNotEmpty()) {
                    val total = myTasks.size
                    val done = myTasks.count { it.isDone }
                    val progress = ((done.toFloat() / total) * 100).toInt()
                    binding.pbTotalProgress.progress = progress
                    binding.tvTotalSummary.text = "현재 할당된 업무 ${total}개 중\n${done}개를 완료했습니다."
                    binding.tvTotalPercent.text = "$progress%"
                } else {
                    binding.pbTotalProgress.progress = 0
                    binding.tvTotalSummary.text = "할당된 업무가 없습니다."
                    binding.tvTotalPercent.text = "0%"
                }
            }
    }

    private fun loadActiveProjects() {
        db.collection("projects")
            .whereArrayContains("memberUids", currentUserUid!!)
            .get()
            .addOnSuccessListener { documents ->
                val projects = documents.mapNotNull { doc ->
                    doc.toObject(Project::class.java).copy(id = doc.id)
                }
                val activeProjects = projects.filter { it.status == "진행 중" }

                val adapter = ProjectAdapter(activeProjects.toMutableList()) { project ->
                    val intent = Intent(this, ProjectDetailActivity::class.java)
                    intent.putExtra("PROJECT_ID", project.id)
                    startActivity(intent)
                }

                binding.rvActiveProjects.apply {
                    layoutManager = LinearLayoutManager(this@MainActivity)
                    this.adapter = adapter
                }
            }
    }

    private fun loadDueSoonTasks() {
        db.collectionGroup("tasks")
            .whereEqualTo("workerUid", currentUserUid)
            .get()
            .addOnSuccessListener { documents ->
                val allTasks = documents.mapNotNull {
                    it.toObject(Task::class.java).apply { documentId = it.id }
                }
                val dueSoonTasks = allTasks.filter { !it.isDone }
                    .sortedBy { it.dueDateString }
                    .take(5)

                val adapter = TaskAdapter(
                    tasks = dueSoonTasks.toMutableList(),
                    onTaskChecked = { task, isChecked ->
                        updateTaskStatus(task, isChecked)
                    },
                    onItemClick = { task ->
                        val intent = Intent(this, TaskDetailActivity::class.java)
                        intent.putExtra("TASK_ID", task.documentId)
                        intent.putExtra("PROJECT_ID", task.projectId)
                        startActivity(intent)
                    }
                )

                binding.rvDueSoonTasks.apply {
                    layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.HORIZONTAL, false)
                    this.adapter = adapter
                }
            }
    }

    private fun updateTaskStatus(task: Task, isChecked: Boolean) {
        val newStatus = if (isChecked) "DONE" else "TODO"
        db.collection("projects").document(task.projectId)
            .collection("tasks").document(task.documentId)
            .update("status", newStatus)
            .addOnSuccessListener {
                saveActivityLog(task.title, isChecked)
                loadHomeData() // 홈 화면 전체 갱신
            }
            .addOnFailureListener {
                Toast.makeText(this, "상태 변경 실패", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveActivityLog(taskTitle: String, isChecked: Boolean) {
        val action = if (isChecked) "완료" else "취소"
        val message = "${myNickname}님이 '$taskTitle' 작업을 ${action}했습니다."
        val logData = hashMapOf(
            "content" to message,
            "timestamp" to System.currentTimeMillis()
        )
        db.collection("logs").add(logData)
    }

    private fun loadRecentUpdates() {
        db.collection("logs")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(10)
            .get()
            .addOnSuccessListener { documents ->
                val logs = documents.toObjects(ActivityLog::class.java)
                val adapter = ActivityLogAdapter(logs)
                binding.rvRecentUpdates.apply {
                    layoutManager = LinearLayoutManager(this@MainActivity)
                    this.adapter = adapter
                }
            }
    }
}