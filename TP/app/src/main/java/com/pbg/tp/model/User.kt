package com.pbg.tp.model

/**
 * 프로젝트 참여자 정보를 담는 데이터 모델
 * Firestore의 'users' 컬렉션 문서 구조와 일치해야 합니다.
 */
data class User(
    // Firestore 문서 ID와 일치해야 합니다.
    // Firebase Auth의 UID와 동일합니다.
    val uid: String = "",

    // 이메일 주소
    val userId: String = "",

    // ⭐ 스피너에 표시하거나 다른 곳에서 사용할 닉네임/이름
    val nickname: String = "",

    // 프로필 이미지 URL (필요하다면 추가)
    val photoUrl: String = ""

    // 필요한 다른 필드를 여기에 추가하세요 (예: role 등)
)