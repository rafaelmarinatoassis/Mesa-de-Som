package br.com.marinato.mesadesom.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteOrder
import kotlin.math.abs

/** Extract a bounded peak envelope from decoded PCM; never hold the full track in RAM. */
class WaveformReader(context: Context) {
    private val directory = File(context.cacheDir, "waveforms").apply { mkdirs() }
    suspend fun read(file: File, hash: String, durationMs: Long): FloatArray = withContext(Dispatchers.IO) {
        require(durationMs > 0)
        val bins = 1200
        val cached = File(directory, "v2-$hash.bin")
        if (cached.length() == bins * 4L) {
            val values = runCatching { RandomAccessFile(cached, "r").use { input -> FloatArray(bins) { input.readFloat() } } }.getOrNull()
            if (values != null && values.all { it.isFinite() && it in 0f..1f }) return@withContext values
        }
        val peaks = FloatArray(bins)
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            val track = (0 until extractor.trackCount).firstOrNull { extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: error("Faixa de áudio não encontrada")
            extractor.selectTrack(track)
            val format = extractor.getTrackFormat(track)
            val decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME) ?: error("Formato inválido"))
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()
            var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            var encoding = AudioFormat.ENCODING_PCM_16BIT
            var inputDone = false
            var outputDone = false
            var stalled = 0
            val info = MediaCodec.BufferInfo()
            while (!outputDone) {
                ensureActive()
                var progressed = false
                if (!inputDone) {
                    val index = decoder.dequeueInputBuffer(10_000)
                    if (index >= 0) {
                        val input = decoder.getInputBuffer(index) ?: error("Buffer indisponível")
                        input.clear()
                        val count = extractor.readSampleData(input, 0)
                        if (count < 0) { decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inputDone = true }
                        else { decoder.queueInputBuffer(index, 0, count, extractor.sampleTime.coerceAtLeast(0), 0); extractor.advance() }
                        progressed = true
                    }
                }
                val index = decoder.dequeueOutputBuffer(info, 10_000)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val out = decoder.outputFormat
                    rate = out.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(1)
                    channels = out.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                    if (out.containsKey(MediaFormat.KEY_PCM_ENCODING)) encoding = out.getInteger(MediaFormat.KEY_PCM_ENCODING)
                    progressed = true
                } else if (index >= 0) {
                    try {
                        val output = decoder.getOutputBuffer(index)
                        if (output != null && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            val bytesPerSample = when (encoding) {
                                AudioFormat.ENCODING_PCM_FLOAT -> 4
                                AudioFormat.ENCODING_PCM_16BIT -> 2
                                else -> error("Formato PCM não suportado")
                            }
                            output.order(ByteOrder.nativeOrder())
                            output.position(info.offset)
                            output.limit(info.offset + info.size)
                            val frameSize = channels * bytesPerSample
                            var frame = 0L
                            while (output.remaining() >= frameSize) {
                                var peak = 0f
                                repeat(channels) {
                                    val value = if (bytesPerSample == 4) abs(output.float) else abs(output.short.toInt()) / 32768f
                                    if (value.isFinite()) peak = maxOf(peak, value.coerceIn(0f, 1f))
                                }
                                val timeUs = info.presentationTimeUs + frame * 1_000_000L / rate
                                val bin = ((timeUs.toDouble() / (durationMs * 1000.0)) * bins).toInt().coerceIn(0, bins - 1)
                                peaks[bin] = maxOf(peaks[bin], peak)
                                frame++
                            }
                        }
                        outputDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    } finally { decoder.releaseOutputBuffer(index, false) }
                    progressed = true
                }
                stalled = if (progressed) 0 else stalled + 1
                check(stalled < 500) { "O decodificador não respondeu" }
            }
        } finally {
            codec?.let { runCatching { it.stop() }; runCatching { it.release() } }
            extractor.release()
        }
        val temp = File.createTempFile("wave_", ".tmp", directory)
        try { RandomAccessFile(temp, "rw").use { output -> peaks.forEach { output.writeFloat(it) } }; temp.renameTo(cached) }
        finally { temp.delete() }
        peaks
    }
}
