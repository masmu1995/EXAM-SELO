package com.examselo.app

import android.annotation.SuppressLint
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {

    private lateinit var layoutInputUrl: LinearLayout
    private lateinit var layoutExam: RelativeLayout
    private lateinit var etUrl: EditText
    private lateinit var btnMulai: Button
    private lateinit var btnExitPin: Button
    private lateinit var webView: WebView

    private val exitPin = "Sunniyyah"
    private var isExamMode = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Cegah screenshot & rekam layar
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContentView(R.layout.activity_main)
        enableImmersiveMode()

        layoutInputUrl = findViewById(R.id.layoutInputUrl)
        layoutExam = findViewById(R.id.layoutExam)
        etUrl = findViewById(R.id.etUrl)
        btnMulai = findViewById(R.id.btnMulai)
        btnExitPin = findViewById(R.id.btnExitPin)
        webView = findViewById(R.id.webView)

        setupWebView()

        btnMulai.setOnClickListener {
            var inputUrl = etUrl.text.toString().trim()
            if (inputUrl.isEmpty()) {
                Toast.makeText(this, "URL ujian tidak boleh kosong!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!inputUrl.startsWith("http://") && !inputUrl.startsWith("https://")) {
                inputUrl = "https://$inputUrl"
            }

            isExamMode = true
            layoutInputUrl.visibility = View.GONE
            layoutExam.visibility = View.VISIBLE
            webView.loadUrl(inputUrl)
            enableImmersiveMode()
        }

        btnExitPin.setOnClickListener {
            showExitPinDialog()
        }

        // Blokir tombol Back bawaan HP saat ujian berlangsung
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isExamMode) {
                    showExitPinDialog()
                } else {
                    finishAffinity()
                }
            }
        })
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                // Pastikan link tetap terbuka di dalam aplikasi
                return false
            }
        }
    }

    private fun showExitPinDialog() {
        val input = EditText(this).apply {
            hint = "Masukkan PIN Keluar"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        AlertDialog.Builder(this)
            .setTitle("Keluar dari EXAM SELO")
            .setMessage("Masukkan kode keluar untuk mengakhiri ujian.")
            .setView(input)
            .setCancelable(false)
            .setPositiveButton("VERIFIKASI") { dialog, _ ->
                val enteredPin = input.text.toString().trim()
                if (enteredPin == exitPin) {
                    dialog.dismiss()
                    finishAffinity()
                } else {
                    Toast.makeText(this, "PIN salah!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("BATAL") { dialog, _ ->
                dialog.dismiss()
                enableImmersiveMode()
            }
            .show()
    }

    private fun enableImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveMode()
    }
}
