package com.pbg.tp

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.tabs.TabLayout
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.ActivityFindAccountBinding
import com.pbg.tp.model.User

class FindAccountActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFindAccountBinding
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFindAccountBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        setupToolbar()
        setupTabs()
        setupListeners()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    // 탭 전환 로직
    private fun setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                when (tab?.position) {
                    0 -> { // 아이디 찾기 탭
                        binding.layoutFindId.visibility = View.VISIBLE
                        binding.layoutFindPw.visibility = View.GONE
                    }
                    1 -> { // 비밀번호 찾기 탭
                        binding.layoutFindId.visibility = View.GONE
                        binding.layoutFindPw.visibility = View.VISIBLE
                    }
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun setupListeners() {
        // [1] 아이디 찾기 버튼 클릭
        binding.btnFindId.setOnClickListener {
            val nickname = binding.etFindIdNickname.text.toString().trim()
            if (nickname.isEmpty()) {
                Toast.makeText(this, "닉네임을 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            findIdByNickname(nickname)
        }

        // [2] 비밀번호 찾기(재설정 메일 발송) 버튼 클릭
        binding.btnFindPw.setOnClickListener {
            val email = binding.etFindPwEmail.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "이메일을 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendPasswordResetEmail(email)
        }
    }

    // Firestore에서 닉네임으로 아이디(userId) 찾기
    private fun findIdByNickname(nickname: String) {
        db.collection("users")
            .whereEqualTo("nickname", nickname)
            .get()
            .addOnSuccessListener { documents ->
                if (!documents.isEmpty) {
                    // 첫 번째 일치하는 유저 가져오기
                    val user = documents.documents[0].toObject(User::class.java)

                    // ⭐ [수정] user.email -> user.userId로 변경
                    val foundId = user?.userId

                    if (!foundId.isNullOrEmpty()) {
                        val maskedEmail = maskEmail(foundId)
                        binding.tvFindIdResult.text = "회원님의 아이디는\n$maskedEmail 입니다."
                        binding.tvFindIdResult.visibility = View.VISIBLE
                    } else {
                        binding.tvFindIdResult.text = "정보를 불러올 수 없습니다."
                        binding.tvFindIdResult.visibility = View.VISIBLE
                    }
                } else {
                    Toast.makeText(this, "일치하는 사용자 정보가 없습니다.", Toast.LENGTH_SHORT).show()
                    binding.tvFindIdResult.visibility = View.GONE
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "오류가 발생했습니다: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }

    // Firebase 비밀번호 재설정 이메일 발송
    private fun sendPasswordResetEmail(email: String) {
        Firebase.auth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                Toast.makeText(this, "재설정 메일을 보냈습니다. 이메일을 확인해주세요.", Toast.LENGTH_LONG).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "메일 발송 실패: 가입되지 않은 이메일이거나 오류가 발생했습니다.", Toast.LENGTH_LONG).show()
            }
    }

    // 이메일 마스킹 함수
    private fun maskEmail(email: String): String {
        val atIndex = email.indexOf("@")
        if (atIndex <= 3) return email

        val prefix = email.substring(0, 3)
        val domain = email.substring(atIndex)
        return "$prefix***$domain"
    }
}