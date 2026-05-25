package com.pbg.tp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.FragmentMypageBinding
import com.pbg.tp.model.User

class MyPageFragment : Fragment() {

    private var _binding: FragmentMypageBinding? = null
    private val binding get() = _binding!!
    private lateinit var db: FirebaseFirestore

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMypageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        db = FirebaseFirestore.getInstance()

        // 1. 설정 버튼
        binding.btnSettings.setOnClickListener {
            startActivity(Intent(requireContext(), SettingsActivity::class.java))
        }

        // 2. 로그아웃
        binding.btnLayoutLogout.setOnClickListener {
            val dialog = AlertDialog.Builder(requireContext())
                .setTitle("로그아웃")
                .setMessage("로그아웃 하시겠습니까?")
                .setPositiveButton("로그아웃") { _, _ ->
                    Firebase.auth.signOut()
                    val intent = Intent(requireContext(), LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                }
                .setNegativeButton("취소", null)
                .show()
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.RED)
        }

        // 3. 회원탈퇴
        binding.btnLayoutWithdraw.setOnClickListener {
            startActivity(Intent(requireContext(), WithdrawActivity::class.java))
        }

        // 4. 닉네임 변경
        binding.rowNickname.setOnClickListener {
            startActivity(Intent(requireContext(), ChangeNicknameActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        loadMyInfo()
    }

    private fun loadMyInfo() {
        val uid = Firebase.auth.currentUser?.uid ?: return

        // Auth에서 가져오는 이메일은 그대로 둬도 되지만, Firestore 데이터가 더 정확할 수 있음
        // binding.tvUserId.text = Firebase.auth.currentUser?.email

        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val user = document.toObject(User::class.java)

                binding.tvUserNickname.text = user?.nickname ?: "닉네임 없음"

                // ⭐ [수정] Firestore에 저장된 userId(이메일)를 표시
                binding.tvUserId.text = user?.userId ?: ""
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}