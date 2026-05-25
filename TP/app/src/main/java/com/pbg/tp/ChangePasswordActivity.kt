package com.pbg.tp

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.ActivityChangePasswordBinding

class ChangePasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChangePasswordBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChangePasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 툴바 뒤로가기 설정
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false) // 타이틀 중복 방지
        binding.toolbar.title = "비밀번호 변경"
        binding.toolbar.setNavigationOnClickListener { finish() }

        // 확인 버튼 클릭 리스너
        binding.btnConfirmChange.setOnClickListener {
            attemptChangePassword()
        }
    }

    private fun attemptChangePassword() {
        // 1. 입력값 가져오기
        val currentPw = binding.etCurrentPassword.text.toString().trim()
        val newPw = binding.etNewPassword.text.toString().trim()
        val confirmPw = binding.etConfirmPassword.text.toString().trim()

        // 2. 에러 메시지 초기화
        binding.tvErrorCurrent.visibility = View.GONE
        binding.tvErrorNew.visibility = View.GONE
        binding.tvErrorConfirm.visibility = View.GONE

        var isValid = true

        // 3. 유효성 검사
        if (currentPw.isEmpty()) {
            binding.tvErrorCurrent.text = "현재 비밀번호를 입력해주세요."
            binding.tvErrorCurrent.visibility = View.VISIBLE
            isValid = false
        }

        // 새 비밀번호 정규식 검사 (영문, 숫자, 특수문자 포함 8~16자) - 필요에 따라 수정 가능
        val passwordPattern = "^(?=.*[A-Za-z])(?=.*[0-9])(?=.*[$@$!%*#?&]).{8,16}$"
        if (!newPw.matches(passwordPattern.toRegex())) {
            binding.tvErrorNew.text = "8~16자 영문, 숫자, 특수문자를 사용하세요."
            binding.tvErrorNew.visibility = View.VISIBLE
            isValid = false
        }

        if (newPw != confirmPw) {
            binding.tvErrorConfirm.text = "새 비밀번호가 일치하지 않습니다."
            binding.tvErrorConfirm.visibility = View.VISIBLE
            isValid = false
        }

        if (!isValid) return

        // 4. Firebase 재인증 및 비밀번호 변경
        changePassword(currentPw, newPw)
    }

    private fun changePassword(currentPw: String, newPw: String) {
        val user = Firebase.auth.currentUser
        if (user != null && user.email != null) {
            // 현재 사용자의 이메일과 입력받은 현재 비밀번호로 자격 증명 생성
            val credential = EmailAuthProvider.getCredential(user.email!!, currentPw)

            // 재인증 시도
            user.reauthenticate(credential)
                .addOnSuccessListener {
                    // 재인증 성공 -> 비밀번호 업데이트 시도
                    user.updatePassword(newPw)
                        .addOnSuccessListener {
                            Toast.makeText(this, "비밀번호가 성공적으로 변경되었습니다.", Toast.LENGTH_LONG).show()
                            finish() // 화면 닫기
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "비밀번호 변경 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    // 재인증 실패 (현재 비밀번호 틀림)
                    binding.tvErrorCurrent.text = "현재 비밀번호가 일치하지 않습니다."
                    binding.tvErrorCurrent.visibility = View.VISIBLE
                }
        } else {
            Toast.makeText(this, "로그인 정보가 없습니다.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}