package com.pbg.tp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.pbg.tp.databinding.ActivityProjectDetailBinding
import com.pbg.tp.adapter.MemberAdapter
import com.pbg.tp.model.MemberStat
import com.pbg.tp.model.Project
import com.pbg.tp.model.Task
import com.pbg.tp.model.User
import java.text.SimpleDateFormat
import java.util.*

class ProjectDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProjectDetailBinding
    private lateinit var db: FirebaseFirestore

    private lateinit var projectId: String
    private lateinit var memberAdapter: MemberAdapter

    // ⭐ [추가] 팀원 UID와 닉네임을 저장할 맵 (Key: UID, Value: Nickname)
    private val userNicknameMap = mutableMapOf<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProjectDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        projectId = intent.getStringExtra("PROJECT_ID") ?: run {
            Toast.makeText(this, "오류: 프로젝트 ID를 찾을 수 없습니다.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.toolbar.setNavigationOnClickListener { finish() }

        setupRecyclerView()

        // 업무 추가 버튼
        binding.fabAddTask.setOnClickListener {
            val intent = Intent(this, TaskAddActivity::class.java)
            intent.putExtra("PROJECT_ID", projectId)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        // 화면이 보일 때마다 프로젝트 정보와 멤버 정보를 먼저 불러오고 -> 그 다음 업무를 불러옴
        loadProjectAndMembers()
    }

    private fun setupRecyclerView() {
        memberAdapter = MemberAdapter { memberStat ->
            val intent = Intent(this, MemberTaskActivity::class.java)
            intent.putExtra("PROJECT_ID", projectId)
            intent.putExtra("TARGET_UID", memberStat.uid)
            intent.putExtra("TARGET_NAME", memberStat.name)
            startActivity(intent)
        }

        binding.rvTasks.apply {
            layoutManager = LinearLayoutManager(this@ProjectDetailActivity)
            adapter = memberAdapter
        }
    }

    // ⭐ [수정] 프로젝트 정보 + 멤버 닉네임 로드 함수
    private fun loadProjectAndMembers() {
        db.collection("projects").document(projectId)
            .get()
            .addOnSuccessListener { document ->
                val project = document.toObject(Project::class.java)
                if (project != null) {
                    // UI 업데이트 (제목, 마감일 등)
                    updateProjectUI(project)

                    // 멤버 목록(UID) 가져오기
                    val memberUids = project.memberUids
                    if (memberUids.isNotEmpty()) {
                        var loadedCount = 0
                        // 각 멤버의 닉네임 조회
                        memberUids.forEach { uid ->
                            db.collection("users").document(uid).get()
                                .addOnSuccessListener { userDoc ->
                                    val user = userDoc.toObject(User::class.java)
                                    val nickname = user?.nickname ?: "알 수 없음"
                                    userNicknameMap[uid] = nickname // 맵에 저장

                                    loadedCount++
                                    // 모든 멤버 로딩이 끝나면 업무 통계 계산 시작
                                    if (loadedCount == memberUids.size) {
                                        loadTasksAndCalculateStats()
                                    }
                                }
                                .addOnFailureListener {
                                    // 실패해도 카운트는 증가시켜서 멈추지 않게 함
                                    userNicknameMap[uid] = "알 수 없음"
                                    loadedCount++
                                    if (loadedCount == memberUids.size) {
                                        loadTasksAndCalculateStats()
                                    }
                                }
                        }
                    } else {
                        // 멤버가 없으면 바로 업무 로드
                        loadTasksAndCalculateStats()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "프로젝트 정보를 불러오지 못했습니다.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun updateProjectUI(project: Project) {
        binding.tvProjectTitle.text = project.name

        val dateFormat = SimpleDateFormat("yyyy.MM.dd", Locale.getDefault())
        // Long 타입을 Date로 변환하여 포맷팅 (혹시 0L이면 "미정")
        val dateText = if (project.dueDate != 0L) dateFormat.format(Date(project.dueDate)) else "미정"
        binding.tvProjectDueDate.text = "마감: $dateText"

        binding.tvProjectStatus.text = project.status
        binding.tvProjectStatus.setBackgroundResource(getStatusBackground(project.status))

        binding.tvMembersCount.text = "${project.memberUids.size}명 참여"
    }

    // 업무 불러오기 및 통계 계산
    private fun loadTasksAndCalculateStats() {
        db.collection("projects").document(projectId).collection("tasks")
            .get()
            .addOnSuccessListener { querySnapshot ->
                val tasks = querySnapshot.documents.mapNotNull {
                    it.toObject(Task::class.java)?.copy(documentId = it.id)
                }

                calculateAndShowProjectProgress(tasks)

                // 업무를 담당자별로 그룹화
                val tasksByMember = tasks.groupBy { it.workerUid }
                val memberStats = ArrayList<MemberStat>()

                // ⭐ [핵심 수정] userNicknameMap을 사용하여 실제 닉네임 표시
                // 프로젝트 멤버 목록에 있는 모든 사람을 표시 (업무가 없어도 표시)
                userNicknameMap.forEach { (uid, nickname) ->
                    val memberTasks = tasksByMember[uid] ?: emptyList() // 업무가 없으면 빈 리스트
                    val total = memberTasks.size
                    val done = memberTasks.count { it.isDone }

                    memberStats.add(MemberStat(uid, nickname, total, done))
                }

                // (선택) 혹시 프로젝트 멤버 리스트에는 없는데 업무에는 할당된 유령 멤버가 있다면 추가
                tasksByMember.keys.forEach { workerUid ->
                    if (!userNicknameMap.containsKey(workerUid)) {
                        val total = tasksByMember[workerUid]!!.size
                        val done = tasksByMember[workerUid]!!.count { it.isDone }
                        memberStats.add(MemberStat(workerUid, "알 수 없음($workerUid)", total, done))
                    }
                }

                memberAdapter.submitList(memberStats)
            }
            .addOnFailureListener {
                Toast.makeText(this, "데이터 로드 실패", Toast.LENGTH_SHORT).show()
            }
    }

    private fun calculateAndShowProjectProgress(tasks: List<Task>) {
        if (tasks.isEmpty()) {
            binding.pbProgress.progress = 0
            binding.tvProgressPercent.text = "0%"
            return
        }

        val totalTasks = tasks.size
        val completedTasks = tasks.count { it.isDone }

        val progress = ((completedTasks.toFloat() / totalTasks.toFloat()) * 100).toInt()

        binding.pbProgress.progress = progress
        binding.tvProgressPercent.text = "$progress%"
    }

    private fun getStatusBackground(status: String): Int {
        return when (status) {
            "완료" -> R.drawable.status_background_completed
            "진행 중" -> R.drawable.status_background
            else -> R.drawable.status_background_default
        }
    }
}