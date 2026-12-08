package com.tehnalog.app.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri

object ShareUtils {

    fun copyToClipboard(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Izveštaj", text))
    }

    fun shareText(context: Context, text: String, subject: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        return context.safeStart(Intent.createChooser(intent, "Podeli izveštaj"))
    }

    fun shareWithPhotos(context: Context, text: String, subject: String, uris: List<Uri>): Boolean {
        if (uris.isEmpty()) return shareText(context, text, subject)
        val clip = ClipData.newRawUri("", uris.first())
        uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/jpeg"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return context.safeStart(Intent.createChooser(intent, "Podeli izveštaj sa slikama"))
    }

    fun shareImage(context: Context, uri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return context.safeStart(Intent.createChooser(intent, "Podeli fotografiju"))
    }

    /** Otvara aplikaciju za pozive sa upisanim brojem (ne zahtijeva dozvolu). */
    fun dial(context: Context, phone: String): Boolean {
        val clean = phone.filter { it.isDigit() || it == '+' }
        return context.safeStart(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
    }

    /** Otvara adresu u Google Maps / bilo kojoj aplikaciji za mape. */
    fun openMap(context: Context, address: String): Boolean =
        context.safeStart(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(address))))

    private fun Context.safeStart(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
