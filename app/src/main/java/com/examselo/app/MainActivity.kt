package com.examselo.app

import android.annotation.SuppressLint
import android.net.Uri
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
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class MainActivity : AppCompatActivity() {

    private lateinit var layoutInputUrl: LinearLayout
    private lateinit var layoutExam: RelativeLayout
    private lateinit var etUrl: EditText
    private lateinit var btnPakaiDefault: Button
    private lateinit var btnMulai: Button
    private lateinit var btnScanQr: Button
    private lateinit var btnRefresh: Button
    private lateinit var btnExitPin: Button
    private lateinit var webView: WebView

    private val defaultExamUrl = "https://cbt.sunniyyah1selo.sch.id"
    private val exitPin = "Sunniyyah"
    private var isExamMode = false
    private val allowedHosts = mutableSetOf("cbt.sunniyyah1selo.sch.id")

    private val qrLauncher = registerForActivityResult(ScanContract()) { result ->
        val contents = result.contents?.trim()
        if (!contents.isNullOrEmpty()) {
            etUrl.setText(contents)
            startExamWithUrl(contents)
        } else {
            Toast.makeText(this, "Scan QR dibatalkan", Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_main)
        enableImmersiveMode()

        layoutInputUrl = findViewById(R.id.layoutInputUrl)
        layoutExam = findViewById(R.id.layoutExam)
        etUrl = findViewById(R.id.etUrl)
        btnPakaiDefault = findViewById(R.id.btnPakaiDefault)
        btnMulai = findViewById(R.id.btnMulai)
        btnScanQr = findViewById(R.id.btnScanQr)
        btnRefresh = findViewById(R.id.btnRefresh)
        btnExitPin = findViewById(R.id.btnExitPin)
        webView = findViewById(R.id.webView)

        if (etUrl.text.isNullOrBlank()) {
            etUrl.setText(defaultExamUrl)
        }

        setupWebView()

        btnPakaiDefault.setOnClickListener {
            etUrl.setText(defaultExamUrl)
            Toast.makeText(this, "Link CBT dipilih", Toast.LENGTH_SHORT).show()
        }

        btnMulai.setOnClickListener {
            startExamWithUrl(etUrl.text.toString().trim())
        }

        btnScanQr.setOnClickListener {
            val options = ScanOptions().apply {
                setPrompt("Arahkan kamera ke QR Ujian EXAM SELO")
                setBeepEnabled(true)
                setOrientationLocked(true)
            }
            qrLauncher.launch(options)
        }

        btnRefresh.setOnClickListener {
            if (isExamMode) {
                webView.reload()
                Toast.makeText(this, "Memuat ulang halaman ujian...", Toast.LENGTH_SHORT).show()
            }
        }

        btnExitPin.setOnClickListener {
            showExitPinDialog()
        }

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

    private fun startExamWithUrl(rawUrl: String) {
        if (rawUrl.isEmpty()) {
            Toast.makeText(this, "URL ujian tidak boleh kosong!", Toast.LENGTH_SHORT).show()
            return
        }

        val normalizedUrl = if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) {
            "https://$rawUrl"
        } else {
            rawUrl
        }

        val host = Uri.parse(normalizedUrl).host?.lowercase()
        if (host.isNullOrBlank()) {
            Toast.makeText(this, "Format URL tidak valid!", Toast.LENGTH_SHORT).show()
            return
        }

        allowedHosts.clear()
        allowedHosts.add("cbt.sunniyyah1selo.sch.id")
        allowedHosts.add(host)

        isExamMode = true
        layoutInputUrl.visibility = View.GONE
        layoutExam.visibility = View.VISIBLE
        webView.loadUrl(normalizedUrl)
        enableImmersiveMode()

        try {
            startLockTask()
        } catch (_: Exception) {
            Toast.makeText(this, "Aktifkan Sematkan Aplikasi di pengaturan HP jika perlu", Toast.LENGTH_SHORT).show()
        }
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
                val targetUri = request?.url ?: return true
                val targetHost = targetUri.host?.lowercase() ?: return true
                val scheme = targetUri.scheme?.lowercase()

                val isAllowed = (scheme == "http" || scheme == "https") &&
                    allowedHosts.any { allowed -> targetHost == allowed || targetHost.endsWith(".$allowed") }

                return if (isAllowed) {
                    false
                } else {
                    Toast.makeText(this@MainActivity, "Domain di luar whitelist diblokir", Toast.LENGTH_SHORT).show()
                    true
                }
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
                    try {
                        stopLockTask()
                    } catch (_: Exception) {
                    }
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

    override fun onResume() {
        super.onResume()
        if (isExamMode) {
            enableImmersiveMode()
            Toast.makeText(this, "Jangan keluar dari aplikasi ujian!", Toast.LENGTH_SHORT).show()
        }
    }
}
