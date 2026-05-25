package com.pbg.tp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.pbg.tp.databinding.ItemProjectCardBinding
import com.pbg.tp.model.Project
import com.pbg.tp.model.Task
import java.util.*
import java.util.concurrent.TimeUnit

class ProjectAdapter(
    private var projects: MutableList<Project>,
    private val onItemClick: (Project) -> Unit
) : RecyclerView.Adapter<ProjectAdapter.ProjectViewHolder>() {

    private val db = FirebaseFirestore.getInstance()

    inner class ProjectViewHolder(private val binding: ItemProjectCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(project: Project) {
            binding.tvItemProjectTitle.text = project.name
            binding.tvItemDDay.text = calculateDDay(project.dueDate)

            // 1. 모든 바, 텍스트, 완료 표시 숨기기 (초기화)
            resetProgressBars()

            // 2. 선택된 분야만 보이기 & 진행률 계산
            project.selectedDomains.forEach { domain ->
                when (domain) {
                    "기획" -> {
                        showProgressGroup(binding.labelPlan, binding.pbPlan, binding.tvPlanPercent)
                        calculateProgress(project.id, "기획", binding.pbPlan, binding.tvPlanPercent, binding.viewPlanComplete)
                    }
                    "디자인" -> {
                        showProgressGroup(binding.labelDesign, binding.pbDesign, binding.tvDesignPercent)
                        calculateProgress(project.id, "디자인", binding.pbDesign, binding.tvDesignPercent, binding.viewDesignComplete)
                    }
                    "프론트" -> {
                        showProgressGroup(binding.labelFront, binding.pbFront, binding.tvFrontPercent)
                        calculateProgress(project.id, "프론트", binding.pbFront, binding.tvFrontPercent, binding.viewFrontComplete)
                    }
                    "백엔드" -> {
                        showProgressGroup(binding.labelBack, binding.pbBack, binding.tvBackPercent)
                        calculateProgress(project.id, "백엔드", binding.pbBack, binding.tvBackPercent, binding.viewBackComplete)
                    }
                }
            }

            binding.root.setOnClickListener { onItemClick(project) }
        }

        // 모든 뷰 숨기기 (초기화)
        private fun resetProgressBars() {
            // 라벨
            binding.labelPlan.visibility = View.GONE
            binding.labelDesign.visibility = View.GONE
            binding.labelFront.visibility = View.GONE
            binding.labelBack.visibility = View.GONE

            // 프로그레스바
            binding.pbPlan.visibility = View.GONE
            binding.pbDesign.visibility = View.GONE
            binding.pbFront.visibility = View.GONE
            binding.pbBack.visibility = View.GONE

            // 퍼센트 텍스트
            binding.tvPlanPercent.visibility = View.GONE
            binding.tvDesignPercent.visibility = View.GONE
            binding.tvFrontPercent.visibility = View.GONE
            binding.tvBackPercent.visibility = View.GONE

            // 완료 바 (검은색 줄)
            binding.viewPlanComplete.visibility = View.GONE
            binding.viewDesignComplete.visibility = View.GONE
            binding.viewFrontComplete.visibility = View.GONE
            binding.viewBackComplete.visibility = View.GONE
        }

        // 해당 분야 그룹 보이기 (라벨, 프로그레스바, 퍼센트)
        private fun showProgressGroup(label: TextView, pb: ProgressBar, tvPercent: TextView) {
            label.visibility = View.VISIBLE
            pb.visibility = View.VISIBLE
            tvPercent.visibility = View.VISIBLE
        }

        // 진행률 계산 및 UI 업데이트 (완료 바 로직 포함)
        private fun calculateProgress(
            projectId: String,
            domain: String,
            pb: ProgressBar,
            tvPercent: TextView,
            completeView: View // ⭐ 완료 바 파라미터 추가
        ) {
            db.collection("projects").document(projectId).collection("tasks")
                .whereEqualTo("taskDomain", domain)
                .get()
                .addOnSuccessListener { documents ->
                    val tasks = documents.toObjects(Task::class.java)
                    if (tasks.isNotEmpty()) {
                        val total = tasks.size
                        val done = tasks.count { it.isDone }
                        val progress = ((done.toFloat() / total) * 100).toInt()

                        // 프로그레스바 및 텍스트 업데이트
                        pb.progress = progress
                        tvPercent.text = "$progress%"

                        // ⭐ [핵심] 100% 달성 시 검은색 완료 바 표시
                        if (progress == 100) {
                            completeView.visibility = View.VISIBLE
                        } else {
                            completeView.visibility = View.GONE
                        }

                    } else {
                        // 업무가 없으면 0% 처리
                        pb.progress = 0
                        tvPercent.text = "0%"
                        completeView.visibility = View.GONE
                    }
                }
                .addOnFailureListener {
                    // 실패 시 0% 처리
                    pb.progress = 0
                    tvPercent.text = "0%"
                    completeView.visibility = View.GONE
                }
        }

        private fun calculateDDay(dueDate: Long): String {
            if (dueDate == 0L) return ""
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val diff = dueDate - today
            val days = TimeUnit.MILLISECONDS.toDays(diff)
            return when {
                days > 0 -> "D-$days"
                days == 0L -> "D-Day"
                else -> "D+${-days}"
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectViewHolder {
        val binding = ItemProjectCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ProjectViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProjectViewHolder, position: Int) {
        holder.bind(projects[position])
    }

    override fun getItemCount(): Int = projects.size

    fun updateProjects(newProjects: List<Project>) {
        this.projects = newProjects.toMutableList()
        notifyDataSetChanged()
    }

    fun removeItem(position: Int): Project {
        val removed = projects.removeAt(position)
        notifyItemRemoved(position)
        return removed
    }
}