package br.com.marinato.mesadesom.audio
import org.junit.Assert.*
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class StarterEffectsTest {
    @Test fun allEffectsHaveValidPcmHeaders() {
        for (effect in StarterEffect.entries) {
            val bytes = StarterEffects.wav(effect)
            assertEquals("RIFF", String(bytes,0,4,Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes,8,4,Charsets.US_ASCII))
            val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(bytes.size-8,b.getInt(4))
            assertEquals(StarterEffects.RATE,b.getInt(24))
            assertEquals(bytes.size-44,b.getInt(40))
            assertTrue(bytes.size>44)
            assertTrue(effect.key.length<=8)
        }
    }
    @Test fun deterministicFilesCanBeDeduplicated() {
        assertArrayEquals(StarterEffects.wav(StarterEffect.CLAP),StarterEffects.wav(StarterEffect.CLAP))
        assertEquals(18,StarterEffect.entries.map{it.key}.distinct().size)
    }
}
