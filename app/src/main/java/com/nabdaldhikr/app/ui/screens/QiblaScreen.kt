package com.nabdaldhikr.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.SurfaceTexture
import android.graphics.Typeface
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.nabdaldhikr.app.data.LocationPreferences
import com.nabdaldhikr.app.ui.components.SubtleTopHairline
import com.nabdaldhikr.app.ui.theme.AmiriFontFamily
import com.nabdaldhikr.app.ui.theme.AppIcons
import com.nabdaldhikr.app.ui.theme.NabdPalette
import com.nabdaldhikr.app.ui.theme.NabdTheme
import com.nabdaldhikr.app.ui.theme.PlexArabicFontFamily
import com.nabdaldhikr.app.util.QiblaHeadingFusion
import com.nabdaldhikr.app.util.QiblaMathUtils
import com.nabdaldhikr.app.util.SolarAstronomyUtils
import com.nabdaldhikr.app.util.SunPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.*

private const val QIBLA_PREFS_NAME = "nabd_qibla_cache"
private const val KEY_LAST_LAT = "last_lat"
private const val KEY_LAST_LON = "last_lon"
private const val KEY_LAST_ALT = "last_alt"
private const val KEY_LAST_CITY = "last_city"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(
    navController: NavController,
    vibrationEnabled: Boolean = true
) {
    val colors = NabdTheme.colors
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val qiblaPrefs = remember(context) {
        context.getSharedPreferences(QIBLA_PREFS_NAME, Context.MODE_PRIVATE)
    }

    val cachedLat = remember(qiblaPrefs) {
        if (qiblaPrefs.contains(KEY_LAST_LAT)) java.lang.Double.longBitsToDouble(qiblaPrefs.getLong(KEY_LAST_LAT, 0L)) else Double.NaN
    }
    val cachedLon = remember(qiblaPrefs) {
        if (qiblaPrefs.contains(KEY_LAST_LON)) java.lang.Double.longBitsToDouble(qiblaPrefs.getLong(KEY_LAST_LON, 0L)) else Double.NaN
    }
    val cachedAlt = remember(qiblaPrefs) {
        if (qiblaPrefs.contains(KEY_LAST_ALT)) java.lang.Double.longBitsToDouble(qiblaPrefs.getLong(KEY_LAST_ALT, 0L)) else 0.0
    }
    val cachedCity = remember(qiblaPrefs) { qiblaPrefs.getString(KEY_LAST_CITY, null) }
    val hasCachedCoords = !cachedLat.isNaN() && !cachedLon.isNaN()

    var userLat by remember { mutableDoubleStateOf(if (hasCachedCoords) cachedLat else 0.0) }
    var userLon by remember { mutableDoubleStateOf(if (hasCachedCoords) cachedLon else 0.0) }
    var userAlt by remember { mutableDoubleStateOf(if (hasCachedCoords) cachedAlt else 0.0) }
    var hasValidLocation by remember { mutableStateOf(hasCachedCoords) }
    var accuracyMeters by remember { mutableFloatStateOf(0f) }
    var lastGpsFixTimeMs by remember { mutableLongStateOf(0L) }
    var lastGpsAccuracy by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var locationSource by remember {
        mutableStateOf(if (hasCachedCoords) "آخر موقع محفوظ" else "جاري تحديد الموقع...")
    }
    var cityName by remember { mutableStateOf(cachedCity ?: "تحديد الموقع...") }
    var isGpsEnabled by remember { mutableStateOf(true) }
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var isArMode by remember { mutableStateOf(hasCameraPermission) }
    var cameraHorizontalFov by remember { mutableFloatStateOf(55f) }

    // قراءات الدمج الذكي للمستشعرات (TYPE_ROTATION_VECTOR + TYPE_GRAVITY + TYPE_MAGNETIC_FIELD)
    var smoothAzimuth by remember { mutableFloatStateOf(0f) }
    var hasAzimuthFix by remember { mutableStateOf(false) }
    var smoothElevation by remember { mutableFloatStateOf(0f) }
    var smoothPitch by remember { mutableFloatStateOf(0f) }
    var smoothRoll by remember { mutableFloatStateOf(0f) }
    var magAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var isMagneticInterfered by remember { mutableStateOf(false) }
    var fusionSourceLabel by remember { mutableStateOf("جاري معايرة المستشعرات...") }
    var hasSensor by remember { mutableStateOf(true) }

    val magneticDeclination = remember(userLat, userLon, userAlt, hasValidLocation) {
        if (!hasValidLocation) 0f
        else try {
            GeomagneticField(
                userLat.toFloat(),
                userLon.toFloat(),
                userAlt.toFloat(),
                System.currentTimeMillis()
            ).declination
        } catch (_: Exception) {
            0f
        }
    }

    val qiblaBearing = remember(userLat, userLon, hasValidLocation) {
        if (hasValidLocation) QiblaMathUtils.calculateQiblaBearing(userLat, userLon) else 0f
    }
    val distanceKm = remember(userLat, userLon, hasValidLocation) {
        if (hasValidLocation) QiblaMathUtils.calculateDistanceToKaabaKm(userLat, userLon) else 0.0
    }

    // تحديث موقع الشمس الفلكي كل 30 ثانية للتأكيد البصري المستقل تماماً عن المغناطيسية
    var sunClockTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            sunClockTick = System.currentTimeMillis()
        }
    }
    val sunPosition: SunPosition? = remember(userLat, userLon, hasValidLocation, sunClockTick) {
        if (!hasValidLocation) null
        else SolarAstronomyUtils.calculateSunPosition(userLat, userLon, sunClockTick)
    }

    val angleDelta = remember(smoothAzimuth, qiblaBearing) {
        QiblaMathUtils.calculateShortestAngleDelta(smoothAzimuth, qiblaBearing)
    }
    val absDelta = abs(angleDelta)
    val isAligned = hasValidLocation && hasAzimuthFix && absDelta <= 2.5f
    val needsCalibration = isMagneticInterfered ||
        magAccuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW ||
        magAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE

    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned && vibrationEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        }
        wasAligned = isAligned
    }

    fun resolvePlaceName(lat: Double, lon: Double) {
        scope.launch(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION")
                val geocoder = Geocoder(context, Locale("ar"))
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                if (!addresses.isNullOrEmpty()) {
                    val addr = addresses[0]
                    val locality = addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: ""
                    val country = addr.countryName ?: ""
                    val label = listOf(locality, country).filter { it.isNotBlank() }.joinToString("، ")
                    if (label.isNotBlank()) {
                        qiblaPrefs.edit().putString(KEY_LAST_CITY, label).apply()
                        LocationPreferences.saveCityName(context, label)
                        withContext(Dispatchers.Main) { cityName = label }
                        return@launch
                    }
                }
            } catch (_: Exception) {}
        }
    }

    fun fetchNetworkIpLocationIfNeeded() {
        scope.launch(Dispatchers.IO) {
            try {
                val conn = (URL("https://ipwho.is/?lang=ar").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(body)
                    if (json.optBoolean("success", false)) {
                        val lat = json.optDouble("latitude", Double.NaN)
                        val lon = json.optDouble("longitude", Double.NaN)
                        val city = json.optString("city", "")
                        val country = json.optString("country", "")
                        if (!lat.isNaN() && !lon.isNaN()) {
                            withContext(Dispatchers.Main) {
                                if (!hasValidLocation || accuracyMeters == 0f) {
                                    userLat = lat
                                    userLon = lon
                                    hasValidLocation = true
                                    locationSource = "تحديد عبر الشبكة"
                                    val label = listOf(city, country).filter { it.isNotBlank() }.joinToString("، ")
                                    if (label.isNotBlank()) cityName = label
                                    LocationPreferences.saveLocation(context, lat, lon, 0.0, label.ifBlank { null })
                                }
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) {
                    if (cityName == "تحديد الموقع..." && hasValidLocation) {
                        cityName = String.format(Locale.US, "%.3f° N, %.3f° E", userLat, userLon)
                    }
                }
            }
        }
    }

    val fusedLocationClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }

    fun applyPreciseLocation(loc: Location, labelPrefix: String, isGpsProvider: Boolean) {
        val nowMs = SystemClock.elapsedRealtime()
        // منع موقع الشبكة التقريبي من استبدال قراءة GPS حديثة ودقيقة
        if (!isGpsProvider && (nowMs - lastGpsFixTimeMs) < 45_000L && loc.accuracy > lastGpsAccuracy) {
            return
        }
        if (isGpsProvider) {
            lastGpsFixTimeMs = nowMs
            lastGpsAccuracy = loc.accuracy
        }

        userLat = loc.latitude
        userLon = loc.longitude
        userAlt = loc.altitude
        hasValidLocation = true
        accuracyMeters = loc.accuracy
        locationSource = "$labelPrefix (±${loc.accuracy.roundToInt()} م)"
        qiblaPrefs.edit()
            .putLong(KEY_LAST_LAT, java.lang.Double.doubleToRawLongBits(loc.latitude))
            .putLong(KEY_LAST_LON, java.lang.Double.doubleToRawLongBits(loc.longitude))
            .putLong(KEY_LAST_ALT, java.lang.Double.doubleToRawLongBits(loc.altitude))
            .apply()
        LocationPreferences.saveLocation(context, loc.latitude, loc.longitude, loc.altitude, null)
        if (cityName == "تحديد الموقع...") {
            cityName = String.format(Locale.US, "%.4f°, %.4f°", userLat, userLon)
        }
        resolvePlaceName(loc.latitude, loc.longitude)
    }

    @SuppressLint("MissingPermission")
    fun refreshLocation() {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        isGpsEnabled = lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

        if (!hasLocationPermission) {
            fetchNetworkIpLocationIfNeeded()
            return
        }

        val cts = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { fresh ->
                if (fresh != null) {
                    val isGps = fresh.provider == LocationManager.GPS_PROVIDER || fresh.accuracy <= 25f
                    applyPreciseLocation(fresh, if (isGps) "GPS عالي الدقة" else "موقع دقيق", isGps)
                } else {
                    fusedLocationClient.lastLocation.addOnSuccessListener { cached ->
                        if (cached != null) {
                            applyPreciseLocation(cached, "GPS دقيق", cached.provider == LocationManager.GPS_PROVIDER)
                        } else if (!hasValidLocation) {
                            fetchNetworkIpLocationIfNeeded()
                        }
                    }
                }
            }
            .addOnFailureListener {
                if (!hasValidLocation) fetchNetworkIpLocationIfNeeded()
            }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms.containsKey(Manifest.permission.ACCESS_FINE_LOCATION) ||
            perms.containsKey(Manifest.permission.ACCESS_COARSE_LOCATION)
        ) {
            hasLocationPermission = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            refreshLocation()
        }
        if (perms.containsKey(Manifest.permission.CAMERA)) {
            val camGranted = perms[Manifest.permission.CAMERA] == true
            hasCameraPermission = camGranted
            if (camGranted) isArMode = true
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) isArMode = true
    }

    LaunchedEffect(Unit) {
        val missingPermissions = buildList {
            if (!hasLocationPermission) {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (!hasCameraPermission) {
                add(Manifest.permission.CAMERA)
            }
        }
        if (hasLocationPermission) refreshLocation()
        if (missingPermissions.isNotEmpty()) {
            locationPermissionLauncher.launch(missingPermissions.toTypedArray())
        }
    }

    DisposableEffect(hasLocationPermission) {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val isGps = location.provider == LocationManager.GPS_PROVIDER
                applyPreciseLocation(location, if (isGps) "GPS مباشر" else "الشبكة المباشرة", isGps)
            }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) { isGpsEnabled = true }
            override fun onProviderDisabled(provider: String) {}
        }

        if (hasLocationPermission) {
            try {
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1500L, 1f, listener, Looper.getMainLooper())
                }
                if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 2500L, 3f, listener, Looper.getMainLooper())
                }
            } catch (_: SecurityException) {}
        }

        onDispose {
            try { lm.removeUpdates(listener) } catch (_: Exception) {}
        }
    }

    // إدارة المستشعرات مرتبطة بدورة حياة الشاشة (ON_RESUME / ON_PAUSE)
    // مع دمج RV + Gravity + Magnetometer ومراقب الانجراف (Drift Watchdog) وإعادة تعيين المحاور لدوران الشاشة
    val latestDeclination by rememberUpdatedState(magneticDeclination)
    val latestArMode by rememberUpdatedState(isArMode)

    DisposableEffect(lifecycleOwner) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && ((gravitySensor == null && accelSensor == null) || magSensor == null)) {
            hasSensor = false
        }

        val fusion = QiblaHeadingFusion()
        val rvMatrix = FloatArray(9)
        val magMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        val gravityVec = FloatArray(3)
        val magVec = FloatArray(3)
        var hasGravity = false
        var hasMag = false
        var lastRvHeading: Float? = null
        var lastMagHeading: Float? = null
        var lastFieldStrength = 0f
        var localMagAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        var registered = false

        fun applyDisplayRotation(source: FloatArray): FloatArray {
            val rotation = getDisplayRotation(context)
            return when (rotation) {
                Surface.ROTATION_90 -> {
                    SensorManager.remapCoordinateSystem(source, SensorManager.AXIS_Y, SensorManager.AXIS_MINUS_X, remappedMatrix)
                    remappedMatrix
                }
                Surface.ROTATION_180 -> {
                    SensorManager.remapCoordinateSystem(source, SensorManager.AXIS_MINUS_X, SensorManager.AXIS_MINUS_Y, remappedMatrix)
                    remappedMatrix
                }
                Surface.ROTATION_270 -> {
                    SensorManager.remapCoordinateSystem(source, SensorManager.AXIS_MINUS_Y, SensorManager.AXIS_X, remappedMatrix)
                    remappedMatrix
                }
                else -> source
            }
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val nowMs = SystemClock.elapsedRealtime()
                var activeMatrix: FloatArray? = null

                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rvMatrix, event.values)
                        val m = applyDisplayRotation(rvMatrix)
                        lastRvHeading = QiblaMathUtils.extractHorizontalHeading(m, isCameraMode = latestArMode)
                        activeMatrix = m
                    }
                    Sensor.TYPE_GRAVITY -> {
                        System.arraycopy(event.values, 0, gravityVec, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (gravitySensor == null) {
                            lowPassFilter(event.values, gravityVec, 0.08f)
                            hasGravity = true
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        localMagAccuracy = event.accuracy
                        magAccuracy = event.accuracy
                        val bx = event.values[0]
                        val by = event.values[1]
                        val bz = event.values[2]
                        lastFieldStrength = sqrt(bx * bx + by * by + bz * bz)
                        isMagneticInterfered = QiblaMathUtils.isMagneticFieldInterfered(lastFieldStrength)
                        lowPassFilter(event.values, magVec, 0.14f)
                        hasMag = true
                    }
                }

                if (hasGravity && hasMag) {
                    if (SensorManager.getRotationMatrix(magMatrix, null, gravityVec, magVec)) {
                        val m = applyDisplayRotation(magMatrix)
                        lastMagHeading = QiblaMathUtils.extractHorizontalHeading(m, isCameraMode = latestArMode)
                        if (activeMatrix == null) activeMatrix = m
                    }
                }

                val matrixForTilt = activeMatrix ?: return
                val output = fusion.update(
                    nowMs = nowMs,
                    rvHeadingDeg = lastRvHeading,
                    magHeadingDeg = lastMagHeading,
                    fieldStrengthMicroTesla = lastFieldStrength,
                    magAccuracy = localMagAccuracy
                )

                val elevationDeg = QiblaMathUtils.extractCameraElevationDegrees(matrixForTilt)
                SensorManager.getOrientation(matrixForTilt, orientationAngles)
                val pitchDeg = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                val rollDeg = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

                val trueAzimuth = QiblaMathUtils.normalize360(
                    (output.headingDeg + latestDeclination).toDouble()
                ).toFloat()

                smoothAzimuth = trueAzimuth
                smoothElevation += (elevationDeg - smoothElevation) * 0.22f
                smoothPitch += (pitchDeg - smoothPitch) * 0.18f
                smoothRoll += (rollDeg - smoothRoll) * 0.18f
                hasAzimuthFix = output.isReady
                fusionSourceLabel = output.sourceLabelAr
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    localMagAccuracy = accuracy
                    magAccuracy = accuracy
                }
            }
        }

        fun registerSensors() {
            if (registered) return
            fusion.reset()
            hasAzimuthFix = false
            hasGravity = false
            hasMag = false
            lastRvHeading = null
            lastMagHeading = null

            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
            }
            if (gravitySensor != null) {
                sensorManager.registerListener(listener, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
            } else if (accelSensor != null) {
                sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_GAME)
            }
            if (magSensor != null) {
                sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_GAME)
            }
            registered = true
        }

        fun unregisterSensors() {
            if (!registered) return
            sensorManager.unregisterListener(listener)
            registered = false
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> registerSensors()
                Lifecycle.Event.ON_PAUSE -> unregisterSensors()
                else -> Unit
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            registerSensors()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregisterSensors()
        }
    }

    val activeAccentColor by animateColorAsState(
        targetValue = if (isAligned) colors.completed else colors.gold,
        animationSpec = tween(150),
        label = "AccentColor"
    )

    val degreePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val cardinalPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Scaffold(
        containerColor = colors.bg,
        topBar = {
            Column(modifier = Modifier.background(colors.bg)) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "اتجاه القبلة",
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = colors.inkPrimary,
                                letterSpacing = 0.sp
                            )
                            Text(
                                text = cityName,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 11.5.sp,
                                color = colors.inkSecondary
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "رجوع",
                                tint = colors.inkPrimary
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { refreshLocation() }) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "تحديث الموقع",
                                tint = colors.gold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.bg)
                )
                SubtleTopHairline(color = colors.border)
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg)
                .padding(padding)
        ) {
            if (isArMode && hasCameraPermission) {
                CameraPreviewSurface(
                    modifier = Modifier.fillMaxSize(),
                    onHorizontalFovMeasured = { fov -> cameraHorizontalFov = fov }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val centerX = w / 2f
                val centerY = h * 0.44f

                drawHorizonRibbon(
                    width = w,
                    azimuth = smoothAzimuth,
                    qiblaBearing = qiblaBearing,
                    sunAzimuth = sunPosition?.takeIf { it.altitudeDeg > -2f }?.azimuthDeg,
                    accentColor = activeAccentColor,
                    colors = colors,
                    isArMode = isArMode,
                    degreePaint = degreePaint
                )

                if (isArMode) {
                    drawArQiblaFinderOverlay(
                        centerX = centerX,
                        centerY = centerY,
                        angleDelta = angleDelta,
                        elevationDeg = smoothElevation,
                        horizontalFov = cameraHorizontalFov,
                        isAligned = isAligned,
                        accentColor = activeAccentColor,
                        colors = colors
                    )
                    drawBottomPerspectiveRadar(
                        centerX = centerX,
                        centerY = h * 0.72f,
                        radius = min(w, h) * 0.12f,
                        azimuth = smoothAzimuth,
                        qiblaBearing = qiblaBearing,
                        accentColor = activeAccentColor,
                        colors = colors
                    )
                } else {
                    drawLuxuryQiblaCompass(
                        centerX = centerX,
                        centerY = centerY,
                        azimuth = smoothAzimuth,
                        angleDelta = angleDelta,
                        sunAzimuth = sunPosition?.takeIf { it.altitudeDeg > -2f }?.azimuthDeg,
                        pitch = smoothPitch,
                        roll = smoothRoll,
                        isAligned = isAligned,
                        accentColor = activeAccentColor,
                        colors = colors,
                        cardinalPaint = cardinalPaint
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp, start = 16.dp, end = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.bgElevated.copy(alpha = 0.94f))
                        .border(0.8.dp, colors.borderGold, RoundedCornerShape(50))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ModeChip(
                        title = "البوصلة",
                        icon = AppIcons.Explore,
                        selected = !isArMode,
                        colors = colors,
                        onClick = { isArMode = false }
                    )
                    ModeChip(
                        title = "الكاميرا (AR)",
                        icon = AppIcons.CameraAlt,
                        selected = isArMode,
                        colors = colors,
                        onClick = {
                            if (hasCameraPermission) isArMode = true
                            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isAligned) colors.completedSoft else colors.surface.copy(alpha = 0.92f),
                    border = BorderStroke(0.8.dp, activeAccentColor.copy(alpha = 0.65f))
                ) {
                    val guidanceText = when {
                        !hasSensor -> "الجهاز لا يدعم مستشعر البوصلة"
                        !hasValidLocation -> "جاري تحديد الموقع..."
                        !hasAzimuthFix -> "جاري تثبيت الاتجاه..."
                        isAligned -> "أنت باتجاه القبلة"
                        angleDelta > 0 -> "استدر يميناً ${absDelta.roundToInt()}°"
                        else -> "استدر يساراً ${absDelta.roundToInt()}°"
                    }
                    Text(
                        text = guidanceText,
                        fontFamily = PlexArabicFontFamily,
                        color = if (isAligned) colors.completed else colors.inkPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                if (needsCalibration && hasSensor) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.warningSoft,
                        border = BorderStroke(0.8.dp, colors.warning.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.WarningAmber,
                                contentDescription = "تنبيه",
                                tint = colors.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isMagneticInterfered) {
                                    "تداخل مغناطيسي قريب. أبعد الهاتف عن المعادن أو استخدم الشمس للتأكيد."
                                } else {
                                    "دقة البوصلة منخفضة. حرّك الهاتف بشكل رقم 8 للمعايرة."
                                },
                                fontFamily = PlexArabicFontFamily,
                                color = colors.inkPrimary,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isGpsEnabled || !hasLocationPermission) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (!hasLocationPermission) {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                } else {
                                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surface.copy(alpha = 0.96f),
                        border = BorderStroke(0.8.dp, colors.borderGold)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(AppIcons.MyLocation, contentDescription = null, tint = colors.gold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (!hasLocationPermission) "امنح صلاحية الموقع للدقة الكاملة"
                                    else "فعّل خدمة GPS للدقة الكاملة",
                                    fontFamily = PlexArabicFontFamily,
                                    fontSize = 12.sp,
                                    color = colors.inkPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Text(
                                text = "تفعيل",
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.gold
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface.copy(alpha = 0.95f),
                    border = BorderStroke(0.8.dp, colors.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QiblaStatItem(
                                label = "زاوية القبلة",
                                value = if (hasValidLocation) "${qiblaBearing.roundToInt()}°" else "--°",
                                valueColor = colors.gold,
                                labelColor = colors.inkSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(32.dp)
                                    .background(colors.border)
                            )
                            QiblaStatItem(
                                label = "اتجاهك",
                                value = if (hasAzimuthFix) "${smoothAzimuth.roundToInt()}°" else "--°",
                                valueColor = activeAccentColor,
                                labelColor = colors.inkSecondary
                            )
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(32.dp)
                                    .background(colors.border)
                            )
                            QiblaStatItem(
                                label = "المسافة للكعبة",
                                value = if (hasValidLocation) "${String.format(Locale.US, "%,d", distanceKm.roundToInt())} كم" else "-- كم",
                                valueColor = colors.inkPrimary,
                                labelColor = colors.inkSecondary
                            )
                        }

                        if (hasValidLocation && sunPosition != null && sunPosition.altitudeDeg > -2f) {
                            SubtleTopHairline(color = colors.border)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.WbSunny,
                                    contentDescription = "الشمس",
                                    tint = colors.gold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "تأكيد بالشمس: ${SolarAstronomyUtils.describeQiblaRelativeToSun(qiblaBearing, sunPosition.azimuthDeg)}",
                                    fontFamily = PlexArabicFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.inkPrimary
                                )
                            }
                        }

                        SubtleTopHairline(color = colors.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = locationSource,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 11.sp,
                                color = colors.inkSecondary
                            )
                            Text(
                                text = fusionSourceLabel,
                                fontFamily = PlexArabicFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isMagneticInterfered) colors.warning else colors.completed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    colors: NabdPalette,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) colors.gold else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) colors.onGold else colors.inkPrimary,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = title,
            fontFamily = PlexArabicFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) colors.onGold else colors.inkPrimary
        )
    }
}

@Composable
private fun QiblaStatItem(
    label: String,
    value: String,
    valueColor: Color,
    labelColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = PlexArabicFontFamily,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
        Text(
            text = label,
            fontFamily = PlexArabicFontFamily,
            fontSize = 11.sp,
            color = labelColor,
            textAlign = TextAlign.Center
        )
    }
}

private fun DrawScope.drawHorizonRibbon(
    width: Float,
    azimuth: Float,
    qiblaBearing: Float,
    sunAzimuth: Float?,
    accentColor: Color,
    colors: NabdPalette,
    isArMode: Boolean,
    degreePaint: Paint
) {
    val barHeight = 36.dp.toPx()
    drawRect(
        color = colors.bgElevated.copy(alpha = if (isArMode) 0.85f else 1f),
        topLeft = Offset(0f, 0f),
        size = Size(width, barHeight)
    )
    drawLine(
        color = colors.border,
        start = Offset(0f, barHeight),
        end = Offset(width, barHeight),
        strokeWidth = 0.8.dp.toPx()
    )

    val fovDeg = 90f
    val pxPerDeg = width / fovDeg
    val centerX = width / 2f

    val startDeg = (azimuth - fovDeg / 2f).toInt() - 15
    val endDeg = (azimuth + fovDeg / 2f).toInt() + 15
    for (deg in startDeg..endDeg) {
        if (deg % 15 == 0) {
            val normDeg = (deg % 360 + 360) % 360
            val diff = ((normDeg - azimuth + 540f) % 360f) - 180f
            if (abs(diff) <= fovDeg / 2f) {
                val x = centerX + diff * pxPerDeg
                val isCardinal = normDeg % 90 == 0
                drawLine(
                    color = if (isCardinal) colors.gold else colors.inkMuted.copy(alpha = 0.55f),
                    start = Offset(x, barHeight - if (isCardinal) 12.dp.toPx() else 7.dp.toPx()),
                    end = Offset(x, barHeight),
                    strokeWidth = if (isCardinal) 1.8.dp.toPx() else 1.dp.toPx()
                )
                val label = when (normDeg) {
                    0 -> "ش"
                    90 -> "ق"
                    180 -> "ج"
                    270 -> "غ"
                    else -> null
                }
                if (label != null) {
                    degreePaint.textSize = 11.dp.toPx()
                    degreePaint.color = colors.gold.toArgb()
                    drawContext.canvas.nativeCanvas.drawText(label, x, 16.dp.toPx(), degreePaint)
                }
            }
        }
    }

    // علامة موقع الشمس على شريط الأفق إذا كانت فوق الأفق
    if (sunAzimuth != null) {
        val sunDiff = ((sunAzimuth - azimuth + 540f) % 360f) - 180f
        if (abs(sunDiff) <= fovDeg / 2f) {
            val sx = centerX + sunDiff * pxPerDeg
            drawCircle(
                color = colors.gold,
                radius = 4.dp.toPx(),
                center = Offset(sx, barHeight - 20.dp.toPx())
            )
        }
    }

    val qiblaDiff = ((qiblaBearing - azimuth + 540f) % 360f) - 180f
    val clampedX = (centerX + qiblaDiff * pxPerDeg).coerceIn(14.dp.toPx(), width - 14.dp.toPx())
    drawCircle(
        color = accentColor,
        radius = 5.dp.toPx(),
        center = Offset(clampedX, barHeight - 6.dp.toPx())
    )

    drawLine(
        color = accentColor,
        start = Offset(centerX, 0f),
        end = Offset(centerX, barHeight),
        strokeWidth = 2.dp.toPx()
    )
}

private fun DrawScope.drawLuxuryQiblaCompass(
    centerX: Float,
    centerY: Float,
    azimuth: Float,
    angleDelta: Float,
    sunAzimuth: Float?,
    pitch: Float,
    roll: Float,
    isAligned: Boolean,
    accentColor: Color,
    colors: NabdPalette,
    cardinalPaint: Paint
) {
    val outerRadius = min(size.width, size.height) * 0.34f
    val center = Offset(centerX, centerY)
    val arcRadius = outerRadius + 16.dp.toPx()

    drawCircle(
        color = colors.track,
        radius = arcRadius,
        center = center,
        style = Stroke(width = 3.dp.toPx())
    )
    if (!isAligned) {
        drawArc(
            color = colors.gold,
            startAngle = -90f,
            sweepAngle = angleDelta,
            useCenter = false,
            topLeft = Offset(centerX - arcRadius, centerY - arcRadius),
            size = Size(arcRadius * 2f, arcRadius * 2f),
            style = Stroke(
                width = 4.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            )
        )
    } else {
        drawCircle(
            color = colors.completed,
            radius = arcRadius,
            center = center,
            style = Stroke(width = 4.dp.toPx())
        )
    }

    drawCircle(
        color = colors.surface,
        radius = outerRadius,
        center = center
    )
    drawCircle(
        color = if (isAligned) colors.completed else colors.borderGold,
        radius = outerRadius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )

    rotate(degrees = -azimuth, pivot = center) {
        for (i in 0 until 72) {
            val angleDeg = i * 5f
            val angleRad = Math.toRadians((angleDeg - 90f).toDouble())
            val isMajor = i % 18 == 0
            val isMedium = i % 6 == 0
            val tickLen = when {
                isMajor -> 14.dp.toPx()
                isMedium -> 9.dp.toPx()
                else -> 4.dp.toPx()
            }
            val startR = outerRadius - 6.dp.toPx()
            val endR = startR - tickLen
            val sx = centerX + (startR * cos(angleRad)).toFloat()
            val sy = centerY + (startR * sin(angleRad)).toFloat()
            val ex = centerX + (endR * cos(angleRad)).toFloat()
            val ey = centerY + (endR * sin(angleRad)).toFloat()

            drawLine(
                color = when {
                    i == 0 -> colors.completed
                    isMajor -> colors.gold
                    isMedium -> colors.inkSecondary
                    else -> colors.inkMuted.copy(alpha = 0.45f)
                },
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val labels = listOf(0f to "ش", 90f to "ق", 180f to "ج", 270f to "غ")
        val textRadius = outerRadius - 32.dp.toPx()
        cardinalPaint.textSize = 14.dp.toPx()
        for ((deg, lbl) in labels) {
            val rad = Math.toRadians((deg - 90f).toDouble())
            val tx = centerX + (textRadius * cos(rad)).toFloat()
            val ty = centerY + (textRadius * sin(rad)).toFloat() + 5.dp.toPx()
            cardinalPaint.color = if (deg == 0f) colors.completed.toArgb() else colors.gold.toArgb()
            drawContext.canvas.nativeCanvas.drawText(lbl, tx, ty, cardinalPaint)
        }

        // مؤشر الشمس الفلكي الحقيقي على القرص للتحقق البصري (مقاوم 100% لأي تشويش مغناطيسي)
        if (sunAzimuth != null) {
            val sunRad = Math.toRadians((sunAzimuth - 90f).toDouble())
            val sunDist = outerRadius - 6.dp.toPx()
            val sunCenter = Offset(
                centerX + (sunDist * cos(sunRad)).toFloat(),
                centerY + (sunDist * sin(sunRad)).toFloat()
            )
            drawCircle(
                color = colors.bg,
                radius = 9.dp.toPx(),
                center = sunCenter
            )
            drawCircle(
                color = colors.gold,
                radius = 5.dp.toPx(),
                center = sunCenter
            )
            drawCircle(
                color = colors.gold,
                radius = 9.dp.toPx(),
                center = sunCenter,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }

    rotate(degrees = angleDelta, pivot = center) {
        drawLine(
            color = accentColor.copy(alpha = 0.7f),
            start = Offset(centerX, centerY),
            end = Offset(centerX, centerY - outerRadius * 0.78f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        val needleTop = centerY - outerRadius * 0.54f
        val needleBottom = centerY + outerRadius * 0.34f
        val needleHalfW = 9.dp.toPx()

        val northNeedle = Path().apply {
            moveTo(centerX, needleTop)
            lineTo(centerX + needleHalfW, centerY)
            lineTo(centerX - needleHalfW, centerY)
            close()
        }
        drawPath(northNeedle, color = accentColor)

        val southNeedle = Path().apply {
            moveTo(centerX, needleBottom)
            lineTo(centerX + needleHalfW * 0.72f, centerY)
            lineTo(centerX - needleHalfW * 0.72f, centerY)
            close()
        }
        drawPath(southNeedle, color = colors.track)

        val kaabaCenter = Offset(centerX, centerY - outerRadius - 16.dp.toPx())
        drawKaabaIcon(
            center = kaabaCenter,
            boxSize = 30.dp.toPx(),
            accentColor = accentColor,
            colors = colors
        )
    }

    // عدسة المحاذاة العلوية الثابتة عند الساعة 12
    drawCircle(
        color = accentColor,
        radius = 20.dp.toPx(),
        center = Offset(centerX, centerY - outerRadius - 16.dp.toPx()),
        style = Stroke(width = 1.5.dp.toPx())
    )

    // ميزان استواء الهاتف
    val bubbleMaxOffset = outerRadius * 0.2f
    val bubbleX = centerX + (roll / 45f).coerceIn(-1f, 1f) * bubbleMaxOffset
    val bubbleY = centerY + (pitch / 45f).coerceIn(-1f, 1f) * bubbleMaxOffset

    drawCircle(
        color = colors.bgElevated,
        radius = bubbleMaxOffset + 8.dp.toPx(),
        center = center
    )
    drawCircle(
        color = colors.borderGold,
        radius = bubbleMaxOffset + 8.dp.toPx(),
        center = center,
        style = Stroke(width = 1.dp.toPx())
    )
    drawCircle(
        color = accentColor,
        radius = 6.dp.toPx(),
        center = Offset(bubbleX, bubbleY)
    )
    drawCircle(
        color = colors.goldMuted,
        radius = 2.5.dp.toPx(),
        center = center
    )
}

private fun DrawScope.drawArQiblaFinderOverlay(
    centerX: Float,
    centerY: Float,
    angleDelta: Float,
    elevationDeg: Float,
    horizontalFov: Float,
    isAligned: Boolean,
    accentColor: Color,
    colors: NabdPalette
) {
    val center = Offset(centerX, centerY)
    val reticleRadius = 52.dp.toPx()

    val safeFov = horizontalFov.coerceIn(40f, 80f)
    val pxPerDegX = size.width / safeFov
    val rawKaabaX = centerX + angleDelta * pxPerDegX
    val rawKaabaY = (centerY + (elevationDeg.coerceIn(-35f, 35f) * (size.height / (safeFov * 1.45f))))
        .coerceIn(130.dp.toPx(), size.height * 0.64f)

    val clampedKaabaX = rawKaabaX.coerceIn(48.dp.toPx(), size.width - 48.dp.toPx())
    val kaabaPos = Offset(clampedKaabaX, rawKaabaY)

    if (!isAligned) {
        drawLine(
            color = colors.gold,
            start = center,
            end = kaabaPos,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
        )
    }

    drawCircle(
        color = accentColor.copy(alpha = if (isAligned) 0.2f else 0.06f),
        radius = reticleRadius,
        center = center
    )
    drawCircle(
        color = accentColor,
        radius = reticleRadius,
        center = center,
        style = Stroke(width = if (isAligned) 3.dp.toPx() else 1.8.dp.toPx())
    )

    drawKaabaIcon(
        center = kaabaPos,
        boxSize = 44.dp.toPx(),
        accentColor = accentColor,
        colors = colors
    )
}

private fun DrawScope.drawBottomPerspectiveRadar(
    centerX: Float,
    centerY: Float,
    radius: Float,
    azimuth: Float,
    qiblaBearing: Float,
    accentColor: Color,
    colors: NabdPalette
) {
    val center = Offset(centerX, centerY)
    drawCircle(
        color = colors.bg.copy(alpha = 0.8f),
        radius = radius,
        center = center
    )
    drawCircle(
        color = colors.borderGold,
        radius = radius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )

    val fovPath = Path().apply {
        moveTo(centerX, centerY)
        lineTo(centerX - radius * 0.55f, centerY - radius * 0.82f)
        lineTo(centerX + radius * 0.55f, centerY - radius * 0.82f)
        close()
    }
    drawPath(fovPath, color = accentColor.copy(alpha = 0.2f))

    val relAngleRad = Math.toRadians((qiblaBearing - azimuth - 90f).toDouble())
    val kx = centerX + (radius * 0.82f * cos(relAngleRad)).toFloat()
    val ky = centerY + (radius * 0.82f * sin(relAngleRad)).toFloat()
    drawLine(
        color = accentColor,
        start = center,
        end = Offset(kx, ky),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(
        color = accentColor,
        radius = 4.dp.toPx(),
        center = Offset(kx, ky)
    )
    drawCircle(
        color = colors.inkPrimary,
        radius = 3.dp.toPx(),
        center = center
    )
}

private fun DrawScope.drawKaabaIcon(
    center: Offset,
    boxSize: Float,
    accentColor: Color,
    colors: NabdPalette
) {
    drawCircle(
        color = colors.bg,
        radius = boxSize * 0.65f,
        center = center
    )
    drawCircle(
        color = accentColor,
        radius = boxSize * 0.65f,
        center = center,
        style = Stroke(width = 1.8.dp.toPx())
    )

    val cubeW = boxSize * 0.6f
    val cubeH = boxSize * 0.66f
    val topLeft = Offset(center.x - cubeW / 2f, center.y - cubeH / 2f)
    drawRoundRect(
        color = Color(0xFF101413),
        topLeft = topLeft,
        size = Size(cubeW, cubeH),
        cornerRadius = CornerRadius(3.dp.toPx())
    )
    drawRoundRect(
        color = colors.gold.copy(alpha = 0.85f),
        topLeft = topLeft,
        size = Size(cubeW, cubeH),
        cornerRadius = CornerRadius(3.dp.toPx()),
        style = Stroke(width = 1.dp.toPx())
    )

    val bandY = topLeft.y + cubeH * 0.26f
    drawLine(
        color = colors.gold,
        start = Offset(topLeft.x + 2.dp.toPx(), bandY),
        end = Offset(topLeft.x + cubeW - 2.dp.toPx(), bandY),
        strokeWidth = 2.5.dp.toPx()
    )

    val doorW = cubeW * 0.24f
    val doorH = cubeH * 0.34f
    drawRoundRect(
        color = colors.gold,
        topLeft = Offset(center.x + cubeW * 0.05f, topLeft.y + cubeH * 0.48f),
        size = Size(doorW, doorH),
        cornerRadius = CornerRadius(1.5.dp.toPx())
    )
}

@Suppress("DEPRECATION")
private fun getDisplayRotation(context: Context): Int {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display?.rotation ?: Surface.ROTATION_0
        } else {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            wm.defaultDisplay.rotation
        }
    } catch (_: Exception) {
        Surface.ROTATION_0
    }
}

@SuppressLint("MissingPermission")
@Composable
private fun CameraPreviewSurface(
    modifier: Modifier = Modifier,
    onHorizontalFovMeasured: (Float) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraHolder = remember { arrayOfNulls<CameraDevice>(1) }
    val sessionHolder = remember { arrayOfNulls<CameraCaptureSession>(1) }
    val textureViewHolder = remember { arrayOfNulls<TextureView>(1) }
    val previewSizeHolder = remember { intArrayOf(1280, 720) }
    val isOpeningHolder = remember { booleanArrayOf(false) }

    fun closeCameraSafely() {
        isOpeningHolder[0] = false
        try { sessionHolder[0]?.close() } catch (_: Exception) {}
        sessionHolder[0] = null
        try { cameraHolder[0]?.close() } catch (_: Exception) {}
        cameraHolder[0] = null
    }

    fun startCameraIfReady(tv: TextureView) {
        if (cameraHolder[0] != null || isOpeningHolder[0]) return
        val surface = tv.surfaceTexture ?: return
        if (!tv.isAvailable || tv.width <= 0 || tv.height <= 0) return
        isOpeningHolder[0] = true
        openRearCamera(
            context = context,
            textureView = tv,
            surfaceTexture = surface,
            viewWidth = tv.width,
            viewHeight = tv.height,
            onPreviewSizeChosen = { pw, ph ->
                previewSizeHolder[0] = pw
                previewSizeHolder[1] = ph
            },
            onFovMeasured = onHorizontalFovMeasured
        ) { cam, session ->
            isOpeningHolder[0] = false
            cameraHolder[0] = cam
            sessionHolder[0] = session
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> textureViewHolder[0]?.let { startCameraIfReady(it) }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> closeCameraSafely()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            closeCameraSafely()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                textureViewHolder[0] = this
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
                        startCameraIfReady(this@apply)
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
                        applyCenterCropTransform(this@apply, previewSizeHolder[0], previewSizeHolder[1], width, height)
                    }

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        closeCameraSafely()
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
                }
            }
        }
    )
}

private fun applyCenterCropTransform(
    textureView: TextureView,
    previewW: Int,
    previewH: Int,
    viewWidth: Int,
    viewHeight: Int
): Float {
    if (viewWidth <= 0 || viewHeight <= 0 || previewW <= 0 || previewH <= 0) return 1f
    val matrix = Matrix()
    val centerX = viewWidth / 2f
    val centerY = viewHeight / 2f
    val bufferAspect = previewH.toFloat() / previewW.toFloat()
    val viewAspect = viewWidth.toFloat() / viewHeight.toFloat()
    val scaleX = if (bufferAspect > viewAspect) bufferAspect / viewAspect else 1f
    val scaleY = if (bufferAspect < viewAspect) viewAspect / bufferAspect else 1f
    matrix.setScale(scaleX, scaleY, centerX, centerY)
    textureView.setTransform(matrix)
    return scaleX
}

@SuppressLint("MissingPermission")
private fun openRearCamera(
    context: Context,
    textureView: TextureView,
    surfaceTexture: SurfaceTexture,
    viewWidth: Int,
    viewHeight: Int,
    onPreviewSizeChosen: (Int, Int) -> Unit,
    onFovMeasured: (Float) -> Unit,
    onOpened: (CameraDevice?, CameraCaptureSession?) -> Unit
) {
    try {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            val chars = manager.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: manager.cameraIdList.firstOrNull() ?: run {
            onOpened(null, null)
            return
        }

        val chars = manager.getCameraCharacteristics(cameraId)
        val streamMap = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val availableSizes = streamMap?.getOutputSizes(SurfaceTexture::class.java).orEmpty()
        val chosenSize = availableSizes
            .filter { it.width <= 1920 && it.height <= 1080 }
            .maxByOrNull { it.width * it.height }
            ?: availableSizes.firstOrNull()

        val previewW = chosenSize?.width ?: 1280
        val previewH = chosenSize?.height ?: 720
        onPreviewSizeChosen(previewW, previewH)
        surfaceTexture.setDefaultBufferSize(previewW, previewH)

        val cropScaleX = applyCenterCropTransform(textureView, previewW, previewH, viewWidth, viewHeight)

        val sensorSize = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        val focalLengths = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
        val focalLength = focalLengths?.firstOrNull()
        if (sensorSize != null && focalLength != null && focalLength > 0f) {
            val portraitSensorWidth = min(sensorSize.width, sensorSize.height).toDouble()
            val rawHalfTan = portraitSensorWidth / (2.0 * focalLength.toDouble())
            val effectiveFovRad = 2.0 * atan(rawHalfTan / cropScaleX.coerceAtLeast(1f).toDouble())
            val fovDeg = Math.toDegrees(effectiveFovRad).toFloat().coerceIn(38f, 75f)
            onFovMeasured(fovDeg)
        }

        val previewSurface = Surface(surfaceTexture)
        val mainHandler = Handler(Looper.getMainLooper())

        manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
            override fun onOpened(camera: CameraDevice) {
                try {
                    val requestBuilder = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                        addTarget(previewSurface)
                        set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                    }
                    @Suppress("DEPRECATION")
                    camera.createCaptureSession(
                        listOf(previewSurface),
                        object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                try {
                                    session.setRepeatingRequest(requestBuilder.build(), null, mainHandler)
                                    onOpened(camera, session)
                                } catch (_: Exception) {
                                    onOpened(camera, null)
                                }
                            }
                            override fun onConfigureFailed(session: CameraCaptureSession) {
                                onOpened(camera, null)
                            }
                        },
                        mainHandler
                    )
                } catch (_: Exception) {
                    camera.close()
                    onOpened(null, null)
                }
            }

            override fun onDisconnected(camera: CameraDevice) {
                camera.close()
                onOpened(null, null)
            }

            override fun onError(camera: CameraDevice, error: Int) {
                camera.close()
                onOpened(null, null)
            }
        }, mainHandler)
    } catch (_: Exception) {
        onOpened(null, null)
    }
}

private fun lowPassFilter(input: FloatArray, output: FloatArray, alpha: Float) {
    for (i in input.indices) {
        output[i] = output[i] + alpha * (input[i] - output[i])
    }
}
