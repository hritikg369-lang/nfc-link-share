package com.nfclinkshare

import android.content.Context

/** Saves the link and the on/off switch so the NFC service can read them even when the app is closed. */
object LinkStore {
    private const val PREFS = "nfc_link_prefs"
    private const val KEY_LINK = "link"
    private const val KEY_ENABLED = "enabled"

    fun getLink(ctx: Context): String? =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LINK, null)

    fun saveLink(ctx: Context, link: String) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LINK, link).apply()

    fun isEnabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, true)

    fun setEnabled(ctx: Context, enabled: Boolean) =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, enabled).apply()
}
