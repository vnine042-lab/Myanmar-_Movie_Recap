package com.example.myanmarrecap

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.ViewGroup
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : Activity() {

    private var videoUri: Uri? = null
    private lateinit var status: TextView

    private val serverUrl =
        "https://ate-orleans-things-heroes.trycloudflare.com/process"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(35, 50, 35, 35)
        }

        val title = TextView(this).apply {
            text = "မြန်မာ Movie Recap"
            textSize = 25f
        }

        val chooseButton = Button(this).apply {
            text = "ဗီဒီယိုရွေးရန်"
        }

        val uploadButton = Button(this).apply {
            text = "Upload လုပ်ရန်"
        }

        status = TextView(this).apply {
            text = "ဗီဒီယိုရွေးချယ်ပါ"
            textSize = 17f
        }

        layout.addView(title)
        layout.addView(chooseButton)
        layout.addView(uploadButton)
        layout.addView(status)

        setContentView(layout)

        chooseButton.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT)
            intent.type = "video/*"
            startActivityForResult(intent, 100)
        }

        uploadButton.setOnClickListener {
            val uri = videoUri
            if (uri == null) {
                status.text = "အရင်ဆုံး ဗီဒီယိုရွေးပါ"
            } else {
                uploadVideo(uri)
            }
        }
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 &&
            resultCode == RESULT_OK &&
            data?.data != null
        ) {
            videoUri = data.data
            status.text = "ဗီဒီယိုရွေးပြီးပါပြီ"
        }
    }

    private fun uploadVideo(uri: Uri) {
        status.text = "Upload လုပ်နေပါသည်..."

        Thread {
            try {
                val connection =
                    URL(serverUrl).openConnection() as HttpURLConnection

                val boundary = "----MovieRecapBoundary123"

                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.connectTimeout = 30000
                connection.readTimeout = 30000
                connection.setRequestProperty(
                    "Content-Type",
                    "multipart/form-data; boundary=$boundary"
                )

                val output = connection.outputStream
                val input = contentResolver.openInputStream(uri)

                if (input == null) {
                    throw Exception("Video ဖိုင်ဖတ်မရပါ")
                }

                output.write(
                    ("--$boundary\r\n" +
                    "Content-Disposition: form-data; name=\"video\"; filename=\"video.mp4\"\r\n" +
                    "Content-Type: application/octet-stream\r\n\r\n")
                        .toByteArray()
                )

                input.use { it.copyTo(output) }

                output.write("\r\n--$boundary--\r\n".toByteArray())
                output.flush()
                output.close()

                val responseCode = connection.responseCode

                val responseStream =
                    if (responseCode in 200..299)
                        connection.inputStream
                    else
                        connection.errorStream

                val response = responseStream?.bufferedReader()?.use {
                    it.readText()
                } ?: ""

                connection.disconnect()

                runOnUiThread {
                    status.text =
                        if (responseCode in 200..299)
                            "Upload အောင်မြင်ပါပြီ"
                        else
                            "Upload မအောင်မြင်ပါ: $responseCode"
                }

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Error: ${e.message}"
                }
            }
        }.start()
    }
}
