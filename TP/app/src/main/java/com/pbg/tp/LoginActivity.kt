package com.pbg.tp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = Firebase.auth

        // 1. 이미 로그인된 사용자인지 확인 (자동 로그인)
        checkCurrentUser()

        // 2. 로그인 버튼 리스너 설정
        binding.btnLogin.setOnClickListener {
            performLogin()
        }

        // 3. 회원가입 링크 클릭 리스너 (RegisterActivity로 이동)
        binding.tvRegisterLink.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

        // ⭐ 4. [추가] 아이디/비밀번호 찾기 클릭 리스너 (FindAccountActivity로 이동)
        binding.tvFindAccount.setOnClickListener {
            val intent = Intent(this, FindAccountActivity::class.java)
            startActivity(intent)
        }
    }

    private fun performLogin() {
        val userId = binding.etLoginId.text.toString().trim()
        val password = binding.etLoginPassword.text.toString().trim()

        if (userId.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "아이디와 비밀번호를 모두 입력해주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        // 사용자가 입력한 문자열(userId)을 그대로 이메일로 사용합니다.
        val email = userId

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    Toast.makeText(this, "환영합니다!", Toast.LENGTH_SHORT).show()

                    // 메인 화면으로 이동하며 로그인 화면 닫기 (권장 방식)
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)

                } else {
                    val errorMessage = task.exception?.localizedMessage ?: "로그인에 실패했습니다."
                    Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun checkCurrentUser() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            // 자동 로그인 시 메인 화면으로 바로 이동
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }
}