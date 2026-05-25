package com.pbg.tp.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pbg.tp.databinding.ItemNotificationBinding
import com.pbg.tp.model.ActivityLog
import java.text.SimpleDateFormat
import java.util.*

class NotificationAdapter(private val logs: List<ActivityLog>) :
    RecyclerView.Adapter<NotificationAdapter.NotiViewHolder>() {

    class NotiViewHolder(val binding: ItemNotificationBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotiViewHolder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NotiViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotiViewHolder, position: Int) {
        val log = logs[position]

        // 1. 메인 메시지
        holder.binding.tvNotiMessage.text = log.content

        // 2. 시간 포맷팅 ("MM월 dd일 HH:mm" 형태)
        val sdf = SimpleDateFormat("MM.dd HH:mm", Locale.getDefault())
        val timeString = sdf.format(Date(log.timestamp))

        // 3. 서브 텍스트 ([알림] · 시간)
        // 로그 데이터에 프로젝트 이름이 없으므로 기본값으로 표시하거나
        // 추후 ActivityLog 모델에 projectName을 추가해서 연동하면 더 좋습니다.
        holder.binding.tvNotiSubText.text = "[시스템] · $timeString"
    }

    override fun getItemCount() = logs.size
}