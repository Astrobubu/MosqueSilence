package com.astrobubu.mosquesilence

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlin.math.roundToInt

class MosqueTrackerService : Service() {
    private lateinit var appPrefs: AppPrefs
    private lateinit var repository: MosqueRepository
    private lateinit var silenceController: SilenceController
    private lateinit var fusedLocation: FusedLocationProviderClient
    private lateinit var notificationManager: NotificationManager

    private var activeIntervalMillis: Long = 0L
    private var activePriority: Int = 0
    private var lastFreshRequestMillis: Long = 0L

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let(::handleLocation)
        }
    }

    override fun onCreate() {
        super.onCreate()
        appPrefs = AppPrefs(this)
        repository = MosqueRepository(this)
        silenceController = SilenceController(this)
        fusedLocation = LocationServices.getFusedLocationProviderClient(this)
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannel()
        promoteToForeground(buildNotification("Mosque Silence", "Starting location watch"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopTracking()
                stopSelf()
                return START_NOT_STICKY
            }

            ACTION_REFRESH -> {
                activeIntervalMillis = 0L
            }
        }

        if (!appPrefs.autoSilenceEnabled) {
            stopTracking()
            stopSelf()
            return START_NOT_STICKY
        }

        startTracking()
        return START_STICKY
    }

    override fun onDestroy() {
        stopTracking()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("MissingPermission")
    private fun startTracking() {
        if (!PermissionUtils.hasForegroundLocation(this)) {
            appPrefs.lastServiceMessage = "Location permission needed"
            updateForeground("Location permission needed", "Open the app to grant GPS access")
            return
        }

        requestLocationUpdates(null)
        requestFreshLocation()
        fusedLocation.lastLocation
            .addOnSuccessListener { location ->
                if (location != null && isUsableCachedLocation(location)) {
                    handleLocation(location)
                }
            }
            .addOnFailureListener {
                appPrefs.lastServiceMessage = "Waiting for first location"
            }
    }

    @SuppressLint("MissingPermission")
    private fun requestFreshLocation() {
        if (!PermissionUtils.hasForegroundLocation(this)) return
        val now = System.currentTimeMillis()
        if (now - lastFreshRequestMillis < FRESH_LOCATION_THROTTLE_MILLIS) return
        lastFreshRequestMillis = now
        appPrefs.lastServiceMessage = "Getting location"

        fusedLocation.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            CancellationTokenSource().token,
        )
            .addOnSuccessListener { location ->
                if (location != null) handleLocation(location)
            }
            .addOnFailureListener {
                appPrefs.lastServiceMessage = "Waiting for GPS"
            }
    }

    private fun stopTracking() {
        fusedLocation.removeLocationUpdates(locationCallback)
        activeIntervalMillis = 0L
        activePriority = 0
    }

    @SuppressLint("MissingPermission")
    private fun requestLocationUpdates(distanceMeters: Float?) {
        if (!PermissionUtils.hasForegroundLocation(this)) return

        val interval = intervalFor(distanceMeters)
        val priority = priorityFor(distanceMeters)
        if (interval == activeIntervalMillis && priority == activePriority) return

        fusedLocation.removeLocationUpdates(locationCallback)

        val minDistance = when {
            distanceMeters == null -> 0f
            distanceMeters <= NEARBY_DISTANCE_METERS -> 8f
            distanceMeters <= APPROACH_DISTANCE_METERS -> 20f
            else -> 100f
        }

        val request = LocationRequest.Builder(priority, interval)
            .setMinUpdateDistanceMeters(minDistance)
            .setMaxUpdateDelayMillis(interval)
            .setWaitForAccurateLocation(distanceMeters == null || distanceMeters <= APPROACH_DISTANCE_METERS)
            .build()

        fusedLocation.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        activeIntervalMillis = interval
        activePriority = priority
    }

    private fun handleLocation(location: Location) {
        val nearest = repository.nearestMosque(location.latitude, location.longitude)
        silenceController.recordNearest(nearest)

        if (nearest == null) {
            appPrefs.lastServiceMessage = "No mosques loaded"
            updateForeground("Mosque list unavailable", "Add a mosque manually")
            requestLocationUpdates(null)
            return
        }

        val status = silenceController.status()
        val insideMosque = nearest.distanceMeters <= GEOFENCE_RADIUS_METERS
        val outsideExitRadius = nearest.distanceMeters > EXIT_RADIUS_METERS

        val message = when {
            insideMosque && !silenceController.hasPolicyAccess() -> {
                "DND access needed near ${nearest.mosque.name}"
            }

            insideMosque -> {
                val silenced = silenceController.silenceFor(nearest)
                if (silenced) {
                    "Silenced at ${nearest.mosque.name}"
                } else {
                    "Could not change ringer/DND"
                }
            }

            status.isSilenced && outsideExitRadius -> {
                val restored = silenceController.restoreAfterExit()
                if (restored) {
                    "Restored after leaving ${status.currentMosqueName ?: "mosque"}"
                } else {
                    "DND access needed to restore"
                }
            }

            else -> {
                "${nearest.mosque.name}, ${nearest.distanceMeters.roundToInt()} m away"
            }
        }

        appPrefs.lastServiceMessage = message
        updateForeground(
            title = if (silenceController.status().isSilenced) "Phone silenced" else "Mosque Silence active",
            text = message,
        )
        requestLocationUpdates(nearest.distanceMeters)
    }

    private fun isUsableCachedLocation(location: Location): Boolean {
        val ageMillis = (SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos) / 1_000_000L
        val accurateEnough = !location.hasAccuracy() || location.accuracy <= MAX_CACHED_ACCURACY_METERS
        return ageMillis <= MAX_CACHED_LOCATION_AGE_MILLIS && accurateEnough
    }

    private fun intervalFor(distanceMeters: Float?): Long {
        return when {
            distanceMeters == null -> INITIAL_INTERVAL_MILLIS
            distanceMeters <= NEARBY_DISTANCE_METERS -> NEAR_INTERVAL_MILLIS
            distanceMeters <= APPROACH_DISTANCE_METERS -> APPROACH_INTERVAL_MILLIS
            distanceMeters <= CITY_DISTANCE_METERS -> CITY_INTERVAL_MILLIS
            else -> FAR_INTERVAL_MILLIS
        }
    }

    private fun priorityFor(distanceMeters: Float?): Int {
        return if (distanceMeters == null || distanceMeters <= APPROACH_DISTANCE_METERS) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }
    }

    private fun updateForeground(title: String, text: String) {
        notificationManager.notify(NOTIFICATION_ID, buildNotification(title, text))
    }

    private fun promoteToForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MosqueTrackerService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mosque)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(R.drawable.ic_stat_mosque, "Stop", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Mosque Silence tracking",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Keeps mosque geofence tracking active"
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val GEOFENCE_RADIUS_METERS = 50f
        private const val EXIT_RADIUS_METERS = 75f
        private const val NEARBY_DISTANCE_METERS = 150f
        private const val APPROACH_DISTANCE_METERS = 750f
        private const val CITY_DISTANCE_METERS = 2_500f
        private const val INITIAL_INTERVAL_MILLIS = 15_000L
        private const val NEAR_INTERVAL_MILLIS = 10_000L
        private const val APPROACH_INTERVAL_MILLIS = 20_000L
        private const val CITY_INTERVAL_MILLIS = 90_000L
        private const val FAR_INTERVAL_MILLIS = 600_000L
        private const val FRESH_LOCATION_THROTTLE_MILLIS = 20_000L
        private const val MAX_CACHED_ACCURACY_METERS = 120f
        private const val MAX_CACHED_LOCATION_AGE_MILLIS = 120_000L
        private const val NOTIFICATION_ID = 1208
        private const val CHANNEL_ID = "mosque_silence_tracking"

        private const val ACTION_START = "com.astrobubu.mosquesilence.START"
        private const val ACTION_STOP = "com.astrobubu.mosquesilence.STOP"
        private const val ACTION_REFRESH = "com.astrobubu.mosquesilence.REFRESH"

        fun start(context: Context) {
            val intent = Intent(context, MosqueTrackerService::class.java).setAction(ACTION_START)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, MosqueTrackerService::class.java).setAction(ACTION_STOP))
        }

        fun refresh(context: Context) {
            if (!AppPrefs(context).autoSilenceEnabled) return
            val intent = Intent(context, MosqueTrackerService::class.java).setAction(ACTION_REFRESH)
            context.startForegroundService(intent)
        }
    }
}
