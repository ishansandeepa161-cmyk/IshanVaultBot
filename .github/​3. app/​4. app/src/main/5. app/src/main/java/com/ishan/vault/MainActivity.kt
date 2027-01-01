package com.ishan.vault

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "VAULT OK - NO CRASH"
            textSize = 22f
            setTextColor(Color.RED)
            setPadding(40, 120, 40, 40)
        }
        setContentView(tv)
    }
}
