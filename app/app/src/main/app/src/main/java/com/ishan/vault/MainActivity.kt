package com.ishan.vault

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val client = OkHttpClient()
    private val executor = Executors.newSingleThreadExecutor()

    private val defaultToken = "9129973113:AAFqT8zZ_t7x5XhM29VkN8KIWh33X-8mbnI"
    private val defaultChannel = "-1005893681949"

    private lateinit var tokenInput: EditText
    private lateinit var channelInput: EditText
    private lateinit var statusText: TextView

    private val pickRequestCode = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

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
            hint = "Bot Token"
            setText(defaultToken)
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF888888.toInt())
        }

        channelInput = EditText(this).apply {
            hint = "Channel ID"
            setText(defaultChannel)
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF888888.toInt())
        }

        val pickBtn = Button(this).apply {
            text = "Pick & Upload File"
            setBackgroundColor(0xFFB71C1C.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            setOnClickListener {
                try {
                    val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                        type = "*/*"
                        addCategory(Intent.CATEGORY_OPENABLE)
                    }
                    startActivityForResult(intent, pickRequestCode)
                } catch (e: Exception) {
                    statusText.text = "Picker error: ${e.message}"
                }
            }
        }

        statusText = TextView(this).apply {
            text = "Ready (Zero-Setup)"
            setTextColor(0xFFCCCCCC.toInt())
            setPadding(0, 24, 0, 0)
        }

        root.addView(title)
        root.addView(tokenInput)
        root.addView(channelInput)
        root.addView(pickBtn)
        root.addView(statusText)
        setContentView(root)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickRequestCode && resultCode == RESULT_OK) {
            val uri: Uri? = data?.data
            if (uri != null) uploadUri(uri)
        }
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
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: run {
                    runOnUiThread { statusText.text = "File read failed!" }
                    return@execute
                }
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
                val code = response.code
                response.close()

                runOnUiThread {
                    statusText.text = if (ok) "Uploaded: $fileName" else "Upload failed! (HTTP $code)"
                }
            } catch (e: Exception) {
                runOnUiThread { statusText.text = "Error: ${e.message}" }
            }
        }
    }
}
