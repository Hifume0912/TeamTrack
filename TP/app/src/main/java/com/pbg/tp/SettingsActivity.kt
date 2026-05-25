package com.pbg.tp

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.pbg.tp.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 툴바 설정 (뒤로가기)
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener { finish() }

        // 비밀번호 변경 버튼
        binding.btnChangePassword.setOnClickListener {
            // ⭐ [수정] 이메일 발송 코드를 삭제하고, ChangePasswordActivity로 이동하는 코드로 변경
            val intent = Intent(this, ChangePasswordActivity::class.java)
            startActivity(intent)
        }

        // 알림 스위치 (기능 구현은 추후 SharedPreferences 등으로)
        binding.switchNotification.setOnCheckedChangeListener { _, isChecked ->
            val msg = if (isChecked) "알림 켜짐" else "알림 꺼짐"
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }
    }
}