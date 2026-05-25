package com.pbg.tp.model

data class MemberStat(
    val uid: String,
    val name: String,
    val totalTasks: Int,
    val completedTasks: Int
) {
    val progress: Int
        get() = if (totalTasks == 0) 0 else ((completedTasks.toFloat() / totalTasks) * 100).toInt()
}