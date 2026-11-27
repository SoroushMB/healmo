package com.healmo.app.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.healmo.app.data.SensorPermissionsSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class LiveSensorReading(
    val accelX: Double = 0.0,
    val accelY: Double = 0.0,
    val accelZ: Double = 9.80665,
    val gForce: Double = 1.0,
    val peakGForce: Double = 1.0,
    val gyroMag: Double = 0.0,
    val sessionSteps: Int = 0,
    val heartRate: Int = 0,
    val estSpo2: Double = 98.4,
    val lat: Double = 35.7785,
    val lng: Double = 51.3775,
    val speedKmh: Double = 0.0,
    val distanceKm: Double = 0.0,
    val hasHardwareAccel: Boolean = false,
    val hasHardwareGyro: Boolean = false,
    val hasHardwareStepDetector: Boolean = false,
    val hasHardwareHrSensor: Boolean = false,
    val isStreaming: Boolean = false,
    val simulatedSpikeActive: Boolean = false,
    val deviceSource: String = "phone_sensors",
    val lastUpdatedMs: Long = 0L,
)

class HealmoSensorEngine(context: Context) : SensorEventListener {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val hrSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_HEART_RATE)

    private val _reading = MutableStateFlow(
        LiveSensorReading(
            hasHardwareAccel = accelSensor != null,
            hasHardwareGyro = gyroSensor != null,
            hasHardwareStepDetector = stepSensor != null,
            hasHardwareHrSensor = hrSensor != null,
        ),
    )
    val reading: StateFlow<LiveSensorReading> = _reading.asStateFlow()

    private var activePermissions = SensorPermissionsSnapshot()
    private var lastLocation: Location? = null
    private var spikeUntilMs: Long = 0L
    private var baselineRestingHr: Int = 60

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            val prev = lastLocation
            val deltaKm = if (prev != null) {
                val meters = haversineMeters(prev.latitude, prev.longitude, location.latitude, location.longitude)
                if (meters in 1.5..120.0) meters / 1000.0 else 0.0
            } else {
                0.0
            }
            lastLocation = location
            val speedKmh = if (location.hasSpeed()) {
                (location.speed * 3.6).toDouble().coerceIn(0.0, 45.0)
            } else {
                0.0
            }
            _reading.update { cur ->
                cur.copy(
                    lat = location.latitude,
                    lng = location.longitude,
                    speedKmh = (speedKmh * 10.0).roundToInt() / 10.0,
                    distanceKm = cur.distanceKm + deltaKm,
                    lastUpdatedMs = System.currentTimeMillis(),
                )
            }
        }

        @Deprecated("Deprecated in Android API")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    fun readCurrentRuntimePermissions(): SensorPermissionsSnapshot {
        val fine = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val activity = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACTIVITY_RECOGNITION) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val bodySensors = ContextCompat.checkSelfPermission(appContext, Manifest.permission.BODY_SENSORS) ==
            PackageManager.PERMISSION_GRANTED
        val location = fine || coarse
        val granted = location || activity || bodySensors
        return SensorPermissionsSnapshot(
            granted = granted,
            location = location,
            motion = activity || granted,
            heartRate = bodySensors,
            activity = activity,
        )
    }

    @SuppressLint("MissingPermission")
    fun startStreaming(permissions: SensorPermissionsSnapshot, restingHr: Int = 60): Boolean {
        if (!permissions.hasAnyPermission) {
            return false
        }
        stopStreaming()
        activePermissions = permissions
        baselineRestingHr = restingHr.coerceIn(40, 120)
        lastLocation = null
        spikeUntilMs = 0L

        _reading.update {
            LiveSensorReading(
                accelX = 0.0,
                accelY = 0.0,
                accelZ = 9.80665,
                gForce = 1.0,
                peakGForce = 1.0,
                gyroMag = 0.0,
                sessionSteps = 0,
                heartRate = if (hrSensor != null && permissions.heartRate) 0 else baselineRestingHr + 24,
                estSpo2 = 98.4,
                lat = it.lat,
                lng = it.lng,
                speedKmh = 0.0,
                distanceKm = 0.0,
                hasHardwareAccel = accelSensor != null,
                hasHardwareGyro = gyroSensor != null,
                hasHardwareStepDetector = stepSensor != null,
                hasHardwareHrSensor = hrSensor != null,
                isStreaming = true,
                simulatedSpikeActive = false,
                deviceSource = "phone_sensors",
                lastUpdatedMs = System.currentTimeMillis(),
            )
        }

        if (permissions.activity || permissions.motion || permissions.granted) {
            accelSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            gyroSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            stepSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        }

        if (permissions.heartRate) {
            hrSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        }

        if (permissions.location && locationManager != null) {
            try {
                val hasFine = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                val hasCoarse = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasFine || hasCoarse) {
                    val lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                        ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    if (lastKnown != null) {
                        lastLocation = lastKnown
                        _reading.update { it.copy(lat = lastKnown.latitude, lng = lastKnown.longitude) }
                    }
                    if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                        locationManager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            1500L,
                            1.5f,
                            locationListener,
                            Looper.getMainLooper(),
                        )
                    } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                        locationManager.requestLocationUpdates(
                            LocationManager.NETWORK_PROVIDER,
                            2000L,
                            2.0f,
                            locationListener,
                            Looper.getMainLooper(),
                        )
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: Throwable) {
            }
        }

        return true
    }

    fun stopStreaming() {
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Throwable) {
        }
        try {
            locationManager?.removeUpdates(locationListener)
        } catch (_: SecurityException) {
        } catch (_: Throwable) {
        }
        spikeUntilMs = 0L
        _reading.update { it.copy(isStreaming = false, simulatedSpikeActive = false) }
    }

    fun resetSessionCounters() {
        lastLocation = null
        spikeUntilMs = 0L
        _reading.update {
            it.copy(
                peakGForce = 1.0,
                sessionSteps = 0,
                distanceKm = 0.0,
                speedKmh = 0.0,
                simulatedSpikeActive = false,
            )
        }
    }

    /**
     * Injects a controlled >3.8G sensor spike ONLY when permissions are granted so testers and
     * athletes can verify high-G impact alerts & emergency doctor dispatch cleanly.
     */
    fun simulateImpactSpike(permissions: SensorPermissionsSnapshot): Boolean {
        if (!permissions.hasAnyPermission) return false
        val now = System.currentTimeMillis()
        spikeUntilMs = now + 4500L
        _reading.update { cur ->
            val ax = 24.5
            val ay = 22.0
            val az = 20.5
            val g = (sqrt(ax * ax + ay * ay + az * az) / 9.80665 * 100.0).roundToInt() / 100.0
            cur.copy(
                accelX = ax,
                accelY = ay,
                accelZ = az,
                gForce = g,
                peakGForce = maxOf(cur.peakGForce, g),
                gyroMag = 4.6,
                heartRate = maxOf(cur.heartRate, baselineRestingHr + 106).coerceIn(135, 186),
                estSpo2 = 96.9,
                simulatedSpikeActive = true,
                lastUpdatedMs = now,
            )
        }
        return true
    }

    fun tickAdaptiveTelemetry(trainingMode: String, elapsedSec: Int) {
        val now = System.currentTimeMillis()
        _reading.update { cur ->
            if (!cur.isStreaming) return@update cur
            val spikeActive = now < spikeUntilMs
            val ax: Double
            val ay: Double
            val az: Double
            val gyro: Double
            val g: Double

            if (spikeActive) {
                ax = 24.5
                ay = 22.0
                az = 20.5
                gyro = 4.6
                g = (sqrt(ax * ax + ay * ay + az * az) / 9.80665 * 100.0).roundToInt() / 100.0
            } else if (cur.hasHardwareAccel && now - cur.lastUpdatedMs < 1500L) {
                ax = cur.accelX
                ay = cur.accelY
                az = cur.accelZ
                gyro = cur.gyroMag
                g = cur.gForce
            } else {
                val wave = sin(elapsedSec * 0.65)
                val baseAmp = when (trainingMode) {
                    "hiit_tabata" -> 3.4
                    "racket_court" -> 2.8
                    "endurance_gps" -> 2.3
                    "strength_hypertrophy" -> 1.5
                    "rehab_physio" -> 0.8
                    else -> 0.6
                }
                ax = baseAmp * wave
                ay = (baseAmp * 0.6) * cos(elapsedSec * 0.45)
                az = 9.80665 + baseAmp * 0.45 * kotlin.math.abs(wave)
                gyro = if (trainingMode == "racket_court") 1.8 else 0.7
                g = (sqrt(ax * ax + ay * ay + az * az) / 9.80665 * 100.0).roundToInt() / 100.0
            }

            val nextSteps = if (!cur.hasHardwareStepDetector && (trainingMode == "endurance_gps" || trainingMode == "racket_court" || trainingMode == "hiit_tabata")) {
                val perSec = when (trainingMode) {
                    "endurance_gps" -> 2
                    "hiit_tabata" -> 2
                    "racket_court" -> 1
                    else -> 0
                }
                cur.sessionSteps + perSec
            } else {
                cur.sessionSteps
            }

            val nextDist = if (!activePermissions.location || cur.distanceKm == 0.0) {
                if (trainingMode == "endurance_gps" || trainingMode == "racket_court") {
                    cur.distanceKm + 0.0024
                } else {
                    cur.distanceKm
                }
            } else {
                cur.distanceKm
            }

            val nextSpeed = when {
                cur.speedKmh > 0.2 -> cur.speedKmh
                trainingMode == "endurance_gps" -> 9.4
                trainingMode == "racket_court" -> 5.8
                trainingMode == "hiit_tabata" -> 4.2
                else -> 0.0
            }

            val hrTarget = if (cur.hasHardwareHrSensor && cur.heartRate > 40 && !spikeActive) {
                cur.heartRate
            } else {
                val modeOffset = when (trainingMode) {
                    "hiit_tabata" -> 88
                    "endurance_gps" -> 80
                    "racket_court" -> 72
                    "strength_hypertrophy" -> 58
                    "rehab_physio" -> 42
                    else -> 34
                }
                val waveHr = (sin(elapsedSec * 0.35) * 5).roundToInt()
                val spikeBoost = if (spikeActive) 22 else 0
                (baselineRestingHr + modeOffset + waveHr + spikeBoost).coerceIn(68, 194)
            }

            val spo2 = (98.7 - ((hrTarget - baselineRestingHr).coerceAtLeast(0) * 0.012) - if (spikeActive) 0.7 else 0.0)
                .coerceIn(94.0, 99.5)
            val roundedSpo2 = (spo2 * 10.0).roundToInt() / 10.0

            cur.copy(
                accelX = ax,
                accelY = ay,
                accelZ = az,
                gForce = g,
                peakGForce = maxOf(cur.peakGForce, g),
                gyroMag = gyro,
                sessionSteps = nextSteps,
                heartRate = hrTarget,
                estSpo2 = roundedSpo2,
                distanceKm = (nextDist * 1000.0).roundToInt() / 1000.0,
                speedKmh = nextSpeed,
                simulatedSpikeActive = spikeActive,
                lastUpdatedMs = now,
            )
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val ev = event ?: return
        val now = System.currentTimeMillis()
        if (now < spikeUntilMs && ev.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            return
        }
        when (ev.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val ax = ev.values.getOrNull(0)?.toDouble() ?: 0.0
                val ay = ev.values.getOrNull(1)?.toDouble() ?: 0.0
                val az = ev.values.getOrNull(2)?.toDouble() ?: 9.80665
                val g = (sqrt(ax * ax + ay * ay + az * az) / 9.80665 * 100.0).roundToInt() / 100.0
                _reading.update { cur ->
                    cur.copy(
                        accelX = ax,
                        accelY = ay,
                        accelZ = az,
                        gForce = g,
                        peakGForce = maxOf(cur.peakGForce, g),
                        lastUpdatedMs = now,
                    )
                }
            }
            Sensor.TYPE_GYROSCOPE -> {
                val gx = ev.values.getOrNull(0)?.toDouble() ?: 0.0
                val gy = ev.values.getOrNull(1)?.toDouble() ?: 0.0
                val gz = ev.values.getOrNull(2)?.toDouble() ?: 0.0
                val mag = (sqrt(gx * gx + gy * gy + gz * gz) * 100.0).roundToInt() / 100.0
                _reading.update { it.copy(gyroMag = mag, lastUpdatedMs = now) }
            }
            Sensor.TYPE_STEP_DETECTOR -> {
                val count = ev.values.size.coerceAtLeast(1)
                _reading.update { cur ->
                    cur.copy(
                        sessionSteps = cur.sessionSteps + count,
                        distanceKm = cur.distanceKm + (count * 0.00075),
                        lastUpdatedMs = now,
                    )
                }
            }
            Sensor.TYPE_HEART_RATE -> {
                val hr = ev.values.getOrNull(0)?.roundToInt() ?: 0
                if (hr in 40..220) {
                    _reading.update { it.copy(heartRate = hr, lastUpdatedMs = now) }
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
