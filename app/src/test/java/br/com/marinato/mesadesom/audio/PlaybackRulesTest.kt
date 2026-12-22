package br.com.marinato.mesadesom.audio
import org.junit.Assert.*
import org.junit.Test

class PlaybackRulesTest {
    @Test fun validBounds() { assertTrue(PlaybackRules.validClip(1000, 4000, 5000)) }
    @Test fun invalidBounds() {
        assertFalse(PlaybackRules.validClip(-1, 4, 5))
        assertFalse(PlaybackRules.validClip(5, 5, 5))
        assertFalse(PlaybackRules.validClip(0, 6, 5))
    }
    @Test fun mixVolume() { assertEquals(.4f, PlaybackRules.gain(500, 1000, .5f, .8f, 0, 0), .0001f) }
    @Test fun fades() {
        assertEquals(.5f, PlaybackRules.gain(250, 2000, 1f, 1f, 500, 500), .0001f)
        assertEquals(.5f, PlaybackRules.gain(1750, 2000, 1f, 1f, 500, 500), .0001f)
        assertEquals(0f, PlaybackRules.gain(2000, 2000, 1f, 1f, 500, 500), .0001f)
    }
}
