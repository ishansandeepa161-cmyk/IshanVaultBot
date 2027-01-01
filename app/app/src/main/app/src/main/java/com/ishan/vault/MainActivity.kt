package com.ishan.vault

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {

    private val botToken = "9129973113:AAFqT8zZ_t7x5XhM29VkN8KIWh33X-8mbnI"
    private val channelId = "-1005893681949"
    private val pickCode = 77

    private lateinit var statusView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.BLACK)
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 80, 48, 48)
        }

        val title = TextView(this).apply {
            text = "ISHAN VAULT"
            textSize = 24f
            setTextColor(Color.RED)
        }

        val btn = Button(this).apply {
            text = "Select & Upload"
            setBackgroundColor(Color.parseColor("#B71C1C"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val i = Intent(Intent.ACTION_GET_CONTENT).apply {
                    type = "*/*"
                    addCategory(Intent.CATEGORY_OPENABLE)
                }
                startActivityForResult(i, pickCode)
            }
        }

        statusView = TextView(this).apply {
            text = "Ready (Zero-Setup)"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 32, 0, 0)
        }

        box.addView(title)
        box.addView(btn)
        box.addView(statusView)
        scroll.addView(box)
        setContentView(scroll)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickCode && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            uploadFile(uri)
        }
    }

    private fun uploadFile(uri: Uri) {
        statusView.text = "Uploading..."
        Thread {
            try {
                val input = contentResolver.openInputStream(uri) ?: return@Thread
                val bytes = input.readBytes()
                input.close()

                val name = "vault_${System.currentTimeMillis()}.bin"
                val boundary = "----VaultBoundary${System.currentTimeMillis()}"
                val url = URL("https://api.telegram.org/bot$botToken/sendDocument")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                }

                DataOutputStream(conn.outputStream).use { out ->
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"chat_id\"\r\n\r\n$channelId\r\n")
                    out.writeBytes("--$boundary\r\n")
                    out.writeBytes("Content-Disposition: form-data; name=\"document\"; filename=\"$name\"\r\n")
                    out.writeBytes("Content-Type: application/octet-stream\r\n\r\n")
                    out.write(bytes)
                    out.writeBytes("\r\n--$boundary--\r\n")
                    out.flush()
                }

                val code = conn.responseCode
                conn.disconnect()

                runOnUiThread {
                    statusView.text = if (code in 200..299) "Uploaded OK!" else "HTTP $code"
                }
            } catch (e: Exception) {
                runOnUiThread {
                    statusView.text = "Err: ${e.message}"
                }
            }
        }.start()
    }
}
