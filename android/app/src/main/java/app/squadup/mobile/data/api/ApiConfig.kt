package app.squadup.mobile.data.api

import android.os.Build
import app.squadup.mobile.BuildConfig

object ApiConfig {
    /**
     * The configured `squadupApiUrl`, or a sensible local default: the emulator reaches the host at 10.0.2.2,
     * while a USB-connected phone reaches it through `adb reverse tcp:4000 tcp:4000` on 127.0.0.1.
     */
    val baseUrl: String by lazy {
        BuildConfig.API_BASE_URL.ifBlank {
            if (isEmulator()) "http://10.0.2.2:4000/" else "http://127.0.0.1:4000/"
        }
    }

    val webSocketUrl: String
        get() = baseUrl.replaceFirst("http", "ws").trimEnd('/') + "/ws"

    private fun isEmulator(): Boolean =
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for x86") ||
            Build.MANUFACTURER.contains("Genymotion") ||
            (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic")) ||
            Build.PRODUCT == "google_sdk" ||
            Build.HARDWARE.contains("ranchu") ||
            Build.HARDWARE.contains("goldfish")
}
