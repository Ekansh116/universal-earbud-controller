package io.github.ekansh116.uec.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemePreferenceTest {

    @Test
    fun `in memory theme preference defaults to SYSTEM and persists updates`() {
        val storage = InMemoryThemePreferenceStorage()
        assertEquals(ThemePreference.SYSTEM, storage.load())

        storage.save(ThemePreference.DARK)
        assertEquals(ThemePreference.DARK, storage.load())

        storage.save(ThemePreference.LIGHT)
        assertEquals(ThemePreference.LIGHT, storage.load())
    }
}
