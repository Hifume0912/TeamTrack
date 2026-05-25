package com.pbg.tp

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pbg.tp.databinding.ItemTaskBinding
import com.pbg.tp.model.Task
import java.util.Collections

class TaskAdapter(
    // ⭐ [수정] 데이터를 수정해야 하므로 MutableList로 변경
    private var tasks: MutableList<Task>,
    private val onTaskChecked: (Task, Boolean) -> Unit,
    private val onItemClick: (Task) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

    var userNicknameMap: Map<String, String> = emptyMap()

    inner class TaskViewHolder(private val binding: ItemTaskBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(task: Task, nickname: String) {
            binding.apply {
                tvTaskTitle.text = task.title

                // 완료 상태 (취소선) 처리
                if (task.isDone) {
                    tvTaskTitle.paintFlags = tvTaskTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                } else {
                    tvTaskTitle.paintFlags = tvTaskTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                }

                tvTaskAssignee.text = nickname

                // 마감일 표시
                tvTaskDueDate.text = if (task.dueDateString.isNotEmpty()) {
                    "마감: ${task.dueDateString}"
                } else {
                    "마감일 없음"
                }

                // 리스너 초기화 및 재설정
                cbTaskDone.setOnCheckedChangeListener(null)
                cbTaskDone.isChecked = task.isDone
                cbTaskDone.setOnCheckedChangeListener { _, isChecked ->
                    onTaskChecked(task, isChecked)
                }

                // 아이템 클릭 시 상세 화면 이동
                root.setOnClickListener {
                    onItemClick(task)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
        val binding = ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return TaskViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
        val task = tasks[position]
        val nickname = userNicknameMap[task.workerUid] ?: "담당자 미지정"
        holder.bind(task, nickname)
    }

    override fun getItemCount(): Int = tasks.size

    // ⭐ [수정] MutableList로 변환하여 저장
    fun updateTasks(newTasks: List<Task>) {
        tasks = newTasks.toMutableList()
        notifyDataSetChanged()
    }

    // ⭐ [추가] 아이템 순서 변경 (드래그 용)
    fun moveItem(fromPosition: Int, toPosition: Int) {
        if (fromPosition < toPosition) {
            for (i in fromPosition until toPosition) {
                Collections.swap(tasks, i, i + 1)
            }
        } else {
            for (i in fromPosition downTo toPosition + 1) {
                Collections.swap(tasks, i, i - 1)
            }
        }
        notifyItemMoved(fromPosition, toPosition)
    }

    // ⭐ [추가] 아이템 삭제 (스와이프 용) -> 삭제된 아이템 반환
    fun removeItem(position: Int): Task {
        val removedTask = tasks.removeAt(position)
        notifyItemRemoved(position)
        return removedTask
    }
}