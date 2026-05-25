package com.pbg.tp

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.FragmentProjectBinding

// ⭐ [수정] 어댑터는 adapter 패키지에서 가져와야 합니다.
import com.pbg.tp.ProjectAdapter
import com.pbg.tp.model.Project

class ProjectFragment : Fragment() {

    private var _binding: FragmentProjectBinding? = null
    private val binding get() = _binding!!
    private lateinit var db: FirebaseFirestore
    private lateinit var projectAdapter: ProjectAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProjectBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        db = FirebaseFirestore.getInstance()

        // 상단 '추가' 버튼 클릭
        binding.btnAddProject.setOnClickListener {
            val intent = Intent(requireContext(), ProjectAddActivity::class.java)
            startActivity(intent)
        }
    }

    // 화면이 다시 보일 때마다 목록 갱신
    override fun onResume() {
        super.onResume()
        loadProjects()
    }

    private fun loadProjects() {
        val uid = Firebase.auth.currentUser?.uid ?: return

        db.collection("projects")
            .whereArrayContains("memberUids", uid)
            .get()
            .addOnSuccessListener { documents ->
                val projects = documents.mapNotNull {
                    // Project 모델의 id 필드에 문서 ID 복사
                    it.toObject(Project::class.java).copy(id = it.id)
                }

                // ⭐ 리스트를 수정 가능한 MutableList로 변환하여 전달
                setupRecyclerView(projects.toMutableList())
            }
            .addOnFailureListener {
                Toast.makeText(context, "프로젝트 로드 실패", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupRecyclerView(projects: MutableList<Project>) {
        projectAdapter = ProjectAdapter(projects) { project ->
            val intent = Intent(requireContext(), ProjectDetailActivity::class.java)
            intent.putExtra("PROJECT_ID", project.id)
            startActivity(intent)
        }

        binding.rvProjectList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = projectAdapter
        }

        // ⭐ 스와이프 삭제 기능 연결
        val itemTouchHelper = ItemTouchHelper(simpleItemTouchCallback)
        itemTouchHelper.attachToRecyclerView(binding.rvProjectList)
    }

    // ⭐ 스와이프 콜백 정의
    private val simpleItemTouchCallback = object : ItemTouchHelper.SimpleCallback(
        0, // 드래그 사용 안 함 (0)
        ItemTouchHelper.LEFT // 왼쪽 스와이프만 허용
    ) {
        override fun onMove(
            recyclerView: RecyclerView,
            viewHolder: RecyclerView.ViewHolder,
            target: RecyclerView.ViewHolder
        ): Boolean {
            return false // 드래그 기능 없음
        }

        override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
            val position = viewHolder.adapterPosition
            // 어댑터에서 아이템 삭제 및 해당 객체 반환
            val deletedProject = projectAdapter.removeItem(position)

            // Firestore 삭제 요청
            deleteProjectFromFirestore(deletedProject)
        }

        // 빨간 배경과 휴지통 아이콘 그리기
        override fun onChildDraw(
            c: Canvas, recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder,
            dX: Float, dY: Float, actionState: Int, isCurrentlyActive: Boolean
        ) {
            val itemView = viewHolder.itemView
            val background = ColorDrawable(Color.RED)
            // 아이콘 리소스가 없다면 기본 리소스 사용 (android.R.drawable.ic_menu_delete)
            val deleteIcon = ContextCompat.getDrawable(requireContext(), android.R.drawable.ic_menu_delete)

            if (deleteIcon != null) {
                val iconMargin = (itemView.height - deleteIcon.intrinsicHeight) / 2

                if (dX < 0) { // 왼쪽으로 스와이프 중
                    background.setBounds(
                        itemView.right + dX.toInt(),
                        itemView.top,
                        itemView.right,
                        itemView.bottom
                    )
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

    // ⭐ Firestore 삭제 함수
    private fun deleteProjectFromFirestore(project: Project) {
        db.collection("projects").document(project.id)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(context, "'${project.name}' 프로젝트가 삭제되었습니다.", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(context, "삭제 실패: ${it.message}", Toast.LENGTH_SHORT).show()
                // 실패 시 목록을 다시 불러와서 UI 복구
                loadProjects()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}