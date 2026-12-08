package com.nfclinkshare

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.os.Bundle
import android.provider.Settings
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var nfcStatus: TextView
    private lateinit var setupPanel: LinearLayout
    private lateinit var linkInput: EditText
    private lateinit var saveButton: Button
    private lateinit var savedLinkText: TextView
    private lateinit var sharingSwitch: Switch
    private lateinit var openSettingsButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        nfcStatus = findViewById(R.id.nfcStatus)
        setupPanel = findViewById(R.id.setupPanel)
        linkInput = findViewById(R.id.linkInput)
        saveButton = findViewById(R.id.saveButton)
        savedLinkText = findViewById(R.id.savedLinkText)
        sharingSwitch = findViewById(R.id.sharingSwitch)
        openSettingsButton = findViewById(R.id.openSettingsButton)

        LinkStore.getLink(this)?.let { linkInput.setText(it) }

        saveButton.setOnClickListener { saveLink() }
        openSettingsButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
        }
        sharingSwitch.setOnCheckedChangeListener { _, checked ->
            LinkStore.setEnabled(this, checked)
            refreshSavedLink()
        }
    }

    override fun onResume() {
        super.onResume()
        checkNfc()   // re-check every time, e.g. after the user comes back from NFC settings
    }

    /** Step 1: does this phone have NFC, is it on, and can it act as a tag (HCE)? */
    private fun checkNfc() {
        val adapter = NfcAdapter.getDefaultAdapter(this)
        val hasHce = packageManager.hasSystemFeature(PackageManager.FEATURE_NFC_HOST_CARD_EMULATION)

        when {
            adapter == null -> {
                showStatus("❌ This phone does not have NFC.\nThe app can't share links by tap on this device.", ok = false)
                setupPanel.visibility = View.GONE
                openSettingsButton.visibility = View.GONE
            }
            !hasHce -> {
                showStatus("⚠️ This phone has NFC, but it can't act as an NFC tag (no Host Card Emulation support).", ok = false)
                setupPanel.visibility = View.GONE
                openSettingsButton.visibility = View.GONE
            }
            !adapter.isEnabled -> {
                showStatus("⚠️ NFC is turned OFF. Turn it on to continue.", ok = false)
                setupPanel.visibility = View.GONE
                openSettingsButton.visibility = View.VISIBLE
                if (!isFinishing) {
                    AlertDialog.Builder(this)
                        .setTitle("Turn on NFC")
                        .setMessage("NFC is off. Open settings to switch it on?")
                        .setPositiveButton("Open settings") { _, _ ->
                            startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            else -> {
                showStatus("✅ NFC is available and ON.", ok = true)
                setupPanel.visibility = View.VISIBLE
                openSettingsButton.visibility = View.GONE
                sharingSwitch.isChecked = LinkStore.isEnabled(this)
                refreshSavedLink()
            }
        }
    }

    /** Step 2: take the link, validate it and save it. */
    private fun saveLink() {
        var link = linkInput.text.toString().trim()
        if (link.isEmpty()) {
            linkInput.error = "Enter a link"
            return
        }
        if (!link.startsWith("http://", true) && !link.startsWith("https://", true)) {
            link = "https://$link"
        }
        if (!Patterns.WEB_URL.matcher(link).matches()) {
            linkInput.error = "That doesn't look like a valid link"
            return
        }
        LinkStore.saveLink(this, link)
        linkInput.setText(link)
        Toast.makeText(this, "Link saved! Tap your phone to another phone to share it.", Toast.LENGTH_LONG).show()
        refreshSavedLink()
    }

    private fun refreshSavedLink() {
        val link = LinkStore.getLink(this)
        savedLinkText.text = when {
            link == null -> "No link saved yet."
            !LinkStore.isEnabled(this) -> "Saved: $link\n\n⏸ Sharing is paused."
            else -> "Saved: $link\n\n📲 Ready! Unlock this phone's screen and hold its back against the back of another phone. The link opens on that phone."
        }
    }

    private fun showStatus(text: String, ok: Boolean) {
        nfcStatus.text = text
        nfcStatus.setBackgroundColor(if (ok) 0xFFE6F4EA.toInt() else 0xFFFDECEA.toInt())
    }
}
