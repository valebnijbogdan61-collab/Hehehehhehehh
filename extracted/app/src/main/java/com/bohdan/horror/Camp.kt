package com.bohdan.horror

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// Знімок для інтерфейсу (малює HudView)
class CampHud(
    val day: Int, val night: Boolean, val left: Float, val inf: Boolean,
    val wood: Int, val stone: Int, val iron: Int,
    val stage: Int,
    val bossHp: Float, val heat: Float, val spin: Float, val cool: Float,
    val trainHp: Float, val trainMax: Float, val hp: Float,
    val boardLeft: Float,
    val menuKind: Int, val menuTitle: String, val menuRows: List<String>, val menuState: List<Int>,
    val title: String, val credits: Boolean, val credT: Float,
    val seated: Boolean, val onTrain: Boolean, val monAng: Float, val monDist: Float, val lever: Int, val trainV: Float, val bossMax: Float
)

object Credits {
    val lines = listOf(
        "!INSTRUCTION: DON'T BLINK", "Частина перша", "",
        "#РОЗРОБНИК", "Богдан", "",
        "#ІДЕЯ ТА СЦЕНАРІЙ", "Богдан", "",
        "#РЕЖИСЕР", "Богдан", "",
        "#ГОЛОВНИЙ ПРОГРАМІСТ", "Богдан", "",
        "#В РОЛЯХ",
        "Той, хто не моргав — Данило Вітер",
        "Людина з лопатою — Остап Бондаренко",
        "Синій друг — Тарас Блакитний",
        "Монстр — Він (ім'я засекречено)",
        "Жовтий — ???",
        "Кіт — Мурчик (грає самого себе)", "",
        "#ВИКОНАВЧІ ПРОДЮСЕРИ", "Олена Грім", "Марко Сіренко", "",
        "#ДИЗАЙН МОНСТРІВ", "Богдан", "Лілія Темрява", "",
        "#ДИЗАЙН РІВНІВ", "Захар Мур", "Богдан", "",
        "#АНІМАЦІЯ", "Софія Рух", "",
        "#МУЗИКА", "Лев Світанок", "",
        "#ЗВУК", "Ярина Тиша", "Степан Скрип", "",
        "#ПОТЯГ І ЗБРОЯ", "Тимур Залізняк", "",
        "#ТЕСТУВАЛЬНИКИ", "Кіт Мурчик", "Андрій Баг", "Назар Не-Моргай", "",
        "#СПЕЦІАЛЬНА ПОДЯКА", "Усім, хто не моргав", "Кавунам, які постраждали", "І тобі, що дійшов до кінця", "",
        "Жоден кавун не постраждав під час зйомок.", "Майже.", "",
        "#ДАЛІ БУДЕ...", "", "© Богдан"
    )
}

class Camp(private val g: Game) : Snap {
    companion object {
        const val DAY = 600f
        const val CYCLE = 900f
        const val SPEED = 4.0f
        const val R = 0.32f
        const val TX = 10f
        const val TZ = -20f
        const val SEAT_X = 4.0f
        const val SEAT_Z = -20.0f
        const val SEAT_Y = 1.15f
        const val BOSS_MAX = 100f
        const val DMG = 10f / 400f
        const val RATE = 40f
        const val REGEN = 5f
        const val SEAT_OX = -6.0f
        const val TMIN = -22f
        const val TMAX = 34f
        const val V_FWD = 7.5f
        const val V_BACK = 4.5f
        const val HUNTER_DMG = 0.2f
        const val LVX = 6.6f
        val LVZ = floatArrayOf(0f, 0.9f, -0.9f)
        val LEVER_LABEL = arrayOf("Зелений важіль: вперед", "Червоний важіль: стоп", "Жовтий важіль: назад")
        val CANX = floatArrayOf(4.2f, 4.95f, 5.7f, 4.2f, 4.95f, 5.7f)
        val CANZ = floatArrayOf(-1.1f, -1.1f, -1.1f, 1.1f, 1.1f, 1.1f)
        val PNAME = arrayOf("Заводський", "Червоний", "Синій", "Зелений", "Жовтий", "Хакі", "Білий")
        val PCOL = arrayOf(
            floatArrayOf(0.36f, 0.32f, 0.22f), floatArrayOf(1.0f, 0.12f, 0.10f), floatArrayOf(0.12f, 0.30f, 1.0f),
            floatArrayOf(0.14f, 0.62f, 0.18f), floatArrayOf(1.0f, 0.82f, 0.10f), floatArrayOf(0.42f, 0.48f, 0.24f), floatArrayOf(1.05f, 1.05f, 1.05f)
        )
        val HUNTER_LINES = arrayOf(
            "Мисливець: Тримаю його! Не зупиняйся!", "Мисливець: Він обходить! Стеж за боками!", "Мисливець: Слабшає! Ще черга!",
            "Мисливець: Не підпускай його впритул!", "Мисливець: Добре йде! Давай ще!"
        )
        const val NODES = 76
        val ST_W = intArrayOf(60, 40, 40)
        val ST_I = intArrayOf(40, 50, 80)
        val ST_S = intArrayOf(0, 30, 40)
        val ST_NAME = arrayOf("Етап 1: каркас і обшивка", "Етап 2: генератор і прожектор", "Етап 3: броня вагона")
        val WPX = floatArrayOf(-37f, -30f, -20f, -10f, -3.5f, 2.6f)
        val WPZ = floatArrayOf(34f, 27f, 17f, 8f, 3.5f, 2.0f)
        val TIPS = arrayOf(
            "Дерево — на північному сході, залізо — на південному заході, камінь — на південному сході.",
            "Кожен етап потяга виростає одразу, щойно ти заплатиш матеріалами. Молоток чути здалеку.",
            "Кулемет перегрівається після чотирьохсот куль. Радіатор скорочує паузу.",
            "Броня зменшує удари. Кузня — на захід від вогнища.",
            "Увечері четвертого дня він вийде. Будь біля потяга.",
            "Вночі безпечно лише перші три ночі. Можеш поспати біля вогнища.",
            "У кабіні потяга три важелі: зелений — вперед, червоний — стоп, жовтий — назад. Банки з фарбою — для кольору."
        )
        // x, z початку, поворот, швидкість по z
        val PEOPLE = arrayOf(
            floatArrayOf(5.2f, 16f, 180f, -0.9f), floatArrayOf(-5.3f, 22f, 0f, 0.8f),
            floatArrayOf(5.4f, 31f, 90f, 0f), floatArrayOf(-5.2f, 38f, 270f, 0f),
            floatArrayOf(2.6f, 44f, 180f, -1.0f), floatArrayOf(-2.8f, 48f, 0f, 1.1f),
            floatArrayOf(5.3f, 55f, 180f, -0.7f), floatArrayOf(-5.4f, 60f, 0f, 0.9f),
            floatArrayOf(6.0f, 66f, 270f, 0f), floatArrayOf(-3.5f, 72f, 180f, -0.8f),
            floatArrayOf(4.0f, 78f, 0f, 1.0f), floatArrayOf(-5.1f, 84f, 90f, 0f)
        )
    }

    // ---- загальний стан ----
    var stage = 0            // 0 — іде за людиною, 1 — табір (дні й ночі), 2 — бій, 3 — перемога і дорога, 4 — заставка, 5 — титри
    var day = 1
    var cyc = 0f
    var wood = 0; var stone = 0; var iron = 0
    var helmet = false; var vest = false; var boots = false
    var radiator = false; var motor = false
    val delivered = BooleanArray(3)
    val built = BooleanArray(3)
    val alive = BooleanArray(NODES) { true }
    val hits = IntArray(NODES)
    val shake = FloatArray(NODES)
    var trans = 0; var transT = 0f
    var menuKind = 0
    var boardLeft = -1f
    var introSub = 0; var wp = 0; var talkIdx = 0
    var warned = false; var readySaid = false
    var ckT = 0f; var stepT = 0f
    @Volatile var tapReq = -1
    @Volatile @Transient var exitReq = false

    // ---- потяг: рух, прохід по ньому, кулемет, мисливець ----
    var trainX = 0f; var trainV = 0f; var lever = 0
    var onTrain = false; var seated = false
    var ox = SEAT_OX; var oz = 0f
    var gunYaw = 90f; var gunPitch = 0f
    var paint = 0
    var buildT = 0f; var buildIdx = 0; var hamT = 0f
    val rsp = FloatArray(NODES)
    var dusk = 0f; var duskStart = 0f
    var dawnFlee = false; var dawnT = 0f
    var hunterOn = false; var hT = 0f; var hSay = 0f
    val htr = FloatArray(7) { 9f }
    var stagger = 0f
    var carOn = false
    var turnT = 0f; var yawFrom = 0f; var yawTo = 0f
    @Transient private var sndTrain = false

    // ---- бій ----
    var bossHp = BOSS_MAX
    var heat = 0f; var spin = 0f; var cool = 0f; var fireAcc = 0f; var burst = 0f
    var trainHp = 100f; var trainMax = 100f; var hp = 100f; var sinceHit = 0f
    var monState = 0; var monT = 0f; var atkT = 0f; var slow = 0f; var spawnT = 0f
    var barrelAng = 0f; var firing = false; var flashT = 0f
    val trc = FloatArray(42) { 9f }
    var trcI = 0

    // ---- фінал ----
    var finT = 0f; var finStep = 0; var rt = 0f; var gt = 0f; var titleT = 0f; var credT = 0f
    var ymOn = false; var ymX = 0f; var ymY = 0f; var ymZ = 0f; var ymYaw = 0f; var ymScale = 2.2f
    var title = ""
    var credOn = false
    var grabSnd = false

    @Transient private var sndSpin = false
    @Transient private var sndFire = false
    @Transient private var musicOn = false
    private val rnd = kotlin.random.Random(7)
    private val lampArr: Array<FloatArray> = Array(CampData.lamps.size + 3) { i ->
        if (i < CampData.lamps.size) floatArrayOf(CampData.lamps[i][0], CampData.lamps[i][1])
        else if (i == CampData.lamps.size) floatArrayOf(TX + 5.4f, TZ)
        else if (i == CampData.lamps.size + 1) floatArrayOf(TX - 3.0f, TZ)
        else floatArrayOf(0f, 5000f)
    }

    // ================= початок =================
    fun begin(byCar: Boolean = false) {
        stage = 0; day = 1; cyc = 0f
        wood = 0; stone = 0; iron = 0
        helmet = false; vest = false; boots = false; radiator = false; motor = false
        for (i in 0..2) { delivered[i] = false; built[i] = false }
        resetNodes()
        trans = 0; transT = 0f; menuKind = 0; boardLeft = -1f
        introSub = 0; wp = 0; talkIdx = 0; warned = false; readySaid = false; ckT = 0f
        bossHp = BOSS_MAX; heat = 0f; spin = 0f; cool = 0f; fireAcc = 0f; burst = 0f
        monState = 0; ymOn = false; title = ""; credOn = false; finStep = 0
        g.phase = Phase.CAMP; g.scene = 7; g.cut = false
        g.px = -40f; g.pz = 36f; g.py = 0f
        g.yaw = atan2(37f, -33f) * Game.DEG; g.pitch = 0f
        g.camRoll = 0f; g.camLift = 0f; g.camYOff = 0f; g.eyes = 0f
        g.redOverlay = 0f; g.dark = 0f; g.flash = 0f; g.dawn = 1f; g.fade = 1f; g.timeScale = 1f
        g.mm = MM.GONE; g.monsterVisible = false; g.mutantOn = false; g.bVisible = false; g.sofaOn = false
        g.frozen = false; g.chaseVisible = false; g.highriseOn = false; g.towerMode = false
        g.canShoot = false; g.holding = false; g.gunLevel = 0f
        g.humanOn = true; g.shovelOn = true; g.shovelAng = 0f
        g.hx = -37f; g.hy = 0f; g.hz = 34f; g.hyaw = 135f
        trainX = 0f; trainV = 0f; lever = 0; onTrain = false; seated = false; ox = SEAT_OX; oz = 0f; paint = 0
        buildT = 0f; hunterOn = false; dusk = 0f; duskStart = 0f; dawnFlee = false; dawnT = 0f; stagger = 0f; sndTrain = false
        for (i in 0 until NODES) rsp[i] = 0f
        htr[6] = 9f; turnT = 0f; carOn = byCar
        if (byCar) {
            g.px = -41.8f; g.pz = 37.2f; g.hx = -40.2f; g.hz = 36.4f
            yawTo = g.yaw; yawFrom = atan2(-44.4f - g.px, 39.2f - g.pz) * Game.DEG
            g.yaw = yawFrom; turnT = 2.6f
        }
        g.labLamps = lampArr
        Audio.stopAll(); Audio.loop("wind", 0.35f); campMusic()
        g.say("Ранок. Іди за ним")
    }

    fun resumeAudio() {
        sndSpin = false; sndFire = false; musicOn = false; sndTrain = false
        if (stage == 2) { Audio.loop("drone", 0.25f); battleMusic() }
        else if (stage <= 1) { Audio.loop("wind", 0.35f); campMusic() }
        else if (stage == 3 && (finStep == 1 || finStep == 2)) { Audio.loop("outro", 0.9f); musicOn = true }
    }

    private fun campMusic() {
        val night = cyc >= DAY
        Audio.playlist(if (night) listOf("m_camp_night") else listOf("m_camp_day1", "m_camp_day2"), if (night) 0.45f else 0.5f, true)
    }

    private fun battleMusic() {
        Audio.playlist(if (day >= 5) listOf("m_final", "m_battle2", "m_battle1") else listOf("m_battle1", "m_battle2"), 0.5f, false)
    }

    private fun resetNodes() { for (i in 0 until NODES) { alive[i] = true; hits[i] = 0; shake[i] = 0f } }

    private fun dist(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = ax - bx; val dz = az - bz
        return sqrt(dx * dx + dz * dz)
    }

    private fun dawnOf(t: Float): Float {
        if (t < 540f) return 1f
        if (t < 600f) return 1f - (t - 540f) / 60f
        if (t < 870f) return 0f
        return min(1f, (t - 870f) / 30f)
    }

    fun armor(): Float = (if (helmet) 0.12f else 0f) + (if (vest) 0.20f else 0f) + (if (boots) 0.10f else 0f)

    private fun allReady(): Boolean = helmet && vest && boots && radiator && motor && built[0] && built[1] && built[2]

    // ================= кадр =================
    fun update(dt: Float, ldx: Float, ldy: Float, e: Boolean, sh: Boolean) {
        g.labLamps = lampArr
        val tq = tapReq; tapReq = -1
        if (tq >= 0) handleTap(tq)
        if (g.redOverlay > 0f) g.redOverlay = max(0f, g.redOverlay - dt * 1.5f)
        for (i in 0 until 6) trc[i * 7 + 6] += dt
        htr[6] += dt
        if (stage <= 2) trainStep(dt)
        when (stage) {
            0, 1 -> campStep(dt, ldx, ldy, e)
            2 -> battleStep(dt, ldx, ldy, sh, e)
            3 -> victoryStep(dt)
            4 -> titleStep(dt)
            else -> creditsStep(dt)
        }
    }

    // ================= табір =================
    private fun campStep(dt: Float, ldx: Float, ldy: Float, e: Boolean) {
        if (trans != 0) { g.prompt = null; updateTrans(dt); return }
        if (g.fade > 0f) g.fade = max(0f, g.fade - dt * 0.8f)
        if (stage == 1) advance(dt)
        if (trans != 0) return
        g.dawn = dawnOf(cyc)
        for (i in 0 until NODES) if (shake[i] > 0f) shake[i] = max(0f, shake[i] - dt * 3f)
        for (i in 0 until NODES) if (!alive[i]) { rsp[i] -= dt; if (rsp[i] <= 0f) { alive[i] = true; hits[i] = 0; shake[i] = 1f } }
        if (buildT > 0f) {
            buildT -= dt; hamT -= dt
            if (hamT <= 0f) { hamT = 0.42f; Audio.play("hammer", 0.9f) }
            if (buildT <= 0f) { buildT = 0f; Audio.play("clang", 1f); g.say("Збудовано: " + ST_NAME[buildIdx]) }
        }
        if (stage == 0) introStep(dt) else helperIdle()
        if (turnT > 0f) {
            turnT -= dt
            val k = 1f - max(0f, turnT) / 2.6f
            var dd = yawTo - yawFrom
            while (dd > 180f) dd -= 360f
            while (dd < -180f) dd += 360f
            g.yaw = yawFrom + dd * (k * k * (3f - 2f * k))
            g.prompt = null
            return
        }
        if (g.dlgActive) { g.prompt = null; return }
        if (menuKind != 0) { g.prompt = null; return }
        if (onTrain) { look(ldx, ldy); walkTrain(dt); trainInteract(e) }
        else { move(dt, ldx, ldy); interact(e) }
        if (stage == 1) {
            ckT += dt
            if (ckT > 30f) { ckT = 0f; g.ckPending = true }
            if (boardLeft > 0f) { boardLeft -= dt; if (boardLeft <= 0f) board() }
            if (day >= 4 && !readySaid && boardLeft < 0f && allReady()) {
                readySaid = true
                g.startDialogue(listOf(4 to "Усе готово. Ходімо до потяга — і хай настає ніч."), false)
            }
        }
    }

    private fun introStep(dt: Float) {
        val pd = dist(g.px, g.pz, g.hx, g.hz)
        if (introSub == 0) {
            val tx = WPX[wp] - g.hx; val tz = WPZ[wp] - g.hz
            val d = sqrt(tx * tx + tz * tz)
            if (d < 0.3f) { if (wp < WPX.size - 1) wp++ else introSub = 1 }
            else {
                g.hyaw = atan2(tx, tz) * Game.DEG
                if (pd < 9f) { g.hx += tx / d * 2.8f * dt; g.hz += tz / d * 2.8f * dt }
                else if (!warned) { warned = true; g.say("Не відставай — іди за ним") }
            }
            if (pd < 6f) warned = false
        } else if (introSub == 1) {
            g.hyaw = atan2(g.px - g.hx, g.pz - g.hz) * Game.DEG
            if (pd < 7f) {
                introSub = 2
                g.startDialogue(listOf(
                    4 to "Прийшли. Тут ми в безпеці — вдень він не виходить.",
                    4 to "Те, що за тобою гналося, ховається до ночі. Але щоночі виходитиме все ближче.",
                    3 to "І що нам робити?",
                    4 to "Готуватись. У нас п'ять днів і п'ять ночей.",
                    4 to "Вдень рубай дерева, добувай залізо й камінь. У кузні викуєш броню, а на верстаку вдосконалиш кулемет.",
                    4 to "Головне — потяг. Кожен етап виростає одразу, щойно ти заплатиш матеріалами.",
                    4 to "У кабіні три важелі: зелений — вперед, червоний — стоп, жовтий — назад. Потяг рухається, і він не встигне за ним усюди.",
                    4 to "Увечері четвертого дня він вийде. Зустрінемо його з потяга. Я буду поруч — з рушницею.",
                    4 to "Кулемет: торкнувся — один постріл. Затиснув — стволи розженуться до сотні кілометрів на годину, і тоді він почне строчити. Чотириста куль до перегріву.",
                    4 to "Чотириста куль — це десята частина його життя. Десять черг — і він ляже.",
                    3 to "Десять черг... Це реально.",
                    4 to "Якщо влучатимеш. А він швидкий.",
                    4 to "Тому готуйся як слід. День — твій. Ніч — його."
                ), false)
            }
        } else {
            g.hyaw = atan2(g.px - g.hx, g.pz - g.hz) * Game.DEG
            if (!g.dlgActive) {
                stage = 1; cyc = 0f; ckT = 0f; g.ckPending = true
                g.say("День 1. Ранок — твій")
            }
        }
    }

    private fun helperIdle() {
        g.humanOn = true; g.shovelOn = true
        g.hx = 2.6f; g.hy = 0f; g.hz = 2.0f
        g.hyaw = atan2(g.px - g.hx, g.pz - g.hz) * Game.DEG
    }

    private fun advance(dt: Float) {
        val old = cyc
        cyc += dt
        if (day >= 5 && cyc > 840f && cyc >= DAY) cyc = 840f
        if (old < 480f && cyc >= 480f) g.say("Скоро вечір")
        if (old < DAY && cyc >= DAY) onDusk()
        if (cyc >= CYCLE) { trans = 1; transT = 0f; menuKind = 0 }
    }

    private fun onDusk() {
        campMusic()
        if (day <= 3) {
            g.say("Настала ніч. Він сидить у лігві — можна поспати")
        } else {
            boardLeft = 45f
            g.startDialogue(listOf(4 to "Він вийшов! До потяга, швидко!"), false)
        }
    }

    private fun updateTrans(dt: Float) {
        transT += dt
        g.fade = min(1f, transT)
        if (transT >= 1f) {
            val t = trans
            trans = 0; transT = 0f
            if (t == 1) newDay() else if (t == 2) startBattle() else if (t == 3) endNight4()
        }
    }

    private fun newDay() {
        if (day <= 3) {
            for (i in 0..2) if (delivered[i] && !built[i]) {
                built[i] = true
                g.say("За ніч збудовано: " + ST_NAME[i])
                break
            }
        }
        day += 1; cyc = 0f
        resetNodes()
        onTrain = false; lever = 0; campMusic()
        g.dawn = 1f
        g.px = 7.0f; g.pz = 3.2f; g.py = 0f; g.yaw = 270f; g.pitch = 0f
        if (day == 4) g.startDialogue(listOf(4 to "Сьогодні ввечері він вийде. Закінчуй приготування і будь біля потяга."), false)
        else g.say("День $day")
        g.ckPending = true
    }

    // ---- рух і зіткнення ----
    private fun move(dt: Float, ldx: Float, ldy: Float) {
        g.yaw -= ldx * Settings.sens; g.pitch -= ldy * Settings.sens
        if (g.pitch > 75f) g.pitch = 75f
        if (g.pitch < -75f) g.pitch = -75f
        val mvx = g.moveX; val mvy = g.moveY
        val ml = min(1f, sqrt(mvx * mvx + mvy * mvy))
        if (ml > 0.05f) {
            val fx = sin(g.yaw / Game.DEG); val fz = cos(g.yaw / Game.DEG)
            val rx = -fz; val rz = fx
            val len = max(0.001f, sqrt(mvx * mvx + mvy * mvy))
            val dirx = (fx * mvy + rx * mvx) / len; val dirz = (fz * mvy + rz * mvx) / len
            val n = collide(g.px + dirx * SPEED * ml * dt, g.pz + dirz * SPEED * ml * dt)
            g.px = n[0]; g.pz = n[1]
            stepT += dt * ml
            if (stepT > 0.45f) { stepT = 0f; Audio.play("step", 0.5f) }
        }
        g.camYOff = sin(g.time * 9f) * 0.03f * ml
    }

    private fun nx(i: Int): Float = if (i < 36) CampData.trees[i][0] else if (i < 60) CampData.iron[i - 36][0] else CampData.stone[i - 60][0]
    private fun nz(i: Int): Float = if (i < 36) CampData.trees[i][1] else if (i < 60) CampData.iron[i - 36][1] else CampData.stone[i - 60][1]

    private fun pushCircle(p: FloatArray, cx: Float, cz: Float, r: Float) {
        val dx = p[0] - cx; val dz = p[1] - cz
        val rr = r + R
        val d2 = dx * dx + dz * dz
        if (d2 < rr * rr) {
            val d = sqrt(d2)
            if (d > 0.0001f) { p[0] = cx + dx / d * rr; p[1] = cz + dz / d * rr } else p[0] = cx + rr
        }
    }

    private fun collide(x0: Float, z0: Float): FloatArray {
        val p = floatArrayOf(x0, z0)
        val dd = sqrt(p[0] * p[0] + p[1] * p[1])
        if (dd > 58f) { p[0] = p[0] * 58f / dd; p[1] = p[1] * 58f / dd }
        for (bi in CampData.boxes.indices) {
            val b = CampData.boxes[bi]
            val sx = if (bi == 3) trainX else 0f
            val cx = max(b[0] + sx, min(p[0], b[2] + sx)); val cz = max(b[1], min(p[1], b[3]))
            val dx = p[0] - cx; val dz = p[1] - cz
            val d2 = dx * dx + dz * dz
            if (d2 < R * R) {
                if (d2 > 0.000001f) { val d = sqrt(d2); p[0] = cx + dx / d * R; p[1] = cz + dz / d * R } else p[0] = b[0] + sx - R
            }
        }
        pushCircle(p, 0f, 0f, 0.9f)
        pushCircle(p, -3.8f, -3f, 0.5f)
        for (i in 0 until NODES) {
            if (!alive[i]) continue
            pushCircle(p, nx(i), nz(i), if (i < 36) 0.45f else if (i < 60) 0.8f else 0.9f)
        }
        return p
    }

    // ---- взаємодії ----
    private fun trainDist(): Float {
        val dx = max(1f + trainX - g.px, max(0f, g.px - 23f - trainX))
        val dz = max(-21.7f - g.pz, max(0f, g.pz + 18.3f))
        return sqrt(dx * dx + dz * dz)
    }

    private fun nodeLabel(i: Int): String {
        val need = if (i < 36) 3 else if (i < 60) 4 else 3
        val h = hits[i]
        return if (i < 36) "Рубати дерево ($h/$need)" else if (i < 60) "Добути залізо ($h/$need)" else "Добути камінь ($h/$need)"
    }

    private fun interact(e: Boolean) {
        var best = 99f; var label: String? = null; var kind = 0; var idx = 0
        for (i in 0 until NODES) {
            if (!alive[i]) continue
            val d = dist(g.px, g.pz, nx(i), nz(i))
            if (d < 2.2f && d < best) { best = d; kind = 1; idx = i; label = nodeLabel(i) }
        }
        val db = dist(g.px, g.pz, -6f, 3f)
        if (db < 2.8f && db < best) { best = db; kind = 2; label = "Верстак" }
        val df = dist(g.px, g.pz, -6f, -3f)
        if (df < 2.8f && df < best) { best = df; kind = 3; label = "Кузня" }
        val dtn = trainDist()
        if (dtn < 2.6f && dtn < best) { best = dtn; kind = 4; label = "Потяг" }
        if (cyc >= DAY && day <= 3) {
            val dbed = dist(g.px, g.pz, 9f, 6f)
            if (dbed < 2.8f && dbed < best) { best = dbed; kind = 5; label = "Спати до ранку" }
        }
        if (stage == 1) {
            val dh = dist(g.px, g.pz, g.hx, g.hz)
            if (dh < 2.6f && dh < best) { best = dh; kind = 6; label = "Поговорити" }
        }
        g.prompt = label
        if (!e || label == null) return
        if (kind == 1) hit(idx)
        else if (kind == 2) menuKind = 1
        else if (kind == 3) menuKind = 2
        else if (kind == 4) menuKind = 3
        else if (kind == 5) { trans = 1; transT = 0f; menuKind = 0 }
        else if (kind == 6) { g.say(TIPS[talkIdx % TIPS.size]); talkIdx++ }
    }

    private fun hit(i: Int) {
        val need = if (i < 36) 3 else if (i < 60) 4 else 3
        hits[i]++; shake[i] = 1f
        Audio.play(if (i < 36) "chop" else "clang", 0.8f)
        if (hits[i] >= need) {
            alive[i] = false; hits[i] = 0; rsp[i] = 1.2f
            if (i < 36) { wood += 6; g.say("+6 деревини") }
            else if (i < 60) { iron += 5; g.say("+5 заліза") }
            else { stone += 5; g.say("+5 каменю") }
            Audio.play("thud", 0.5f)
        }
    }

    // ---- меню верстака, кузні, потяга ----
    private fun cost(w: Int, s: Int, ir: Int): String {
        val p = ArrayList<String>()
        if (w > 0) p.add("$w дер")
        if (ir > 0) p.add("$ir зал")
        if (s > 0) p.add("$s кам")
        return p.joinToString(" + ")
    }

    private fun canPay(w: Int, s: Int, ir: Int): Boolean = wood >= w && stone >= s && iron >= ir

    private fun pay(w: Int, s: Int, ir: Int): Boolean {
        if (!canPay(w, s, ir)) { g.say("Не вистачає матеріалів"); return false }
        wood -= w; stone -= s; iron -= ir
        return true
    }

    private fun done(text: String) { g.say(text); Audio.play("clang", 0.9f); g.ckPending = true }

    private fun menuTitle(): String = if (menuKind == 1) "ВЕРСТАК · кулемет" else if (menuKind == 2) "КУЗНЯ · броня" else if (menuKind == 3) "ПОТЯГ" else ""

    private fun row(rows: ArrayList<String>, st: ArrayList<Int>, name: String, w: Int, s: Int, ir: Int, have: Boolean) {
        if (have) { rows.add(name + " — готово"); st.add(2) }
        else { rows.add(name + " — " + cost(w, s, ir)); st.add(if (canPay(w, s, ir)) 1 else 0) }
    }

    private fun menuRows(rows: ArrayList<String>, st: ArrayList<Int>) {
        if (menuKind == 1) {
            row(rows, st, "Радіатор: пауза 5 → 3 с", 15, 0, 30, radiator)
            row(rows, st, "Мотор: розгін 1.4 → 0.9 с", 0, 25, 30, motor)
        } else if (menuKind == 2) {
            row(rows, st, "Шолом (−12% шкоди)", 8, 0, 20, helmet)
            row(rows, st, "Нагрудник (−20% шкоди)", 12, 0, 35, vest)
            row(rows, st, "Чоботи (−10% шкоди)", 8, 0, 25, boots)
        } else if (menuKind == 3) {
            for (i in 0..2) {
                if (built[i]) { rows.add(ST_NAME[i] + " — збудовано"); st.add(2) }
                else if (delivered[i]) { rows.add(ST_NAME[i] + " — готово"); st.add(2) }
                else { rows.add(ST_NAME[i] + " — " + cost(ST_W[i], ST_S[i], ST_I[i])); st.add(if (canPay(ST_W[i], ST_S[i], ST_I[i])) 1 else 0) }
            }
            rows.add("Піднятись на потяг (кабіна, важелі, фарба)"); st.add(1)
            if (day >= 4) { rows.add("Залізти за кулемет і зустріти ніч"); st.add(1) }
        }
    }

    fun menuTap(i: Int) { tapReq = i }

    private fun handleTap(i: Int) {
        if (i == 99) { menuKind = 0; return }
        if (menuKind == 1) {
            if (i == 0 && !radiator && pay(15, 0, 30)) { radiator = true; done("Радіатор встановлено") }
            if (i == 1 && !motor && pay(0, 25, 30)) { motor = true; done("Мотор розгону встановлено") }
        } else if (menuKind == 2) {
            if (i == 0 && !helmet && pay(8, 0, 20)) { helmet = true; done("Шолом викуто") }
            if (i == 1 && !vest && pay(12, 0, 35)) { vest = true; done("Нагрудник викуто") }
            if (i == 2 && !boots && pay(8, 0, 25)) { boots = true; done("Чоботи викуто") }
        } else if (menuKind == 3) {
            if (i in 0..2) {
                if (built[i]) g.say("Цей етап уже збудовано")
                else if (pay(ST_W[i], ST_S[i], ST_I[i])) {
                    delivered[i] = true; built[i] = true; buildIdx = i; buildT = 3.4f; hamT = 0f
                    menuKind = 0; g.say("Будуємо: " + ST_NAME[i]); g.ckPending = true
                }
            } else if (i == 3) { menuKind = 0; climb() }
            else if (i == 4 && day >= 4) { menuKind = 0; board() }
        }
    }

    private fun board() {
        if (trans != 0) return
        menuKind = 0; trans = 2; transT = 0f; boardLeft = -1f
        duskStart = dawnOf(cyc)
        if (cyc < DAY) { cyc = DAY; for (i in 0..2) if (delivered[i]) built[i] = true }
    }

    // ================= потяг: рух, прохід, важелі, кулемет =================
    @Transient private var stepT2 = 0f
    @Transient private var bobT = 0f

    private fun tdist(ax: Float, az: Float, bx: Float, bz: Float): Float {
        val dx = ax - bx; val dz = az - bz
        return sqrt(dx * dx + dz * dz)
    }

    private fun trainStep(dt: Float) {
        val tgt = if (lever == 1) V_FWD else if (lever == 2) -V_BACK else 0f
        val acc = if (lever == 0) 9f else 3.2f
        trainV += max(-acc * dt, min(acc * dt, tgt - trainV))
        trainX += trainV * dt
        if (trainX > TMAX) { trainX = TMAX; if (trainV > 1.5f) { Audio.play("bump", 0.9f); g.say("Кінець колії") }; trainV = 0f; lever = 0 }
        if (trainX < TMIN) { trainX = TMIN; if (trainV < -1.5f) { Audio.play("bump", 0.9f); g.say("Кінець колії") }; trainV = 0f; lever = 0 }
        val mv = abs(trainV) > 0.2f
        if (mv && !sndTrain) { Audio.loop("engine", 0.5f); Audio.loop("chug", 0.4f); sndTrain = true }
        if (!mv && sndTrain) { Audio.stopLoop("engine"); Audio.stopLoop("chug"); sndTrain = false }
        if (sndTrain) { val r = 0.7f + abs(trainV) / V_FWD * 0.9f; Audio.setRate("engine", r); Audio.setRate("chug", r) }
        if (onTrain) { g.px = TX + trainX + ox; g.pz = TZ + oz }
        val l1 = lampArr[lampArr.size - 3]; l1[0] = TX + trainX + 5.4f; l1[1] = TZ
        val l2 = lampArr[lampArr.size - 2]; l2[0] = TX + trainX - 3.0f; l2[1] = TZ
    }

    private fun look(ldx: Float, ldy: Float) {
        g.yaw -= ldx * Settings.sens; g.pitch -= ldy * Settings.sens
        if (g.pitch > 75f) g.pitch = 75f
        if (g.pitch < -75f) g.pitch = -75f
    }

    private fun trainClamp(x0: Float, z0: Float): FloatArray {
        val rp = 0.25f
        var x = max(-8.55f, min(6.15f, x0)); var z = max(-1.2f, min(1.2f, z0))
        if (abs(x - 3.65f) < 0.08f + rp && abs(z) > 0.75f - rp) x = if (ox < 3.65f) 3.65f - 0.08f - rp else 3.65f + 0.08f + rp
        val dx = x + 4.4f; val dd = sqrt(dx * dx + z * z)
        if (dd < 0.55f + rp) {
            if (dd > 0.001f) { x = -4.4f + dx / dd * (0.55f + rp); z = z / dd * (0.55f + rp) } else x = -5.2f
        }
        for (k in 0 until 6) {
            val ex = x - CANX[k]; val ez = z - CANZ[k]; val d2 = ex * ex + ez * ez; val rr = 0.27f + rp
            if (d2 < rr * rr && d2 > 0.000001f) { val d = sqrt(d2); x = CANX[k] + ex / d * rr; z = CANZ[k] + ez / d * rr }
        }
        return floatArrayOf(x, z)
    }

    private fun walkTrain(dt: Float) {
        val mvx = g.moveX; val mvy = g.moveY
        val len = sqrt(mvx * mvx + mvy * mvy)
        val ml = min(1f, len)
        if (ml > 0.05f) {
            val fx = sin(g.yaw / Game.DEG); val fz = cos(g.yaw / Game.DEG)
            val rx = -fz; val rz = fx
            val dirx = (fx * mvy + rx * mvx) / len; val dirz = (fz * mvy + rz * mvx) / len
            val sp = 3.2f * ml * dt
            val n = trainClamp(ox + dirx * sp, oz + dirz * sp)
            ox = n[0]; oz = n[1]
            stepT2 += dt * ml
            if (stepT2 > 0.42f) { stepT2 = 0f; Audio.play("step", 0.5f) }
        }
        bobT += dt * (1f + 5f * ml)
        g.camYOff = sin(bobT * 2f) * 0.03f * ml
        g.py = SEAT_Y
        g.px = TX + trainX + ox; g.pz = TZ + oz
    }

    private fun trainInteract(e: Boolean) {
        var best = 99f; var label: String? = null; var kind = 0; var idx = 0
        for (i in 0..2) {
            val d = tdist(ox, oz, LVX, LVZ[i])
            if (d < 1.0f && d < best) { best = d; kind = 1; idx = i; label = LEVER_LABEL[i] }
        }
        for (k in 0 until 6) {
            val d = tdist(ox, oz, CANX[k], CANZ[k])
            if (d < 0.95f && d < best) { best = d; kind = 2; idx = k + 1; label = "Фарба: " + PNAME[k + 1] }
        }
        if (stage == 2 && !seated) {
            val d = tdist(ox, oz, SEAT_OX, 0f)
            if (d < 1.6f && d < best) { best = d; kind = 3; label = "Сісти за кулемет" }
        }
        if (stage == 1 && ox < -7.6f) { kind = 4; label = "Зійти з потяга" }
        g.prompt = label
        if (!e || label == null) return
        when (kind) {
            1 -> pullLever(idx)
            2 -> { paint = idx; Audio.play("paint", 0.9f); g.say("Потяг перефарбовано: " + PNAME[idx]) }
            3 -> sitGun()
            4 -> dismount()
        }
    }

    private fun pullLever(i: Int) {
        val nl = if (i == 0) 1 else if (i == 2) 2 else 0
        Audio.play("lever", 0.9f)
        if (nl != 0 && abs(trainV) < 0.2f) Audio.play("horn", 0.45f)
        lever = nl
        g.say(if (nl == 1) "Вперед!" else if (nl == 2) "Назад" else "Стоп")
        if (nl == 1 && trainX >= TMAX - 0.5f) g.say("Далі колії немає")
        if (nl == 2 && trainX <= TMIN + 0.5f) g.say("Позаду колії немає")
    }

    private fun climb() {
        onTrain = true; seated = false
        ox = -8.0f; oz = 0f
        g.px = TX + trainX + ox; g.pz = TZ + oz; g.py = SEAT_Y; g.yaw = 90f; g.pitch = 0f
        g.say("Ти на потязі. Кабіна — попереду")
    }

    private fun dismount() {
        onTrain = false; seated = false
        g.px = TX + trainX - 9.9f; g.pz = TZ; g.py = 0f; g.yaw = 270f; g.pitch = 0f; g.camYOff = 0f
    }

    private fun leaveGun() {
        gunYaw = g.yaw; gunPitch = g.pitch
        seated = false; firing = false; spin = 0f; fireAcc = 0f
        stopGunSounds()
        ox = SEAT_OX + 0.9f; oz = 0.7f
        g.pitch = 0f
        g.say("Ти відійшов від кулемета")
    }

    private fun sitGun() {
        seated = true; ox = SEAT_OX; oz = 0f
        g.yaw = gunYaw; g.pitch = gunPitch
        g.say("За кулеметом")
    }

    private fun hunterStep(dt: Float) {
        if (!hunterOn) return
        g.humanOn = true; g.shovelOn = false
        g.hx = TX + trainX - 2.6f; g.hy = SEAT_Y; g.hz = TZ - 0.9f
        g.hyaw = if (monState != 0) atan2(g.mx - g.hx, g.mz - g.hz) * Game.DEG else 90f
        hT -= dt
        if (hT <= 0f && monState != 0 && bossHp > 0f) {
            hT = 0.9f + rnd.nextFloat() * 0.5f
            htr[0] = g.hx + sin(g.hyaw / Game.DEG) * 0.9f; htr[1] = g.hy + 1.35f; htr[2] = g.hz + cos(g.hyaw / Game.DEG) * 0.9f
            htr[3] = g.mx; htr[4] = 1.7f; htr[5] = g.mz; htr[6] = 0f
            bossHp = max(0f, bossHp - HUNTER_DMG)
            Audio.play("rifle", 0.35f)
        }
        hSay -= dt
        if (hSay <= 0f) {
            hSay = 16f + rnd.nextFloat() * 8f
            g.say(HUNTER_LINES[rnd.nextInt(HUNTER_LINES.size)])
        }
    }

    // ================= бій =================
    private fun startBattle() {
        stage = 2; g.phase = Phase.BATTLE
        g.scene = 7; onTrain = true; seated = true; ox = SEAT_OX; oz = 0f
        g.px = TX + trainX + ox; g.pz = TZ + oz; g.py = SEAT_Y; g.yaw = 90f; g.pitch = 0f
        gunYaw = 90f; gunPitch = 0f
        g.prompt = null; g.camLift = 0f; g.camYOff = 0f
        trainMax = if (built[0]) 100f else 50f
        trainHp = trainMax; hp = 100f; sinceHit = 0f
        heat = 0f; spin = 0f; cool = 0f; fireAcc = 0f; burst = 0f; stagger = 0f
        monState = 0; spawnT = if (duskStart > 0.5f) 12f else 3f; g.mm = MM.GONE
        cyc = max(cyc, DAY); dusk = duskStart; dawnFlee = false; dawnT = 0f
        g.dawn = max(dawnOf(cyc), dusk)
        hunterOn = true; hT = 2f; hSay = 12f; g.humanOn = true; g.shovelOn = false
        Audio.stopAll(); Audio.loop("drone", 0.25f); battleMusic()
        Audio.warm("outro")
        sndSpin = false; sndFire = false; sndTrain = false
        g.say("Затисни ВОГОНЬ: стволи розженуться — і піде черга")
        g.ckPending = true
    }

    private fun battleStep(dt: Float, ldx: Float, ldy: Float, sh: Boolean, e: Boolean) {
        if (trans != 0) { updateTrans(dt); return }
        if (g.fade > 0f) g.fade = max(0f, g.fade - dt * 0.8f)
        g.yaw -= ldx * Settings.sens; g.pitch -= ldy * Settings.sens
        if (g.pitch > 70f) g.pitch = 70f
        if (g.pitch < -60f) g.pitch = -60f
        g.camRoll *= 0.9f
        cyc += dt
        if (dusk > 0f) dusk = max(0f, dusk - dt / 22f)
        if (day >= 5 && cyc > CYCLE) cyc = CYCLE
        g.dawn = max(dawnOf(cyc), dusk)
        if (day >= 5) {
            if (cyc >= 870f && !dawnFlee) { dawnFlee = true; g.say("Світанок — а він не тікає! Добивай його!") }
        } else {
            if (cyc >= 870f && !dawnFlee) {
                dawnFlee = true; dawnT = 0f
                if (monState != 0) { monState = 3; monT = 99f; slow = 0f; Audio.play("scream", 0.6f) }
                g.say("Світанок! Він тікає в лігво")
            }
            if (dawnFlee) {
                dawnT += dt
                if (dawnT > 5.5f) { trans = 3; transT = 0f; stopGunSounds(); return }
            }
        }
        if (exitReq) { exitReq = false; if (seated) leaveGun() }
        if (seated) {
            ox = SEAT_OX; oz = 0f; g.py = SEAT_Y; g.camYOff = 0f; g.prompt = null
            g.px = TX + trainX + ox; g.pz = TZ + oz
            gunStep(dt, sh)
        } else {
            walkTrain(dt); trainInteract(e)
            heat = max(0f, heat - 60f * dt); spin = max(0f, spin - 55f * dt); firing = false
            stopGunSounds()
        }
        ckT += dt
        if (ckT > 20f) { ckT = 0f; g.ckPending = true }
        for (i in 0..5) {
            val o = i * 7
            if (trc[o + 6] > 5f) trc[o + 6] = 9f
        }
        monsterStep(dt)
        hunterStep(dt)
        sinceHit += dt
        if (sinceHit > 4f && hp < 100f) hp = min(100f, hp + 3f * dt)
        if (monState != 2 && trainHp < trainMax) trainHp = min(trainMax, trainHp + 2.0f * dt)
        updateLamp()
        if (bossHp <= 0f && !g.dead) startVictory()
    }

    private fun stopGunSounds() {
        if (sndSpin) { Audio.stopLoop("mgspin"); sndSpin = false }
        if (sndFire) { Audio.stopLoop("mgfire"); sndFire = false }
        firing = false
    }

    private fun gunStep(dt: Float, sh: Boolean) {
        val held = g.throwHeld
        val spinUp = if (motor) 100f / 0.9f else 100f / 1.4f
        var fire = false
        if (cool > 0f) {
            cool -= dt
            spin = max(0f, spin - 70f * dt)
            if (cool <= 0f) { cool = 0f; heat = 0f }
        } else {
            if (sh) shoot()
            if (held) {
                spin = min(100f, spin + spinUp * dt)
                if (spin >= 100f) {
                    fire = true
                    fireAcc += dt * RATE
                    var n = 0
                    while (fireAcc >= 1f && n < 8) {
                        fireAcc -= 1f; n++; shoot()
                        if (heat >= 400f) break
                    }
                }
            } else {
                spin = max(0f, spin - 55f * dt)
                heat = max(0f, heat - 60f * dt)
                fireAcc = 0f
            }
            if (heat >= 400f) {
                cool = if (radiator) 3f else 5f
                Audio.play("hiss", 0.9f); g.say("ПЕРЕГРІВ!")
                fire = false
            }
        }
        firing = fire
        barrelAng += spin * 9f * dt
        if (barrelAng > 3600f) barrelAng -= 3600f
        flashT = if (fire) 1f else max(0f, flashT - dt * 12f)
        val sp = spin > 4f && cool <= 0f
        if (sp && !sndSpin) { Audio.loop("mgspin", 0.5f); sndSpin = true }
        if (!sp && sndSpin) { Audio.stopLoop("mgspin"); sndSpin = false }
        if (sndSpin) Audio.setRate("mgspin", 0.5f + spin / 100f * 1.1f)
        if (fire && !sndFire) { Audio.loop("mgfire", 0.8f); sndFire = true }
        if (!fire && sndFire) { Audio.stopLoop("mgfire"); sndFire = false }
        if (sh && !fire && cool <= 0f) Audio.play("shot", 0.5f)
    }

    private fun shoot() {
        heat += 1f
        val cp = cos(g.pitch / Game.DEG)
        var fx = cp * sin(g.yaw / Game.DEG); var fy = sin(g.pitch / Game.DEG); var fz = cp * cos(g.yaw / Game.DEG)
        val sp = if (spin >= 100f) 0.016f else 0.004f
        fx += (rnd.nextFloat() - 0.5f) * sp; fy += (rnd.nextFloat() - 0.5f) * sp; fz += (rnd.nextFloat() - 0.5f) * sp
        val l = sqrt(fx * fx + fy * fy + fz * fz)
        fx /= l; fy /= l; fz /= l
        val ex = g.px; val ey = g.py + 1.6f; val ez = g.pz
        var tEnd = 70f
        if (monState != 0 && bossHp > 0f) {
            val dx = g.mx - ex; val dz = g.mz - ez
            val hh = fx * fx + fz * fz
            if (hh > 0.0001f) {
                val t = (dx * fx + dz * fz) / hh
                if (t > 0.5f && t < 110f) {
                    val hx = ex + t * fx - g.mx; val hz = ez + t * fz - g.mz
                    val yy = ey + t * fy
                    if (hx * hx + hz * hz < 0.9f && yy > 0f && yy < 3.3f) {
                        bossHp = max(0f, bossHp - DMG); burst += DMG; slow = 1f; tEnd = t
                    }
                }
            }
        }
        val o = trcI * 7
        trcI = (trcI + 1) % 6
        trc[o] = ex + fx * 1.6f; trc[o + 1] = ey - 0.3f + fy * 1.6f; trc[o + 2] = ez + fz * 1.6f
        trc[o + 3] = ex + fx * tEnd; trc[o + 4] = ey + fy * tEnd; trc[o + 5] = ez + fz * tEnd
        trc[o + 6] = 0f
    }

    private fun spawn() {
        val a = g.yaw / Game.DEG + (rnd.nextFloat() - 0.5f) * 2.4f
        g.mx = g.px + 55f * sin(a); g.mz = g.pz + 55f * cos(a)
        monState = 1; g.mm = MM.CHASE; g.monsterVisible = true; g.mBaseY = 0f
        slow = 0f; atkT = 1.0f; burst = 0f
        Audio.play("scream", 0.6f)
    }

    private fun monsterStep(dt: Float) {
        if (monState == 0) {
            spawnT -= dt
            if (spawnT <= 0f && bossHp > 0f) spawn()
            return
        }
        slow = max(0f, slow - dt * 4f)
        val dx = g.px - g.mx; val dz = g.pz - g.mz
        val d = max(0.01f, sqrt(dx * dx + dz * dz))
        val ux = dx / d; val uz = dz / d
        if (monState == 1) {
            g.mYaw = atan2(dx, dz) * Game.DEG; g.mm = MM.CHASE
            val v = 6.5f * (1f - 0.7f * slow)
            g.mx += ux * v * dt; g.mz += uz * v * dt
            if (d < 7.0f) { monState = 2; atkT = 1.0f }
        } else if (monState == 2) {
            g.mYaw = atan2(dx, dz) * Game.DEG; g.mm = MM.EARS
            if (d > 5.5f) { g.mx += ux * 2f * dt; g.mz += uz * 2f * dt }
            atkT -= dt * (1f - 0.6f * slow)
            if (atkT <= 0f) { atkT = 2.4f; strike() }
        } else if (monState == 3) {
            g.mYaw = atan2(-dx, -dz) * Game.DEG; g.mm = MM.CHASE
            g.mx -= ux * 9f * dt; g.mz -= uz * 9f * dt
            monT -= dt
            if ((monT <= 0f || d > 70f) && !dawnFlee) monState = 1
        } else if (monState == 4) {
            g.mYaw = atan2(dx, dz) * Game.DEG; g.mm = MM.STUN
            stagger -= dt
            if (stagger <= 0f) { monState = if (d < 7.0f) 2 else 1; atkT = 1.2f }
        }
        if (burst >= 10f && monState != 3 && monState != 4) {
            burst = 0f; slow = 0f
            if (day >= 5) { monState = 4; stagger = 2.5f; Audio.play("scream", 0.4f) }
            else { monState = 3; monT = 7f; Audio.play("scream", 0.5f) }
        }
        g.monsterVisible = true; g.mBaseY = 0f
    }

    private fun strike() {
        val dmgT = 12f * (if (built[2]) 0.6f else 1f)
        val dmgP = 22f * (if (built[2]) 0.8f else 1f) * (1f - armor())
        trainHp -= dmgT; hp -= dmgP; sinceHit = 0f
        g.redOverlay = 0.5f; g.flash = 0.5f
        g.camRoll = if (rnd.nextBoolean()) 7f else -7f
        Audio.play("thud", 1f); Audio.play("shock", 0.5f)
        if (trainHp <= 0f) { stopGunSounds(); g.die("Монстр розтрощив потяг"); return }
        if (hp <= 0f) { stopGunSounds(); g.die("Монстр дістав тебе") }
    }

    private fun updateLamp() {
        val l = lampArr[lampArr.size - 1]
        if (built[1] && monState != 0) {
            l[0] = g.mx + (g.px - g.mx) * 0.25f; l[1] = g.mz + (g.pz - g.mz) * 0.25f
        } else { l[0] = 0f; l[1] = 5000f }
    }

    private fun endNight4() {
        stage = 1; g.phase = Phase.CAMP
        day = 5; cyc = 0f; ckT = 0f
        monState = 0; g.mm = MM.GONE; g.monsterVisible = false
        bossHp = min(BOSS_MAX, bossHp + REGEN)
        resetNodes()
        lampArr[lampArr.size - 1][1] = 5000f
        g.dawn = 1f
        trainX = 0f; trainV = 0f; lever = 0; onTrain = false; seated = false; hunterOn = false
        dawnFlee = false; dusk = 0f; stagger = 0f; sndTrain = false; htr[6] = 9f
        g.px = 3.5f; g.pz = -17f; g.py = 0f; g.yaw = 180f; g.pitch = 0f; g.camRoll = 0f; g.camYOff = 0f
        g.humanOn = true
        trainHp = trainMax; hp = 100f; heat = 0f; spin = 0f; cool = 0f
        Audio.stopAll(); Audio.loop("wind", 0.35f); campMusic()
        g.startDialogue(listOf(
            4 to "Він відступив до лігва. Лагодь броню, допиляй потяг — наступна ніч остання.",
            4 to "Він трохи відновився, але ти відібрав у нього чимало."
        ), false)
        g.ckPending = true
    }

    // ================= фінал =================
    private fun startVictory() {
        stage = 3; g.phase = Phase.FINALE; g.cut = true
        finT = 0f; finStep = 0; monState = 0
        g.mm = MM.FALLEN; g.monsterVisible = true
        stopGunSounds()
        Audio.stopAll(); sndTrain = false; hunterOn = false; g.humanOn = false; seated = false; onTrain = false
        Audio.play("scream", 1f)
        g.flash = 1f; g.prompt = null
        g.say("ТИ ПЕРЕМІГ")
    }

    private fun victoryStep(dt: Float) {
        g.prompt = null
        g.camRoll *= 0.9f
        if (finStep == 0) {
            finT += dt
            if (finT > 2.5f) g.fade = min(1f, (finT - 2.5f) / 1.0f)
            if (finT > 3.6f) {
                val a = atan2(g.mx - g.px, g.mz - g.pz)
                g.px = g.mx - 6f * sin(a); g.pz = g.mz - 6f * cos(a); g.py = 0f
                g.yaw = a * Game.DEG; g.pitch = 4f; g.camLift = -1.2f
                finStep = 1; finT = 0f
            }
        } else if (finStep == 1) {
            finT += dt
            g.dawn = 0f
            if (finT < 1.5f) g.fade = max(0f, 1f - finT / 1.5f)
            g.camLift = -1.2f * max(0f, 1f - max(0f, finT - 1f) / 3f)
            if (finT > 9f) g.fade = min(1f, (finT - 9f) / 4f)
            if (finT > 10f && !musicOn) { Audio.loop("outro", 0.9f); musicOn = true }
            if (finT > 13f) {
                g.scene = 8; g.mm = MM.GONE; g.monsterVisible = false; g.humanOn = false
                g.px = 1.8f; g.pz = 2f; g.py = 0f; g.yaw = 0f; g.pitch = 0f; g.camLift = 0f; g.dawn = 1f
                finStep = 2; rt = 0f; g.fade = 1f
            }
        } else if (finStep == 2) {
            rt += dt
            g.fade = max(0f, 1f - rt / 2.5f)
            g.pz = 2f + rt * 1.5f; g.px = 1.8f + sin(rt * 0.3f) * 0.5f
            g.yaw = sin(rt * 0.35f) * 7f; g.pitch = sin(rt * 0.5f) * 2f
            g.camYOff = sin(rt * 7.5f) * 0.035f
            if (rt > 52f) {
                finStep = 3; gt = 0f; Audio.stopAll(); musicOn = false
                g.fade = 0f; g.camYOff = 0f
            }
        } else {
            gt += dt
            if (gt < 1.5f) g.pitch = min(50f, gt * 35f)
            if (gt >= 1.2f && !ymOn) { ymOn = true; Audio.play("scream", 0.9f) }
            if (ymOn) {
                val k = min(1f, (gt - 1.2f) / 1.4f)
                if (gt < 2.6f) {
                    ymX = g.px; ymY = 11f - 8f * k; ymZ = g.pz + 3.5f - 2.0f * k
                } else {
                    ymX = g.px; ymY = g.py + 1.6f - 2.2f; ymZ = g.pz + 1.1f
                }
                ymYaw = 180f
            }
            if (gt >= 2.6f && gt < 6.4f) {
                g.py = (gt - 2.6f) * 2.4f
                g.camRoll = sin(gt * 31f) * 9f
                g.yaw = sin(gt * 17f) * 12f
                g.pitch = 40f + sin(gt * 23f) * 8f
                if (((gt * 10f).toInt() % 3) == 0) g.flash = 0.35f
                if (!grabSnd) { grabSnd = true; Audio.play("shock", 1f) }
            }
            if (gt >= 6.0f) g.fade = min(1f, (gt - 6.0f) / 0.6f)
            if (gt >= 6.9f) {
                stage = 4; titleT = 0f; ymOn = false
                g.fade = 1f; g.camRoll = 0f; g.py = 0f
                Audio.play("end", 1f)
            }
        }
    }

    private fun titleStep(dt: Float) {
        titleT += dt; g.fade = 1f; g.prompt = null
        title = "Instruction: Don't Blink"
        if (titleT > 5.5f) { stage = 5; credT = 0f; title = ""; credOn = true; Audio.loop("outro", 0.9f); musicOn = true }
    }

    private fun creditsStep(dt: Float) {
        credT += dt; g.fade = 1f; credOn = true; g.prompt = null
        if (credT > Credits.lines.size + 13f) {
            credOn = false
            Save.clear()
            Audio.stopAll()
            g.endMsg = "Далі буде..."
            g.cut = false
            g.phase = Phase.ENDED; g.endT = 1.5f
        }
    }

    // ================= інтерфейс =================
    fun hud(): CampHud? {
        if (g.phase != Phase.CAMP && g.phase != Phase.BATTLE && g.phase != Phase.FINALE) return null
        val night = cyc >= DAY
        val left = if (night) CYCLE - cyc else DAY - cyc
        val inf = night && day >= 5
        val rows = ArrayList<String>(); val st = ArrayList<Int>()
        if (menuKind != 0) menuRows(rows, st)
        var ang = 999f; var md = 0f
        if (stage == 2 && monState != 0) {
            var dd = atan2(g.mx - g.px, g.mz - g.pz) * Game.DEG - g.yaw
            while (dd > 180f) dd -= 360f
            while (dd < -180f) dd += 360f
            ang = dd; md = tdist(g.px, g.pz, g.mx, g.mz)
        }
        return CampHud(day, night, left, inf, wood, stone, iron, stage, bossHp, heat, spin, cool, trainHp, trainMax, hp, boardLeft,
            menuKind, menuTitle(), rows, st, title, credOn, credT, seated, onTrain, ang, md, lever, trainV, BOSS_MAX)
    }
}
