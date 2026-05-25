package com.pbg.tp

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.FragmentHomeBinding

// 어댑터
import com.pbg.tp.ActivityLogAdapter
import com.pbg.tp.ProjectAdapter
import com.pbg.tp.TaskAdapter

// 모델
import com.pbg.tp.model.ActivityLog
import com.pbg.tp.model.Project
import com.pbg.tp.model.Task
import com.pbg.tp.model.User

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private lateinit var db: FirebaseFirestore
    private val currentUserUid = Firebase.auth.currentUser?.uid

    private var myNickname: String = "회원"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        db = FirebaseFirestore.getInstance()

        if (currentUserUid != null) {
            fetchMyNickname()
            loadMySummary()
            loadActiveProjects()
            loadDueSoonTasks()
            loadRecentUpdates()
        }

        // "프로젝트 보기" 버튼 클릭 시 -> MainActivity의 프로젝트 탭으로 이동
        binding.btnViewProject.setOnClickListener {
            (activity as? MainActivity)?.moveToTab(R.id.nav_projects)
        }
    }

    override fun onResume() {
        super.onResume()
        if (currentUserUid != null) {
            loadMySummary()
            loadDueSoonTasks()
            loadRecentUpdates()
        }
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
                    val intent = Intent(requireContext(), ProjectDetailActivity::class.java)
                    intent.putExtra("PROJECT_ID", project.id)
                    startActivity(intent)
                }
                binding.rvActiveProjects.layoutManager = LinearLayoutManager(requireContext())
                binding.rvActiveProjects.adapter = adapter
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
                        val intent = Intent(requireContext(), TaskDetailActivity::class.java)
                        intent.putExtra("TASK_ID", task.documentId)
                        intent.putExtra("PROJECT_ID", task.projectId)
                        startActivity(intent)
                    }
                )

                binding.rvDueSoonTasks.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
                binding.rvDueSoonTasks.adapter = adapter
            }
    }

    private fun updateTaskStatus(task: Task, isChecked: Boolean) {
        val newStatus = if (isChecked) "DONE" else "TODO"

        db.collection("projects").document(task.projectId)
            .collection("tasks").document(task.documentId)
            .update("status", newStatus)
            .addOnSuccessListener {
                saveActivityLog(task.title, isChecked)
                loadDueSoonTasks()
                loadMySummary()
                loadRecentUpdates()
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "상태 변경 실패", Toast.LENGTH_SHORT).show()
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
                binding.rvRecentUpdates.layoutManager = LinearLayoutManager(requireContext())
                binding.rvRecentUpdates.adapter = adapter
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}