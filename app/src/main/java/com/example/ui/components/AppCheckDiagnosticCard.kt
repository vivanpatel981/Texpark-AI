package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.firebase.AppCheckDiagnosticStatus
import com.example.firebase.probeAppCheckStatus
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SuccessMint
import com.example.ui.theme.WarningAmber

@Composable
fun AppCheckDiagnosticCard(
    highlightedAsError: Boolean = false,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var refreshNonce by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf<AppCheckDiagnosticStatus?>(null) }
    var probing by remember { mutableStateOf(false) }

    LaunchedEffect(refreshNonce) {
        probing = true
        status = probeAppCheckStatus(context, forceRefresh = refreshNonce > 0)
        probing = false
    }

    val current = status
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlightedAsError) {
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (current?.tokenValid == true && !highlightedAsError) {
                            Icons.Rounded.CheckCircle
                        } else if (highlightedAsError) {
                            Icons.Rounded.Warning
                        } else {
                            Icons.Rounded.Shield
                        },
                        contentDescription = "App Check Status",
                        tint = if (highlightedAsError) WarningAmber else MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = if (highlightedAsError) {
                                "Fix Physical Device App Check Token"
                            } else {
                                "Firebase App Check & Device Status"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = current?.providerMode ?: "Checking App Check...",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { refreshNonce++ },
                    enabled = !probing,
                    modifier = Modifier.testTag("app_check_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh App Check Status")
                }
            }

            if (current != null) {
                Text(
                    text = current.statusMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (current.tokenValid && !highlightedAsError) SuccessMint else MaterialTheme.colorScheme.onSurface
                )

                val uuid = current.debugTokenUuid
                if (current.isDebugBuild && !uuid.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Device Debug Token UUID",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = uuid,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "On sideloaded debug APKs outside AI Studio's emulator, Firebase rejects unregistered device UUIDs with 'firebase app check token is invalid'. Copy this UUID and add it in Firebase Console -> App Check -> Apps -> ${current.packageName} -> Manage debug tokens.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(uuid))
                            onShowToast("Copied device debug token")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("copy_appcheck_debug_token_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Copy Device Debug Token")
                    }
                } else if (!current.isDebugBuild) {
                    Text(
                        text = "Release builds attest via reCAPTCHA Enterprise / Google Play distribution for ${current.packageName}.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
