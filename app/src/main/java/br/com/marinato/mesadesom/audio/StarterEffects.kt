package br.com.marinato.mesadesom.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*
import kotlin.random.Random

/** Stable IDs for built-in offline effects; legacy seconds identify v0.3.6 audio. */
enum class StarterEffect(val key: String, val title: String, val seconds: Double, val color: Long, val durationMs: Long) {
    CLAP("@clap", "Aplausos", 3.2, 0xFF4285F4, 5100L),
    LAUGH("@laugh", "Risadas", 2.5, 0xFFB77912, 2250L),
    DRUM("@drum", "Rufar de tambores", 3.0, 0xFF4285F4, 3000L),
    CRICKET("@crick", "Grilos", 3.4, 0xFF27834A, 4330L),
    WIN("@win", "Vitória", 1.5, 0xFF27834A, 3620L),
    FAIL("@fail", "Fracasso", 1.5, 0xFFB77912, 2800L),
    WRONG("@wrong", "Resposta errada", .65, 0xFFC83A30, 494L),
    RIGHT("@right", "Resposta certa", .85, 0xFF27834A, 1430L),
    HIT("@hit", "Impacto", .85, 0xFFC83A30, 3500L),
    SUSPENSE("@susp", "Suspense", 3.4, 0xFF7656BA, 4800L),
    BELL("@bell", "Campainha", 1.3, 0xFFB77912, 3500L),
    PARTY("@party", "Comemoração", 2.2, 0xFF7656BA, 4900L),
    SCRATCH("@scrat", "Record scratch", .85, 0xFF4285F4, 915L),
    SILENCE("@quiet", "Silêncio cômico", 2.2, 0xFF69717B, 2200L),
    COUNT("@count", "Contagem regressiva", 3.6, 0xFF4285F4, 4650L),
    JOKE("@joke", "Ba dum tss", 1.5, 0xFF7656BA, 2100L),
    SWEEP("@sweep", "Transição", .95, 0xFF4285F4, 550L),
    FANFARE("@horn", "Fanfarra", 2.6, 0xFFB77912, 3620L);

    val assetPath: String get() = "starter_effects/"+name.lowercase()+".ogg"
}

/** Used only to identify the old synthetic recordings without touching user imports. */
object LegacyStarterEffects {
    const val RATE = 22050
    private const val TAU = 2 * PI
    fun wav(effect: StarterEffect): ByteArray {
        val n = (effect.seconds * RATE).roundToInt()
        val data = DoubleArray(n)
        val rng = Random(1769 + effect.ordinal)
        fun add(at: Double, duration: Double, signal: (Double, Double, Int) -> Double) {
            val offset = (at * RATE).roundToInt()
            val length = (duration * RATE).roundToInt().coerceAtLeast(1)
            for (i in 0 until length) {
                val pos = offset + i
                if (pos !in data.indices) continue
                val t = i.toDouble() / RATE
                val p = i.toDouble() / length
                val edge = minOf(1.0, t / .006, (duration - t).coerceAtLeast(0.0) / .018)
                data[pos] += signal(t, p, i) * edge
            }
        }
        fun noise() = rng.nextDouble(-1.0, 1.0)
        fun tone(at: Double, dur: Double, hz: Double, amp: Double = .5, bend: Double = 0.0, rich: Double = .12, decay: Double = 2.2) {
            add(at, dur) { t, p, _ ->
                val phase = TAU * (hz * t + bend * t * t / (2 * dur))
                amp * (sin(phase) + rich * sin(2 * phase) + rich * .4 * sin(3 * phase)) * exp(-decay * p)
            }
        }
        fun drum(at: Double, amp: Double, snare: Boolean = false) {
            var last = 0.0
            add(at, if (snare) .16 else .24) { t, _, _ ->
                val w = noise(); val hp = w - last; last = w
                val ph = TAU * (if (snare) 180.0 else 60.0) * t + 11 * (1-exp(-t*22))
                amp * (sin(ph)*exp(-t*20) * (if (snare) .32 else .85) + hp*exp(-t*32)*(if (snare) .6 else .12))
            }
        }
        fun shimmer(at: Double, dur: Double, amp: Double) {
            var last = 0.0
            add(at,dur) { t,p,_ -> val v = noise(); val hp=v-last; last=v; amp * hp * exp(-p*4) * (.6+.4*sin(TAU*3100*t)) }
        }
        fun notes(sequence: List<Double>, at: Double = 0.0, gap: Double = .18, duration: Double = .34, amp: Double = .4, rich: Double = .15) {
            sequence.forEachIndexed { i,hz -> tone(at+i*gap,duration,hz,amp,rich=rich) }
        }
        when(effect) {
            StarterEffect.CLAP -> repeat(75) { i ->
                val start = .025 + rng.nextDouble() * 2.9
                var low = 0.0
                add(start, .10) { t,_,_ ->
                    low = .75*low+.25*noise()
                    val burst = exp(-t*52)+.45*exp(-abs(t-.023)*105)
                    val envelope = sin(PI*start/3.2).coerceAtLeast(.12)
                    (noise()*.63 + low*.37)*burst*.22*envelope
                }
            }
            StarterEffect.LAUGH -> repeat(8) { i ->
                val at = .05+i*.26
                val fundamental=155.0+rng.nextDouble()*65
                add(at,.25) { t,p,_ ->
                    val ph=TAU*(fundamental*t-25*t*t)
                    val vowel=sin(ph)+.42*sin(3*ph)+.25*sin(5*ph)+.12*sin(7*ph)
                    (.14*noise()+.42*vowel)*sin(PI*p).pow(.7)*(1-i*.055)
                }
            }
            StarterEffect.DRUM -> { repeat(34) { i -> drum(.03+i*.078,.32+i*.012,true) }; drum(2.72,.85); shimmer(2.73,.24,.34) }
            StarterEffect.CRICKET -> repeat(9) { i ->
                repeat(3) { j -> add(.09+i*.35+j*.055,.042) { t,p,_ -> .26*sin(TAU*(3750+110*sin(TAU*18*t))*t)*sin(PI*p) } }
            }
            StarterEffect.WIN -> { notes(listOf(523.25,659.25,783.99,1046.5),gap=.16); tone(.48,.82,523.25,.25);tone(.48,.82,783.99,.25) }
            StarterEffect.FAIL -> notes(listOf(392.0,349.23,311.13,196.0),gap=.26,duration=.40,rich=.48)
            StarterEffect.WRONG -> { tone(0.0,.58,152.0,.60,bend=-15.0,rich=.60,decay=.7);tone(0.0,.58,164.0,.30,rich=.4,decay=.8) }
            StarterEffect.RIGHT -> notes(listOf(659.25,1046.5),gap=.12,duration=.59,amp=.53)
            StarterEffect.HIT -> { drum(0.0,.95);tone(0.0,.76,88.0,.52,bend=-40.0,rich=.08,decay=5.0);shimmer(0.0,.55,.52) }
            StarterEffect.SUSPENSE -> {
                add(.0,3.25) { t,p,_ -> (.25*sin(TAU*73.42*t)+.18*sin(TAU*77.78*t)+.12*sin(TAU*(146*t+38*t*t)))*sin(PI*p/2)*(.75+.25*sin(TAU*3*t)) }
                drum(3.0,.64)
            }
            StarterEffect.BELL -> { tone(0.0,1.28,660.0,.5,decay=4.5);tone(0.0,1.18,1323.0,.24,decay=5.3);tone(0.0,.77,1800.0,.12,decay=5.0) }
            StarterEffect.PARTY -> { notes(listOf(523.25,659.25,783.99,659.25,880.0,1046.5),gap=.22,duration=.47,rich=.32);repeat(5){i->shimmer(.1+i*.32,.18,.20)} }
            StarterEffect.SCRATCH -> { var low=0.0;add(0.0,.78) { t,p,_ -> low=.80*low+.20*noise(); val v=sin(TAU*(280*t+140*sin(TAU*2.1*t)/TAU));(.48*v+.6*(noise()-low))*sin(PI*p)*(.7+.3*cos(TAU*8*t)) } }
            StarterEffect.SILENCE -> { /* Intentional comedic pause: short subdued tick, then silence. */ tone(.03,.055,340.0,.03,decay=6.0) }
            StarterEffect.COUNT -> { repeat(3){i->tone(.05+i*.85,.18,660.0,.5,rich=.03)};tone(2.60,.75,1046.5,.56,rich=.03) }
            StarterEffect.JOKE -> { drum(.04,.8); drum(.22,.72,true); shimmer(.44,.96,.58) }
            StarterEffect.SWEEP -> { var low=0.0;add(0.0,.90){t,p,_->low=.86*low+.14*noise(); (noise()-low)*sin(PI*p)*.37+sin(TAU*(200*t+670*t*t))*.12*sin(PI*p) } }
            StarterEffect.FANFARE -> { notes(listOf(392.0,523.25,659.25,783.99,1046.5),gap=.24,duration=.58,rich=.38); listOf(523.25,659.25,783.99,1046.5).forEach { tone(1.15,1.37,it,.19,rich=.30) };drum(1.15,.40) }
        }
        val peak = data.maxOf { abs(it) }
        val gain = if(effect == StarterEffect.SILENCE) 1.0 else if(peak>0) .72/peak else 1.0
        return ByteBuffer.allocate(44+n*2).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII));putInt(36+n*2)
            put("WAVEfmt ".toByteArray(Charsets.US_ASCII));putInt(16)
            putShort(1.toShort());putShort(1.toShort());putInt(RATE);putInt(RATE*2)
            putShort(2.toShort());putShort(16.toShort())
            put("data".toByteArray(Charsets.US_ASCII));putInt(n*2)
            data.forEach { putShort((it*gain*32767).roundToInt().coerceIn(-32767,32767).toShort()) }
        }.array()
    }
}
