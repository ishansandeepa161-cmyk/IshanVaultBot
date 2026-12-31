package com.ishan.vault

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val client = OkHttpClient()
    private val executor = Executors.newSingleThreadExecutor()

    private lateinit var tokenInput: EditText
    private lateinit var channelInput: EditText
    private lateinit var statusText: TextView

    private val pickFile = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) uploadUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("vault_cfg", Context.MODE_PRIVATE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
            setBackgroundColor(0xFF0D0D0D.toInt())
        }

        val title = TextView(this).apply {
            text = "ISHAN VAULT (CLOUD)"
            textSize = 22f
            setTextColor(0xFFFF2A2A.toInt())
        }

        tokenInput = EditText(this).apply {
            hint = "Bot Token (123:ABC...)"
            setText(prefs.getString("token", "") ?: "")
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF888888.toInt())
        }

        channelInput = EditText(this).apply {
            hint = "Channel ID (-100...)"
            setText(prefs.getString("channel", "") ?: "")
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF888888.toInt())
        }

        val saveBtn = Button(this).apply {
            text = "Save Config (One Time)"
            setBackgroundColor(0xFF222222.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setOnClickListener {
                prefs.edit()
                    .putString("token", tokenInput.text.toString().trim())
                    .putString("channel", channelInput.text.toString().trim())
                    .apply()
                statusText.text = "Saved!"
            }
        }

        val pickBtn = Button(this).apply {
            text = "Pick & Upload File"
            setBackgroundColor(0xFFB71C1C.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setOnClickListener { pickFile.launch("*/*") }
        }

        statusText = TextView(this).apply {
            text = "Ready"
            setTextColor(0xFFCCCCCC.toInt())
            setPadding(0, 24, 0, 0)
        }

        root.addView(title)
        root.addView(tokenInput)
        root.addView(channelInput)
        root.addView(saveBtn)
        root.addView(pickBtn)
        root.addView(statusText)
        setContentView(root)
    }

    private fun uploadUri(uri: Uri) {
        val token = tokenInput.text.toString().trim()
        val chatId = channelInput.text.toString().trim()
        if (token.isEmpty() || chatId.isEmpty()) {
            statusText.text = "Token & Channel ID danna!"
            return
        }

        statusText.text = "Uploading..."
        executor.execute {
            try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@execute
                val fileName = uri.lastPathSegment?.replace("/", "_") ?: "file.bin"
                val reqBody = bytes.toRequestBody("application/octet-stream".toMediaTypeOrNull())

                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("chat_id", chatId)
                    .addFormDataPart("document", fileName, reqBody)
                    .build()

                val request = Request.Builder()
                    .url("https://api.telegram.org/bot$token/sendDocument")
                    .post(multipart)
                    .build()

                val response = client.newCall(request).execute()
                val ok = response.isSuccessful
                response.close()

                runOnUiThread {
                    statusText.text = if (ok) "Uploaded: $fileName" else "Upload failed!"
                }
            } catch (e: Exception) {
                runOnUiThread { statusText.text = "Error: ${e.message}" }
            }
        }
    }
}
