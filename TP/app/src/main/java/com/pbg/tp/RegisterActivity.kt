package com.pbg.tp

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.ActivityRegisterBinding

// 🚨 SimpleTextWatcher 정의는 이제 RegisterActivity 내부로 이동했으므로, 이 부분은 비워둡니다.

class RegisterActivity : AppCompatActivity() {

    // 📌 SimpleTextWatcher 클래스를 RegisterActivity 클래스 안쪽 (private)으로 이동
    private abstract class SimpleTextWatcher : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {} // afterTextChanged는 구현을 위해 남겨둡니다.
    }

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private var isIdAvailable: Boolean = false       // ID 중복 확인 완료 여부
    private var isIdFormatValid: Boolean = false     // ID 형식 유효성
    private var isPasswordMatch: Boolean = false     // 비밀번호 일치 여부

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 뷰 바인딩 초기화
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = Firebase.auth
        db = FirebaseFirestore.getInstance()

        setupTextWatchers()

        // ID/이메일 중복 확인 버튼 리스너
        binding.btnCheckId.setOnClickListener {
            checkIdDuplication()
        }

        // 회원가입 버튼 리스너
        binding.btnRegister.setOnClickListener {
            // 모든 유효성 검사 통과 시 회원가입 진행
            if (isIdAvailable && isPasswordMatch && isIdFormatValid && validateNickname()) {
                performRegistration(
                    binding.etId.text.toString().trim(),
                    binding.etNickname.text.toString().trim(),
                    binding.etPassword.text.toString().trim()
                )
            } else {
                Toast.makeText(this, "입력 정보를 확인하고 이메일 중복 확인을 완료해주세요.", Toast.LENGTH_LONG).show()
            }
        }
    }

    /** 텍스트 입력 필드 변경 감지 및 실시간 유효성 검사 설정 */
    private fun setupTextWatchers() {

        // ID/이메일 유효성 검사 (이메일 형식 검사)
        binding.etId.addTextChangedListener(object : SimpleTextWatcher() {
            override fun afterTextChanged(s: Editable?) {
                val email = s.toString()
                isIdAvailable = false // 이메일이 변경되면 중복 확인 상태 초기화

                // 📌 이메일 정규식 적용
                val emailRegex = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,6}$".toRegex()

                if (email.matches(emailRegex)) {
                    binding.tvIdFeedback.text = "올바른 이메일 형식입니다."
                    binding.tvIdFeedback.setTextColor(Color.BLUE)
                    isIdFormatValid = true
                } else {
                    binding.tvIdFeedback.text = "올바른 이메일 주소를 입력해주세요. (예: user@example.com)"
                    binding.tvIdFeedback.setTextColor(Color.RED)
                    isIdFormatValid = false
                }
            }
        })

        // 비밀번호 유효성 및 일치 검사
        binding.etPassword.addTextChangedListener(object : SimpleTextWatcher() {
            override fun afterTextChanged(s: Editable?) {
                val password = s.toString()
                val confirmPassword = binding.etConfirmPassword.text.toString()

                // 8-16자 영대소문자, 숫자, 특수문자 정규식 검사
                if (password.matches("^(?=.*[a-zA-Z])(?=.*[0-9])(?=.*[^a-zA-Z0-9]).{8,16}$".toRegex())) {
                    binding.tvPasswordFeedback.text = "안전한 비밀번호입니다."
                    binding.tvPasswordFeedback.setTextColor(Color.BLUE)
                } else {
                    binding.tvPasswordFeedback.text = "8-16자 영대소문자, 숫자, 특수문자 사용"
                    binding.tvPasswordFeedback.setTextColor(Color.RED)
                }
                checkPasswordMatch(password, confirmPassword)
            }
        })

        // 비밀번호 확인 일치 검사
        binding.etConfirmPassword.addTextChangedListener(object : SimpleTextWatcher() {
            override fun afterTextChanged(s: Editable?) {
                val password = binding.etPassword.text.toString()
                val confirmPassword = s.toString()
                checkPasswordMatch(password, confirmPassword)
            }
        })
    }

    /** Firestore를 사용하여 이메일 중복 확인 */
    private fun checkIdDuplication() {
        val email = binding.etId.text.toString().trim() // 이제 이메일로 사용

        if (!isIdFormatValid) {
            Toast.makeText(this, "이메일 형식을 먼저 올바르게 입력해주세요.", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("users")
            .whereEqualTo("userId", email) // Firestore에서 동일한 이메일을 검색
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    binding.tvIdFeedback.text = "사용 가능한 이메일입니다. (확인 완료)"
                    binding.tvIdFeedback.setTextColor(Color.GREEN)
                    isIdAvailable = true
                } else {
                    binding.tvIdFeedback.text = "이미 사용 중인 이메일입니다."
                    binding.tvIdFeedback.setTextColor(Color.RED)
                    isIdAvailable = false
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "중복 확인 중 오류가 발생했습니다.", Toast.LENGTH_SHORT).show()
                isIdAvailable = false
            }
    }

    /** 비밀번호 일치 여부 확인 및 피드백 업데이트 */
    private fun checkPasswordMatch(password: String, confirmPassword: String) {
        if (password == confirmPassword && confirmPassword.isNotEmpty()) {
            binding.tvConfirmPasswordFeedback.text = "비밀번호 일치"
            binding.tvConfirmPasswordFeedback.setTextColor(Color.BLUE)
            isPasswordMatch = true
        } else if (confirmPassword.isEmpty()) {
            binding.tvConfirmPasswordFeedback.text = "비밀번호를 다시 입력해 주세요."
            binding.tvConfirmPasswordFeedback.setTextColor(Color.RED)
            isPasswordMatch = false
        } else {
            binding.tvConfirmPasswordFeedback.text = "비밀번호가 일치하지 않습니다."
            binding.tvConfirmPasswordFeedback.setTextColor(Color.RED)
            isPasswordMatch = false
        }
    }

    /** 닉네임 유효성 검사 */
    private fun validateNickname(): Boolean {
        val nickname = binding.etNickname.text.toString().trim()
        if (nickname.matches("^[a-zA-Z0-9가-힣]{2,8}$".toRegex())) {
            return true
        } else {
            Toast.makeText(this, "닉네임은 2~8자 한글, 영문, 숫자만 사용 가능합니다.", Toast.LENGTH_SHORT).show()
            return false
        }
    }

    /** Firebase Auth 및 Firestore에 사용자 등록 */
    private fun performRegistration(userId: String, nickname: String, password: String) {
        // userId는 이제 실제 이메일 주소입니다.
        val email = userId.trim()

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid
                    if (uid != null) {
                        saveUserProfile(uid, userId, nickname)
                    } else {
                        Toast.makeText(this, "사용자 UID 오류.", Toast.LENGTH_LONG).show()
                    }
                } else {
                    // Auth 생성 실패 시, 사용자에게 친화적인 메시지 제공
                    Toast.makeText(this, "회원가입 실패: ${task.exception?.localizedMessage}", Toast.LENGTH_LONG).show()
                }
            }
    }

    /** 회원가입 성공 후 Firestore에 사용자 프로필 저장 */
    private fun saveUserProfile(uid: String, userId: String, nickname: String) {
        val userMap = hashMapOf(
            "userId" to userId, // 이메일 주소가 저장됩니다.
            "nickname" to nickname,
            "createdAt" to System.currentTimeMillis()
        )

        db.collection("users").document(uid)
            .set(userMap)
            .addOnSuccessListener {
                Toast.makeText(this, "회원가입 완료! 로그인 해주세요.", Toast.LENGTH_LONG).show()
                finish() // 회원가입 완료 후 로그인 화면으로 돌아감
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "프로필 저장 실패: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
    }
}