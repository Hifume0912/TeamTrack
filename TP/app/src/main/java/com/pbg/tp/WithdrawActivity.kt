package com.pbg.tp

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.ActivityWithdrawBinding

class WithdrawActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWithdrawBinding
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWithdrawBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        // 툴바 설정
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener { finish() }

        // 다음 버튼 클릭
        binding.btnNext.setOnClickListener {
            verifyPassword()
        }
    }

    // 1. 비밀번호 재인증 (본인 확인)
    private fun verifyPassword() {
        val password = binding.etPassword.text.toString().trim()
        val user = Firebase.auth.currentUser

        if (password.isEmpty()) {
            showError("비밀번호를 입력해주세요.")
            return
        }

        if (user != null && user.email != null) {
            // 자격 증명 생성
            val credential = EmailAuthProvider.getCredential(user.email!!, password)

            // 재인증 시도
            user.reauthenticate(credential)
                .addOnSuccessListener {
                    // 인증 성공 -> 삭제 확인 다이얼로그 표시
                    binding.tvErrorPassword.visibility = View.GONE
                    showConfirmDialog()
                }
                .addOnFailureListener {
                    // 인증 실패 (비밀번호 틀림)
                    showError("비밀번호가 일치하지 않습니다")
                }
        }
    }

    private fun showError(msg: String) {
        binding.tvErrorPassword.text = msg
        binding.tvErrorPassword.visibility = View.VISIBLE
    }

    // 2. 삭제 확인 다이얼로그 (사진의 두 번째 화면)
    private fun showConfirmDialog() {
        val dialog = AlertDialog.Builder(this)
            .setTitle("정말 탈퇴하시겠습니까?")
            .setMessage("탈퇴 후에는 계정 복구가 불가합니다.")
            .setPositiveButton("탈퇴") { _, _ ->
                performWithdrawal() // 실제 삭제 로직 실행
            }
            .setNegativeButton("취소", null)
            .create()

        dialog.show()
        // 탈퇴 버튼 빨간색으로 (선택 사항)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.RED)
    }

    // 3. 실제 데이터 및 계정 삭제
    private fun performWithdrawal() {
        val user = Firebase.auth.currentUser
        val uid = user?.uid

        if (uid != null) {
            // (1) Firestore 유저 데이터 삭제
            db.collection("users").document(uid).delete()
                .addOnSuccessListener {
                    // (2) Firebase Auth 계정 삭제
                    user.delete().addOnSuccessListener {
                        showSuccessDialog() // 성공 다이얼로그
                    }.addOnFailureListener {
                        // 계정 삭제 실패 시 처리
                    }
                }
        }
    }

    // 4. 완료 다이얼로그 (사진의 세 번째 화면)
    private fun showSuccessDialog() {
        val dialog = AlertDialog.Builder(this)
            .setMessage("회원탈퇴가 완료되었습니다.")
            .setPositiveButton("완료") { _, _ ->
                // 로그인 화면으로 이동 (모든 스택 제거)
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setCancelable(false) // 바깥 눌러도 안 닫히게
            .create()

        dialog.show()
        // 완료 버튼 파란색으로 (선택 사항)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.BLUE)
    }
}