package com.pbg.tp.model

data class ActivityLog(
    val id: String = "",
    val content: String = "", // 예: "홍길동님이 '기획서' 작업을 완료했습니다."
    val timestamp: Long = System.currentTimeMillis()
)