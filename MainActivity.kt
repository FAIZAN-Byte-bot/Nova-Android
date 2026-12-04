package com.faizan.nova

import android.Manifest
import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var status: TextView
    private var torchOn = false
    private val speechRequest = 41
    private val adminRequest = 42
    private val audioRequest = 43

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 36, 28, 36)
            setBackgroundColor(0xFF090B18.toInt())
        }
        val title = TextView(this).apply {
            text = "N O V A"
            textSize = 34f
            setTextColor(0xFFB9A5FF.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "YOUR PERSONAL VOICE ASSISTANT"
            textSize = 12f
            setTextColor(0xFF9CA3C7.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "Hi! I'm NOVA. Tap the mic and give me a command."
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 32, 8, 32)
        }
        root.addView(title, match())
        root.addView(subtitle, match())
        root.addView(status, match())
        addButton(root, "🎙  SPEAK TO NOVA") { listen() }
        addButton(root, "OPEN YOUTUBE") { openApp("com.google.android.youtube") }
        addButton(root, "OPEN WHATSAPP") { openApp("com.whatsapp") }
        addButton(root, "OPEN CHROME") { openApp("com.android.chrome") }
        addButton(root, "OPEN SETTINGS") { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
        addButton(root, "TURN FLASHLIGHT ON / OFF") { toggleTorch() }
        addButton(root, "SET UP PHONE LOCK") { requestAdmin() }
        addButton(root, "LOCK PHONE NOW") { lockPhone() }
        addButton(root, "CALL A NUMBER") { dialNumber() }
        setContentView(root)
    }

    private fun match() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun addButton(root: LinearLayout, label: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF30245F.toInt())
            setOnClickListener { action() }
        }
        val params = match().apply { setMargins(0, 7, 0, 7) }
        root.addView(button, params)
    }

    private fun listen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), audioRequest)
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a NOVA command")
        }
        try { startActivityForResult(intent, speechRequest) }
        catch (_: Exception) { status.text = "Speech recognition is not available on this phone." }
    }

    @Deprecated("Deprecated by Android, kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == speechRequest && resultCode == RESULT_OK) {
            val words = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            status.text = "You said: $words"
            handleCommand(words.lowercase(Locale.getDefault()))
        }
    }

    private fun handleCommand(command: String) {
        when {
            "lock" in command || "phone lock" in command || "mobile lock" in command -> lockPhone()
            "youtube" in command -> openApp("com.google.android.youtube")
            "whatsapp" in command -> openApp("com.whatsapp")
            "chrome" in command || "browser" in command -> openApp("com.android.chrome")
            "settings" in command -> startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
            "flash" in command || "torch" in command || "flashlight" in command -> toggleTorch()
            "call" in command || "phone" in command -> dialNumber()
            else -> status.text = "I heard: $command\nTry: open YouTube, WhatsApp, Chrome, Settings, lock phone, flashlight, or call."
        }
    }

    private fun openApp(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) startActivity(launch) else toast("App not found")
    }

    private fun requestAdmin() {
        val component = ComponentName(this, NovaAdminReceiver::class.java)
        val policy = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (policy.isAdminActive(component)) toast("Phone lock permission is already enabled")
        else startActivityForResult(Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Allow NOVA to lock this phone when you ask.")
        }, adminRequest)
    }

    private fun lockPhone() {
        val component = ComponentName(this, NovaAdminReceiver::class.java)
        val policy = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (policy.isAdminActive(component)) policy.lockNow()
        else { toast("First tap SET UP PHONE LOCK and enable permission"); requestAdmin() }
    }

    private fun toggleTorch() {
        try {
            val camera = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val id = camera.cameraIdList.firstOrNull { camera.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
            if (id == null) { toast("Flashlight not available"); return }
            torchOn = !torchOn
            camera.setTorchMode(id, torchOn)
            status.text = if (torchOn) "Flashlight is ON" else "Flashlight is OFF"
        } catch (_: Exception) { toast("Could not control flashlight") }
    }

    private fun dialNumber() {
        val input = android.widget.EditText(this).apply { hint = "Enter phone number"; inputType = android.text.InputType.TYPE_CLASS_PHONE }
        android.app.AlertDialog.Builder(this).setTitle("Call someone")
            .setView(input).setNegativeButton("Cancel", null)
            .setPositiveButton("Open dialer") { _, _ ->
                val number = input.text.toString().trim()
                if (number.isNotEmpty()) startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:$number")))
            }.show()
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
}
