
package com.example.myanmarrecap

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.*
import android.view.ViewGroup
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : Activity() {
    private var videoUri: Uri? = null
    private lateinit var status: TextView
    private lateinit var backend: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        layout.addView(TextView(this).apply {
            text = "Myanmar Movie Recap"
            textSize = 24f
        })

        backend = EditText(this).apply {
            hint = "HTTPS Backend URL"
        }
        layout.addView(backend)

        layout.addView(Button(this).apply {
            text = "ဗီဒီယိုရွေးရန်"
            setOnClickListener {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
                i.type = "video/*"
                i.addCategory(Intent.CATEGORY_OPENABLE)
                startActivityForResult(i, 10)
            }
        })

        layout.addView(Button(this).apply {
            text = "Upload လုပ်ရန်"
            setOnClickListener { uploadVideo() }
        })

        status = TextView(this)
        layout.addView(status)
        setContentView(layout)
    }

    @Deprecated("Deprecated")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 10 && resultCode == RESULT_OK) {
            videoUri = data?.data
            status.text = "ဗီဒီယိုရွေးပြီးပါပြီ။"
        }
    }

    private fun uploadVideo() {
        val uri = videoUri
        val endpoint = backend.text.toString().trim()

        if (uri == null || !endpoint.startsWith("https://")) {
            status.text = "Video နှင့် HTTPS URL ထည့်ပါ။"
            return
        }

        status.text = "Upload လုပ်နေပါတယ်..."

        thread {
            try {
                val boundary = "----RecapBoundary123"
                val conn = URL(endpoint).openConnection()
                    as HttpURLConnection

                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty(
                    "Content-Type",
                    "multipart/form-data; boundary=$boundary"
                )

                conn.outputStream.use { out ->
                    out.write(
                        "--$boundary\r\nContent-Disposition: form-data; name=\"video\"; filename=\"movie.mp4\"\r\nContent-Type: video/mp4\r\n\r\n"
                            .toByteArray()
                    )
                    contentResolver.openInputStream(uri)?.use {
                        it.copyTo(out)
                    }
                    out.write("\r\n--$boundary--\r\n".toByteArray())
                }

                val code = conn.responseCode
                runOnUiThread {
                    status.text = "Server response: $code"
                }
                conn.disconnect()

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Error: ${e.message}"
                }
            }
        }
    }
}
