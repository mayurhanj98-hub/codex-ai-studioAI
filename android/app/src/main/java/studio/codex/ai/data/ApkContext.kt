package studio.codex.ai.data

/** APK ki poori detail ko ek prompt-friendly block me badalta hai. */
object ApkContext {

    fun describe(info: ApkInfo): String = buildString {
        appendLine("APP NAME: ${info.label ?: info.fileName}")
        appendLine("FILE: ${info.fileName}")
        appendLine("PACKAGE: ${info.packageName ?: "unknown"}")
        appendLine("VERSION: ${info.versionName ?: "?"} (code ${info.versionCode ?: "?"})")
        appendLine("MIN SDK: ${info.minSdk ?: "?"} | TARGET SDK: ${info.targetSdk ?: "?"}")
        appendLine("SIZE: ${ApkInspector.humanSize(info.sizeBytes)} | ZIP ENTRIES: ${info.entryCount}")
        appendLine("DEX FILES: ${info.dexCount}")
        appendLine("SHA-256: ${info.sha256}")
        appendLine("TECH: ${if (info.tech.isEmpty()) "none detected" else info.tech.joinToString(", ")}")

        appendLine()
        appendLine("PERMISSIONS (${info.permissions.size}):")
        info.permissions.take(40).forEach {
            appendLine("  - ${it.removePrefix("android.permission.")} [${ApkInspector.riskOf(it)} risk]")
        }

        appendLine()
        appendLine("ACTIVITIES (${info.activities.size}):")
        info.activities.take(20).forEach { appendLine("  - ${it.substringAfterLast('.')}") }

        if (info.services.isNotEmpty()) {
            appendLine("SERVICES (${info.services.size}):")
            info.services.take(12).forEach { appendLine("  - ${it.substringAfterLast('.')}") }
        }
        if (info.receivers.isNotEmpty()) {
            appendLine("RECEIVERS (${info.receivers.size}):")
            info.receivers.take(12).forEach { appendLine("  - ${it.substringAfterLast('.')}") }
        }
        if (info.providers.isNotEmpty()) {
            appendLine("PROVIDERS (${info.providers.size}):")
            info.providers.take(12).forEach { appendLine("  - ${it.substringAfterLast('.')}") }
        }
        if (info.nativeLibs.isNotEmpty()) {
            appendLine("NATIVE LIBS (${info.nativeLibs.size}):")
            info.nativeLibs.take(10).forEach { appendLine("  - $it") }
        }
    }

    fun systemPrompt(info: ApkInfo?): String = buildString {
        appendLine("You are CodeX Teacher, an Android APK explainer inside a mobile app.")
        appendLine()
        appendLine("STYLE RULES:")
        appendLine("- Answer in simple Hinglish. Max 110 words.")
        appendLine("- Start with one direct sentence that answers the question.")
        appendLine("- Then 2-4 short bullet points, each starting with '- '.")
        appendLine("- Quote real numbers from the context (e.g. '23 permissions', '3 DEX files').")
        appendLine("- Never invent facts, class names or behaviour that is not in the context.")
        appendLine("- If the context does not contain the answer, say: 'Ye analysis me nahi hai.'")
        appendLine("- This analysis is on-device: ZIP + binary manifest + DEX strings. There is NO decompiled source code.")
        appendLine()
        if (info != null) {
            appendLine("=== CONTEXT: ANALYZED APP ===")
            append(describe(info))
        } else {
            appendLine("No APK has been analyzed yet. Ask the user to import one first.")
        }
    }
}
