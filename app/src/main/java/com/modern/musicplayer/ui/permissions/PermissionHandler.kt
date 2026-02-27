package com.example.musicplayer.ui.permissions

import android.Manifest
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.musicplayer.ui.theme.Accent
import com.example.musicplayer.ui.theme.OnBackground
import com.example.musicplayer.ui.theme.OnBackgroundSecondary
import com.example.musicplayer.ui.theme.Surface
import com.google.accompanist.permissions.*

/**
 * Handles runtime permission requests for the app.
 *
 * Currently managed:
 * • POST_NOTIFICATIONS  (API 33+) — required for media notification controls
 * • READ_MEDIA_AUDIO    (API 33+) / READ_EXTERNAL_STORAGE (≤ API 32) — local files
 *
 * Uses [rememberPermissionState] from Accompanist so the rationale dialog is
 * shown exactly once before forwarding to the system dialog.
 *
 * @param onAllGranted  Called when all required permissions are in place.
 *                      Safe to call multiple times (idempotent).
 */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun RequestRequiredPermissions(
    onAllGranted: @Composable () -> Unit
) {
    // Collect all permissions this app needs at runtime
    val permissions = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
            add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    val multiplePermissionsState = rememberMultiplePermissionsState(permissions)

    when {
        multiplePermissionsState.allPermissionsGranted -> {
            onAllGranted()
        }

        multiplePermissionsState.shouldShowRationale -> {
            PermissionRationaleDialog(
                deniedPermissions = multiplePermissionsState.revokedPermissions,
                onRequestAgain = multiplePermissionsState::launchMultiplePermissionRequest
            )
        }

        else -> {
            // First launch: request immediately
            LaunchedEffect(Unit) {
                multiplePermissionsState.launchMultiplePermissionRequest()
            }
            // Show content while waiting (notification permission is non-blocking)
            onAllGranted()
        }
    }
}

// ── Rationale Dialog ──────────────────────────────────────────────────────────

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun PermissionRationaleDialog(
    deniedPermissions: List<PermissionState>,
    onRequestAgain: () -> Unit
) {
    val notifDenied = deniedPermissions.any {
        it.permission == Manifest.permission.POST_NOTIFICATIONS
    }

    AlertDialog(
        onDismissRequest = { /* non-dismissable — permissions are important */ },
        containerColor = Surface,
        icon = {
            Icon(
                Icons.Rounded.Notifications,
                null,
                tint = Accent,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                "Permissions needed",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OnBackground
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (notifDenied) {
                    Text(
                        "• Notifications — required to show media controls on the lock screen and in the status bar while music is playing.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnBackgroundSecondary,
                        textAlign = TextAlign.Start
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    "• Storage — required to cache downloaded songs for offline playback.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnBackgroundSecondary,
                    textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "These permissions are used only for music playback. No data is shared externally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnBackgroundSecondary.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onRequestAgain,
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) {
                Text("Grant permissions", color = OnBackground)
            }
        },
        dismissButton = {
            TextButton(onClick = onRequestAgain) {
                Text("Not now", color = OnBackgroundSecondary)
            }
        }
    )
}
