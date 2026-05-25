package com.pbg.tp

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.pbg.tp.databinding.ActivityProjectAddBinding
import com.pbg.tp.model.Project
import com.pbg.tp.model.User
import java.text.SimpleDateFormat
import java.util.*

class ProjectAddActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProjectAddBinding
    private lateinit var db: FirebaseFirestore
    private var selectedDueDateLong: Long = 0L

    // 추가된 멤버들의 UID를 저장할 리스트
    private val selectedMemberUids = mutableListOf<String>()
    private val currentUserUid = Firebase.auth.currentUser?.uid ?: ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProjectAddBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()

        setupDatePicker()
        setupMemberSearch()
        setupCreateButton()

        // 초기 버튼 상태 업데이트 (나 자신 1명)
        updateCreateButtonState()
    }

    private fun setupDatePicker() {
        binding.tvDueDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            val datePickerDialog = DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    selectedDueDateLong = calendar.timeInMillis

                    val sdf = SimpleDateFormat("yyyy.MM.dd", Locale.getDefault())
                    binding.tvDueDate.text = sdf.format(calendar.time)
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            datePickerDialog.datePicker.minDate = System.currentTimeMillis() - 1000
            datePickerDialog.show()
        }
    }

    // 멤버 검색 및 추가 기능
    private fun setupMemberSearch() {
        binding.btnSearchMember.setOnClickListener {
            val nickname = binding.etMemberNickname.text.toString().trim()
            if (nickname.isEmpty()) {
                Toast.makeText(this, "닉네임을 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (nickname == Firebase.auth.currentUser?.displayName) {
                Toast.makeText(this, "본인은 추가할 수 없습니다.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Firestore에서 닉네임으로 사용자 검색
            db.collection("users")
                .whereEqualTo("nickname", nickname)
                .get()
                .addOnSuccessListener { documents ->
                    if (documents.isEmpty) {
                        Toast.makeText(this, "입력하신 유저가 없습니다.", Toast.LENGTH_SHORT).show()
                    } else {
                        // 첫 번째 검색 결과 사용
                        val userDoc = documents.documents[0]
                        val user = userDoc.toObject(User::class.java)
                        val uid = userDoc.id

                        if (user != null) {
                            if (selectedMemberUids.contains(uid)) {
                                Toast.makeText(this, "이미 추가된 멤버입니다.", Toast.LENGTH_SHORT).show()
                            } else {
                                // 멤버 추가 및 Chip 생성
                                addMemberChip(uid, user.nickname)
                                binding.etMemberNickname.text.clear() // 입력창 초기화
                            }
                        }
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "멤버 검색 실패: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        }
    }

    // 멤버 Chip을 생성하고 ChipGroup에 추가하는 함수
    private fun addMemberChip(uid: String, nickname: String) {
        selectedMemberUids.add(uid)

        val chip = Chip(this).apply {
            text = nickname
            isCloseIconVisible = true // 삭제 버튼 표시
            setOnCloseIconClickListener {
                // Chip 삭제 시 리스트에서도 제거
                selectedMemberUids.remove(uid)
                binding.chipGroupMembers.removeView(this)
                updateCreateButtonState()
            }
        }
        binding.chipGroupMembers.addView(chip)
        updateCreateButtonState()
    }

    // 하단 버튼 텍스트 업데이트 ("총 X명 추가")
    private fun updateCreateButtonState() {
        val totalMembers = selectedMemberUids.size + 1 // 나 자신 포함
        binding.btnCreateProject.text = "프로젝트 생성 (총 ${totalMembers}명)"
    }

    private fun setupCreateButton() {
        binding.btnCreateProject.setOnClickListener {
            val name = binding.etProjectName.text.toString().trim()
            val description = binding.etProjectDescription.text.toString().trim()

            if (name.isEmpty()) {
                Toast.makeText(this, "프로젝트 제목을 입력해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedDueDateLong == 0L) {
                Toast.makeText(this, "마감일을 선택해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val ownerUid = Firebase.auth.currentUser?.uid
            if (ownerUid == null) {
                Toast.makeText(this, "로그인이 필요합니다.", Toast.LENGTH_SHORT).show()
                finish()
                return@setOnClickListener
            }

            // ⭐ [추가] 1. 선택된 분야(Domain) 리스트 생성
            val domains = mutableListOf<String>()
            if (binding.cbPlan.isChecked) domains.add("기획")
            if (binding.cbDesign.isChecked) domains.add("디자인")
            if (binding.cbFront.isChecked) domains.add("프론트")
            if (binding.cbBack.isChecked) domains.add("백엔드")

            // ⭐ [추가] 2. 분야 선택 유효성 검사
            if (domains.isEmpty()) {
                Toast.makeText(this, "최소 하나의 프로젝트 분야를 선택해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 최종 멤버 리스트 (나 + 추가된 멤버들)
            val finalMemberUids = mutableListOf(ownerUid)
            finalMemberUids.addAll(selectedMemberUids)

            val newProject = Project(
                name = name,
                description = description,
                creatorUid = ownerUid,
                memberUids = finalMemberUids,
                createdAt = System.currentTimeMillis(),
                dueDate = selectedDueDateLong,
                status = "진행 중",
                // ⭐ [추가] 3. 선택된 분야 저장
                selectedDomains = domains
            )

            db.collection("projects")
                .add(newProject)
                .addOnSuccessListener { documentReference ->
                    Toast.makeText(this, "프로젝트가 생성되었습니다.", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "프로젝트 생성 실패: ${e.message}", Toast.LENGTH_LONG).show()
                }
        }
    }
}