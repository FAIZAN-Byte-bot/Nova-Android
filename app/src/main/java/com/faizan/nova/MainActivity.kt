package com.faizan.nova

import android.app.Activity
import android.os.Bundle
import android.speech.RecognizerIntent
import android.content.Intent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(32, 60, 32, 32)

        status = TextView(this)
        status.text = "NOVA is ready!"
        status.textSize = 24f
        layout.addView(status)

        val button = Button(this)
        button.text = "Talk to NOVA"
        layout.addView(button)

        button.setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            try {
                startActivityForResult(intent, 1)
            } catch (e: Exception) {
                Toast.makeText(this, "Speech recognition unavailable", Toast.LENGTH_SHORT).show()
            }
        }

        setContentView(layout)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 1 && resultCode == RESULT_OK) {
            val words = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            status.text = words?.firstOrNull() ?: "I didn't hear that."
        }
    }
}
