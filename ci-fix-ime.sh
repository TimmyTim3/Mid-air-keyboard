#!/usr/bin/env bash
set -euo pipefail
cat > app/src/main/java/com/timmy/midair/ime/AirInputMethodService.kt <<'KOTLIN'
package com.timmy.midair.ime

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.graphics.Color
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class AirInputMethodService : InputMethodService() {
    private var shifted = false
    private var symbols = false

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(5, 5, 5, 8)
            setBackgroundColor(0xFF101722.toInt())
        }
        root.addView(TextView(this).apply {
            text = "MID-AIR KEYBOARD  •  Pinch over a key"
            setTextColor(0xFF70E1C1.toInt())
            textSize = 11f
            setPadding(5, 5, 5, 8)
        })
        val rows = if (!symbols) listOf("qwertyuiop", "asdfghjkl", "⇧zxcvbnm⌫")
            else listOf("1234567890", "@#$%&-+()", "ABC_/:;!?⌫")
        rows.forEach { row ->
            val line = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.forEach { c ->
                val special = c in "⇧⌫ABC"
                val key = Button(this).apply {
                    text = if (shifted) c.uppercaseChar().toString() else c.toString()
                    isAllCaps = false
                    setTextColor(Color.WHITE)
                    textSize = 15f
                    minWidth = 0
                    setPadding(0, 0, 0, 0)
                    setBackgroundTintList(android.content.res.ColorStateList.valueOf(if (special) 0xFF38566B.toInt() else 0xFF29394D.toInt()))
                }
                line.addView(key, LinearLayout.LayoutParams(0, 52, if (c == 'A' && symbols) 1.5f else 1f).apply { setMargins(2, 2, 2, 2) })
                key.setOnClickListener {
                    when (c) {
                        '⇧' -> { shifted = !shifted; refreshKeyboard() }
                        '⌫' -> currentInputConnection?.deleteSurroundingText(1, 0)
                        'A' -> if (symbols) { symbols = false; refreshKeyboard() } else currentInputConnection?.commitText("a", 1)
                        else -> {
                            currentInputConnection?.commitText((if (shifted) c.uppercaseChar() else c).toString(), 1)
                            if (shifted) { shifted = false; refreshKeyboard() }
                        }
                    }
                }
            }
            root.addView(line)
        }
        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val labels = if (symbols) listOf("ABC", "SPACE", "ENTER", "DONE") else listOf("?123", "SPACE", "ENTER", "DONE")
        labels.forEach { label ->
            val button = Button(this).apply {
                text = label
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF38566B.toInt()))
            }
            bottom.addView(button, LinearLayout.LayoutParams(0, 48, if (label == "SPACE") 2f else 1f).apply { setMargins(2, 2, 2, 2) })
            button.setOnClickListener {
                when (label) {
                    "SPACE" -> currentInputConnection?.commitText(" ", 1)
                    "ENTER" -> currentInputConnection?.commitText("\n", 1)
                    "DONE" -> requestHideSelf(0)
                    "?123" -> { symbols = true; refreshKeyboard() }
                    "ABC" -> { symbols = false; refreshKeyboard() }
                }
            }
        }
        root.addView(bottom)
        return root
    }

    private fun refreshKeyboard() {
        setInputView(onCreateInputView())
    }

    companion object {
        fun showPicker(context: Context) {
            (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        }
    }
}
KOTLIN
