package com.pbg.tp

import android.text.Editable
import android.text.TextWatcher

// 텍스트 감시자(TextWatcher)의 모든 메소드를 구현할 필요 없이 필요한 것만 오버라이드하기 위한 추상 클래스
abstract class SimpleTextWatcher : TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
}