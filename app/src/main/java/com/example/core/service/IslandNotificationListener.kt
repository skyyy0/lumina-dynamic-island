package com.example.core.service

import android.app.Notification
import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.example.core.media.MediaSessionTracker
import com.example.core.model.CallAlertInfo
import com.example.core.model.IslandNotificationInfo
import com.example.core.model.NotificationCategoryType
import com.example.core.model.NotificationQuickAction
import com.example.core.state.IslandRuntimeBus
import com.example.core.util.ColorExtractor

class IslandNotificationListener : NotificationListenerService() {

    private var mediaTracker: MediaSessionTracker? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        IslandRuntimeBus.setListenerConnected(true)
        val component = ComponentName(this, IslandNotificationListener::class.java)
        mediaTracker = MediaSessionTracker(applicationContext, component).also { it.start() }
    }

    override fun onListenerDisconnected() {
        mediaTracker?.stop()
        mediaTracker = null
        IslandRuntimeBus.setListenerConnected(false)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        mediaTracker?.stop()
        mediaTracker = null
        IslandRuntimeBus.setListenerConnected(false)
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return

        val notification = sbn.notification ?: return

        // Handle incoming & ongoing calls (Phone, WhatsApp Call, Telegram Call, etc.)
        if (notification.category == Notification.CATEGORY_CALL) {
            handleCallNotification(sbn, notification)
            return
        }

        if (sbn.isOngoing) {
            mediaTracker?.refreshActiveSessions()
            return
        }

        if (notification.category == Notification.CATEGORY_TRANSPORT ||
            notification.category == Notification.CATEGORY_SYSTEM
        ) {
            mediaTracker?.refreshActiveSessions()
            return
        }
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val category = classifyPackage(sbn.packageName, notification.category)

        // Rich MessagingStyle extraction for WhatsApp, WhatsApp Business, Telegram, Messenger, SMS, etc.
        var senderName: String? = null
        var groupName: String? = null
        var senderAvatar: Bitmap? = null

        val messagingStyle = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        }.getOrNull()

        var title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        var body = bigText.ifEmpty { text }

        if (messagingStyle != null) {
            groupName = messagingStyle.conversationTitle?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            val latest = messagingStyle.messages.lastOrNull()
            if (latest != null) {
                senderName = latest.person?.name?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                val latestText = latest.text?.toString()?.trim().orEmpty()
                if (latestText.isNotEmpty()) body = latestText
                if (groupName != null && senderName != null) {
                    title = "$groupName · $senderName"
                } else if (senderName != null) {
                    title = senderName
                }
                latest.person?.icon?.let { iconCompat ->
                    senderAvatar = runCatching {
                        val icon = iconCompat.toIcon(this)
                        ColorExtractor.drawableToBitmap(icon.loadDrawable(this), 112)
                    }.getOrNull()
                }
            }
        }

        if (senderAvatar == null) {
            senderAvatar = extractLargeIconBitmap(notification)
        }

        if (title.isEmpty() && body.isEmpty()) return

        val appName = resolveAppLabel(sbn.packageName)
        val appIconBitmap = runCatching {
            val iconDrawable = packageManager.getApplicationIcon(sbn.packageName)
            ColorExtractor.drawableToBitmap(iconDrawable, 96)
        }.getOrNull()

        val brandFallback = defaultAppAccent(sbn.packageName, category)
        val accent = if (notification.color != 0) {
            (notification.color.toLong() and 0xFFFFFFFFL) or 0xFF000000L
        } else {
            brandFallback
        }

        val quickActions = extractQuickActions(notification)
        val isSensitive = notification.visibility == Notification.VISIBILITY_PRIVATE ||
            notification.visibility == Notification.VISIBILITY_SECRET

        IslandRuntimeBus.postNotification(
            IslandNotificationInfo(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = title.ifEmpty { appName },
                text = body,
                timestampMs = sbn.postTime,
                appIcon = appIconBitmap,
                senderAvatar = senderAvatar,
                senderName = senderName,
                groupName = groupName,
                contentIntent = notification.contentIntent,
                accentColorArgb = accent,
                isSensitive = isSensitive,
                categoryType = category,
                actions = quickActions
            )
        )
    }

    private fun handleCallNotification(sbn: StatusBarNotification, notification: Notification) {
        val extras = notification.extras ?: return
        val caller = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() } ?: resolveAppLabel(sbn.packageName)
        val status = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() } ?: if (sbn.isOngoing) "Panggilan berlangsung" else "Panggilan masuk"

        var answerIntent: android.app.PendingIntent? = null
        var declineIntent: android.app.PendingIntent? = null

        notification.actions?.forEach { action ->
            val label = action.title?.toString()?.lowercase().orEmpty()
            when {
                "answer" in label || "accept" in label || "terima" in label || "jawab" in label || "angkat" in label ->
                    answerIntent = action.actionIntent
                "decline" in label || "reject" in label || "hang" in label || "end" in label ||
                    "tolak" in label || "tutup" in label || "akhiri" in label ->
                    declineIntent = action.actionIntent
            }
        }
        // Fallback: if 2 actions without matched text, first is usually Decline/Answer on Android Telecom
        if (answerIntent == null && declineIntent == null && (notification.actions?.size ?: 0) >= 2) {
            declineIntent = notification.actions[0].actionIntent
            answerIntent = notification.actions[1].actionIntent
        }

        val avatar = extractLargeIconBitmap(notification) ?: runCatching {
            ColorExtractor.drawableToBitmap(packageManager.getApplicationIcon(sbn.packageName), 112)
        }.getOrNull()

        IslandRuntimeBus.postCall(
            CallAlertInfo(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = resolveAppLabel(sbn.packageName),
                callerName = caller,
                statusText = status,
                avatar = avatar,
                answerIntent = answerIntent,
                declineIntent = declineIntent,
                contentIntent = notification.contentIntent,
                isOngoing = sbn.isOngoing && answerIntent == null,
                startedAtMs = sbn.postTime
            )
        )
    }

    private fun extractQuickActions(notification: Notification): List<NotificationQuickAction> {
        val result = mutableListOf<NotificationQuickAction>()
        notification.actions?.forEach { action ->
            val label = action.title?.toString()?.trim().orEmpty()
            if (label.isEmpty()) return@forEach
            val remoteInput = action.remoteInputs?.firstOrNull()
            if (remoteInput != null) {
                result.add(
                    NotificationQuickAction(
                        label = label,
                        actionIntent = action.actionIntent,
                        remoteInputKey = remoteInput.resultKey,
                        rawAction = action,
                        isReply = true
                    )
                )
            } else if (result.size < 3) {
                result.add(
                    NotificationQuickAction(
                        label = label,
                        actionIntent = action.actionIntent,
                        isReply = false
                    )
                )
            }
        }
        return result.take(3)
    }

    @Suppress("DEPRECATION")
    private fun extractLargeIconBitmap(notification: Notification): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val icon: Icon? = notification.getLargeIcon()
                if (icon != null) {
                    return@runCatching ColorExtractor.drawableToBitmap(icon.loadDrawable(this), 112)
                }
            }
            val legacy = notification.largeIcon
            if (legacy != null && !legacy.isRecycled) {
                Bitmap.createScaledBitmap(legacy, 112, 112, true)
            } else null
        }.getOrNull()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        IslandRuntimeBus.removeNotificationByKey(sbn.key)
    }

    private fun resolveAppLabel(pkg: String): String {
        return runCatching {
            val appInfo = packageManager.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
            packageManager.getApplicationLabel(appInfo).toString()
        }.getOrDefault(pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() })
    }

    private fun classifyPackage(pkg: String, category: String?): NotificationCategoryType {
        val p = pkg.lowercase()
        return when {
            category == Notification.CATEGORY_CALL -> NotificationCategoryType.CALL
            category == Notification.CATEGORY_MESSAGE ||
                "whatsapp" in p || "telegram" in p || "orca" in p ||
                "discord" in p || "line.android" in p || "signal" in p ||
                "messaging" in p || "mms" in p || "wechat" in p || "viber" in p ->
                NotificationCategoryType.CHAT
            "instagram" in p || "tiktok" in p || "musically" in p ||
                "twitter" in p || "facebook.katana" in p || "threads" in p ||
                "youtube" in p || "snapchat" in p || "reddit" in p ->
                NotificationCategoryType.SOCIAL
            else -> NotificationCategoryType.OTHER
        }
    }

    private fun defaultAppAccent(pkg: String, category: NotificationCategoryType): Long {
        val p = pkg.lowercase()
        return when {
            "whatsapp" in p -> 0xFF25D366L
            "telegram" in p -> 0xFF2AABEEL
            "instagram" in p -> 0xFFE1306CL
            "discord" in p -> 0xFF5865F2L
            "tiktok" in p || "musically" in p -> 0xFFFF2D55L
            "facebook" in p || "orca" in p -> 0xFF0084FFL
            "youtube" in p -> 0xFFFF3B30L
            "spotify" in p -> 0xFF1DB954L
            "line" in p -> 0xFF06C755L
            "snapchat" in p -> 0xFFFFFC00L
            category == NotificationCategoryType.CHAT -> 0xFF34D399L
            category == NotificationCategoryType.SOCIAL -> 0xFFFB7185L
            else -> 0xFF60A5FAL
        }
    }
}
