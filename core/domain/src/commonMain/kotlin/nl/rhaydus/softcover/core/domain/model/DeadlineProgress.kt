package nl.rhaydus.softcover.core.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.todayIn
import kotlin.math.max
import kotlin.time.Clock

data class DeadlineProgress(
    val deadline: LocalDate,
    val daysRemaining: Long,
    val unitsRemaining: Int,
    val requiredPerDay: Float,
    val initialPerDay: Float,
    val isExpired: Boolean,
    val isOnTrack: Boolean,
    val unitsBehindSchedule: Int,
    val expectedFraction: Float?,
    val unit: DeadlineUnit,
) {
    val status: DeadlineStatus
        get() = when {
            isExpired -> DeadlineStatus.Expired
            isOnTrack -> DeadlineStatus.OnTrack
            else -> DeadlineStatus.Behind
        }

    companion object {
        fun compute(
            deadline: BookDeadline,
            current: Int,
            total: Int,
            today: LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault()),
        ): DeadlineProgress {
            val daysRemaining = today.daysUntil(deadline.deadlineDate).toLong()

            val unitsRemaining = max(
                0,
                total - current,
            )

            val isExpired = daysRemaining < 0 || (daysRemaining == 0L && unitsRemaining > 0)

            val requiredPerDay = when {
                unitsRemaining == 0 -> 0f
                daysRemaining <= 0 -> unitsRemaining.toFloat()
                else -> unitsRemaining.toFloat() / daysRemaining.toFloat()
            }

            val isOnTrack = isExpired.not() && requiredPerDay <= deadline.initialPerDay

            val expectedRemaining = when {
                daysRemaining <= 0 -> 0f
                else -> deadline.initialPerDay * daysRemaining.toFloat()
            }

            val unitsBehindSchedule = max(
                0,
                (unitsRemaining.toFloat() - expectedRemaining).toInt(),
            )

            val expectedFraction = if (isExpired || total <= 0) {
                null
            } else {
                ((total.toFloat() - expectedRemaining) / total.toFloat()).coerceIn(
                    minimumValue = 0f,
                    maximumValue = 1f,
                )
            }

            return DeadlineProgress(
                deadline = deadline.deadlineDate,
                daysRemaining = daysRemaining,
                unitsRemaining = unitsRemaining,
                requiredPerDay = requiredPerDay,
                initialPerDay = deadline.initialPerDay,
                isExpired = isExpired,
                isOnTrack = isOnTrack,
                unitsBehindSchedule = unitsBehindSchedule,
                expectedFraction = expectedFraction,
                unit = deadline.unit,
            )
        }
    }
}
