package com.harroyuz.ddrchartviewer.data.local

import com.harroyuz.ddrchartviewer.domain.PlayerSettings
import com.harroyuz.ddrchartviewer.domain.SpeedMode
import com.harroyuz.ddrchartviewer.domain.DDR_TRAVEL_FACTOR
import kotlin.math.roundToInt
import org.json.JSONObject

internal object PlayerSettingsCodec {
    fun decode(value: String?, legacySpeed: Float?): PlayerSettings {
        val fallback = PlayerSettings(speed = legacySpeed ?: 1f,
            speedMode = if (legacySpeed == null) SpeedMode.REAL_SPEED else SpeedMode.HI_SPEED).normalized()
        if (value == null) return fallback
        return runCatching {
            val json = JSONObject(value)
            val mode = json.optString("speedMode")
            // Old FHS stored travel time as green / 600 seconds.
            val legacyGreen = json.optInt("greenNumber")
            val realSpeed = if (legacyGreen > 0 && !json.has("realSpeed")) {
                (DDR_TRAVEL_FACTOR * 600 / legacyGreen).roundToInt()
            } else json.optInt("realSpeed", fallback.realSpeed)
            fallback.copy(
                speed = json.optDouble("speed", fallback.speed.toDouble()).toFloat(),
                speedMode = if (mode == "FHS") SpeedMode.REAL_SPEED else runCatching { SpeedMode.valueOf(mode) }.getOrDefault(fallback.speedMode),
                realSpeed = realSpeed, fieldHeight = json.optInt("fieldHeight", 1000),
                constant = json.optBoolean("constant"), constantMs = json.optInt("constantMs", 1000),
                mirror = json.optBoolean("mirror"), reverse = json.optBoolean("reverse"), flip = json.optBoolean("flip"),
            ).normalized()
        }.getOrDefault(fallback)
    }
    fun encode(settings: PlayerSettings): String = with(settings.normalized()) {
        JSONObject().put("speed", speed).put("speedMode", speedMode.name).put("realSpeed", realSpeed)
            .put("fieldHeight", fieldHeight).put("constant", constant).put("constantMs", constantMs)
            .put("mirror", mirror).put("reverse", reverse).put("flip", flip).toString()
    }
}
