package io.github.ekansh116.uec.mapping

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MappingRepositoryTest {

    @Test
    fun `persisted mappings and enabled state survive creating a new repository instance`() {
        val persistentBackingStorage = InMemoryMappingStorage()

        val initialSessionRepo = MappingRepository(persistentBackingStorage)
        initialSessionRepo.setMapping(NormalizedTrigger.NEXT, MappedActionType.SWIPE_RIGHT)
        initialSessionRepo.setMapping(NormalizedTrigger.PREVIOUS, MappedActionType.SWIPE_LEFT)
        initialSessionRepo.setMapping(NormalizedTrigger.PLAY_PAUSE, MappedActionType.SCROLL_DOWN)
        initialSessionRepo.setMapping(NormalizedTrigger.PLAY_OR_PAUSE, MappedActionType.SCROLL_UP)
        initialSessionRepo.setMappingEnabled(false)

        // Simulate process restart by instantiating a brand new MappingRepository over the same storage.
        val restartedRepo = MappingRepository(persistentBackingStorage)
        val restored = restartedRepo.currentSnapshot()

        assertFalse(restored.isEnabled)
        assertEquals(MappedActionType.SWIPE_RIGHT, restored.actionFor(NormalizedTrigger.NEXT))
        assertEquals(MappedActionType.SWIPE_LEFT, restored.actionFor(NormalizedTrigger.PREVIOUS))
        assertEquals(MappedActionType.SCROLL_DOWN, restored.actionFor(NormalizedTrigger.PLAY_PAUSE))
        assertEquals(MappedActionType.SCROLL_UP, restored.actionFor(NormalizedTrigger.PLAY_OR_PAUSE))

        restartedRepo.resetDefaults()
        val afterResetRepo = MappingRepository(persistentBackingStorage)
        assertTrue(afterResetRepo.currentSnapshot().isEnabled)
        assertEquals(MappedActionType.SCROLL_DOWN, afterResetRepo.currentSnapshot().actionFor(NormalizedTrigger.NEXT))
        assertEquals(MappedActionType.SCROLL_UP, afterResetRepo.currentSnapshot().actionFor(NormalizedTrigger.PREVIOUS))
    }
}
