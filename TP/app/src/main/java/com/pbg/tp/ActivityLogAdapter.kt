package com.pbg.tp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pbg.tp.databinding.ItemActivityLogBinding // item_activity_log.xml 필요
import com.pbg.tp.model.ActivityLog
import java.text.SimpleDateFormat
import java.util.*

class ActivityLogAdapter(private val logs: List<ActivityLog>) :
    RecyclerView.Adapter<ActivityLogAdapter.LogViewHolder>() {

    class LogViewHolder(val binding: ItemActivityLogBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogViewHolder {
        val binding = ItemActivityLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return LogViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        val log = logs[position]
        holder.binding.tvLogContent.text = log.content

        // 시간 포맷팅 (예: "2시간 전" 또는 날짜)
        val sdf = SimpleDateFormat("MM.dd HH:mm", Locale.getDefault())
        holder.binding.tvLogTime.text = sdf.format(Date(log.timestamp))
    }

    override fun getItemCount() = logs.size
}