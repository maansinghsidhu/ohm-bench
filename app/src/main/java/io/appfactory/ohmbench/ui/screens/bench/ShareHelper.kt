package io.appfactory.ohmbench.ui.screens.bench

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import io.appfactory.ohmbench.BuildConfig
import io.appfactory.ohmbench.R
import java.io.File

internal object ShareHelper {
    fun shareExportFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
    ) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
            val intent =
                Intent(Intent.ACTION_SEND).apply {
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            val chooser =
                Intent.createChooser(intent, chooserTitle).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(chooser)
        }
    }

    fun shareAppText(context: Context, isFoss: Boolean) {
        val urlRes = if (isFoss) R.string.github_repo_url else R.string.play_store_url
        val link = context.getString(urlRes)
        val text =
            "Check out OhmBench — offline resistor & SMD decoder, Ohm's law, 555 timer & PCB workbench: $link"
        runCatching {
            val intent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
            val chooser =
                Intent.createChooser(intent, "Share OhmBench").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(chooser)
        }
    }

    fun openExternalUrl(context: Context, url: String) {
        runCatching {
            val intent =
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
        }
    }

    fun sendFeedbackEmail(context: Context, versionName: String, channel: String) {
        val email = context.getString(R.string.support_email)
        val subject = Uri.encode("OhmBench Feedback (v$versionName - $channel)")
        val uri = Uri.parse("mailto:$email?subject=$subject")
        runCatching {
            val intent =
                Intent(Intent.ACTION_SENDTO, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            context.startActivity(intent)
        }
    }
}
