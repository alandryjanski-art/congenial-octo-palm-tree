package com.ascend.app

import com.ascend.app.data.MilestoneBackupLinks
import com.ascend.app.data.ProjectMilestone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MilestoneBackupLinksTest {
    private fun milestone(id: Long, dependency: Long?) = ProjectMilestone(
        id=id, projectId=1L, title="Etap $id", detail="", due="", done=false, dependsOn=dependency
    )

    @Test fun exportUsesProjectLocalIndexInsteadOfDatabaseId() {
        val milestones=listOf(milestone(41L,null),milestone(87L,41L),milestone(99L,87L))
        assertEquals(0,MilestoneBackupLinks.dependencyIndex(milestones,41L))
        assertEquals(1,MilestoneBackupLinks.dependencyIndex(milestones,87L))
        assertNull(MilestoneBackupLinks.dependencyIndex(milestones,null))
    }

    @Test fun restoreMapsEarlierDependencyToNewDatabaseId() {
        assertEquals(700L,MilestoneBackupLinks.resolveDependencyId(listOf(700L,900L),0,1))
        assertEquals(900L,MilestoneBackupLinks.resolveDependencyId(listOf(700L,900L,1100L),1,2))
    }

    @Test fun restoreRejectsSelfForwardAndOutOfRangeDependencies() {
        val ids=listOf(700L,900L,1100L)
        assertNull(MilestoneBackupLinks.resolveDependencyId(ids,1,1))
        assertNull(MilestoneBackupLinks.resolveDependencyId(ids,2,1))
        assertNull(MilestoneBackupLinks.resolveDependencyId(ids,8,2))
        assertNull(MilestoneBackupLinks.resolveDependencyId(ids,-1,2))
    }
}
