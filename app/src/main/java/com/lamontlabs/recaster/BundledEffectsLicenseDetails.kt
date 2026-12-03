package com.lamontlabs.recaster

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun BundledEffectLicenseDetails() {
    val context = LocalContext.current
    var showLicense by remember { mutableStateOf(false) }
    TextButton(onClick = { showLicense = true }) {
        Text("View community effect license")
    }

    if (showLicense) {
        val license = remember {
            context.assets.open("effects/LICENSE.txt")
                .bufferedReader()
                .use { it.readText() }
        }
        AlertDialog(
            onDismissRequest = { showLicense = false },
            title = { Text("Bundled wand-light effects") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text("Source: eigger/hass-magic-caster-wand, pinned to commit 1f3166fa19cbf79fbe7dbd2316fe0637bc927a44.")
                    Text("Community-created light patterns only. Haptic commands are not included or sent. Hardware behavior has not been physically verified.")
                    Text(license)
                }
            },
            confirmButton = {
                TextButton(onClick = { showLicense = false }) { Text("Done") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showLicense = false
                        runCatching {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/eigger/hass-magic-caster-wand")
                                )
                            )
                        }
                    }
                ) { Text("Open source") }
            }
        )
    }
}
