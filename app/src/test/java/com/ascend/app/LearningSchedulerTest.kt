package com.ascend.app

import com.ascend.app.core.LearningScheduler
import com.ascend.app.core.ReviewSchedule
import org.junit.Assert.*
import org.junit.Test

class LearningSchedulerTest {
    @Test fun firstSuccessfulReviewIsScheduledForTomorrow() {
        val result=LearningScheduler.grade(null,4,1_000L)
        assertEquals(1,result.intervalDays)
        assertEquals(1_000L+86_400_000L,result.nextReviewAt)
        assertEquals(1,result.repetitions)
    }
    @Test fun secondSuccessfulReviewUsesSixDayInterval() {
        val first=LearningScheduler.grade(null,4,1_000L)
        val second=LearningScheduler.grade(first,4,2_000L)
        assertEquals(6,second.intervalDays)
        assertEquals(2,second.repetitions)
    }
    @Test fun difficultReviewResetsRepetitionCount() {
        val previous=ReviewSchedule(30,0L,2.4,5)
        val result=LearningScheduler.grade(previous,2,10_000L)
        assertEquals(1,result.intervalDays)
        assertEquals(0,result.repetitions)
        assertTrue(result.ease>=1.3)
    }
    @Test fun intervalAndEaseStayBounded() {
        var schedule:ReviewSchedule?=null
        repeat(30) { schedule=LearningScheduler.grade(schedule,5,it*1_000L) }
        assertTrue(schedule!!.intervalDays<=365)
        assertTrue(schedule!!.ease<=3.0)
    }
    @Test(expected=IllegalArgumentException::class)
    fun invalidQualityIsRejected() { LearningScheduler.grade(null,6,0L) }
}
