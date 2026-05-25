package com.pbg.tp

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.Menu // 📌 메뉴 import 추가
import android.view.MenuItem // 📌 메뉴 아이템 import 추가
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth // 📌 Firebase Auth KTX import 추가
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.ktx.Firebase // 📌 Firebase KTX import 추가
import com.pbg.tp.ProjectAdapter
import com.pbg.tp.databinding.ActivityProjectListBinding
import com.pbg.tp.model.Project
import com.google.firebase.firestore.FieldPath

class ProjectListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProjectListBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var projectAdapter: ProjectAdapter

    companion object {
        private const val TAG = "ProjectListActivity"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityProjectListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = Firebase.auth // Firebase KTX를 사용하여 초기화
        db = FirebaseFirestore.getInstance()

        // 툴바 설정
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "내 프로젝트"

        setupRecyclerView()

        // 프로젝트 추가 버튼 리스너
        binding.fabAddProject.setOnClickListener {
            val intent = Intent(this, ProjectAddActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        // Activity가 다시 포커스를 얻을 때마다 프로젝트 목록을 새로고침
        loadProjects()
    }

    //  툴바 메뉴 관련 함수 추가

    /** 메뉴 리소스 파일을 툴바에 로드 */
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        // 🚨 res/menu/menu_project_list.xml 파일이 존재해야 합니다.
        menuInflater.inflate(R.menu.menu_project_list, menu)
        return true
    }

    /** 메뉴 아이템 클릭 이벤트 처리 */
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                performLogout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    /** 로그아웃 처리 및 LoginActivity로 이동 */
    private fun performLogout() {
        // Firebase 로그아웃
        Firebase.auth.signOut()

        Toast.makeText(this, "로그아웃되었습니다.", Toast.LENGTH_SHORT).show()

        // LoginActivity로 이동 (이전 스택 모두 제거)
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    // --- 기존 함수 유지 ---

    /** RecyclerView 및 Adapter 초기 설정 */
    private fun setupRecyclerView() {
        // 프로젝트 항목 클릭 시 동작 정의
        projectAdapter = ProjectAdapter(mutableListOf<Project>()) { project ->
            // 프로젝트 상세 화면 (ProjectDetailActivity)로 이동
            val intent = Intent(this, ProjectDetailActivity::class.java)
            intent.putExtra("PROJECT_ID", project.id)
            startActivity(intent)
        }

        binding.rvProjects.apply {
            layoutManager = LinearLayoutManager(this@ProjectListActivity)
            adapter = projectAdapter
        }
    }

    /** Firestore에서 현재 사용자의 프로젝트 목록 불러오기 */
    private fun loadProjects() {
        val currentUserUid = auth.currentUser?.uid
        if (currentUserUid == null) {
            Toast.makeText(this, "로그인 상태를 확인해 주세요.", Toast.LENGTH_LONG).show()
            // LoginActivity로 이동
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        db.collection("projects")
            .whereArrayContains("memberUids", currentUserUid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Toast.makeText(this, "프로젝트 로드 오류: ${e.message}", Toast.LENGTH_LONG).show()
                    Log.e(TAG, "Error loading projects", e)
                    binding.tvEmptyList.visibility = View.VISIBLE
                    return@addSnapshotListener
                }

                val projectList = mutableListOf<Project>()
                if (snapshots != null) {
                    for (doc in snapshots.documents) {
                        val project = doc.toObject(Project::class.java)?.copy(id = doc.id)
                        if (project != null) {
                            projectList.add(project)
                        }
                    }
                }

                projectAdapter.updateProjects(projectList)

                if (projectList.isEmpty()) {
                    binding.tvEmptyList.visibility = View.VISIBLE
                } else {
                    binding.tvEmptyList.visibility = View.GONE
                }
            }
    }
}