package com.pbg.tp.model

import com.google.firebase.firestore.DocumentId

data class Project(
    @DocumentId
    var id: String = "",
    var name: String = "",
    var description: String = "",
    var creatorUid: String = "",
    var memberUids: List<String> = emptyList(),
    var createdAt: Long = System.currentTimeMillis(),
    var dueDate: Long = 0L,
    var status: String = "진행 중",

    var selectedDomains: List<String> = emptyList()
)