package com.meridian.so2loader

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.File
import java.io.InputStreamReader

private const val GAME_PACKAGE = "com.axlebolt.standoff2"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var rootStatus by remember { mutableStateOf("CHECK_PENDING") }
            var exploitCmd by remember { mutableStateOf("/data/local/tmp/temp_root_trigger") }
            var payloadCmd by remember { mutableStateOf("/data/local/tmp/so2_daemon --attach com.axlebolt.standoff2") }
            var logLine by remember { mutableStateOf("READY") }
            var hasOverlayPerm by remember { mutableStateOf(Settings.canDrawOverlays(this)) }

            LaunchedEffect(Unit) {
                hasOverlayPerm = Settings.canDrawOverlays(this@MainActivity)
                rootStatus = if (checkRootAvailable()) "ROOT_OK" else "NO_ROOT"
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0B0E14))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "MORN // SO2 ANDROID LOADER",
                    color = Color(0xFF4CC9F0),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Text(
                    text = "ROOT: $rootStatus | OVERLAY: ${if (hasOverlayPerm) "GRANTED" else "MISSING"}",
                    color = if (rootStatus == "ROOT_OK" && hasOverlayPerm) Color(0xFF52B788) else Color(0xFFF4A261),
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace
                )

                if (!hasOverlayPerm) {
                    Button(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                            startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("GRANT OVERLAY PERMISSION")
                    }
                }

                OutlinedTextField(
                    value = exploitCmd,
                    onValueChange = { exploitCmd = it },
                    label = { Text("Temp Root / Exploit Binary Path") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = payloadCmd,
                    onValueChange = { payloadCmd = it },
                    label = { Text("Injector / Daemon Command") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            val res = runTempRootSequence(exploitCmd.trim(), payloadCmd.trim())
                            rootStatus = if (checkRootAvailable()) "ROOT_OK" else "NO_ROOT"
                            logLine = res.take(180)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("EXEC ROOT")
                    }

                    Button(
                        onClick = {
                            hasOverlayPerm = Settings.canDrawOverlays(this@MainActivity)
                            if (!hasOverlayPerm) {
                                logLine = "ERR: SYSTEM_ALERT_WINDOW not granted"
                                return@Button
                            }
                            startService(Intent(this@MainActivity, OverlayService::class.java))
                            val launched = launchGame(this@MainActivity, GAME_PACKAGE)
                            logLine = if (launched) "LAUNCHED $GAME_PACKAGE + OVERLAY" else "ERR: PACKAGE NOT FOUND"
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("START SO2")
                    }
                }

                Surface(
                    color = Color(0xFF141A24),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "> $logLine",
                        color = Color(0xFFE0E1DD),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}

private fun checkRootAvailable(): Boolean {
    val paths = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/data/local/bin/su",
        "/data/local/xbin/su",
        "/data/local/su",
        "/su/bin/su"
    )
    if (paths.any { File(it).exists() }) {
        val out = execShell("su -c id", useSu = false)
        if (out.contains("uid=0")) return true
    }
    val idOut = execShell("id", useSu = false)
    return idOut.contains("uid=0")
}

private fun runTempRootSequence(exploitPath: String, daemonCmd: String): String {
    val sb = StringBuilder()
    if (exploitPath.isNotEmpty() && File(exploitPath).exists()) {
        sb.append(execShell("chmod 0755 \"$exploitPath\" && \"$exploitPath\"", useSu = false)).append(" | ")
    }
    if (daemonCmd.isNotEmpty()) {
        sb.append(execShell(daemonCmd, useSu = checkRootAvailable()))
    }
    return sb.toString().ifBlank { "DONE" }
}

private fun execShell(command: String, useSu: Boolean): String {
    return try {
        val process = if (useSu) {
            Runtime.getRuntime().exec("su")
        } else {
            Runtime.getRuntime().exec(arrayOf("/system/bin/sh", "-c", command))
        }
        if (useSu) {
            DataOutputStream(process.outputStream).use { os ->
                os.writeBytes("$command\nexit\n")
                os.flush()
            }
        }
        val reader = BufferedReader(InputStreamReader(process.inputStream))
        val errReader = BufferedReader(InputStreamReader(process.errorStream))
        val output = reader.readText().trim()
        val err = errReader.readText().trim()
        process.waitFor()
        if (output.isNotEmpty()) output else err
    } catch (e: Exception) {
        "EXC: ${e.message}"
    }
}

private fun launchGame(context: Context, packageName: String): Boolean {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
    return true
}
