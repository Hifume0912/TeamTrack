package com.pbg.tp.model

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName
import java.text.SimpleDateFormat
import java.util.*

data class Task(
    @get:Exclude
    var documentId: String = "",
    var projectId: String = "",
    var title: String = "",
    var content: String = "",
    var workerUid: String = "",
    var status: String = "TODO",
    var dueDate: Any? = null,
    var attachmentUrl: String = "",
    var attachmentName: String = "",
    var createdAt: Long = System.currentTimeMillis(),

    var taskDomain: String = ""
) {
    @get:Exclude
    val isDone: Boolean
        get() = status == "DONE"

    @get:Exclude
    val dueDateString: String
        get() {
            return when (val date = dueDate) {
                is String -> date
                is Long -> {
                    if (date == 0L) "" else {
                        val sdf = SimpleDateFormat("yyyy.MM.dd", Locale.KOREA)
                        sdf.format(Date(date))
                    }
                }
                else -> ""
            }
        }

    constructor() : this(documentId = "")
}