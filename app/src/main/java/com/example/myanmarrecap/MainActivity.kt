
package com.example.myanmarrecap

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.*
import java.net.HttpURLConnection
import java.net.URL
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private var videoUri: Uri? = null
    private var recapFile: File? = null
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
            setText("setText("setText("https://euro-responsible-villa-shares.trycloudflare.com/process")")")
        }
        layout.addView(backend)

        layout.addView(Button(this).apply {
            text = "ဗီဒီယိုရွေးရန်"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT)
                intent.type = "video/*"
                intent.addCategory(Intent.CATEGORY_OPENABLE)
                startActivityForResult(intent, 10)
            }
        })

        layout.addView(Button(this).apply {
            text = "Upload လုပ်ရန်"
            setOnClickListener {
                uploadVideo()
            }
        })

        status = TextView(this).apply {
            textSize = 16f
        }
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

        if (resultCode != RESULT_OK || data?.data == null) return

        if (requestCode == 10) {
            videoUri = data.data
            status.text = "ဗီဒီယိုရွေးပြီးပါပြီ"
        }

        if (requestCode == 20) {
            val saveUri = data.data ?: return
            val file = recapFile ?: return

            status.text = "ဖုန်းထဲ သိမ်းနေပါတယ်..."

            thread {
                try {
                    contentResolver.openOutputStream(saveUri)?.use { out ->
                        file.inputStream().use { input ->
                            input.copyTo(out)
                        }
                    } ?: throw IOException("ဖိုင်သိမ်းမရပါ")

                    runOnUiThread {
                        status.text = "Recap Video ကို ဖုန်းထဲ သိမ်းပြီးပါပြီ။"
                    }

                } catch (e: Exception) {
                    runOnUiThread {
                        status.text = "သိမ်းမရပါ: ${e.message}"
                    }
                }
            }
        }
    }

    private fun uploadVideo() {
        val uri = videoUri
        val endpoint = backend.text.toString().trim()

        if (uri == null) {
            status.text = "အရင်ဆုံး ဗီဒီယိုရွေးပါ"
            return
        }

        if (!endpoint.startsWith("https://")) {
            status.text = "HTTPS URL မှန်အောင်ထည့်ပါ"
            return
        }

        status.text = "Video Upload လုပ်နေပါတယ်။ ခဏစောင့်ပါ..."

        thread {
            var conn: HttpURLConnection? = null

            try {
                val boundary = "----RecapBoundary123"

                conn = URL(endpoint).openConnection()
                    as HttpURLConnection

                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.connectTimeout = 60000

                // Recap ကြာချိန်အတွက် အချိန်ကန့်သတ်မထားပါ
                conn.readTimeout = 0

                conn.setRequestProperty(
                    "Content-Type",
                    "multipart/form-data; boundary=$boundary"
                )

                conn.outputStream.use { out ->

                    out.write(
                        ("--$boundary\r\n" +
                        "Content-Disposition: form-data; name=\"video\"; filename=\"movie.mp4\"\r\n" +
                        "Content-Type: video/mp4\r\n\r\n")
                            .toByteArray()
                    )

                    val input = contentResolver.openInputStream(uri)
                        ?: throw IOException("Video ဖိုင်ဖတ်မရပါ")

                    input.use {
                        it.copyTo(out)
                    }

                    out.write(
                        "\r\n--$boundary--\r\n".toByteArray()
                    )
                }

                runOnUiThread {
                    status.text = "Video ရောက်ပါပြီ။ Recap ထုတ်နေပါတယ်။"
                }

                val code = conn.responseCode

                if (code !in 200..299) {
                    val error = conn.errorStream
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: "Server Error"

                    throw IOException("Server Error $code: $error")
                }

                val file = File(
                    cacheDir,
                    "Myanmar_Movie_Recap.mp4"
                )

                conn.inputStream.use { input ->
                    file.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                recapFile = file

                runOnUiThread {
                    status.text = "Recap ပြီးပါပြီ။ ဖုန်းထဲသိမ်းပါ။"

                    val intent = Intent(
                        Intent.ACTION_CREATE_DOCUMENT
                    ).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "video/mp4"
                        putExtra(
                            Intent.EXTRA_TITLE,
                            "Myanmar_Movie_Recap.mp4"
                        )
                    }

                    startActivityForResult(intent, 20)
                }

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Error: ${e.message}"
                }

            } finally {
                conn?.disconnect()
            }
        }
    }
}
