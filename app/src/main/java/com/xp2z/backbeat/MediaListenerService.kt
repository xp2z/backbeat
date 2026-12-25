package com.xp2z.backbeat

import android.service.notification.NotificationListenerService

/**
 * Exists only so the user can grant notification access, which
 * MediaSessionManager.getActiveSessions requires. Notifications are not read.
 */
class MediaListenerService : NotificationListenerService()
