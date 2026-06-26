package com.alguiendeaqui.app

import android.content.Context
import kotlin.random.Random

object IdentityManager {
    private const val PREFS = "anonymous_identity"
    private const val KEY_READY = "ready"
    private const val KEY_NAME = "name"
    private const val KEY_NUMBER = "number"
    private const val KEY_CREATED_AT = "created_at"
    private const val ROTATION_MS = 15L * 24L * 60L * 60L * 1000L

    private val baseNames = listOf(
        "Sombra",
        "Eco",
        "Neblina",
        "Incógnito",
        "Señal",
        "Misterio",
        "Ruido",
        "Susurro"
    )

    fun hasIdentity(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_READY, false)
    }

    fun ensureIdentity(context: Context) {
        if (!hasIdentity(context)) {
            saveIdentity(context, generateCandidate())
            return
        }

        val createdAt = prefs(context).getLong(KEY_CREATED_AT, 0L)
        if (System.currentTimeMillis() - createdAt >= ROTATION_MS) {
            saveIdentity(context, generateCandidate())
        }
    }

    fun generateCandidate(): String {
        val name = baseNames.random()
        val number = Random.nextInt(10, 100)
        return "$name #$number"
    }

    fun saveIdentity(context: Context, alias: String) {
        val parts = alias.split("#")
        val name = parts.firstOrNull()?.trim().orEmpty().ifBlank { "Sombra" }
        val number = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: Random.nextInt(10, 100)

        prefs(context).edit()
            .putBoolean(KEY_READY, true)
            .putString(KEY_NAME, name)
            .putInt(KEY_NUMBER, number)
            .putLong(KEY_CREATED_AT, System.currentTimeMillis())
            .apply()
    }

    fun displayAlias(context: Context, postsMade: Int = 0): String {
        ensureIdentity(context)
        val storedName = prefs(context).getString(KEY_NAME, "Sombra") ?: "Sombra"
        val number = prefs(context).getInt(KEY_NUMBER, 18)
        val rank = when {
            postsMade >= 25 -> "Leyenda"
            postsMade >= 10 -> "Veterano"
            postsMade >= 3 -> "Eco"
            else -> storedName
        }
        return "$rank #$number"
    }

    fun rotationHint(context: Context): String {
        val createdAt = prefs(context).getLong(KEY_CREATED_AT, System.currentTimeMillis())
        val remaining = (createdAt + ROTATION_MS - System.currentTimeMillis()).coerceAtLeast(0L)
        val days = (remaining / (24L * 60L * 60L * 1000L)).coerceAtLeast(0L)
        return "Tu alias cambia en $days días para mantener el misterio."
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
