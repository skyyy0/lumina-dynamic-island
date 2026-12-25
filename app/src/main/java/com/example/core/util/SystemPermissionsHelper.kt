package com.example.core.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.core.model.SystemHealthStatus
import com.example.core.state.IslandRuntimeBus

data class OemGuide(
    val id: String,
    val brand: String,
    val uiName: String,
    val steps: List<String>,
    val componentTargets: List<Pair<String, String>> = emptyList()
)

object SystemPermissionsHelper {

    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        return enabledPackages.contains(context.packageName)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isPostNotificationsGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun readHealthStatus(context: Context): SystemHealthStatus {
        return SystemHealthStatus(
            canDrawOverlays = canDrawOverlays(context),
            notificationListenerEnabled = isNotificationListenerEnabled(context),
            ignoringBatteryOptimizations = isIgnoringBatteryOptimizations(context),
            postNotificationsGranted = isPostNotificationsGranted(context),
            serviceRunning = IslandRuntimeBus.isServiceRunning.value
        )
    }

    fun openOverlayPermissionSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(Settings.ACTION_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, intent) { openAppDetailsSettings(context) }
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, intent) { openAppDetailsSettings(context) }
    }

    @SuppressLint("BatteryLife")
    fun requestIgnoreBatteryOptimizations(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startSafely(context, direct) {
                openBatteryOptimizationList(context)
            }
        } else {
            openAppDetailsSettings(context)
        }
    }

    fun openBatteryOptimizationList(context: Context) {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startSafely(context, intent) { openAppDetailsSettings(context) }
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent)
    }

    fun openOemAutoStartOrDetails(context: Context, guide: OemGuide) {
        for ((pkg, cls) in guide.componentTargets) {
            val intent = Intent().apply {
                component = ComponentName(pkg, cls)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, intent)) return
        }
        openAppDetailsSettings(context)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun startSafely(context: Context, intent: Intent, fallback: (() -> Unit)? = null) {
        if (!tryStartActivity(context, intent)) {
            fallback?.invoke()
        }
    }

    fun detectedManufacturerId(): String {
        val m = Build.MANUFACTURER.lowercase()
        val brand = Build.BRAND.lowercase()
        val combined = "$m $brand"
        return when {
            "xiaomi" in combined || "redmi" in combined || "poco" in combined -> "xiaomi"
            "samsung" in combined -> "samsung"
            "oppo" in combined -> "oppo"
            "realme" in combined -> "realme"
            "oneplus" in combined -> "oneplus"
            "vivo" in combined || "iqoo" in combined -> "vivo"
            "huawei" in combined || "honor" in combined -> "huawei"
            else -> "stock"
        }
    }

    val oemGuides: List<OemGuide> = listOf(
        OemGuide(
            id = "xiaomi",
            brand = "Xiaomi / POCO / Redmi",
            uiName = "HyperOS & MIUI",
            steps = listOf(
                "Aktifkan \"Autostart latar belakang\" di Info Aplikasi Lumina.",
                "Ubah Penghemat Baterai menjadi \"Tidak ada pembatasan\".",
                "Kunci ikon Lumina di menu Recent Apps (tekan tahan lalu ikon gembok)."
            ),
            componentTargets = listOf(
                "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
                "com.miui.securitycenter" to "com.miui.powercenter.PowerSettings"
            )
        ),
        OemGuide(
            id = "samsung",
            brand = "Samsung",
            uiName = "One UI",
            steps = listOf(
                "Buka Info Aplikasi > Baterai > pilih \"Tidak dibatasi\" (Unrestricted).",
                "Tambahkan Lumina ke daftar \"Aplikasi yang tidak pernah tidur\" di Device Care.",
                "Nonaktifkan \"Adaptif Baterai\" hanya jika layanan masih sering terhenti."
            ),
            componentTargets = listOf(
                "com.samsung.android.lool" to "com.samsung.android.sm.battery.ui.BatteryActivity",
                "com.samsung.android.lool" to "com.samsung.android.sm.ui.battery.BatteryActivity"
            )
        ),
        OemGuide(
            id = "oppo",
            brand = "OPPO",
            uiName = "ColorOS",
            steps = listOf(
                "Aktifkan \"Izinkan aktivitas latar belakang\" & \"Izinkan peluncuran otomatis\".",
                "Buka Manajemen Baterai dan matikan optimasi untuk Lumina.",
                "Kunci kartu Lumina di tampilan Recent Apps."
            ),
            componentTargets = listOf(
                "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
                "com.oplus.battery" to "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"
            )
        ),
        OemGuide(
            id = "realme",
            brand = "realme",
            uiName = "realme UI",
            steps = listOf(
                "Aktifkan \"Izinkan aktivitas latar belakang\" di Pengaturan Baterai aplikasi.",
                "Nyalakan \"Izinkan peluncuran otomatis\" agar hidup kembali setelah reboot.",
                "Tarik ke bawah kartu Lumina di Recent Apps untuk mengunci."
            ),
            componentTargets = listOf(
                "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
                "com.oplus.safecenter" to "com.oplus.safecenter.startupapp.StartupAppListActivity"
            )
        ),
        OemGuide(
            id = "vivo",
            brand = "vivo / iQOO",
            uiName = "Funtouch OS & OriginOS",
            steps = listOf(
                "Buka Baterai > Konsumsi daya latar belakang > izinkan \"Latar belakang tinggi\" untuk Lumina.",
                "Di iManager > Izin aplikasi > Autostart, aktifkan Lumina.",
                "Pastikan jendela melayang (Floating Window) tidak dibatasi."
            ),
            componentTargets = listOf(
                "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
                "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"
            )
        ),
        OemGuide(
            id = "oneplus",
            brand = "OnePlus",
            uiName = "OxygenOS",
            steps = listOf(
                "Ubah Optimasi Baterai Lumina menjadi \"Jangan optimalkan\".",
                "Aktifkan \"Izinkan peluncuran otomatis\" dan \"Izinkan aktivitas latar belakang\".",
                "Kunci aplikasi di switcher Recent Apps."
            ),
            componentTargets = listOf(
                "com.oneplus.security" to "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"
            )
        ),
        OemGuide(
            id = "huawei",
            brand = "Huawei / Honor",
            uiName = "EMUI & MagicOS",
            steps = listOf(
                "Buka Aplikasi > Peluncuran aplikasi > ubah Lumina ke \"Kelola manual\".",
                "Nyalakan ketiga sakelar: Luncur otomatis, Luncur sekunder, dan Jalan di latar belakang.",
                "Bebaskan dari optimasi baterai sistem."
            ),
            componentTargets = listOf(
                "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
            )
        ),
        OemGuide(
            id = "stock",
            brand = "Pixel / Android Murni",
            uiName = "Android Stock",
            steps = listOf(
                "Setel penggunaan baterai Lumina ke \"Tidak dibatasi\" (Unrestricted).",
                "Pastikan izin \"Tampilkan di atas aplikasi lain\" selalu aktif.",
                "Jaga notifikasi layanan tetap terpasang (bisa diminimalkan) agar prioritas tetap tinggi."
            )
        )
    )
}
