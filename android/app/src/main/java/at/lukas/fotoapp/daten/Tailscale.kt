package at.lukas.fotoapp.daten

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Öffnet die Tailscale-App, oder den Play Store, wenn sie fehlt. */
object Tailscale {
    private const val PAKET = "com.tailscale.ipn"

    fun oeffnen(context: Context) {
        val start = context.packageManager.getLaunchIntentForPackage(PAKET)
        val intent = start ?: Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PAKET"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PAKET"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
