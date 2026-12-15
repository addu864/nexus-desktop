package com.nexus.desktop.data

import android.service.notification.NotificationListenerService

/**
 * Exists only so the user can grant Notification access, which Android requires before an app may
 * read active media sessions (MediaSessionManager). Nexus does not read, store or forward any
 * notification content: no notification callbacks are overridden.
 */
class MediaListenerService : NotificationListenerService()
