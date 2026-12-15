package io.github.hotline404x.openaurum

import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

@Composable
internal fun rememberShizukuStatus(pt: Boolean): String {
    fun t(br: String, en: String) = if (pt) br else en
    var revision by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        revision++
        onPauseOrDispose { }
    }
    DisposableEffect(Unit) {
        val main = Handler(Looper.getMainLooper())
        val connected = Shizuku.OnBinderReceivedListener { revision++ }
        val disconnected = Shizuku.OnBinderDeadListener { revision++ }
        val permission = Shizuku.OnRequestPermissionResultListener { _, _ -> revision++ }
        Shizuku.addBinderReceivedListenerSticky(connected, main)
        Shizuku.addBinderDeadListener(disconnected, main)
        Shizuku.addRequestPermissionResultListener(permission, main)
        onDispose {
            Shizuku.removeBinderReceivedListener(connected)
            Shizuku.removeBinderDeadListener(disconnected)
            Shizuku.removeRequestPermissionResultListener(permission)
        }
    }
    val status by produceState(t("Verificando…", "Checking…"), revision, pt) {
        value = withContext(Dispatchers.IO) {
            try {
                if (!Shizuku.pingBinder()) t("Serviço indisponível", "Service unavailable")
                else {
                    val backend = when (Shizuku.getUid()) {
                        2000 -> "ADB / shell"
                        0 -> "root"
                        else -> t("Outro serviço", "Other service")
                    }
                    val access = if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED)
                        t("Permissão concedida", "Permission granted")
                    else t("Sem permissão para o app", "App permission not granted")
                    "$backend • $access"
                }
            } catch (_: Exception) {
                t("Serviço indisponível", "Service unavailable")
            }
        }
    }
    return status
}
