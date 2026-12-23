package studio.codex.ai.data

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * On-device APK inspection — koi server nahi, koi internet nahi.
 * ZIP + binary manifest + DEX strings se kaam nikalta hai.
 */
object ApkInspector {

    private val TECH_MARKERS = listOf(
        "Lkotlin/" to "Kotlin",
        "Landroidx/compose/" to "Jetpack Compose",
        "Lretrofit2/" to "Retrofit",
        "Landroidx/room/" to "Room",
        "Ldagger/hilt/" to "Hilt",
        "Lcom/squareup/okhttp3/" to "OkHttp",
        "Lio/reactivex/" to "RxJava",
        "Lcom/google/firebase/" to "Firebase",
        "Lcom/facebook/react/" to "React Native",
        "Lio/flutter/" to "Flutter",
        "Lcom/unity3d/" to "Unity",
        "Landroidx/work/" to "WorkManager",
        "Lcom/bumptech/glide/" to "Glide",
        "Lorg/jetbrains/exposed/" to "Exposed",
    )

    fun inspect(
        file: File,
        displayName: String,
        onStage: (String, Int) -> Unit,
    ): ApkInfo {
        onStage("File hash ban raha hai", 8)
        val sha = sha256(file)

        onStage("ZIP khol rahe hain", 20)
        var entryCount = 0
        var dexCount = 0
        val libs = mutableListOf<String>()
        var manifestBytes: ByteArray? = null
        val dexBytes = mutableListOf<ByteArray>()

        ZipFile(file).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val e = entries.nextElement()
                entryCount++
                val n = e.name
                when {
                    n == "AndroidManifest.xml" ->
                        manifestBytes = runCatching { zip.getInputStream(e).use { it.readBytes() } }.getOrNull()

                    n.startsWith("classes") && n.endsWith(".dex") -> {
                        dexCount++
                        if (dexBytes.size < 4 && e.size in 1..(12L * 1024 * 1024)) {
                            runCatching { zip.getInputStream(e).use { it.readBytes() } }
                                .getOrNull()?.let { dexBytes.add(it) }
                        }
                    }

                    n.startsWith("lib/") && n.endsWith(".so") ->
                        if (libs.size < 60) libs.add(n.removePrefix("lib/"))
                }
            }
        }

        onStage("Manifest padha ja raha hai", 55)
        val manifest = runCatching {
            manifestBytes?.let { Axml.parse(it) } ?: Axml.Manifest()
        }.getOrElse { Axml.Manifest() }

        onStage("Libraries detect ho rahi hain", 78)
        val tech = detectTech(dexBytes, libs)

        onStage("Report taiyaar", 100)
        return ApkInfo(
            fileName = displayName,
            sizeBytes = file.length(),
            sha256 = sha,
            packageName = manifest.packageName,
            versionName = manifest.versionName,
            versionCode = manifest.versionCode,
            minSdk = manifest.minSdk,
            targetSdk = manifest.targetSdk,
            label = manifest.label,
            permissions = manifest.permissions,
            activities = manifest.activities,
            services = manifest.services,
            receivers = manifest.receivers,
            providers = manifest.providers,
            dexCount = dexCount,
            nativeLibs = libs.distinct(),
            tech = tech,
            entryCount = entryCount,
            manifestParsed = manifest.parsed,
        )
    }

    private fun detectTech(dex: List<ByteArray>, libs: List<String>): List<String> {
        val found = mutableListOf<String>()
        val haystack = dex.mapNotNull { bytes ->
            runCatching { String(bytes, Charsets.ISO_8859_1) }.getOrNull()
        }
        for ((marker, label) in TECH_MARKERS) {
            if (haystack.any { it.contains(marker) }) found.add(label)
        }
        if (libs.any { it.contains("flutter") }) found.add("Flutter")
        if (libs.any { it.contains("reactnative") || it.contains("hermes") }) found.add("React Native")
        return found.distinct().sorted()
    }

    fun sha256(file: File): String = runCatching {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    }.getOrElse { "" }

    fun humanSize(bytes: Long): String = when {
        bytes >= 1024L * 1024 * 1024 -> String.format("%.2f GB", bytes / 1073741824.0)
        bytes >= 1024L * 1024 -> String.format("%.1f MB", bytes / 1048576.0)
        bytes >= 1024L -> String.format("%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    fun riskOf(permission: String): String = when {
        permission in setOf(
            "android.permission.READ_SMS", "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS", "android.permission.READ_CALL_LOG",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.READ_CONTACTS", "android.permission.RECORD_AUDIO",
        ) -> "high"

        permission in setOf(
            "android.permission.ACCESS_FINE_LOCATION", "android.permission.CAMERA",
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.READ_PHONE_STATE",
            "android.permission.POST_NOTIFICATIONS",
        ) -> "medium"

        else -> "low"
    }
}
