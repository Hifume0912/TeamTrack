package com.pbg.tp.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.pbg.tp.databinding.ItemMemberProgressBinding
import com.pbg.tp.model.MemberStat

class MemberAdapter(private val onClick: (MemberStat) -> Unit) :
    RecyclerView.Adapter<MemberAdapter.MemberViewHolder>() {

    private var memberList = listOf<MemberStat>()

    fun submitList(list: List<MemberStat>) {
        memberList = list
        notifyDataSetChanged()
    }

    inner class MemberViewHolder(private val binding: ItemMemberProgressBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(stat: MemberStat) {
            binding.tvMemberName.text = stat.name // 이름
            binding.pbMemberProgress.progress = stat.progress // 프로그레스바
            binding.tvProgressText.text = "${stat.progress}%" // 퍼센트 텍스트

            // 클릭 시 상세 화면 이동
            binding.root.setOnClickListener { onClick(stat) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val binding = ItemMemberProgressBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MemberViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        holder.bind(memberList[position])
    }

    override fun getItemCount() = memberList.size
}