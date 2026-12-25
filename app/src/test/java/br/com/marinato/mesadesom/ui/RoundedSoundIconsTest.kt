package br.com.marinato.mesadesom.ui

import br.com.marinato.mesadesom.audio.StarterEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoundedSoundIconsTest {
    @Test fun everyStarterEffectHasItsOwnVector() {
        val glyphs = StarterEffect.entries.map { roundedIconPaths.getValue(it.key) }
        assertEquals(18, glyphs.size)
        assertEquals(18, glyphs.toSet().size)
        assertTrue(roundedIconPaths.containsKey("@music"))
    }

    @Test fun navigationGlyphsAreDifferentFromEachOtherAndEffects() {
        val nav = listOf("#home", "#library", "#boards").map { roundedIconPaths.getValue(it) }
        assertEquals(3, nav.toSet().size)
        assertTrue(nav.none { it in StarterEffect.entries.map { effect -> roundedIconPaths.getValue(effect.key) } })
    }
}
