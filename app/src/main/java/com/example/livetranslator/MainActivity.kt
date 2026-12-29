package com.example.livetranslator

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private val reqAudioCode = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 100, 48, 48)
        }

        val radioGroup = RadioGroup(this)
        val langs = listOf(
            "영어 (en-US)" to "en-US",
            "스페인어 (es-ES)" to "es-ES",
            "중국어 (zh-CN)" to "zh-CN",
            "이탈리아어 (it-IT)" to "it-IT"
        )
        langs.forEachIndexed { idx, pair ->
            radioGroup.addView(RadioButton(this).apply {
                text = pair.first
                tag = pair.second
                id = idx + 100
                if (idx == 0) isChecked = true
            })
        }

        val btnStart = Button(this).apply {
            text = "실시간 자막 시작"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "'다른 앱 위에 표시'를 켜주세요.", Toast.LENGTH_SHORT).show()
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                    return@setOnClickListener
                }
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    ActivityCompat.requestPermissions(
                        this@MainActivity,
                        arrayOf(Manifest.permission.RECORD_AUDIO),
                        reqAudioCode
                    )
                    return@setOnClickListener
                }
                launchService(radioGroup)
            }
        }

        val btnStop = Button(this).apply {
            text = "자막 중지"
            setOnClickListener {
                stopService(Intent(this@MainActivity, OverlayService::class.java))
            }
        }

        layout.addView(radioGroup)
        layout.addView(btnStart)
        layout.addView(btnStop)
        setContentView(layout)
    }

    private fun launchService(radioGroup: RadioGroup) {
        val selectedBtn = findViewById<RadioButton>(radioGroup.checkedRadioButtonId)
        val intent = Intent(this, OverlayService::class.java).apply {
            putExtra("LANG", selectedBtn.tag.toString())
        }
        startForegroundService(intent)
    }
}
