package com.ascend.app.learning

import kotlin.math.max

data class ReviewState(val intervalDays: Int = 0, val ease: Double = 2.5, val repetitions: Int = 0, val dueAt: Long = 0L)

object SpacedRepetition {
    // quality: 0 = no recall, 5 = effortless recall
    fun review(previous: ReviewState, quality: Int, now: Long = System.currentTimeMillis()): ReviewState {
        require(quality in 0..5) { "Ocena musi być z zakresu 0–5." }
        if (quality < 3) return ReviewState(1, max(1.3, previous.ease - 0.2), 0, now + DAY)
        val nextRepetitions = previous.repetitions + 1
        val interval = when (nextRepetitions) {
            1 -> 1
            2 -> 6
            else -> max(1, (max(1, previous.intervalDays) * previous.ease).toInt())
        }
        val ease = max(1.3, previous.ease + (0.1 - (5-quality) * (0.08 + (5-quality) * 0.02)))
        return ReviewState(interval, ease, nextRepetitions, now + interval * DAY)
    }
    private const val DAY = 86_400_000L
}
