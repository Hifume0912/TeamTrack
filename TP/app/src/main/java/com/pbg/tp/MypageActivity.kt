package com.pbg.tp

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MypageActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mypage)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        loadUserProfile(currentUser.uid)

        findViewById<Button>(R.id.btn_logout).setOnClickListener {
            showLogoutDialog()
        }

        findViewById<Button>(R.id.btn_change_password).setOnClickListener {
            startActivity(Intent(this, ChangePasswordActivity::class.java))
        }

        findViewById<Button>(R.id.btn_withdraw).setOnClickListener {
            startActivity(Intent(this, WithdrawActivity::class.java))
        }
    }

    private fun loadUserProfile(uid: String) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val userId = document.getString("userId") ?: "ID 없음"
                    val nickname = document.getString("nickname") ?: "닉네임 없음"

                    findViewById<TextView>(R.id.tv_user_id).text = "ID: $userId"
                    findViewById<TextView>(R.id.tv_nickname).text = "닉네임: $nickname"
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "프로필 로드 실패", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showLogoutDialog() {
        AlertDialog.Builder(this)
            .setMessage("로그아웃 하시겠습니까?")
            .setPositiveButton("로그아웃") { _, _ ->
                auth.signOut()

                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            .setNegativeButton("취소", null)
            .show()
    }
}