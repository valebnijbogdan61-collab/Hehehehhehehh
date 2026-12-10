package com.bohdan.horror

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object Audio {
    private const val SR = 22050
    private val cache = HashMap<String, ShortArray>()
    private val loops = HashMap<String, AudioTrack>()
    private val oneShots = ArrayList<AudioTrack>()
    private val rnd = Random(5)
    @Volatile private var master = 1f
    private val loopVol = HashMap<String, Float>()

    @Synchronized
    fun setMaster(v: Float) {
        master = v
        for ((k, t) in loops) { try { t.setVolume((loopVol[k] ?: 1f) * v) } catch (e: Exception) { } }
        applyMusicVol()
    }

    // ---------- музика (OGG з assets/music, плейлисти без повторів поспіль) ----------
    private var appCtx: Context? = null
    private var music: MediaPlayer? = null
    private var musicList: List<String> = emptyList()
    private var musicIdx = 0
    private var musicVol = 0.5f
    private var musicGen = 0

    fun init(c: Context) { appCtx = c.applicationContext }

    @Synchronized
    fun playlist(names: List<String>, vol: Float = 0.5f, randomStart: Boolean = false) {
        if (names.isEmpty()) return
        if (musicList == names && music != null) { musicVol = vol; applyMusicVol(); return }
        stopMusic()
        musicList = names; musicVol = vol
        musicIdx = if (randomStart) rnd.nextInt(names.size) else 0
        startTrack()
    }

    @Synchronized
    fun stopMusic() {
        musicGen++
        val m = music
        music = null; musicList = emptyList()
        if (m != null) {
            try { m.stop() } catch (e: Exception) { }
            try { m.release() } catch (e: Exception) { }
        }
    }

    private fun applyMusicVol() {
        try { music?.setVolume(musicVol * master, musicVol * master) } catch (e: Exception) { }
    }

    private fun startTrack() {
        val c = appCtx ?: return
        if (musicList.isEmpty()) return
        val gen = ++musicGen
        try {
            val afd = c.assets.openFd("music/" + musicList[musicIdx] + ".ogg")
            val mp = MediaPlayer()
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setVolume(musicVol * master, musicVol * master)
            mp.setOnPreparedListener { p -> synchronized(this) { if (gen == musicGen) { try { p.start() } catch (e: Exception) { } } } }
            mp.setOnCompletionListener { p ->
                synchronized(this) {
                    if (gen == musicGen && musicList.isNotEmpty()) {
                        music = null
                        try { p.release() } catch (e: Exception) { }
                        musicIdx = (musicIdx + 1) % musicList.size
                        startTrack()
                    }
                }
            }
            mp.setOnErrorListener { p, _, _ ->
                try { p.release() } catch (e: Exception) { }
                if (music === p) music = null
                true
            }
            music = mp
            mp.prepareAsync()
        } catch (e: Throwable) { }
    }

    private fun gen(sec: Float, f: (Float) -> Float): ShortArray {
        val n = (sec * SR).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val v = f(i.toFloat() / SR)
            out[i] = (max(-1f, min(1f, v)) * 30000f).toInt().toShort()
        }
        return out
    }

    private fun noise(): Float = rnd.nextFloat() * 2f - 1f
    private fun s(x: Float): Float = sin(2.0 * PI * x).toFloat()
    private fun saw(x: Float): Float = (x - Math.floor(x.toDouble()).toFloat()) * 2f - 1f

    private fun make(name: String): ShortArray = when (name) {
        "scare" -> gen(2.6f) { t ->
            val env = exp(-t * 1.1f) * min(1f, t * 40f)
            val f = 900f - 500f * t
            (saw(t * f) * 0.35f + saw(t * f * 1.06f) * 0.3f + s(t * 70f) * 0.4f + noise() * 0.35f) * env
        }
        "drone" -> gen(6f) { t -> (s(t * 55f) * 0.35f + s(t * 58f) * 0.3f + s(t * 110.5f) * 0.1f + noise() * 0.03f * (1f + s(t / 3f))) * 0.7f }
        "tense" -> gen(8f) { t ->
            val notes = floatArrayOf(110f, 130.8f, 164.8f, 130.8f, 98f, 123.5f, 146.8f, 123.5f)
            val step = (t * 4f).toInt() % 8
            val lt = (t * 4f) - Math.floor((t * 4f).toDouble()).toFloat()
            val env = exp(-lt * 3.5f)
            val pulse = (if (((t * 2f) % 1f) < 0.12f) 1f else 0f) * s(t * 48f) * 0.5f
            (s(t * notes[step]) * 0.35f * env + saw(t * notes[step] * 0.5f) * 0.15f + pulse + s(t * (400f + 40f * t)) * 0.05f * (t / 8f))
        }
        "knock" -> gen(0.25f) { t -> (s(t * 80f) * 0.7f + noise() * 0.3f) * exp(-t * 18f) }
        "break" -> gen(1.0f) { t -> (noise() * 0.8f + s(t * 60f) * 0.5f) * exp(-t * 5f) }
        "shock" -> gen(0.8f) { t -> (if (abs(noise()) > 0.5f) noise() else s(t * 300f) * 0.4f) * exp(-t * 3f) }
        "scream" -> gen(1.9f) { t ->
            val env = min(1f, t * 10f) * exp(-t * 0.8f)
            val f = 95f + 40f * s(t * 6f) + 60f * exp(-t * 2f)
            (saw(t * f) * 0.5f + saw(t * f * 1.5f) * 0.18f + s(t * 48f) * 0.4f + noise() * 0.25f * (0.5f + 0.5f * s(t * 23f))) * env * 0.8f
        }
        "shot" -> gen(0.9f) { t -> noise() * 0.8f * exp(-t * 12f) + s(t * 62f) * 0.9f * exp(-t * 9f) + s(t * 130f) * 0.3f * exp(-t * 20f) }
        "chew" -> gen(2.4f) { t -> val ph = (t * 5f) % 1f; noise() * 0.6f * exp(-ph * 9f) + s(t * 70f) * 0.2f * exp(-ph * 6f) }
        "zap" -> gen(1.0f) { t -> (if (noise() > 0.55f) noise() else 0f) * 0.8f + s(t * 120f) * 0.2f }
        "hiss" -> gen(1.0f) { t -> noise() * 0.35f * (0.6f + 0.4f * s(t * 3f)) }
        "step" -> gen(0.14f) { t -> noise() * exp(-t * 28f) * 0.35f + s(t * 70f) * exp(-t * 30f) * 0.25f }
        "splat" -> gen(0.35f) { t -> (noise() * 0.7f + s(t * 120f) * 0.3f) * exp(-t * 14f) }
        "ring" -> gen(1.6f) { t -> (if ((t % 1.2f) < 0.4f) s(t * 425f) * 0.3f else 0f) }
        "beep" -> gen(0.12f) { t -> (s(t * 697f) + s(t * 1209f)) * 0.25f }
        "thud" -> gen(0.6f) { t -> s(t * (38f + 70f * exp(-t * 20f))) * exp(-t * 8f) + noise() * 0.15f * exp(-t * 40f) }
        "end" -> gen(4.0f) { t ->
            val env = exp(-t * 0.5f) * min(1f, t * 20f)
            (saw(t * (120f - 20f * t)) * 0.4f + saw(t * (123f - 20f * t)) * 0.4f + s(t * 38f) * 0.5f + noise() * 0.25f * exp(-t * 1.5f)) * env
        }
        "wind" -> { var lp = 0f; gen(6f) { t -> lp += (noise() - lp) * 0.04f; lp * 1.8f * (0.6f + 0.4f * s(t / 6f)) } }
        "chop" -> gen(0.3f) { t -> noise() * 0.5f * exp(-t * 55f) + s(t * 110f) * 0.7f * exp(-t * 16f) + s(t * 310f) * 0.25f * exp(-t * 30f) }
        "clang" -> gen(0.9f) { t -> (s(t * 660f) * 0.4f * exp(-t * 6f) + s(t * 1590f) * 0.3f * exp(-t * 9f) + s(t * 2590f) * 0.2f * exp(-t * 14f) + noise() * 0.2f * exp(-t * 80f)) * 0.9f }
        "mgspin" -> gen(1.0f) { t -> (s(t * 180f) * 0.25f + s(t * 360f) * 0.15f + saw(t * 90f) * 0.12f + s(t * 9f) * 0.1f) * 0.8f }
        "mgfire" -> gen(0.25f) { t -> val ph = (t * 40f) % 1f; (noise() * 0.7f + s(t * 80f) * 0.6f) * exp(-ph * 14f) * 0.9f }
        "outro" -> {
            val roots = floatArrayOf(110f, 87.31f, 130.81f, 98f)
            val ch = arrayOf(floatArrayOf(220f, 261.63f, 329.63f), floatArrayOf(174.61f, 220f, 261.63f), floatArrayOf(261.63f, 329.63f, 392f), floatArrayOf(196f, 246.94f, 293.66f))
            val lead = floatArrayOf(440f, 523.25f, 587.33f, 659.25f, 783.99f)
            gen(16f) { t ->
                val bar = (t / 2f).toInt() % 4
                val c = ch[bar]
                val lt = t % 2f
                val padEnv = min(1f, lt * 2f) * min(1f, (2f - lt) * 3f)
                val pad = (s(t * c[0]) + s(t * c[1]) + s(t * c[2])) * 0.07f * padEnv
                val bt = t % 1f
                val bass = (s(t * roots[bar]) * 0.28f + s(t * roots[bar] * 2f) * 0.06f) * exp(-bt * 2.2f) * min(1f, bt * 60f)
                val step = (t * 4f).toInt()
                val note = c[step % 3] * (if (step % 4 == 3) 4f else 2f)
                val at = (t * 4f) % 1f
                val arp = s(t * note) * 0.10f * exp(-at * 5f) * min(1f, at * 80f)
                val ht = (t * 2f) % 1f
                val hat = if (ht > 0.5f) noise() * 0.035f * exp(-(ht - 0.5f) * 40f) else 0f
                val kick = s(t * (62f - 28f * bt)) * 0.30f * exp(-bt * 9f) * min(1f, bt * 80f)
                var ld = 0f
                if (t >= 8f) {
                    val q = (t * 2f).toInt()
                    if (q % 4 != 3) {
                        val lf = lead[(q * 3 + q / 4) % 5]
                        val lq = (t * 2f) % 1f
                        ld = s(t * lf) * 0.09f * exp(-lq * 2.5f) * min(1f, lq * 60f)
                    }
                }
                (pad + bass + arp + hat + kick + ld) * 0.9f
            }
        }
        "hammer" -> gen(0.35f) { t -> s(t * 95f) * 0.7f * exp(-t * 26f) + noise() * 0.5f * exp(-t * 90f) + s(t * 1240f) * 0.25f * exp(-t * 35f) }
        "lever" -> gen(0.5f) { t -> s(t * 70f) * 0.8f * exp(-t * 18f) + (if (t > 0.06f) s(t * 1850f) * 0.3f * exp(-(t - 0.06f) * 25f) else 0f) + noise() * 0.25f * exp(-t * 60f) }
        "paint" -> { var lpv = 0f; gen(0.7f) { t -> lpv += (noise() - lpv) * 0.25f; lpv * 1.4f * exp(-t * 4f) * (0.5f + 0.5f * s(t * 17f)) + s(t * (300f + 600f * t)) * 0.15f * exp(-t * 6f) } }
        "engine" -> gen(2f) { t -> val ph = (t * 6f) % 1f; (s(t * 38f) * 0.5f + s(t * 76f) * 0.25f + saw(t * 19f) * 0.2f) * (0.7f + 0.3f * exp(-ph * 6f)) + noise() * 0.06f }
        "chug" -> gen(1f) { t -> val ph = (t * 3f) % 1f; noise() * 0.5f * exp(-ph * 9f) * (if (ph < 0.9f) 1f else 0f) }
        "horn" -> gen(1.4f) { t -> val env = min(1f, t * 20f) * min(1f, (1.4f - t) * 8f); (saw(t * 196f) * 0.35f + saw(t * 247f) * 0.3f + saw(t * 294f) * 0.2f) * env }
        "caridle" -> gen(1f) { t -> (s(t * 42f) * 0.35f + s(t * 84f) * 0.25f + saw(t * 21f) * 0.15f + noise() * 0.05f) * (0.8f + 0.2f * s(t * 21f)) }
        "door" -> gen(0.45f) { t -> s(t * 60f) * 0.8f * exp(-t * 16f) + noise() * 0.3f * exp(-t * 45f) + s(t * 900f) * 0.1f * exp(-t * 30f) }
        "bump" -> gen(0.3f) { t -> s(t * 45f) * exp(-t * 14f) * 0.9f + noise() * 0.2f * exp(-t * 50f) }
        "shovelhit" -> gen(1.2f) { t -> (s(t * 780f) * 0.5f * exp(-t * 7f) + s(t * 1900f) * 0.3f * exp(-t * 10f) + s(t * 70f) * 0.9f * exp(-t * 11f) + noise() * 0.6f * exp(-t * 60f)) * 1.1f }
        "rifle" -> gen(0.7f) { t -> noise() * 0.7f * exp(-t * 16f) + s(t * 85f) * 0.6f * exp(-t * 12f) + s(t * 1200f) * 0.1f * exp(-t * 40f) }
        "click" -> gen(0.05f) { t -> noise() * exp(-t * 120f) * 0.5f }
        else -> ShortArray(100)
    }

    private fun data(name: String): ShortArray {
        synchronized(cache) { val c = cache[name]; if (c != null) return c }
        val d = make(name)
        synchronized(cache) { cache[name] = d }
        return d
    }

    // готуємо важкий звук заздалегідь у фоні
    fun warm(name: String) {
        Thread { try { data(name) } catch (e: Throwable) { } }.start()
    }

    @Synchronized
    fun setRate(name: String, f: Float) {
        val t = loops[name] ?: return
        try { t.playbackRate = (SR * max(0.3f, min(2.5f, f))).toInt() } catch (e: Exception) { }
    }

    private fun track(d: ShortArray, vol: Float): AudioTrack? {
        return try {
            val t = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(SR).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(d.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            t.write(d, 0, d.size)
            t.setVolume(vol * master)
            t
        } catch (e: Exception) {
            null
        }
    }

    @Synchronized
    fun play(name: String, vol: Float = 1f) {
        val t = track(data(name), vol) ?: return
        try { t.play() } catch (e: Exception) { }
        oneShots.add(t)
        if (oneShots.size > 24) {
            val old = oneShots.removeAt(0)
            try { old.stop(); old.release() } catch (e: Exception) { }
        }
    }

    @Synchronized
    fun loop(name: String, vol: Float = 1f) {
        if (loops.containsKey(name)) return
        val d = data(name)
        val t = track(d, vol) ?: return
        try {
            t.setLoopPoints(0, d.size, -1)
            t.play()
        } catch (e: Exception) { }
        loops[name] = t
        loopVol[name] = vol
    }

    @Synchronized
    fun stopLoop(name: String) {
        val t = loops.remove(name) ?: return
        try { t.stop(); t.release() } catch (e: Exception) { }
    }

    @Synchronized
    fun stopAll() {
        for (t in loops.values) try { t.stop(); t.release() } catch (e: Exception) { }
        loops.clear()
        for (t in oneShots) try { t.stop(); t.release() } catch (e: Exception) { }
        oneShots.clear()
        stopMusic()
    }
}
