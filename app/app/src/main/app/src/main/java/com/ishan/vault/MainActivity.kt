package com.ishan.vault

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val defaultToken = "9129973113:AAFqT8zZ_t7x5XhM29VkN8KIWh33X-8mbnI"
    private val defaultChannel = "-1005893681949"

    private val pickRequestCode = 1001
    private var executor: java.util.concurrent.ExecutorService? = null
    private var client: OkHttpClient? = null

    private var tokenInput: EditText? = null
    private var channelInput: EditText? = null
    private var statusText: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            executor = Executors.newSingleThreadExecutor()
            client = OkHttpClient()

            val scroll = ScrollView(this).apply {
                setBackgroundColor(Color.parseColor("#0D0D0D"))
            }

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(40, 60, 40, 40)
            }

            val title = TextView(this).apply {
                text = "ISHAN VAULT"
                textSize = 22f
                setTextColor(Color.parseColor("#FF2A2A"))
            }

            val sub = TextView(this).apply {
                text = "Powered By Ishan sandeepa"
                textSize = 12f
                setTextColor(Color.parseColor("#999999"))
                setPadding(0, 4, 0, 24)
            }

            val tokenBox = EditText(this).apply {
                hint = "Bot Token"
                setText(defaultToken)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
            }
            tokenInput = tokenBox

            val channelBox = EditText(this).apply {
                hint = "Channel ID"
                setText(defaultChannel)
                setTextColor(Color.WHITE)
                setHintTextColor(Color.GRAY)
            }
            channelInput = channelBox

            val pickBtn = Button(this).apply {
                text = "Pick & Upload File"
                setBackgroundColor(Color.parseColor("#B71C1C"))
                setTextColor(Color.WHITE)
                setOnClickListener { openPicker() }
            }

            val status = TextView(this).apply {
                text = "Ready"
                setTextColor(Color.LTGRAY)
                setPadding(0, 24, 0, 0)
            }
            statusText = status

            root.addView(title)
            root.addView(sub)
            root.addView(tokenBox)
            root.addView(channelBox)
            root.addView(pickBtn)
            root.addView(status)

            scroll.addView(root)
            setContentView(scroll)
        } catch (t: Throwable) {
            showFallbackCrashScreen(t)
        }
    }

    private fun openPicker() {
        try {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
            }
            startActivityForResult(Intent.createChooser(intent, "Select File"), pickRequestCode)
        } catch (t: Throwable) {
            statusText?.text = "Picker error: ${t.message}"
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickRequestCode && resultCode == RESULT_OK) {
            val uri: Uri? = data?.data ?: return
            uploadUri(uri)
        }
    }

    private fun uploadUri(uri: Uri) {
        val token = tokenInput?.text?.toString()?.trim().orEmpty()
        val chatId = channelInput?.text?.toString()?.trim().orEmpty()
        if (token.isEmpty() || chatId.isEmpty()) {
            statusText?.text = "Token / Channel ID missing"
            return
        }

        statusText?.text = "Uploading..."
        executor?.execute {
            try {
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes == null) {
                    runOnUiThread { statusText?.text = "Cannot read file" }
                    return@execute
                }

                val fileName = uri.lastPathSegment?.replace("/", "_") ?: "vault_file.bin"
                val body = bytes.toRequestBody("application/octet-stream".toMediaTypeOrNull())
                val multipart = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("chat_id", chatId)
                    .addFormDataPart("document", fileName, body)
                    .build()

                val req = Request.Builder()
                    .url("https://api.telegram.org/bot$token/sendDocument")
                    .post(multipart)
                    .build()

                val res = (client ?: OkHttpClient()).newCall(req).execute()
                val ok = res.isSuccessful
                val code = res.code
                res.close()

                runOnUiThread {
                    statusText?.text = if (ok) "Uploaded: $fileName" else "Failed (HTTP $code)"
                }
            } catch (t: Throwable) {
                runOnUiThread { statusText?.text = "Error: ${t.message}" }
            }
        }
    }

    private fun showFallbackCrashScreen(t: Throwable) {
        val tv = TextView(this).apply {
            text = "Startup error:\n${t.javaClass.simpleName}: ${t.message}"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.BLACK)
            setPadding(32, 48, 32, 32)
        }
        setContentView(tv)
    }

    override fun onDestroy() {
        executor?.shutdownNow()
        super.onDestroy()
    }
}
