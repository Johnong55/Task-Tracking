package com.kinetic.app.domain.engine

import com.kinetic.app.domain.model.FlywheelState
import com.kinetic.app.domain.model.FlywheelTier
import com.kinetic.app.domain.model.FocusSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.min
import kotlin.math.pow

/**
 * Deterministic physics-inspired momentum engine that replaces punishing binary streak counters.
 *
 * Instead of resetting to zero on a missed day, the Kinetic Flywheel stores angular velocity (RPM).
 * - Completing study sessions injects torque proportional to focused minutes and completion fidelity.
 * - Inactive days apply smooth aerodynamic drag (15% decay per day), preserving earned momentum.
 * - Multiplier scales continuously from 1.00x up to 2.50x across five mechanical regimes.
 */
object MomentumFlywheelEngine {

    const val MAX_RPM = 2400f
    const val DAILY_DECAY_RETENTION = 0.85f // 15% gentle deceleration per idle day
    private const val WINDOW_DAYS = 45L

    fun calculate(
        sessions: List<FocusSession>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FlywheelState {
        if (sessions.isEmpty()) {
            return FlywheelState(
                currentRpm = 0f,
                maxRpm = MAX_RPM,
                multiplier = 1.00f,
                tier = FlywheelTier.IDLE,
                rpmDeltaLastSession = 0f,
                inactiveDays = 0,
                nextDayProjectedRpmIfSkipped = 0f,
                activeDaysLast14 = 0
            )
        }

        val minutesByDay = sessions.groupBy { session ->
            Instant.ofEpochMilli(session.startedAtEpochMillis)
                .atZone(zoneId)
                .toLocalDate()
        }.mapValues { (_, daySessions) ->
            daySessions.sumOf { s ->
                val fidelityBonus = if (s.completedFullSession) 1.15f else 0.85f
                (s.actualDurationMinutes * fidelityBonus).toDouble()
            }.toFloat()
        }

        val earliestRelevantDay = maxOf(
            today.minusDays(WINDOW_DAYS),
            minutesByDay.keys.minOrNull() ?: today
        )

        var rpm = 0f
        var lastSessionGain = 0f
        var cursor = earliestRelevantDay

        while (!cursor.isAfter(today)) {
            val weightedMinutes = minutesByDay[cursor] ?: 0f
            if (weightedMinutes > 0f) {
                // Mild natural friction even on active days before torque impulse
                val baseAfterFriction = rpm * 0.96f
                // Torque curve: 25m ~ +215 RPM, 45m ~ +345 RPM, 90m ~ +550 RPM (diminishing over-rev cap)
                val torqueImpulse = computeDailyTorque(weightedMinutes, baseAfterFriction)
                val nextRpm = min(MAX_RPM, baseAfterFriction + torqueImpulse)
                lastSessionGain = (nextRpm - rpm).coerceAtLeast(0f)
                rpm = nextRpm
            } else if (rpm > 0f) {
                // Anti-burnout gradual deceleration on skipped days
                rpm *= DAILY_DECAY_RETENTION
                if (rpm < 12f) rpm = 0f
            }
            cursor = cursor.plusDays(1)
        }

        val lastActiveDate = minutesByDay.keys.maxOrNull() ?: today
        val inactiveDays = ChronoUnit.DAYS.between(lastActiveDate, today).toInt().coerceAtLeast(0)
        val activeDaysLast14 = (0L until 14L).count { offset ->
            (minutesByDay[today.minusDays(offset)] ?: 0f) > 0f
        }

        val tier = resolveTier(rpm)
        val multiplier = resolveMultiplier(rpm)
        val projectedIfSkipped = if (rpm * DAILY_DECAY_RETENTION < 12f) 0f else rpm * DAILY_DECAY_RETENTION

        return FlywheelState(
            currentRpm = rpm,
            maxRpm = MAX_RPM,
            multiplier = multiplier,
            tier = tier,
            rpmDeltaLastSession = lastSessionGain,
            inactiveDays = inactiveDays,
            nextDayProjectedRpmIfSkipped = projectedIfSkipped,
            activeDaysLast14 = activeDaysLast14
        )
    }

    /**
     * Predicts the flywheel RPM after completing a single prospective session of [durationMinutes].
     */
    fun projectSessionBoost(currentRpm: Float, durationMinutes: Int): Float {
        val weighted = durationMinutes * 1.15f
        val impulse = computeDailyTorque(weighted, currentRpm)
        return min(MAX_RPM, currentRpm + impulse)
    }

    private fun computeDailyTorque(weightedMinutes: Float, currentRpm: Float): Float {
        val normalizedMinutes = weightedMinutes.coerceIn(0f, 180f)
        // Sub-linear torque prevents unhealthy 12-hour cramming from maxing out in 1 day
        val rawImpulse = 36f * normalizedMinutes.pow(0.62f)
        // High-speed resistance near MAX_RPM keeps the top tier earned through multi-day cadence
        val headRoomFactor = 1f - (currentRpm / MAX_RPM) * 0.42f
        return rawImpulse * headRoomFactor
    }

    fun resolveTier(rpm: Float): FlywheelTier {
        return when {
            rpm >= FlywheelTier.RESONANCE.minRpm -> FlywheelTier.RESONANCE
            rpm >= FlywheelTier.OVERDRIVE.minRpm -> FlywheelTier.OVERDRIVE
            rpm >= FlywheelTier.CRUISING.minRpm -> FlywheelTier.CRUISING
            rpm >= FlywheelTier.WARMING.minRpm -> FlywheelTier.WARMING
            else -> FlywheelTier.IDLE
        }
    }

    fun resolveMultiplier(rpm: Float): Float {
        val ratio = (rpm / MAX_RPM).coerceIn(0f, 1f)
        // Smooth linear-quadratic ramp from 1.00x to 2.50x rounded to 2 decimal places
        val raw = 1.00f + 1.50f * (0.65f * ratio + 0.35f * ratio * ratio)
        return (kotlin.math.round(raw * 100f) / 100f).coerceIn(1.00f, 2.50f)
    }
}
