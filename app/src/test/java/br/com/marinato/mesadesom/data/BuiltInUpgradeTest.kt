package br.com.marinato.mesadesom.data

import org.junit.Assert.*
import org.junit.Test

class BuiltInUpgradeTest {
    private val replacement = AudioAsset(id = "hq", name = "Aplausos.ogg", fileName = "hq.ogg", sha256 = "hash", durationMs = 5100, sizeBytes = 500)
    private val original = SoundPad(id = "pad", boardId = "board", assetId = "old", name = "Meu efeito", endMs = 3200, volume = .6f, color = 64, emoji = "@clap", overlay = true, loop = true, fadeInMs = 12, fadeOutMs = 30, sortOrder = 7)
    @Test fun wholeClipAndUserSettingsArePreserved() {
        assertEquals(original.copy(assetId = "hq", endMs = 5100), original.withUpdatedBuiltIn(3200, replacement))
    }
    @Test fun validUserTrimRemainsUnchanged() {
        val custom = original.copy(startMs = 250, endMs = 1500)
        assertEquals(custom.copy(assetId = "hq"), custom.withUpdatedBuiltIn(3200, replacement))
    }
    @Test fun shorterEffectsRescaleTrimAndKeepItValid() {
        val custom = original.copy(startMs = 2500, endMs = 3100)
        val updated = custom.withUpdatedBuiltIn(3200, replacement.copy(durationMs = 500))
        assertTrue(updated.startMs < updated.endMs)
        assertTrue(updated.endMs <= 500)
        assertEquals(custom.id, updated.id)
        assertEquals(custom.name, updated.name)
    }
}
