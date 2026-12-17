package com.ascend.app.data

/**
 * Converts milestone dependency IDs to stable positions in an exported project.
 * Database IDs are device-local and must never be copied into a portable backup.
 */
object MilestoneBackupLinks {
    fun dependencyIndex(milestones: List<ProjectMilestone>, dependencyId: Long?): Int? {
        if (dependencyId == null) return null
        return milestones.indexOfFirst { it.id == dependencyId }.takeIf { it >= 0 }
    }

    /**
     * Only earlier milestones may be dependencies. This prevents malformed backups
     * from creating self-links, forward links, or dependency cycles during restore.
     */
    fun resolveDependencyId(ids: List<Long>, dependencyIndex: Int?, currentIndex: Int): Long? {
        if (dependencyIndex == null || dependencyIndex !in 0 until currentIndex) return null
        return ids.getOrNull(dependencyIndex)
    }
}
