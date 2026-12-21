package com.airdropfarmer.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.analyst.ScamDetectionEngine
import com.airdropfarmer.app.scanner.engine.UrlValidator
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.MonoFontFamily

/**
 * Guards external browser opens: inspects the URL with ScamDetectionEngine.isSuspiciousUrl()
 * and UrlValidator.isSafePublicUrl(). Blocks unsafe schemes / local addresses outright,
 * warns clearly for HTTP/lookalike/shortener/punycode links, and never auto-signs or connects wallets.
 */
@Composable
fun SafeUrlWarningDialog(
    pendingUrl: String?,
    onDismiss: () -> Unit
) {
    val url = pendingUrl?.trim().orEmpty()
    if (url.isEmpty()) return

    val context = LocalContext.current
    val isPublicSafe = remember(url) { UrlValidator.isSafePublicUrl(url) }
    val warnings = remember(url) { ScamDetectionEngine.isSuspiciousUrl(url) }

    // If URL is public HTTPS with zero heuristic warnings, open directly (still not guaranteed safe).
    if (isPublicSafe && warnings.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = "External link reminder",
                    tint = AmberSignal
                )
            },
            title = { Text("Open External Link?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = url,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "No heuristic warnings matched, but zero warnings does NOT guarantee this site is safe. Never enter seed phrases, private keys, or approve unlimited token allowances.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        Formatters.openExternalUrl(context, url)
                        onDismiss()
                    },
                    modifier = Modifier.testTag("safe_url_open_btn")
                ) {
                    Text("Open in Browser")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Suspicious URL warning",
                tint = CoralRisk
            )
        },
        title = {
            Text(
                text = if (!isPublicSafe) "Blocked Unsafe Link" else "Suspicious Link Warning",
                color = CoralRisk,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = url,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                warnings.forEach { reason ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("•", color = CoralRisk, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Never share your seed phrase or private key, and verify domains independently via official project channels.",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberSignal
                )
            }
        },
        confirmButton = {
            if (isPublicSafe) {
                Button(
                    onClick = {
                        Formatters.openExternalUrl(context, url)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralRisk),
                    modifier = Modifier.testTag("suspicious_url_proceed_btn")
                ) {
                    Text("Open Anyway")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("safe_url_cancel_btn")
            ) {
                Text(if (!isPublicSafe) "Close" else "Stay Safe")
            }
        }
    )
}
