package com.example.assistant

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.FileProvider
import com.example.data.model.InstalledAppInfo
import com.example.data.model.WeatherReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.pow

class DeviceAssistantController(private val context: Context) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    fun getLaunchableApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        return resolveInfos
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != context.packageName }
            .map { info ->
                InstalledAppInfo(
                    appName = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    icon = runCatching { info.loadIcon(pm) }.getOrNull()
                )
            }
            .sortedBy { it.appName.lowercase() }
    }

    fun launchAppByPackage(packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
    }

    fun findAndLaunchApp(query: String, apps: List<InstalledAppInfo>): InstalledAppInfo? {
        val clean = query.trim().lowercase()
        if (clean.isEmpty()) return null
        val aliasMap = mapOf(
            "youtube" to "com.google.android.youtube",
            "yt music" to "com.google.android.apps.youtube.music",
            "youtube music" to "com.google.android.apps.youtube.music",
            "whatsapp" to "com.whatsapp",
            "chrome" to "com.android.chrome",
            "maps" to "com.google.android.apps.maps",
            "google maps" to "com.google.android.apps.maps",
            "instagram" to "com.instagram.android",
            "facebook" to "com.facebook.katana",
            "play store" to "com.android.vending",
            "settings" to "com.android.settings"
        )
        aliasMap[clean]?.let { pkg ->
            apps.firstOrNull { it.packageName == pkg }?.let { app ->
                if (launchAppByPackage(app.packageName)) return app
            }
        }
        val matched = apps.firstOrNull { it.appName.lowercase() == clean }
            ?: apps.firstOrNull { it.appName.lowercase().contains(clean) }
            ?: apps.firstOrNull { clean.contains(it.appName.lowercase()) }
        if (matched != null && launchAppByPackage(matched.packageName)) {
            return matched
        }
        if (clean.contains("setting")) {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            return InstalledAppInfo("Settings", "com.android.settings")
        }
        return null
    }

    fun openYouTubeSearch(query: String, preferMusic: Boolean): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val targetUrl = if (preferMusic) {
            "https://music.youtube.com/search?q=$encoded"
        } else {
            "https://www.youtube.com/results?search_query=$encoded"
        }
        val preferredPkg = if (preferMusic) {
            "com.google.android.apps.youtube.music"
        } else {
            "com.google.android.youtube"
        }

        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            setPackage(preferredPkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(appIntent); true }.getOrDefault(false)) {
            return if (preferMusic) "YouTube Music mein \"$query\" khol diya hai." else "YouTube par \"$query\" search khol diya hai."
        }

        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (runCatching { context.startActivity(browserIntent); true }.getOrDefault(false)) {
            "Browser mein YouTube search \"$query\" khol diya hai."
        } else {
            "YouTube ya Browser app nahi mila."
        }
    }

    fun launchYouTubeHome(preferMusic: Boolean): Boolean {
        val pkg = if (preferMusic) "com.google.android.apps.youtube.music" else "com.google.android.youtube"
        if (launchAppByPackage(pkg)) return true
        val fallbackUrl = if (preferMusic) "https://music.youtube.com" else "https://www.youtube.com"
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    fun dispatchMediaControl(command: String): String {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val keyCode = when (command.lowercase()) {
            "pause", "stop" -> KeyEvent.KEYCODE_MEDIA_PAUSE
            "resume", "play" -> KeyEvent.KEYCODE_MEDIA_PLAY
            "next", "skip" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "previous", "prev", "back" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        return "Media control ($command) bheja gaya hai (active music player par lagu hoga)."
    }

    fun setFlashlight(turnOn: Boolean): Result<Boolean> {
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: error("Is device mein flashlight hardware nahi mila.")
            cameraManager.setTorchMode(cameraId, turnOn)
            turnOn
        }
    }

    fun adjustVolume(direction: String): String {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        when (direction.lowercase()) {
            "up", "increase", "badhao" -> audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_RAISE,
                AudioManager.FLAG_SHOW_UI
            )
            "down", "decrease", "kam" -> audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_LOWER,
                AudioManager.FLAG_SHOW_UI
            )
            "mute" -> audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_MUTE,
                AudioManager.FLAG_SHOW_UI
            )
            else -> audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_SAME,
                AudioManager.FLAG_SHOW_UI
            )
        }
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val pct = (current * 100) / max
        return "Media volume ab $pct% par hai."
    }

    fun getBatterySummary(): String {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val tempC = tempTenths / 10.0
        return if (pct >= 0) {
            "Battery $pct% hai (${if (charging) "Charging par hai" else "Discharging"}), temperature ${tempC}°C."
        } else {
            "Battery info unavailable."
        }
    }

    fun getFormattedDateTime(): String {
        val fmt = SimpleDateFormat("EEEE, dd MMM yyyy • hh:mm a", Locale.getDefault())
        return fmt.format(Date())
    }

    fun setAlarm(hour: Int, minute: Int, label: String): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openCalendarEventDraft(title: String): Boolean {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openDialer(phoneNumber: String): Boolean {
        val clean = phoneNumber.replace(Regex("[^0-9+*#]"), "")
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openSmsDraft(phoneNumber: String, message: String): Boolean {
        val clean = phoneNumber.replace(Regex("[^0-9+]"), "")
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openWebSearch(query: String): Boolean {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun openMapsNavigation(destination: String): Boolean {
        val encoded = URLEncoder.encode(destination, "UTF-8")
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    suspend fun fetchLiveWeather(city: String): Result<WeatherReport> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(city.trim().ifEmpty { "Delhi" }, "UTF-8")
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
            val geoJson = httpClient.newCall(Request.Builder().url(geoUrl).build()).execute().use { res ->
                if (!res.isSuccessful) error("Weather city lookup failed (${res.code})")
                res.body?.string().orEmpty()
            }
            val results = JSONObject(geoJson).optJSONArray("results")
            if (results == null || results.length() == 0) {
                error("\"$city\" city nahi mili.")
            }
            val first = results.getJSONObject(0)
            val lat = first.getDouble("latitude")
            val lon = first.getDouble("longitude")
            val resolvedName = first.optString("name", city)

            val weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m"
            val weatherJson = httpClient.newCall(Request.Builder().url(weatherUrl).build()).execute().use { res ->
                if (!res.isSuccessful) error("Weather forecast failed (${res.code})")
                res.body?.string().orEmpty()
            }
            val current = JSONObject(weatherJson).getJSONObject("current")
            val temp = current.getDouble("temperature_2m")
            val feels = current.optDouble("apparent_temperature", temp)
            val wind = current.optDouble("wind_speed_10m", 0.0)
            val code = current.optInt("weather_code", 0)

            WeatherReport(
                cityName = resolvedName,
                temperatureC = temp,
                apparentTempC = feels,
                windKmh = wind,
                conditionHindi = mapWeatherCodeToHindi(code)
            )
        }
    }

    private fun mapWeatherCodeToHindi(code: Int): String = when (code) {
        0 -> "Saaf Aasmaan (Clear)"
        1, 2, 3 -> "Halke Baadal (Partly Cloudy)"
        45, 48 -> "Kohra / Fog"
        51, 53, 55, 61, 63, 65 -> "Baarish (Rain)"
        80, 81, 82 -> "Tez Baarish (Showers)"
        95, 96, 99 -> "Aandhi & Bijli (Thunderstorm)"
        else -> "Mausam Normal"
    }

    fun saveAndShareCodeFile(fileName: String, code: String): Result<File> {
        return runCatching {
            val dir = File(context.filesDir, "code_studio").apply { mkdirs() }
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val file = File(dir, safeName)
            file.writeText(code)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, code)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Code").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            file
        }
    }

    fun readDocumentText(uri: Uri): Result<String> {
        return runCatching {
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.contains("pdf", ignoreCase = true)) {
                "PDF selected (${uri.lastPathSegment}). Direct binary PDF text extraction ke liye Gemini multimodal / text copy use karein ya .txt/.md/.kt/.py file upload karein."
            } else {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    reader.readText().take(12_000)
                } ?: error("File read nahi ho payi.")
            }
        }
    }

    /**
     * Real recursive-descent arithmetic evaluator supporting +, -, *, /, ^, and parentheses.
     */
    fun evaluateMathExpression(expr: String): Result<Double> = runCatching {
        val clean = expr.replace("×", "*").replace("÷", "/").replace(" ", "")
        if (clean.isEmpty()) error("Empty expression")
        object {
            var pos = -1
            var ch = 0
            fun nextChar() { ch = if (++pos < clean.length) clean[pos].code else -1 }
            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) { nextChar(); return true }
                return false
            }
            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < clean.length) throw IllegalArgumentException("Unexpected character: ${ch.toChar()}")
                return x
            }
            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    x = when {
                        eat('+'.code) -> x + parseTerm()
                        eat('-'.code) -> x - parseTerm()
                        else -> return x
                    }
                }
            }
            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    x = when {
                        eat('*'.code) -> x * parseFactor()
                        eat('/'.code) -> x / parseFactor()
                        else -> return x
                    }
                }
            }
            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                var x: Double
                val startPos = pos
                if (eat('('.code)) {
                    x = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
                } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                    while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                    x = clean.substring(startPos, pos).toDouble()
                } else {
                    throw IllegalArgumentException("Invalid syntax")
                }
                if (eat('^'.code)) x = x.pow(parseFactor())
                return x
            }
        }.parse()
    }
}
