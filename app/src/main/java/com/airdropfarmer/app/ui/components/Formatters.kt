package com.airdropfarmer.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.airdropfarmer.app.data.local.CurrencyOption
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val dateTimeFormatter = SimpleDateFormat("dd MMM, HH:mm", Locale.US)

    fun money(amountUsd: Double, currency: CurrencyOption, showSign: Boolean = false): String {
        val converted = amountUsd * currency.rateFromUsd
        val absValue = abs(converted)
        val formattedNumber = if (currency == CurrencyOption.IDR) {
            NumberFormat.getNumberInstance(Locale.US).apply {
                maximumFractionDigits = 0
                minimumFractionDigits = 0
            }.format(absValue)
        } else {
            NumberFormat.getNumberInstance(Locale.US).apply {
                maximumFractionDigits = 2
                minimumFractionDigits = 2
            }.format(absValue)
        }
        val sign = when {
            converted < -0.0001 -> "-"
            showSign && converted > 0.0001 -> "+"
            else -> ""
        }
        return "$sign${currency.symbol}$formattedNumber"
    }

    fun shortDate(millis: Long?): String {
        if (millis == null || millis <= 0L) return "No deadline"
        return dateFormatter.format(Date(millis))
    }

    fun dateTime(millis: Long?): String {
        if (millis == null || millis <= 0L) return "Never"
        return dateTimeFormatter.format(Date(millis))
    }

    fun daysRemaining(millis: Long?): String {
        if (millis == null || millis <= 0L) return "TBD"
        val diffDays = ((millis - System.currentTimeMillis()) / 86_400_000L).toInt()
        return when {
            diffDays < 0 -> "Ended"
            diffDays == 0 -> "Today"
            diffDays == 1 -> "1d left"
            else -> "${diffDays}d left"
        }
    }

    fun openExternalUrl(context: Context, rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            Toast.makeText(context, "No URL configured for this item.", Toast.LENGTH_SHORT).show()
            return
        }
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, "Unable to open link on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareJsonText(context: Context, jsonText: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_SUBJECT, "AI Airdrop Farmer Local Export")
                putExtra(Intent.EXTRA_TEXT, jsonText)
            }
            context.startActivity(Intent.createChooser(intent, "Export Local Data"))
        }.onFailure {
            Toast.makeText(context, "No share target available.", Toast.LENGTH_SHORT).show()
        }
    }
}
