package br.com.marinato.mesadesom.audio

object PlaybackRules {
    fun validClip(start: Long, end: Long, duration: Long): Boolean = start >= 0 && start < end && end <= duration
    fun gain(position: Long, duration: Long, volume: Float, master: Float, fadeIn: Long, fadeOut: Long): Float {
        val up = if (fadeIn > 0) (position.toFloat() / fadeIn).coerceIn(0f, 1f) else 1f
        val down = if (fadeOut > 0) ((duration - position).toFloat() / fadeOut).coerceIn(0f, 1f) else 1f
        return volume.coerceIn(0f, 1f) * master.coerceIn(0f, 1f) * minOf(up, down)
    }
}
