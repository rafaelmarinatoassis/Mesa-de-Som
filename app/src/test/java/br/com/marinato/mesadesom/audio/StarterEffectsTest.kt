package br.com.marinato.mesadesom.audio
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class StarterEffectsTest {
    @Test fun allEffectsHaveValidPcmHeaders() {
        for (effect in StarterEffect.entries) {
            val bytes = LegacyStarterEffects.wav(effect)
            assertEquals("RIFF", String(bytes,0,4,Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes,8,4,Charsets.US_ASCII))
            val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals(bytes.size-8,b.getInt(4))
            assertEquals(LegacyStarterEffects.RATE,b.getInt(24))
            assertEquals(bytes.size-44,b.getInt(40))
            assertTrue(bytes.size>44)
            assertTrue(effect.key.length<=8)
        }
    }
    @Test fun shippedOggFilesAreUniqueAndMatchDeclaredDurations() {
        val hashes = mutableSetOf<String>()
        val assets = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }
        for (effect in StarterEffect.entries) {
            val bytes = File(assets, effect.assetPath).readBytes()
            assertEquals("OggS", String(bytes, 0, 4, Charsets.US_ASCII))
            val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            var offset = 0
            var granule = -1L
            while (offset < bytes.size) {
                assertEquals("OggS", String(bytes, offset, 4, Charsets.US_ASCII))
                val pageGranule = b.getLong(offset + 6)
                if (pageGranule >= 0) granule = pageGranule
                val segments = bytes[offset + 26].toInt() and 255
                val payload = (0 until segments).sumOf { bytes[offset + 27 + it].toInt() and 255 }
                offset += 27 + segments + payload
            }
            assertEquals(bytes.size, offset)
            assertTrue(effect.title, kotlin.math.abs(granule * 1000 / 44100 - effect.durationMs) <= 2)
            assertTrue(hashes.add(java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }))
        }
        assertEquals(18, hashes.size)
    }

    @Test fun deterministicFilesCanBeDeduplicated() {
        assertArrayEquals(LegacyStarterEffects.wav(StarterEffect.CLAP),LegacyStarterEffects.wav(StarterEffect.CLAP))
        assertEquals(18,StarterEffect.entries.map{it.key}.distinct().size)
    }
}
