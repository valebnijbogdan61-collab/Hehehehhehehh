package com.bohdan.horror

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// Знімок для інтерфейсу поїздки
class DriveHud(val kmh: Float, val remainKm: Float, val steer: Float, val gas: Boolean, val brake: Boolean, val cruise: Boolean, val off: Boolean, val sub: Int, val prog: Float)

// Поїздка з мисливцем до табору: 10 км, швидкість до 39,6 км/год => щонайменше ~15 хвилин. Маршрут — жовта лінія на дорозі.
class Drive(private val g: Game) : Snap {
    companion object {
        const val TOTAL = 10000f
        const val VMAX = 11f
        const val HALF = 4.2f
        const val TILE = 12f
        const val STEP = 4f
        const val DEG = 57.29578f
        val LINES = arrayOf(
            150f to "Мисливець: Тримайся жовтої лінії. Вона веде до табору.",
            450f to "Мисливець: Не жартував про новину. Але спершу довези нас — це десять кілометрів.",
            900f to "Мисливець: Диван — моя найкраща покупка за життя.",
            1400f to "Мисливець: Я полюю на нього сім років. Ти перший, хто вижив після його погоні.",
            2000f to "Мисливець: Новина така: він не помер у тій лабораторії. Він змінився.",
            2700f to "Мисливець: Щоночі він підходить усе ближче до людей.",
            3350f to "Мисливець: У лісі є табір. Старий залізничний тупик і недобудований бронепотяг.",
            3950f to "Мисливець: Потяг — наш шанс. Кулемет, прожектор, броня.",
            4600f to "Мисливець: Скоро тунель. Не гальмуй — він любить темряву.",
            5300f to "Мисливець: Не втомився? Половина шляху позаду.",
            6000f to "Мисливець: Коли він вийде — просто стріляй. Не дивись йому в очі.",
            6600f to "Мисливець: Не засинай за кермом. Новини вже не знадобляться.",
            7200f to "Мисливець: У таборі є верстак і кузня. Вдень працюємо, вночі тримаємось.",
            7800f to "Мисливець: П'ять днів і п'ять ночей. Стільки потрібно, щоб добудувати потяг.",
            8400f to "Мисливець: Скоро поворот праворуч, на лісову дорогу. Лінія вже відхиляється.",
            8850f to "Мисливець: Приготуйся повертати праворуч. Плавно.",
            9300f to "Мисливець: Лісова дорога. Ще трохи — і ми вдома.",
            9700f to "Мисливець: Бачиш світло між деревами? Це наше багаття.",
            9920f to "Мисливець: Гальмуй потроху. Приїхали."
        )
        private fun sstep(x: Float): Float { val t = max(0f, min(1f, x)); return t * t * (3f - 2f * t) }
    }

    var s = 0f; var d = 0f; var v = 0f; var steer = 0f
    var sub = 0; var t = 0f; var lineOn = false; var cruise = false
    var evI = 0; var offT = 0f; var lookYaw = 0f; var lookPitch = 0f; var ckT = 0f; var arrT = 0f
    var cx = 0f; var cz = 0f; var cyaw = 0f
    @Volatile @Transient var inSteer = 0f
    @Volatile @Transient var inGas = false
    @Volatile @Transient var inBrake = false
    @Volatile @Transient var cruiseReq = false
    @Transient private var pX = FloatArray(0)
    @Transient private var pZ = FloatArray(0)
    @Transient private var pT = FloatArray(0)

    private fun theta(sm: Float): Float {
        val w = sstep((sm - 9000f) / 160f)
        var amp = 1f - w
        if (sm < 300f) amp *= sm / 300f
        if (sm > 9300f) amp *= 0.4f
        val wig = 0.20f * sin(sm / 330f) + 0.11f * sin(sm / 141f + 1.3f) + 0.05f * sin(sm / 57f + 0.4f)
        return wig * amp - 1.5708f * w
    }

    private fun ensurePath() {
        if (pX.isNotEmpty()) return
        val n = ((TOTAL + 600f) / STEP).toInt() + 2
        pX = FloatArray(n); pZ = FloatArray(n); pT = FloatArray(n)
        for (i in 0 until n) pT[i] = theta(i * STEP)
        for (i in 0 until n - 1) {
            val m = (pT[i] + pT[i + 1]) * 0.5f
            pX[i + 1] = pX[i] + sin(m) * STEP; pZ[i + 1] = pZ[i] + cos(m) * STEP
        }
    }

    private fun lerp(a: FloatArray, sm: Float): Float {
        val f = max(0f, min(sm / STEP, a.size - 1.001f)); val i = f.toInt(); val fr = f - i
        return a[i] + (a[i + 1] - a[i]) * fr
    }

    fun posX(sm: Float): Float { ensurePath(); return lerp(pX, sm) }
    fun posZ(sm: Float): Float { ensurePath(); return lerp(pZ, sm) }
    fun heading(sm: Float): Float { ensurePath(); return lerp(pT, sm) }
    private fun curv(sm: Float): Float { ensurePath(); return (lerp(pT, sm + 8f) - lerp(pT, sm - 8f)) / 16f }
    private fun tunnelF(sm: Float): Float = sstep((sm - 5150f) / 80f) * (1f - sstep((sm - 5900f) / 80f))

    fun variant(k: Int): String {
        val sm = k * TILE
        val h = (k * 7 + k / 3) and 0x7fffffff
        return when {
            sm < 900f -> "C" + (h % 2)
            sm >= 3000f && sm <= 3300f -> "D"
            sm >= 5200f && sm <= 5900f -> "E"
            sm >= 9400f -> "F" + (h % 2)
            (sm >= 1500f && sm <= 1900f) || (sm >= 4200f && sm <= 4700f) || (sm >= 7000f && sm <= 7600f) -> "B" + (h % 2)
            else -> "A" + (h % 3)
        }
    }

    fun begin() {
        ensurePath()
        g.phase = Phase.DRIVE; g.scene = 9
        s = 0f; d = 0f; v = 0f; steer = 0f; sub = 0; t = 0f; lineOn = false; cruise = false
        evI = 0; offT = 0f; lookYaw = 0f; lookPitch = 0f; ckT = 0f; arrT = 0f
        g.humanOn = true; g.shovelOn = false; g.highriseOn = false; g.sofaOn = false; g.carStreetOn = false
        g.monsterVisible = false
        g.dawn = 1f; g.fade = 1f; g.camLift = 0f; g.camRoll = 0f; g.camYOff = 0f; g.pitch = 0f; g.py = -0.42f
        place()
        Audio.stopAll(); Audio.loop("caridle", 0.4f); Audio.play("door", 0.8f)
        Audio.playlist(listOf("m_drive1", "m_drive2", "m_drive3"), 0.45f, false)
        g.say("Пристебнись. Їдемо до табору.", 4f)
        g.ckPending = true
    }

    fun resumeAudio() {
        Audio.loop("caridle", 0.4f)
        Audio.playlist(listOf("m_drive1", "m_drive2", "m_drive3"), 0.45f, true)
    }

    fun update(dt: Float, ldx: Float, ldy: Float) {
        t += dt
        if (g.fade > 0f && sub < 2) g.fade = max(0f, g.fade - dt * 0.7f)
        lookYaw = max(-70f, min(70f, lookYaw - ldx * Settings.sens)); lookPitch = max(-25f, min(25f, lookPitch - ldy * Settings.sens))
        if (ldx == 0f && ldy == 0f) { lookYaw *= 1f - min(1f, dt * 1.5f); lookPitch *= 1f - min(1f, dt * 1.5f) }
        if (cruiseReq) { cruiseReq = false; cruise = !cruise; Audio.play("click", 0.6f) }
        when (sub) {
            0 -> if (t > 3.2f) { sub = 1; lineOn = true; Audio.play("click", 0.8f); g.say("Жовта лінія — твій маршрут. Тримайся її", 4.5f) }
            1 -> drive(dt)
            else -> arrive(dt)
        }
        place()
    }

    private fun drive(dt: Float) {
        steer += (inSteer - steer) * min(1f, dt * 8f)
        val off = abs(d) > HALF
        var vcap = if (off) 5.5f else VMAX
        val rem = TOTAL - s
        if (rem < 120f) vcap = max(1.5f, min(vcap, rem * 0.18f + 1f))
        val gas = inGas || cruise
        if (inBrake) { v = max(0f, v - 9f * dt); cruise = false }
        else if (gas) v = if (v < vcap) min(vcap, v + 3.2f * dt) else max(vcap, v - 4f * dt)
        else { v = max(0f, v - 0.8f * dt); if (v > vcap) v = max(vcap, v - 4f * dt) }
        val sf = min(1f, v / 3f)
        d += dt * (-steer * 6f * sf - curv(s) * v * v * 1.6f + 0.8f * sin(t * 0.7f) * sf)
        d = max(-9f, min(9f, d))
        s += v * dt
        Audio.setRate("caridle", 0.8f + v / VMAX)
        if (off && v > 2f) { offT -= dt; if (offT <= 0f) { offT = 4f; g.say("З'їхав з дороги! Повернись на жовту лінію", 3f); Audio.play("bump", 0.5f) } }
        while (evI < LINES.size && s >= LINES[evI].first) { g.say(LINES[evI].second, 5.2f); evI++ }
        ckT += dt
        if (ckT > 30f) { ckT = 0f; g.ckPending = true }
        if (rem <= 2f && v < 2.2f) { sub = 2; arrT = 0f; cruise = false; g.say("Приїхали. Виходь.", 3f) }
    }

    private fun arrive(dt: Float) {
        arrT += dt
        v = max(0f, v - 4f * dt)
        d += (0f - d) * min(1f, dt * 0.8f)
        s += v * dt
        steer *= 0.9f
        if (arrT > 2.0f) g.fade = min(1f, g.fade + dt * 1.2f)
        if (arrT > 3.4f) { Audio.stopAll(); g.endDrive() }
    }

    private fun place() {
        val th = heading(s)
        cx = posX(s) + cos(th) * d; cz = posZ(s) - sin(th) * d
        cyaw = th * DEG - steer * 4f
        g.px = cx; g.pz = cz; g.py = -0.42f
        g.yaw = cyaw + lookYaw; g.pitch = lookPitch
        val rough = abs(d) > HALF
        g.camRoll = -steer * 2f + (if (rough) sin(t * 31f) * 0.6f * min(1f, v / 4f) else 0f)
        g.camYOff = if (rough) sin(t * 23f) * 0.02f * v else 0f
        g.dawn = 1f - 0.85f * tunnelF(s)
        g.hx = cx - cos(th) * 0.8f; g.hz = cz + sin(th) * 0.8f; g.hy = -0.12f; g.hyaw = cyaw
        g.humanOn = true; g.shovelOn = false
    }

    fun hud(): DriveHud? =
        if (g.phase == Phase.DRIVE) DriveHud(v * 3.6f, max(0f, TOTAL - s) / 1000f, steer, inGas, inBrake, cruise, abs(d) > HALF, sub, s / TOTAL) else null
}
