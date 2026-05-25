package com.pbg.tp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.pbg.tp.adapter.NotificationAdapter
import com.pbg.tp.databinding.FragmentNotificationBinding
import com.pbg.tp.model.ActivityLog

class NotificationFragment : Fragment() {

    private var _binding: FragmentNotificationBinding? = null
    private val binding get() = _binding!!
    private lateinit var db: FirebaseFirestore

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        db = FirebaseFirestore.getInstance()

        loadNotifications()
    }

    private fun loadNotifications() {
        // 'logs' 컬렉션에서 최신순으로 데이터 가져오기
        // (이전에 만든 로그 데이터를 그대로 알림으로 사용합니다)
        db.collection("logs")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(20) // 최근 20개만 표시
            .get()
            .addOnSuccessListener { documents ->
                val notiList = documents.toObjects(ActivityLog::class.java)

                if (notiList.isNotEmpty()) {
                    val adapter = NotificationAdapter(notiList)
                    binding.rvNotifications.adapter = adapter
                } else {
                    // 알림이 없을 때 처리 (선택 사항)
                    // Toast.makeText(context, "새로운 알림이 없습니다.", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(context, "알림을 불러오지 못했습니다.", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}