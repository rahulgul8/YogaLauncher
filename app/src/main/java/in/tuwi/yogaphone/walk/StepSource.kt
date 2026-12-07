package `in`.tuwi.yogaphone.walk

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import `in`.tuwi.yogaphone.guard.GuardPrefs
import `in`.tuwi.yogaphone.YogaApplication
import `in`.tuwi.yogaphone.pro.ProFeature
import `in`.tuwi.yogaphone.pro.ProGate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** A short registration: one step-counter event, or a two-second timeout, then unregister. */
class StepSource(context: Context) {
    private val sensors: SensorManager = context.getSystemService(SensorManager::class.java)
    private val counter = sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    val isAvailable: Boolean get() = counter != null

    suspend fun read(): Long? = withTimeoutOrNull(TIMEOUT_MILLIS) {
        val sensor = counter ?: return@withTimeoutOrNull null
        suspendCancellableCoroutine { continuation ->
            lateinit var listener: SensorEventListener
            listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    sensors.unregisterListener(this)
                    if (continuation.isActive) continuation.resume(event.values.firstOrNull()?.toLong())
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            continuation.invokeOnCancellation { sensors.unregisterListener(listener) }
            if (!sensors.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)) {
                continuation.resume(null)
            }
        }
    }

    companion object { const val TIMEOUT_MILLIS = 2_000L }
}

class WalkRepository(private val context: Context, private val prefs: GuardPrefs) {
    private val source = StepSource(context)
    private val sampleMutex = Mutex()
    private var lastAttemptAt = 0L
    val isAvailable get() = source.isAvailable

    fun hasPermission(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
        context.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    suspend fun sample(force: Boolean = false, now: Long = System.currentTimeMillis()): Boolean = sampleMutex.withLock {
        if (!isAvailable || !hasPermission()) return@withLock false
        if (!force && lastAttemptAt > 0 && now - lastAttemptAt in 0 until SAMPLE_INTERVAL_MILLIS) return@withLock false
        val settings = prefs.preferences.first()
        if (!settings.walkEnabled) return@withLock false
        val bank = prefs.stepBank.first()
        if (!force && bank.lastSampleAtMillis > 0 && now - bank.lastSampleAtMillis in 0 until SAMPLE_INTERVAL_MILLIS) {
            return@withLock false
        }
        lastAttemptAt = now
        val counter = source.read() ?: return@withLock false
        val custom = ProGate.allows(ProFeature.WALK_CUSTOM,
            (context.applicationContext as YogaApplication).proRepository.current())
        val rate = if (custom) StepRate(settings.walkStepsPerBlock, settings.walkMinutesPerBlock) else StepRate()
        prefs.recordStepSample(counter, now, effectiveRate = rate)
        true
    }

    companion object { const val SAMPLE_INTERVAL_MILLIS = 15 * 60_000L }
}
