package com.astrobubu.mosquesilence

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager

data class SilenceRuntimeState(
    val isSilenced: Boolean,
    val currentMosqueName: String?,
    val currentMosqueId: String?,
    val lastNearestName: String?,
    val lastDistanceMeters: Float?,
    val enteredAtMillis: Long,
    val lastUpdateMillis: Long,
)

class SilenceController(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("silence_runtime", Context.MODE_PRIVATE)
    private val audioManager = appContext.getSystemService(AudioManager::class.java)
    private val notificationManager = appContext.getSystemService(NotificationManager::class.java)

    fun hasPolicyAccess(): Boolean = PermissionUtils.hasDndPolicyAccess(appContext)

    fun status(): SilenceRuntimeState {
        return SilenceRuntimeState(
            isSilenced = prefs.getBoolean(KEY_ACTIVE, false),
            currentMosqueName = prefs.getString(KEY_ACTIVE_MOSQUE_NAME, null),
            currentMosqueId = prefs.getString(KEY_ACTIVE_MOSQUE_ID, null),
            lastNearestName = prefs.getString(KEY_LAST_NEAREST_NAME, null),
            lastDistanceMeters = prefs.getFloat(KEY_LAST_DISTANCE, -1f).takeIf { it >= 0f },
            enteredAtMillis = prefs.getLong(KEY_ENTERED_AT, 0L),
            lastUpdateMillis = prefs.getLong(KEY_LAST_UPDATE, 0L),
        )
    }

    fun recordNearest(nearest: NearestMosque?) {
        prefs.edit()
            .putString(KEY_LAST_NEAREST_NAME, nearest?.mosque?.name)
            .putFloat(KEY_LAST_DISTANCE, nearest?.distanceMeters ?: -1f)
            .putLong(KEY_LAST_UPDATE, System.currentTimeMillis())
            .apply()
    }

    fun silenceFor(nearest: NearestMosque): Boolean {
        if (!prefs.getBoolean(KEY_ACTIVE, false)) {
            capturePreviousState()
        }

        val dndChanged = if (hasPolicyAccess()) {
            runAudioAction {
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            }
        } else {
            false
        }

        val ringerChanged = runAudioAction {
            audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
        }

        if (dndChanged || ringerChanged) {
            prefs.edit()
                .putBoolean(KEY_ACTIVE, true)
                .putString(KEY_ACTIVE_MOSQUE_ID, nearest.mosque.id)
                .putString(KEY_ACTIVE_MOSQUE_NAME, nearest.mosque.name)
                .putFloat(KEY_LAST_DISTANCE, nearest.distanceMeters)
                .putLong(KEY_ENTERED_AT, System.currentTimeMillis())
                .putLong(KEY_LAST_UPDATE, System.currentTimeMillis())
                .apply()
        }

        return dndChanged || ringerChanged
    }

    fun restoreAfterExit(): Boolean {
        if (!prefs.getBoolean(KEY_ACTIVE, false)) return true

        val previousFilter = prefs.getInt(KEY_PREVIOUS_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
            .validInterruptionFilter()
        val previousRinger = prefs.getInt(KEY_PREVIOUS_RINGER, AudioManager.RINGER_MODE_NORMAL)
            .validRingerMode()
        val previousDndOn = prefs.getBoolean(KEY_PREVIOUS_DND_ON, false)

        val targetRinger = if (previousDndOn) {
            AudioManager.RINGER_MODE_NORMAL
        } else {
            previousRinger
        }

        val hasAccess = hasPolicyAccess()
        if (hasAccess) {
            runAudioAction {
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            }
        }

        val ringerRestored = runAudioAction {
            audioManager.ringerMode = targetRinger
        }

        val dndRestored = if (hasAccess) {
            runAudioAction {
                notificationManager.setInterruptionFilter(previousFilter)
            }
        } else {
            !previousDndOn
        }

        val specialDndRingerRestored = if (previousDndOn) {
            runAudioAction {
                audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
            }
        } else {
            true
        }

        if (dndRestored || ringerRestored || specialDndRingerRestored) {
            prefs.edit()
                .putBoolean(KEY_ACTIVE, false)
                .remove(KEY_ACTIVE_MOSQUE_ID)
                .remove(KEY_ACTIVE_MOSQUE_NAME)
                .remove(KEY_ENTERED_AT)
                .apply()
        }

        return dndRestored || ringerRestored || specialDndRingerRestored
    }

    private fun capturePreviousState() {
        val filter = notificationManager.currentInterruptionFilter.validInterruptionFilter()
        prefs.edit()
            .putInt(KEY_PREVIOUS_FILTER, filter)
            .putBoolean(KEY_PREVIOUS_DND_ON, filter != NotificationManager.INTERRUPTION_FILTER_ALL)
            .putInt(KEY_PREVIOUS_RINGER, audioManager.ringerMode.validRingerMode())
            .apply()
    }

    private fun runAudioAction(action: () -> Unit): Boolean {
        return try {
            action()
            true
        } catch (_: SecurityException) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }

    private fun Int.validInterruptionFilter(): Int {
        return when (this) {
            NotificationManager.INTERRUPTION_FILTER_ALL,
            NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            NotificationManager.INTERRUPTION_FILTER_NONE,
            NotificationManager.INTERRUPTION_FILTER_ALARMS -> this
            else -> NotificationManager.INTERRUPTION_FILTER_ALL
        }
    }

    private fun Int.validRingerMode(): Int {
        return when (this) {
            AudioManager.RINGER_MODE_NORMAL,
            AudioManager.RINGER_MODE_SILENT,
            AudioManager.RINGER_MODE_VIBRATE -> this
            else -> AudioManager.RINGER_MODE_NORMAL
        }
    }

    companion object {
        private const val KEY_ACTIVE = "active"
        private const val KEY_ACTIVE_MOSQUE_ID = "active_mosque_id"
        private const val KEY_ACTIVE_MOSQUE_NAME = "active_mosque_name"
        private const val KEY_ENTERED_AT = "entered_at"
        private const val KEY_LAST_DISTANCE = "last_distance"
        private const val KEY_LAST_NEAREST_NAME = "last_nearest_name"
        private const val KEY_LAST_UPDATE = "last_update"
        private const val KEY_PREVIOUS_DND_ON = "previous_dnd_on"
        private const val KEY_PREVIOUS_FILTER = "previous_filter"
        private const val KEY_PREVIOUS_RINGER = "previous_ringer"
    }
}
