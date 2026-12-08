package com.stillfocus.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Payload describing a completed focus session ready for plain-text or image sharing.
 */
data class SessionSharePayload(
    val subject: String,
    val minutes: Int,
    val plantName: String,
    val streakDays: Int = 0,
    val appName: String = "MindWillow",
    val footerLine: String = "Your garden only grows when you do."
)

/**
 * Formats and dispatches local share intents for completed focus sessions.
 */
object SessionShareCard {
    fun buildText(payload: SessionSharePayload): String {
        val focusName = payload.subject.ifBlank { "focus" }
        val streak = if (payload.streakDays > 1) " ${payload.streakDays}-day streak." else ""
        return "I just finished ${payload.minutes} minutes of $focusName and grew a ${payload.plantName} in ${payload.appName}.$streak\n\n${payload.footerLine}"
    }

    fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        payload: SessionSharePayload,
        chooserTitle: String = "Share your focus"
    ) {
        val uri = writeBitmapToCache(context, bitmap)
        shareUri(context, uri, buildText(payload), chooserTitle)
    }

    fun shareTextOnly(
        context: Context,
        payload: SessionSharePayload,
        chooserTitle: String = "Share your focus"
    ) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, buildText(payload))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(intent, chooserTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    private fun writeBitmapToCache(context: Context, bitmap: Bitmap): Uri {
        val dir = File(context.cacheDir, "share").apply {
            if (!exists()) mkdirs()
        }
        val file = File(dir, "mindwillow_session_${System.currentTimeMillis()}.png")
        file.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun shareUri(
        context: Context,
        uri: Uri,
        text: String,
        chooserTitle: String
    ) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(intent, chooserTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}
