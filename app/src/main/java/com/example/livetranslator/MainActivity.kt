package com.example.livetranslator

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private val autoTranslator = AutoKoreanTranslator()

    private val projectionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                val serviceIntent = Intent(this, OverlayService::class.java).apply {
                    putExtra(OverlayService.EXTRA_RESULT_CODE, result.resultCode)
                    putExtra(OverlayService.EXTRA_DATA, result.data)
                    putExtra(OverlayService.EXTRA_TARGET_HINT, "stripchat")
                }
                startForegroundService(serviceIntent)
                statusText.text = "Stripchat 전용 캡처 시작됨 (YouTube 차단)"
            } else {
                statusText.text = "화면 공유가 취소되었습니다."
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        val startBtn: Button = findViewById(R.id.startCaptureBtn)

        startBtn.setOnClickListener {
            val manager = getSystemService(MediaProjectionManager::class.java)
            projectionLauncher.launch(manager.createScreenCaptureIntent())
        }
    }

    override fun onDestroy() {
        autoTranslator.close()
        super.onDestroy()
    }
}

