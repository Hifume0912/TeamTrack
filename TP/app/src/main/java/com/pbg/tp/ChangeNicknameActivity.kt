package com.pbg.tp

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.ActivityChangeNicknameBinding

class ChangeNicknameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChangeNicknameBinding
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChangeNicknameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        // 툴바 설정
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.toolbar.title = "닉네임 변경"
        binding.toolbar.setNavigationOnClickListener { finish() }

        // 확인 버튼
        binding.btnConfirm.setOnClickListener {
            updateNickname()
        }
    }

    private fun updateNickname() {
        val newNickname = binding.etNickname.text.toString().trim()
        val uid = Firebase.auth.currentUser?.uid

        // 유효성 검사 (2~8자)
        if (newNickname.length < 2 || newNickname.length > 8) {
            binding.tvErrorNickname.text = "닉네임은 2자 이상 8자 이하로 설정해주세요."
            binding.tvErrorNickname.visibility = View.VISIBLE
            return
        }

        // (필요하다면 여기에 정규식 검사 추가 가능)
        // 예: 영문, 한글, 숫자만 허용하는 정규식
        // val regex = "^[a-zA-Z0-9가-힣]*$".toRegex()
        // if (!newNickname.matches(regex)) { ... }

        binding.tvErrorNickname.visibility = View.GONE

        if (uid != null) {
            // Firestore 업데이트
            db.collection("users").document(uid)
                .update("nickname", newNickname)
                .addOnSuccessListener {
                    Toast.makeText(this, "닉네임이 변경되었습니다.", Toast.LENGTH_SHORT).show()
                    finish() // 변경 후 화면 닫기
                }
                .addOnFailureListener {
                    Toast.makeText(this, "변경 실패: ${it.message}", Toast.LENGTH_SHORT).show()
                }
        } else {
            Toast.makeText(this, "로그인 정보가 없습니다.", Toast.LENGTH_SHORT).show()
        }
    }
}