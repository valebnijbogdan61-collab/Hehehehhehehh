# STATE.md — IDB "Instruction: Don't Blink" (версія 15.0.1) — повний стан проєкту для нового чату

> Новий чат: завантаж цей файл і напиши «Прочитай STATE.md. Це наш проєкт IDB, продовжуємо». Для змін моделей потрібен ще `InstructionDontBlink.zip`.
> Користувач: **Богдан**, звертатись на «ти», українською, без дитсадкового тону, смайлики можна. Береже ліміт: відповіді короткі, усі правки одним архівом.

## 1. Що це
Android 3D-хорор від першої особи, **тільки горизонтально** (landscape, один бік). Kotlin + OpenGL ES 3.0, без бібліотек, пакет `com.bohdan.horror`, minSdk 24, compileSdk 34, AGP 8.5.2, Kotlin 1.9.24, Gradle 8.7, Java 17. Назва в меню «Instruction: Don't Blink», застосунок/APK «IDB» (іконка — свисток). Збірка тільки через **GitHub Actions** (`.github/workflows/build.yml` у розділі 9; крок setup-android НЕ потрібен; є цикл з 3 повторів через 429 Maven). Claude НЕ може скомпілювати Android-код: перевіряє користувач (Actions → Artifacts → IDB.apk, стару гру видаляти). Помилки: кінець логу «Build debug APK» або чорне вікно краш-логу в грі.

## 2. ЖОРСТКІ ПРАВИЛА
1. Горизонталь. 2. Джойстик: вгору = вперед. 3. Сенсорні кнопки замість клавіш (пробіл → кнопка/тап «ДАЛІ»). 4. Без HTML-версії (iPhone-веб — лише як ідея на потім). 5. Моделі «красиві, деталізовані»; предмети показувати через SketchUp (Trimble конектор у чаті): SketchUp не віддає GLB, тому кожна модель = Python spec-функція (`tools/*_spec.py`), яку вставляють і в SketchUp, і в генератор GLB (`glbkit.py`). 6. Монстр = модель користувача `skinny_monster_2_1.glb` (спрощена до `monster.glb`), не міняти. 7. Кінцівки зі 102 немає (поліції/свистка/машини видалено); лише 911. 8. Берегти ліміт. 9. Результат = `InstructionDontBlink.zip` + список файлів для заміни на GitHub (`assets/*.glb` нові файли обов'язково, інакше краш на старті).
10. Версії: 1.2.8 = етапи 9-10; **1.3.0 = табір, потяг, бій, фінал, титри, чекпоінти (написано, ще не запускалось)**; далі — оптимізація/полірування до версії **15.7.2** перед другою главою. Не називати кожну версію «1.0».

## 3. Архітектура (`app/src/main/java/com/bohdan/horror/`)
`MainActivity` (вікно, краш-логер, вибір мода, Back=меню), `GameRenderer` (GLES3 шейдер: `uBoost`, `uTint`, ліхтарик, 4 лампи, `dawn` світанок; `GameHolder` — спільний стан; малює сцени/предмети), `Game` (уся логіка ~2000 рядків), `HudView` (Canvas-UI: джойстик, кнопки E/F-телефон/дія, меню, діалог, ПІН-панель, головоломки; читає ТІЛЬКИ `HudState`-знімок), `HudState`, `GlbModel` (власний .glb-лоадер, вузли з `ax/ay/az/px/py/pz/visible`), `Audio` (усі звуки синтезуються), `Settings` (Settings/Tweak/Mod), дані: `Colliders`, `ChaseData`, `LabData`, `Lab2Data`. Потоки: рендер-потік викликає `Game.update(dt)`; UI пише в Game лише volatile-поля/спец. методи (`pressE/pressF/pressShoot/pressNext/pinKey/pzTap/phoneKey/addLook`). `timeScale` — уповільнення часу.
Система: фаза `Phase` (STREET, ROOM, KEY, OUTSIDE, ENDED, CUT, STAIRS, DOORHIT, STREET2, CHASE2, LAB, APT5, LAB2, BIKE, ARENA, TOWER, BTN), сцена `scene` (0 світ/вулиця, 1 під'їзд, 2 лабораторія-1, 3 лабораторія-2, 4 арена, 5 кімната кнопок, 6 дах), катсцени `Phase.CUT` + `cutStep`/`cutSub`/`cutT`, `lookAtPoint`, діалоги `startDialogue(list(спікер to текст), auto)` (спікери: 1 Синій, 2 Мутант, 3 Ти, 4 Людина; портрети в assets).
Нове в 1.3.0: `Phase` CAMP, BATTLE, FINALE; scene 7 (табір: `camp.glb` + `train.glb` + `minigun.glb`), scene 8 (дорога фіналу: `road.glb`). Файли: `Camp.kt` (вся логіка глави), `Save.kt` (чекпоінти), `CampData.kt` (генерується `tools/camp_build.py`).
Вікно «поточної дії» (кнопка внизу праворуч): `actionLabelNow()`.

## 4. Сюжет і стан реалізації (усе нижче в коді; етапи 1-10 і глава-табір + 15.0.1 написані)
1 під'їзд→двері→синій монстр, шокер. 2 стрибок/удар ногою, квартира «За мною!», гонитва по вулиці праворуч (турбо). 3 лабораторія: котушки Тесла (3 с на червону кнопку), шприц, монстр розлітається. 4 шматки збираються в мутанта (`mutant.glb`, шипи spk1-3). 5 шокер не діє, стрибок через голову, обвал, бійка, 3 моргання, квартира, оживлення синього шокером, діалог, мутант вибиває двері, чорний екран. 6 мутант несе, бочка кислоти, синій рятує, діалог, двері з кодом 7812 (синій набирає, гравець має запам'ятати), засідка (синій гине), погоня ~400 м. 7 кімната-комп'ютер: пароль 7812 (необмежено), динаміт, прохід між ногами мутанта, він стає звичайним монстром, велосипед, таймер вибуху 26 с (доїхати далі ~127 м), вибух. 8 пульт із кишені → другий вибух, монстр на чотирьох б'є в невидиму стіну, обидва «зависають», стеля зникає, арена: 4 статуї + куб. 9 під'їзд (башта `tower.glb`, поверхи 3 м): 5-й поверх (індекс 4) 3 двері, випадкові: «лежить сусід мертвий» або портал; портал → кімната 10 кнопок: 1 правильна, кожна хибна зсуває стіни на 1.1 м (ширина 12 м; смерть при <1 м); повернення: нові сходи виростають, 6-й поверх 3 двері з **3 головоломками**: (1) повтори послідовність 5 кольорів, (2) торкайся 8 чисел за зростанням, (3) знайди 6 пар карток. 10 після 3-х головоломок монстр повертається, погоня вгору вежею (поверхи формуються перед гравцем, до 23), дах (музика, монстр іде, ми задкуємо), стрибок у slo-mo, падіння зі 100-поверхівки (`highrise.glb`, `dawn` світанок), людина з диваном (`human.glb`, `sofa.glb`), монстр зі зламаною ногою хапає за горло, людина б'є лопатою, «Ти в порядку?», гучний звук, чорний екран «Чекайте оновлення».
Правило арени (етап 8): статуї 1-4, plates на z=9. locked(1)=pressed(2)&&!pressed(3); locked(4)=pressed(3)&&!pressed(1); перша статуя відсувається назад при підході до 4-ї, якщо куб не лежить біля її плити; усі 4 pressed = перемога.
Меню: Грати/Продовжити/Нова гра, Налаштування (чутливість, гучність), Імпортувати мод (zip: моделі, menu_bg.jpg, mod.json з числами Tweak), Вийти; пауза «II».

## 5. Файли assets (двійкові, лише в zip)
monster, melon, world, stairs, taser, chase, lab, lab2, syringe, bolt, gibs, mutant, gun, bike, arena, cube, remote, tower, buttons, roof, highrise, human, sofa (.glb); menu_bg.jpg; portrait_blue/mutant/player/person.png; іконки mipmap-*. Генератори: `tools/*.py` (monster.py потребує оригінал користувача).
Нові в 1.3.0: camp, train, minigun, road (.glb).

- (15.0.1) `train.glb` (+ `trainpaint.glb` — фарбовані частини; кабіна, прохід, важелі lvG/lvR/lvY, банки cans), `car.glb` (машина мисливця, tools/car_spec.py), `roadtiles.glb` (плитки дороги A*/B*/C*/D/E/F*, yl, gate), `human.glb` з вузлом rifle, `music/*.ogg` (9 треків; tools/music_build.py). Генератори: tools/train_build.py, car_build.py, tiles_build.py, human_build.py, music_build.py.
- (15.0.1) Новий файл коду: `Drive.kt` (поїздка 10 км, Phase.DRIVE, scene 9).

## 6. Відомі ризики (НЕ перевірено запуском)
Етапи 6-10 і весь код 1.3.0 написані БЕЗ запуску й без компіляції. Раніше перші збірки давали 1-2 помилки. Місця ризику 1.3.0: `Save.kt` (рефлексія по полях `Game`/`Camp`, ігнорує вхідні поля керування), `Camp.kt`, нові рядки в `GameRenderer`/`HudView`, звук `outro` (16 с у AudioTrack MODE_STATIC), розстановка в `CampData`. Якщо збірка впаде — кинути кінець логу «Build debug APK».

## 7. Як працювати
Прочитати код (розділ 10), правити файли, перевіряти баланс дужок і імена, збирати zip, давати список файлів. Нові моделі: spec → `glbkit` → за бажанням SketchUp. Не чіпати без прохання: горизонталь, джойстик, назви, монстра.

## 8. Версія 15.0.1 — ЗРОБЛЕНО (НЕ компілювалось і не запускалось — перевірити збіркою на GitHub)
- Версія: versionName 15.0.1 / versionCode 150001, у меню «IDB 15.0.1», `noCompress` для ogg.
- Бій: монстр має 100 HP (`BOSS_MAX`), 400 куль = 10% (`DMG = 10/400`), `REGEN = 5`; кожні 10% — відступ (ніч 4) або оглушення на 2,5 с (ніч 5, `monState 4`). Ніч 4 на світанку (870 с): монстр тікає 5,5 с, потім затемнення і день 5. Ніч 5: світанок настає, але монстр не тікає, бій до перемоги.
- Посадка вдень: темніє плавно (`dusk`, 22 с), монстр з'являється через 12 с і найчастіше — перед гравцем; на екрані стрілка «МОНСТР N м» збоку (HUD `monAng`), монстр світліший (`uBoost 0.45`).
- Потяг їздить (`Camp.trainX/trainV/lever`, колія TMIN..TMAX): ходити по потягу вільно (`onTrain`, `walkTrain`, `trainClamp`); у кабіні важелі: зелений (посередині) вперед, червоний (праворуч) стоп, жовтий (ліворуч) назад; 6 банок фарби → `paint` (trainpaint.glb × `PCOL`). Прохід між вагоном і кабіною (|z|<0.75 на x=3.65 локально).
- Кругла кнопка зі стрілкою назад (HUD, `exitReq`) — вийти з кулемета; кулемет стоїть на постаменті; «Сісти за кулемет» — E поряд.
- Мисливець заходить на потяг (`hunterOn`, `hunterStep`): рушниця (вузол rifle), 0.2 HP за постріл ~1/с, підбадьорливі репліки, +2 HP/с ремонт потяга.
- Ресурси відроджуються через 1.2 с (`rsp`). Потяг будується одразу після оплати з звуком молотка 3.4 с (`buildT`, звук `hammer`).
- Падіння (Game.kt `cutFall`): камера дивиться вниз (pitch<0), мисливець відчиняє двері, дивиться вгору (`hlook`), витягує диван (`sofaYaw`); 5 с лежимо на дивані, встаємо, стрибок, розворот; монстр хапає за горло до стіни (мисливця не видно); гучний `shovelhit`, монстр падає; діалог «Ходімо за мною, мені для вас новина»; `cutCarWalk` (cutStep 27) — ідемо за ним до машини без телепорту → `drive.begin()`.
- Поїздка (`Drive.kt`): Phase.DRIVE, scene 9; 10 км, max 11 м/с (39.6 км/год) ⇒ ≥15 хв; кнопки ◀ ▶ ГАЗ СТОП АВТО; жовта лінія маршруту (`yl`), дорога плитками (ліс/поле/будинки/міст/тунель/ґрунтівка), 19 реплік мисливця за відстанню, радіо-плейлист із 3 треків; наприкінці правий поворот на ґрунтівку (θ→-90° на 9000–9160 м) і ворота табору; прибуття → `camp.begin(true)`: виходимо з машини, розвертаємось на 180°, машина стоїть біля входу в табір.
- Звуки: нові ефекти в Audio.kt (hammer, lever, paint, engine, chug, horn, caridle, door, bump, shovelhit, rifle, click), глибші shot/thud/chop/clang/mgfire/scream; музика — OGG-плейлисти через MediaPlayer (`Audio.playlist`): m_camp_day1/2, m_camp_night, m_battle1/2, m_final, m_drive1/2/3. Музика згенерована власним синтезом (tools/music_build.py), НЕ завантажена з GitHub.
- Машина в SketchUp: tools/car_spec.py (`sketchup_items()`), GLB — tools/car_build.py.
- РИЗИКИ 15.0.1: не компілювалось; Save-checkpoint старої версії може не підійти; висота/позиції салону машини і кабіни підбирались на око; плитки дороги на поворотах стикуються з легкими щілинами; Drive не має зіткнень з перешкодами.

## 9. Workflow (.github/workflows/build.yml) і Gradle
Файл повністю в розділі 10 (build.yml, settings/build.gradle.kts, AndroidManifest). versionName "1.3.0", versionCode 130.



## 10. ПОВНИЙ ВИХІДНИЙ КОД

### FILE: .github/workflows/build.yml
```yaml
name: Build APK
on:
  push:
    branches: [ main, master ]
  workflow_dispatch:
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: 17
      - uses: gradle/actions/setup-gradle@v3
        with:
          gradle-version: 8.7
      - name: Build debug APK
        run: |
          for i in 1 2 3; do
            gradle :app:assembleDebug --no-daemon && break
            if [ "$i" = "3" ]; then exit 1; fi
            echo "Спроба $i не вдалась, чекаємо 60 с"
            sleep 60
          done
      - name: Rename APK to IDB
        run: cp app/build/outputs/apk/debug/app-debug.apk IDB.apk
      - uses: actions/upload-artifact@v4
        with:
          name: IDB
          path: IDB.apk
```

### FILE: README.md
```markdown
# Instruction: Don't Blink (Android, 3D, горизонтально)

Мобільна 3D-гра: двір → квартира → монстр → кавун → ключ → 102 → свисток → поліція → "Wait, Chapter 2".

## Керування (екран горизонтальний)
- Джойстик зліва: вгору = вперед, вниз = назад.
- Свайп по правій частині екрана: огляд.
- **E** (з'являється поруч з предметами): зайти, холодильник, кавун, шафки, ключ, двері.
- **КИНУТИ** (затиснути, коли в руках кавун): кружечок зелений → жовтий → червоний. Відпустити на червоному = влучив. Тримати довше = кавун вибухає.
- **F**: телефон (після виходу з квартири), набрати 102.
- **C**: свисток (3 рази з паузами, коли монстр женеться).

## Збірка APK на GitHub
1. Створи репозиторій і запуш цей проєкт (усі файли в корені).
2. Вкладка **Actions** → "Build APK" → Run workflow (або просто пуш у main).
3. Коли збірка зелена, відкрий запуск і завантаж **Artifacts → IDB (файл IDB.apk)**.

## Моделі
Лежать у `app/src/main/assets/*.glb`. Скрипти, якими вони згенеровані, у `tools/` (`models.py`, `glbkit.py`, `monster.py`).
Монстр: твій `skinny_monster_2_1.glb`, спрощений з ~720 тис. до ~110 тис. трикутників (3,7 МБ).


## Версія 1.3.0 — табір, потяг, бій, фінал
- Після етапу 10: розмова з людиною, табір (дні по 10 хв, ночі по 5 хв, 5 днів і 5 ночей), збирання ресурсів, верстак, кузня, будівництво потяга.
- Нічний бій з кулеметом (тап = постріл, утримання = розгін до 100 км/год, 400 куль до перегріву = 5% здоров'я монстра з 500%).
- Фінал, титри, чекпоінти й «Продовжити» (файл `checkpoint.json` у внутрішній пам'яті додатка).
- Нові моделі генерує `tools/camp_build.py` (camp, train, minigun, road).
```

### FILE: README_MODS.md
```markdown
# Моди для Instruction: Don't Blink (IDB)

У головному меню натисни **Імпортувати мод** і вибери `.zip`. Усередині можуть лежати (усі файли необов'язкові):

| Файл | Що міняє |
|---|---|
| `monster.glb` | модель монстра (Y угору, обличчям до +Z, ~2.3 м заввишки, початок координат біля ніг) |
| `melon.glb` | кавун |
| `world.glb` | вулиця й квартира (вузли `door`, `fridgedoor`, `cab1`..`cab4`, `keyobj` мають зберегти імена) |
| `policecar.glb` | поліцейська машина (вузли `bar`, `barR`, `barB`, `trunk`) |
| `gun.glb` | пістолет (дулом уздовж +Z, Y угору, ~20 см) |
| `officer.glb` | поліцейський (вузли `hips`, `armL`, `armR`, `legL`, `legR`) |
| `menu_bg.jpg` | фон головного меню |
| `mod.json` | назва мода й числа, див. нижче |

Приклад `mod.json`:
```json
{
  "name": "Швидкий монстр",
  "watchSpeed": 0.8,
  "chaseSpeed": 1.6,
  "rushSpeed": 2.2,
  "keyTime": 45,
  "walkSpeed": 2.6,
  "limpSpeed": 1.5,
  "melons": 5
}
```
Кнопка **Вимкнути мод** у меню повертає оригінальну гру. Якщо мод зламаний, гра сама його вимкне.
```

### FILE: app/build.gradle.kts
```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.bohdan.horror"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.bohdan.horror"
        minSdk = 24
        targetSdk = 34
        versionCode = 150001
        versionName = "15.0.1"
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    androidResources { noCompress += listOf("glb", "ogg") }
}
```

### FILE: app/src/main/AndroidManifest.xml
```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-feature android:glEsVersion="0x00030000" android:required="true" />
    <application
        android:label="IDB"
        android:icon="@mipmap/ic_launcher"
        android:allowBackup="false"
        android:theme="@android:style/Theme.NoTitleBar.Fullscreen">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:screenOrientation="landscape"
            android:configChanges="orientation|screenSize|keyboardHidden|screenLayout|smallestScreenSize"
            android:launchMode="singleTask">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

### FILE: app/src/main/java/com/bohdan/horror/Audio.kt
```kotlin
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
```

### FILE: app/src/main/java/com/bohdan/horror/Camp.kt
```kotlin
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
```

### FILE: app/src/main/java/com/bohdan/horror/CampData.kt
```kotlin
package com.bohdan.horror

// Згенеровано tools/camp_build.py: розстановка табору (x, z)
object CampData {
    val trees = arrayOf(
        floatArrayOf(14.88f, 25.14f),
        floatArrayOf(39.67f, 21.14f),
        floatArrayOf(14.41f, 21.11f),
        floatArrayOf(31.94f, 11.35f),
        floatArrayOf(16.62f, 39.48f),
        floatArrayOf(38.41f, 16.57f),
        floatArrayOf(29.07f, 23.64f),
        floatArrayOf(16.07f, 12.49f),
        floatArrayOf(43.69f, 27.93f),
        floatArrayOf(38.47f, 25.25f),
        floatArrayOf(27.06f, 42.52f),
        floatArrayOf(47.10f, 26.28f),
        floatArrayOf(14.42f, 36.42f),
        floatArrayOf(29.36f, 9.48f),
        floatArrayOf(39.17f, 9.42f),
        floatArrayOf(32.35f, 28.17f),
        floatArrayOf(42.10f, 10.67f),
        floatArrayOf(36.46f, 29.55f),
        floatArrayOf(20.56f, 17.98f),
        floatArrayOf(18.93f, 45.06f),
        floatArrayOf(28.32f, 38.23f),
        floatArrayOf(31.02f, 40.12f),
        floatArrayOf(40.22f, 29.77f),
        floatArrayOf(21.54f, 39.74f),
        floatArrayOf(52.01f, 12.20f),
        floatArrayOf(48.78f, 14.89f),
        floatArrayOf(27.45f, 31.00f),
        floatArrayOf(26.69f, 25.56f),
        floatArrayOf(28.98f, 27.30f),
        floatArrayOf(32.46f, 18.64f),
        floatArrayOf(17.49f, 17.86f),
        floatArrayOf(25.57f, 36.55f),
        floatArrayOf(22.01f, 33.66f),
        floatArrayOf(18.37f, 10.23f),
        floatArrayOf(38.03f, 37.45f),
        floatArrayOf(14.19f, 49.83f)
    )
    val iron = arrayOf(
        floatArrayOf(-34.70f, -33.47f),
        floatArrayOf(-16.62f, -37.98f),
        floatArrayOf(-22.48f, -44.38f),
        floatArrayOf(-25.78f, -32.63f),
        floatArrayOf(-29.94f, -37.80f),
        floatArrayOf(-33.40f, -27.64f),
        floatArrayOf(-28.46f, -30.95f),
        floatArrayOf(-16.63f, -48.45f),
        floatArrayOf(-18.32f, -44.42f),
        floatArrayOf(-36.11f, -38.12f),
        floatArrayOf(-31.82f, -30.45f),
        floatArrayOf(-21.18f, -32.11f),
        floatArrayOf(-20.54f, -47.42f),
        floatArrayOf(-27.14f, -26.00f),
        floatArrayOf(-29.26f, -41.87f),
        floatArrayOf(-23.30f, -39.48f),
        floatArrayOf(-41.95f, -30.65f),
        floatArrayOf(-21.48f, -35.13f),
        floatArrayOf(-36.49f, -29.74f),
        floatArrayOf(-17.83f, -31.36f),
        floatArrayOf(-37.54f, -34.76f),
        floatArrayOf(-16.01f, -33.82f),
        floatArrayOf(-46.25f, -27.21f),
        floatArrayOf(-20.09f, -40.68f)
    )
    val stone = arrayOf(
        floatArrayOf(33.88f, -31.67f),
        floatArrayOf(29.86f, -36.41f),
        floatArrayOf(28.10f, -45.90f),
        floatArrayOf(36.62f, -38.45f),
        floatArrayOf(41.80f, -31.28f),
        floatArrayOf(36.21f, -28.97f),
        floatArrayOf(34.08f, -41.09f),
        floatArrayOf(36.06f, -34.08f),
        floatArrayOf(28.35f, -41.59f),
        floatArrayOf(30.27f, -29.28f),
        floatArrayOf(38.46f, -31.71f),
        floatArrayOf(44.19f, -28.29f),
        floatArrayOf(40.92f, -34.27f),
        floatArrayOf(31.65f, -38.87f),
        floatArrayOf(39.33f, -28.35f),
        floatArrayOf(28.92f, -32.11f)
    )
    val lamps = arrayOf(
        floatArrayOf(0.00f, 0.00f),
        floatArrayOf(-6.00f, -3.00f),
        floatArrayOf(-6.00f, 3.00f),
        floatArrayOf(9.00f, 6.00f),
        floatArrayOf(6.00f, -17.00f),
        floatArrayOf(18.00f, -17.00f),
        floatArrayOf(-14.00f, 12.00f),
        floatArrayOf(-30.00f, 28.00f),
        floatArrayOf(-44.00f, 40.00f)
    )
    val boxes = arrayOf(
        floatArrayOf(-7.20f, 2.30f, -4.80f, 3.70f),
        floatArrayOf(-7.10f, -3.80f, -4.90f, -2.20f),
        floatArrayOf(7.40f, 4.60f, 10.60f, 7.40f),
        floatArrayOf(1.00f, -21.70f, 23.00f, -18.30f)
    )
}
```

### FILE: app/src/main/java/com/bohdan/horror/ChaseData.kt
```kotlin
package com.bohdan.horror

object ChaseData {
    const val LAB_DOOR_X = 232f
    val fences = floatArrayOf(70f, 115f, 170f, 215f)
    val solids = arrayOf(
        floatArrayOf(84.0f, -12.5f, 88.0f, -5.5f),
        floatArrayOf(186.0f, -13.0f, 190.0f, -6.0f),
        floatArrayOf(126.0f, -4.5f, 130.0f, -0.4f),
        floatArrayOf(200.0f, -4.5f, 204.0f, -0.4f),
        floatArrayOf(144.0f, -10.5f, 148.5f, -8.3f),
        floatArrayOf(232.0f, -17.0f, 262.0f, -1.0f)
    )
    val lanes = arrayOf(
        floatArrayOf(78.0f, 94.0f, -3.0f),
        floatArrayOf(120.0f, 136.0f, -9.0f),
        floatArrayOf(140.0f, 153.0f, -4.0f),
        floatArrayOf(180.0f, 196.0f, -3.0f),
        floatArrayOf(196.0f, 212.0f, -9.0f)
    )
}
```

### FILE: app/src/main/java/com/bohdan/horror/Colliders.kt
```kotlin
package com.bohdan.horror

object Colliders {
    val boxes = arrayOf(
        floatArrayOf(-4.20f, -0.30f, -4.00f, 6.20f),
        floatArrayOf(4.00f, -0.30f, 4.20f, 6.20f),
        floatArrayOf(-4.20f, 6.00f, 4.20f, 6.20f),
        floatArrayOf(-10.00f, -0.30f, -0.45f, 0.00f),
        floatArrayOf(0.45f, -0.30f, 10.00f, 0.00f),
        floatArrayOf(-38.00f, 0.00f, -10.00f, 22.00f),
        floatArrayOf(10.00f, 0.00f, 38.00f, 22.00f),
        floatArrayOf(-10.00f, 0.00f, -4.20f, 22.00f),
        floatArrayOf(4.20f, 0.00f, 10.00f, 22.00f),
        floatArrayOf(-3.60f, 5.35f, -0.90f, 6.00f),
        floatArrayOf(0.40f, 5.20f, 1.20f, 5.95f),
        floatArrayOf(0.85f, 1.95f, 2.35f, 2.85f),
        floatArrayOf(1.02f, 2.97f, 1.48f, 3.43f),
        floatArrayOf(1.72f, 2.97f, 2.18f, 3.43f),
        floatArrayOf(1.02f, 1.37f, 1.48f, 1.83f),
        floatArrayOf(1.72f, 1.37f, 2.18f, 1.83f),
        floatArrayOf(-4.00f, 1.30f, -3.00f, 3.50f),
        floatArrayOf(3.55f, 1.00f, 4.00f, 2.60f)
    )
}
```

### FILE: app/src/main/java/com/bohdan/horror/Drive.kt
```kotlin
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
```

### FILE: app/src/main/java/com/bohdan/horror/Game.kt
```kotlin
package com.bohdan.horror

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class Phase { STREET, ROOM, KEY, OUTSIDE, ENDED, CUT, STAIRS, DOORHIT, STREET2, CHASE2, LAB, APT5, LAB2, BIKE, ARENA, TOWER, BTN, CAMP, BATTLE, FINALE, DRIVE }
enum class MM { WATCH, HIT, CHASE, EARS, KNEEL, FALLEN, RUSH, DRAGGED, GONE, STAIRRUN, STUN, TURBO, CRAWL }

class Game {
    companion object {
        const val PI = 3.14159265f
        const val MAX_CHARGE_SEC = 2.4f
        const val GIBN = 40
        const val DEG = 57.29578f
        val CAB_TEXT = arrayOf("Порожньо...", "Старі тарілки. Ключів нема", "Крупа й сіль. Нічого", "Каструлі. Ключа тут нема")
    }

    // ---- player ----
    var px = 0f; var pz = -6f; var yaw = 0f; var pitch = 0f
    var camRoll = 0f; var camYOff = 0f
    var limp = false; var grabs = 0
    var phase = Phase.STREET
    val camp = Camp(this)
    val drive = Drive(this)
    @Volatile var ckPending = false
    fun ck() { ckPending = true }

    // ---- input (written by UI thread) ----
    @Volatile var moveX = 0f
    @Volatile var moveY = 0f
    @Volatile var throwHeld = false
    @Volatile var wantRestart = false
    private var lookDx = 0f; private var lookDy = 0f
    @Volatile private var ePressed = false
    @Volatile private var fPressed = false
    @Volatile private var pendingKey: Char = ' '
    fun addLook(dx: Float, dy: Float) { synchronized(this) { lookDx += dx; lookDy += dy } }
    fun pressE() { ePressed = true }
    fun pressF() { fPressed = true }
    fun pressShoot() { shootPressed = true }
    fun phoneKey(c: Char) { pendingKey = c }

    // ---- monster ----
    var mm = MM.WATCH
    var mx = -0.3f; var mz = 4.6f; var mYaw = 175f
    var mPitch = 0f; var mRoll = 0f; var mYOff = 0f; var mSY = 1f
    var monsterVisible = false
    private var scared = false

    // ---- world state ----
    var doorAng = 0f; private var doorTarget = 0f; private var doorSpeed = 160f
    var fridgeAng = 0f; var fridgeOpen = false
    val cabAng = FloatArray(4); val cabOpen = BooleanArray(4)
    var melons = Tweak.melons; var holding = false; var charging = false; var charge = 0f
    var hasKey = false; var keyTimer = -1f
    var keyVisible = false

    // ---- projectile ----
    var projActive = false; var projT = 0f; var projDur = 0.45f; private var projHit = false; private var projWeak = false
    val projFrom = FloatArray(3); val projTo = FloatArray(3); val projPos = FloatArray(3)

    // ---- HUD state ----
    @Volatile var prompt: String? = null
    var msg = ""; var msgT = 0f
    var fade = 0f; var flash = 0f
    var bigText = ""; var bigT = 0f
    var showF = false
    var phoneOpen = false; var phoneNum = ""
    val phoneLines = java.util.concurrent.CopyOnWriteArrayList<String>()
    var dead = false; var deadText = ""
    var endScreen = false

    // ---- misc timers ----
    var time = 0f
    private var transT = 0f; private var teleported = false
    private var grabT = 0f; private var grabDx = 0f; private var grabDz = 0f; private var grabReset = false; private var grabShock1 = false; private var grabShock2 = false
    private var stepT = 0f
    private var screamT = 0f
    private var callMode = 911
    private var gunT = 0f
    var gunLevel = 0f
    var endBlack = false
    var scene = 0
    var py = 0f
    var camLift = 0f
    var mBaseY = 0f
    var bloodLevel = 0
    var cut = false
    var eyes = 0f
    var canShoot = false
    var endMsg = ""
    @Volatile private var shootPressed = false
    private var gunFired = false
    private var cutStep = 0; private var cutT = 0f; private var cutSub = 0; private var cutMark = 0f
    private val cutFired = BooleanArray(3)
    private var cutShock = false; private var tdx = 0f; private var tdz = 0f
    private var wk1 = false; private var wk2 = false; private var chewOn = false
    private var stairSpawned = false; private var wpi = 0
    private val stairPath = arrayOf(
        floatArrayOf(-0.8f, 4.5f, 4.5f), floatArrayOf(-0.8f, 3.0f, 1.5f), floatArrayOf(-0.8f, 3.0f, 0.6f)
    )
    private var stairTriggered = false; private var stairT = 0f; private var stunDone = false
    private var safeX = 0f; private var safeZ = 0f
    private var st1 = false; private var st2 = false; private var st3 = false
    var bx = 0f; var bBaseY = 0f; var bz = 0f; var bYaw = 0f; var bPitch = 0f; var bVisible = false
    var nDoorOpen = false
    var hasTaser = false; var canTaser = false
    private var stunT = 0f; private var burst = false
    private var rs = 0f; private var rb = 0f; private var rescueSub = 0; private var rescueMark = 0f
    private var doorHits = 0; private var toStreetT = 0f; private var streetTele = false
    var chaseVisible = false
    var mutantOn = false; var mutantScale = 0f; var mutantSpikes = 0
    var caveOn = false; var dropOn = false; var dropX = 0f; var dropZ = 0f
    var dlgSpeaker = 0; private var dlgShown = 0f; private var dlgFull = ""; var dlgDone = false
    private val dlgQ = ArrayList<Pair<Int, String>>(); private var dlgAuto = false; private var dlgWait = 0f; var dlgActive = false
    @Volatile private var nextPressed = false
    fun pressNext() { nextPressed = true }
    private var confSub = 0; private var lastHit = 0f
    private var apState = 0; private var apT = 0f; private var apKnock = 0f
    var l2State = 0; var redOverlay = 0f; var dark = 0f
    var pinMode = 0; var pinShown = ""
    @Volatile private var pendingPin = ' '
    fun pinKey(c: Char) { pendingPin = c }
    var pdoorClosed = true; var cdoorClosed = false
    var mutantTilt = 0f; var mutantYawOff = 0f
    var onBike = false; var boomT = 0f
    var sparkOn = false; var sparkT = 0f
    var boomOn = false; var boomScale = 0f
    var eggOn = false; var eggX = 0f; var eggY = 0f; var eggZ = 0f
    private var ambS = 0f
    var remoteOn = false; var remoteBtn = 0f
    val stX = floatArrayOf(5f, 9f, 15f, 19f)
    val stPos = floatArrayOf(6f, 6f, 6f, 6f); private val stTgt = floatArrayOf(6f, 6f, 6f, 6f)
    val stPressed = BooleanArray(4)
    var cubeX = 22.2f; var cubeZ = 21.5f; var cubeHeld = false
    private var arenaDone = false; private var trapPx = 0f; private var trapPz = 0f
    var towerMode = false; var towerFloors = 5f; private var chaseOn = false
    val dOpen4 = BooleanArray(3); val dOpen5 = BooleanArray(3); private val doneDoor5 = BooleanArray(3)
    private var exitDoor = 0; var portalDoor = -1
    var wallShrink = 0f; private var wallTarget = 0f; val btnDown = BooleanArray(10); private var correctBtn = 0
    var pzKind = 0; var pzTitle = ""; val pzCells = ArrayList<String>(); val pzMarks = ArrayList<Int>(); var pzCols = 2
    private var pzDoor = 0; private var pzSeq = IntArray(0); private var pzStep = 0; private var pzPhase = 0; private var pzT = 0f
    private var pzOrder = IntArray(0); private var pzVals = IntArray(0); private var pzFirst = -1; private var pzWait = 0f
    @Volatile private var pendingPz = -999
    fun pzTap(i: Int) { pendingPz = i }
    var timeScale = 1f; var dawn = 0f
    var humanOn = false; var hx = 0f; var hy = 0f; var hz = 0f; var hyaw = 0f; var shovelOn = false; var shovelAng = 0f
    var sofaOn = false; var sofaX = 0f; var sofaZ = 0f; var highriseOn = false
    var hlook = 0f; var sofaYaw = 0f; var carStreetOn = false; private var fsA = false
    private var chaseDelay = -1f; private var tms = 0f; private var tsx = 0f; private var tsz = 0f
    private val perFloorPts = arrayOf(
        floatArrayOf(-0.8f, 0f, 1.5f), floatArrayOf(-0.8f, 1.5f, 4.5f), floatArrayOf(0f, 1.5f, 5.0f),
        floatArrayOf(0.8f, 1.5f, 4.5f), floatArrayOf(0.8f, 3.0f, 1.5f), floatArrayOf(0f, 3.0f, 1.0f)
    )
    private val perFloorLen: Float = run {
        var l = 0f
        for (i in 0 until 6) {
            val a = perFloorPts[i]; val b = if (i == 5) floatArrayOf(-0.8f, 3f, 1.5f) else perFloorPts[i + 1]
            l += sqrt((b[0] - a[0]) * (b[0] - a[0]) + (b[1] - a[1]) * (b[1] - a[1]) + (b[2] - a[2]) * (b[2] - a[2]))
        }
        l
    }
    var labState = 0
    var frozen = false; var zapping = false; var hasSyringe = false; var gibOn = false
    private var jumpT = 0f; var canJump = false
    private var chaseState = 0; private var chaseT = 0f; private var jx0 = 0f
    private var ms = 0f; private var bs = 0f; private var haltT = 0f; private var zapT = 0f; private var riseT = 0f; private var gibT = 0f
    val gib = FloatArray(GIBN * 6)
    private val rnd = kotlin.random.Random(11)
    private var curRoute: Array<FloatArray> = LabData.route
    private var labCum: FloatArray = cumOf(LabData.route)
    var labLamps: Array<FloatArray> = LabData.lamps
    private fun cumOf(r: Array<FloatArray>): FloatArray {
        val c = FloatArray(r.size)
        for (i in 1 until r.size) {
            val dx = r[i][0] - r[i - 1][0]; val dz = r[i][1] - r[i - 1][1]
            c[i] = c[i - 1] + sqrt(dx * dx + dz * dz)
        }
        return c
    }
    private val rescuePath = arrayOf(
        floatArrayOf(-0.8f, 3.0f, 0.6f), floatArrayOf(0.8f, 3.0f, 1.5f), floatArrayOf(0.8f, 1.5f, 4.5f),
        floatArrayOf(0.0f, 1.5f, 5.0f), floatArrayOf(-0.8f, 1.5f, 4.5f), floatArrayOf(-0.8f, 0.0f, 1.5f),
        floatArrayOf(-0.8f, 0.0f, 0.8f), floatArrayOf(-1.15f, 0.0f, 0.5f), floatArrayOf(-1.15f, 0.0f, -1.6f)
    )
    private val rescueCum = FloatArray(rescuePath.size).also { c ->
        for (i in 1 until rescuePath.size) {
            val a = rescuePath[i - 1]; val b = rescuePath[i]
            val dx = b[0] - a[0]; val dy = b[1] - a[1]; val dz = b[2] - a[2]
            c[i] = c[i - 1] + sqrt(dx * dx + dy * dy + dz * dz)
        }
    }
    private var callState = 0; private var callT = 0f; private var etaT = 0f; private var callLine = 0
    private var broke = false
    var endT = 0f

    private val script911 = arrayOf(
        0.6f to "— 911, what's your emergency?",
        2.8f to "— ...?",
        4.4f to "— Sir, I need your address. Stay on the line.",
        6.4f to "— Do you speak English? Hello?",
        8.2f to "(Ти нічого не розумієш)"
    )

    fun resumeAudio() {
        if (dead || phase == Phase.ENDED) return
        if (phase == Phase.ROOM || phase == Phase.KEY) Audio.loop("drone", 0.6f)
        if (phase == Phase.OUTSIDE) Audio.loop("tense", 0.7f)
        if (phase == Phase.CAMP || phase == Phase.BATTLE || phase == Phase.FINALE) camp.resumeAudio()
        if (phase == Phase.DRIVE) drive.resumeAudio()
    }

    private fun actionLabelNow(): String {
        if (phase == Phase.DRIVE) return ""
        if (phase == Phase.BATTLE) return if (dead || !camp.seated) "" else "ВОГОНЬ"
        if (cut || dead) return ""
        if (canShoot) return "ВИСТРІЛ"
        if (phase == Phase.STREET2 && hasTaser) return if (burst && px < -27f) "СТРИБНУТИ" else "ШОКЕР"
        if (phase == Phase.CHASE2 && canJump) return "СТРИБНУТИ"
        if (phase == Phase.LAB && labState == 4 && hasTaser) return "ШОКЕР"
        return ""
    }

    fun hudSnapshot(): HudState = HudState(
        prompt, msg, msgT, fade, flash, bigText, bigT, keyTimer, phase == Phase.KEY || phase == Phase.BIKE,
        holding, charging, charge, showF, phoneOpen, phoneNum, phoneLines.toList(),
        dead, deadText, endScreen, gunLevel, endBlack, cut, eyes, canShoot, endMsg, canTaser, actionLabelNow(), dlgSpeaker, dialogueText(), dlgDone, redOverlay, pinMode, pinShown, dark,
        pzKind, pzTitle, pzCells.toList(), pzMarks.toList(), pzCols, camp.hud(), drive.hud()
    )

    fun say(s: String, t: Float = 3.2f) { msg = s; msgT = t }

    fun endDrive() { humanOn = false; fade = 1f; camp.begin(true) }

    private fun collide(x0: Float, z0: Float): FloatArray {
        if (scene == 1) {
            val cx = max(-1.35f, min(1.35f, x0)); val cz = max(0.25f, min(5.3f, z0))
            return pushOut(-0.15f, 1.5f, 0.15f, 4.5f, cx, cz, 0.3f)
        }
        if (scene == 2) {
            var lx = x0; var lz = z0
            for (iter in 0 until 3) for (b in LabData.solids) pushOut(b[0], b[1], b[2], b[3], lx, lz, 0.3f).let { lx = it[0]; lz = it[1] }
            if (caveOn) pushOut(18f, 9f, 21f, 12f, lx, lz, 0.3f).let { lx = it[0]; lz = it[1] }
            return floatArrayOf(lx, lz)
        }
        if (scene == 3) {
            var lx = x0; var lz = z0
            for (iter in 0 until 3) {
                for (b in Lab2Data.solids) pushOut(b[0], b[1], b[2], b[3], lx, lz, 0.3f).let { lx = it[0]; lz = it[1] }
                if (pdoorClosed) pushOut(22.2f, 6f, 22.8f, 9f, lx, lz, 0.3f).let { lx = it[0]; lz = it[1] }
                if (cdoorClosed) pushOut(64.3f, 60f, 64.7f, 63f, lx, lz, 0.3f).let { lx = it[0]; lz = it[1] }
            }
            return floatArrayOf(lx, lz)
        }
        if (scene == 5) {
            val lx5 = max(wallShrink / 2f + 0.3f, min(12f - wallShrink / 2f - 0.3f, x0)); val lz5 = max(0.9f, min(7.2f, z0))
            return floatArrayOf(lx5, lz5)
        }
        if (scene == 6) return floatArrayOf(max(0.5f, min(23.5f, x0)), max(0.5f, min(24.5f, z0)))
        if (scene == 4) {
            var lx = max(0.9f, min(27.1f, x0)); var lz = max(0.9f, min(23.1f, z0))
            for (iter in 0 until 2) {
                for (i in 0..3) pushOut(stX[i] - 0.7f, stPos[i] - 0.7f, stX[i] + 0.7f, stPos[i] + 0.7f, lx, lz, 0.3f).let { lx = it[0]; lz = it[1] }
                if (!cubeHeld) pushOut(cubeX - 0.45f, cubeZ - 0.45f, cubeX + 0.45f, cubeZ + 0.45f, lx, lz, 0.3f).let { lx = it[0]; lz = it[1] }
            }
            return floatArrayOf(lx, lz)
        }
        var x = x0; var z = z0
        val r = 0.3f
        for (iter in 0 until 3) {
            for (b in Colliders.boxes) pushOut(b[0], b[1], b[2], b[3], x, z, r).let { x = it[0]; z = it[1] }
            if (doorAng < 75f) pushOut(-0.45f, -0.3f, 0.45f, 0f, x, z, r).let { x = it[0]; z = it[1] }
            if (chaseVisible) {
                for (b in ChaseData.solids) pushOut(b[0], b[1], b[2], b[3], x, z, r).let { x = it[0]; z = it[1] }
                if (jumpT <= 0f && !onBike) for (fx in ChaseData.fences) pushOut(fx - 0.25f, -17f, fx + 0.25f, -0.4f, x, z, r).let { x = it[0]; z = it[1] }
                if (jumpT <= 0f && phase == Phase.STREET2) pushOut(-31.3f, -17f, -30.7f, -0.4f, x, z, r).let { x = it[0]; z = it[1] }
            }
        }
        val zMax = if (chaseVisible && !(phase == Phase.CHASE2 && chaseState == 0)) -0.5f else 5.8f
        x = max(-37f, min(if (chaseVisible) 262f else 37f, x)); z = max(-16.5f, min(zMax, z))
        return floatArrayOf(x, z)
    }

    private fun pushOut(x0: Float, z0: Float, x1: Float, z1: Float, x: Float, z: Float, r: Float): FloatArray {
        val cx = max(x0, min(x, x1)); val cz = max(z0, min(z, z1))
        val dx = x - cx; val dz = z - cz
        val d2 = dx * dx + dz * dz
        if (d2 >= r * r) return floatArrayOf(x, z)
        if (d2 > 1e-6f) {
            val d = sqrt(d2); val k = (r - d) / d
            return floatArrayOf(x + dx * k, z + dz * k)
        }
        val l = x - x0; val rr = x1 - x; val t = z - z0; val b = z1 - z
        val m = min(min(l, rr), min(t, b))
        return when (m) {
            l -> floatArrayOf(x0 - r, z)
            rr -> floatArrayOf(x1 + r, z)
            t -> floatArrayOf(x, z0 - r)
            else -> floatArrayOf(x, z1 + r)
        }
    }

    private fun dist(ax: Float, az: Float, bx: Float, bz: Float): Float { val dx = ax - bx; val dz = az - bz; return sqrt(dx * dx + dz * dz) }

    private fun isSeen(): Boolean {
        val dx = mx - px; val dy = 1.3f - 1.6f; val dz = mz - pz
        val len = sqrt(dx * dx + dy * dy + dz * dz)
        if (len < 0.01f) return true
        val fx = cos(pitch / DEG) * sin(yaw / DEG); val fy = sin(pitch / DEG); val fz = cos(pitch / DEG) * cos(yaw / DEG)
        return (dx * fx + dy * fy + dz * fz) / len > 0.80f && len < 14f
    }

    private fun facing(tx: Float, tz: Float): Float {
        val dx = tx - px; val dz = tz - pz; val len = sqrt(dx * dx + dz * dz)
        if (len < 0.01f) return 1f
        return (dx * sin(yaw / DEG) + dz * cos(yaw / DEG)) / len
    }

    fun die(text: String, black: Boolean = false) {
        if (dead) return
        dead = true; deadText = text
        Audio.stopAll(); Audio.play("scare"); flash = 1f
        if (black) { fade = 1f; Audio.play("scream", 1f); Audio.play("thud") }
        yaw = atan2(mx - px, mz - pz) * DEG; pitch = 8f
        holding = false; charging = false; charge = 0f; phoneOpen = false
    }

    // candidate interaction
    private var cType = 0; private var cIdx = 0

    private fun findCandidate() {
        cType = 0; cIdx = 0
        var found: String? = null
        var best = 99f
        fun consider(type: Int, idx: Int, d: Float, maxD: Float, label: String) {
            if (d < maxD && d < best) { best = d; cType = type; cIdx = idx; found = label }
        }
        if (phase == Phase.STREET) { consider(1, 0, dist(px, pz, 0f, -0.5f), 2.4f, "Зайти") }
        if (phase == Phase.STAIRS && stunDone && py < 0.5f) consider(7, 0, dist(px, pz, 0f, 0.4f), 1.6f, "Двері")
        if (phase == Phase.DOORHIT) consider(8, 0, dist(px, pz, 0f, 0.4f), 2.5f, "Вибити двері")
        if (phase == Phase.STREET2 && !hasTaser) consider(9, 0, dist(px, pz, -13f, -2.8f), 1.8f, "Взяти електрошокер")
        if (phase == Phase.LAB) {
            if (labState == 1) consider(10, 0, dist(px, pz, LabData.BTN_X, LabData.BTN_Z), 3.4f, "Червона кнопка")
            if (labState == 3 && !hasSyringe) consider(11, 0, dist(px, pz, LabData.SYR_X, LabData.SYR_Z), 2.0f, "Взяти шприц")
            if (labState == 3 && hasSyringe) consider(12, 0, dist(px, pz, mx, mz), 2.6f, "Вколоти шприц")
        }
        if (phase == Phase.APT5 && apState == 0) consider(13, 0, dist(px, pz, bx, bz), 2.4f, "Вдарити шокером")
        if (phase == Phase.APT5 && apState == 1) consider(14, 0, dist(px, pz, 0f, 0.4f), 2.8f, "Тримати двері")
        if (phase == Phase.LAB2 && l2State == 4 && pinMode == 0) consider(16, 0, dist(px, pz, Lab2Data.COMP_X, Lab2Data.COMP_Z), 2.6f, "Комп'ютер")
        if (phase == Phase.BIKE && !onBike) consider(17, 0, dist(px, pz, 226f, -8f), 2.6f, "Сісти на велосипед")
        if (phase == Phase.ARENA) {
            for (i in 0..3) consider(18, i, dist(px, pz, stX[i], stPos[i] + 1.1f), 2.6f, "Посунути статую")
            if (!cubeHeld) consider(19, 0, dist(px, pz, cubeX, cubeZ), 2.0f, "Взяти куб") else consider(20, 0, 0.5f, 99f, "Покласти куб")
        }
        if (phase == Phase.TOWER && pzKind == 0 && !chaseOn) {
            val fk = ((py + 0.3f) / 3f).toInt()
            for (i in 0..2) {
                val dxx = -1.2f + 1.2f * i
                if (fk == 4 && !dOpen4[i]) consider(30, i, dist(px, pz, dxx, 0.6f), 1.7f, "Відчинити двері")
                if (fk == 4 && portalDoor == i) consider(31, 0, dist(px, pz, dxx, 0.6f), 1.7f, "Зайти в портал")
                if (fk == 5 && towerFloors >= 6f && !dOpen5[i]) consider(32, i, dist(px, pz, dxx, 0.6f), 1.7f, "Головоломка " + (i + 1))
            }
        }
        if (phase == Phase.BTN) {
            val fx = cos(pitch / DEG) * sin(yaw / DEG); val fy = sin(pitch / DEG); val fz = cos(pitch / DEG) * cos(yaw / DEG)
            for (i in 0..9) {
                val dx = 4.8f + (i % 5) * 0.6f - px; val dy = 1.2f + (i / 5) * 0.7f - 1.6f; val dz = 7.9f - pz
                val l = sqrt(dx * dx + dy * dy + dz * dz)
                if (l < 3.0f && (dx * fx + dy * fy + dz * fz) / l > 0.985f) consider(33, i, l, 3.0f, "Кнопка " + (i + 1))
            }
        }
        if (phase == Phase.ROOM || phase == Phase.KEY) {
            val fd = dist(px, pz, 0.8f, 5.0f)
            if (!fridgeOpen) consider(2, 0, fd, 1.8f, "Відкрити холодильник")
            else if (melons > 0 && !holding) consider(3, 0, fd, 1.8f, "Взяти кавун")
            for (i in 0 until 4) consider(4, i, dist(px, pz, -3.6f + i * 0.675f + 0.33f, 5.1f), 1.2f, if (cabOpen[i]) "Закрити шафку" else "Відкрити шафку")
            if (phase == Phase.KEY && !hasKey) consider(5, 0, dist(px, pz, 0.15f, 0.55f), 1.4f, "Взяти ключ")
            consider(6, 0, dist(px, pz, 0f, 0.3f), 1.6f, if (hasKey) "Відчинити двері" else "Двері")
        }
        prompt = found
    }

    private fun startGrab() {
        grabs++
        if (grabs > 3) { die("Монстр тебе дістав"); return }
        grabT = 4.2f; grabReset = false; grabShock1 = false; grabShock2 = false
        val dx = px - mx; val dz = pz - mz; val l = max(0.01f, sqrt(dx * dx + dz * dz))
        grabDx = dx / l; grabDz = dz / l
        flash = 1f; Audio.play("thud"); Audio.play("scare", 0.7f)
        charging = false; charge = 0f
    }

    private fun updateGrab(dt: Float) {
        grabT -= dt
        val t = 4.2f - grabT
        if (t < 0.5f) {
            val n = collide(px + grabDx * 8f * dt, pz + grabDz * 8f * dt); px = n[0]; pz = n[1]
            camRoll = 25f * (t / 0.5f); pitch = -20f
        } else if (t < 1.0f) {
            fade = (t - 0.5f) / 0.5f
        } else if (t < 2.8f) {
            fade = 1f
            flash = if (((t * 14f).toInt() % 2) == 0) 0.55f else 0f
            if (!grabShock1) { grabShock1 = true; Audio.play("shock") }
            if (t > 1.8f && !grabShock2) { grabShock2 = true; Audio.play("shock") }
        } else {
            if (!grabReset) {
                grabReset = true; limp = true; camRoll = 0f; pitch = 0f
                val far = if (dist(px, pz, -0.3f, 4.6f) > dist(px, pz, 3.0f, 4.8f)) floatArrayOf(-0.3f, 4.6f) else floatArrayOf(3.0f, 4.8f)
                mx = far[0]; mz = far[1]; mm = MM.WATCH
                say("Нога болить... Але ти живий")
            }
            fade = max(0f, 1f - (t - 2.8f) / 0.8f)
        }
        if (grabT <= 0f) { grabT = 0f; fade = 0f; flash = 0f; camRoll = 0f }
    }

    private fun poseMonster(dt: Float) {
        var tp = 0f; var roll = 0f; var yo = 0f; var sy = 1f
        when (mm) {
            MM.WATCH -> { if (!isSeen()) roll = if (((time * 12f).toInt() % 2) == 0) 1.5f else -1.5f }
            MM.HIT -> { tp = 28f; roll = sin(time * 20f) * 2.5f }
            MM.CHASE -> { tp = 10f; roll = sin(time * 5f) * 6f; yo = abs(sin(time * 5f)) * 0.05f }
            MM.RUSH -> { tp = 15f; roll = sin(time * 7f) * 8f; yo = abs(sin(time * 7f)) * 0.06f }
            MM.EARS -> { tp = 20f; roll = sin(time * 30f) * 7f }
            MM.KNEEL -> { tp = 15f; sy = 0.62f; roll = sin(time * 18f) * 3f }
            MM.FALLEN, MM.DRAGGED -> { tp = 90f; yo = 0.2f }
            MM.GONE -> {}
            MM.STAIRRUN -> { tp = 18f; roll = sin(time * 9f) * 8f; yo = abs(sin(time * 9f)) * 0.05f }
            MM.STUN -> { tp = -12f; roll = sin(time * 35f) * 4f }
            MM.CRAWL -> { tp = 72f + sin(time * 22f) * 14f; roll = sin(time * 9f) * 4f; yo = abs(sin(time * 18f)) * 0.05f }
            MM.TURBO -> { tp = 22f; roll = sin(time * 11f) * 9f; yo = abs(sin(time * 11f)) * 0.08f }
        }
        val k = min(1f, dt * 6f)
        mPitch += (tp - mPitch) * k; mRoll = roll; mYOff += (yo - mYOff) * k; mSY += (sy - mSY) * k
    }

    private fun spawnProjectile(hit: Boolean, weak: Boolean) {
        projActive = true; projT = 0f; projHit = hit; projWeak = weak
        projFrom[0] = px; projFrom[1] = 1.3f; projFrom[2] = pz
        if (hit) { projTo[0] = mx; projTo[1] = 1.9f; projTo[2] = mz; projDur = 0.4f }
        else {
            val d = if (weak) 2.5f else 7f
            projTo[0] = px + sin(yaw / DEG) * d; projTo[1] = 0.12f; projTo[2] = pz + cos(yaw / DEG) * d; projDur = 0.6f
        }
        holding = false
    }

    private fun updateProjectile(dt: Float) {
        projT += dt
        val k = min(1f, projT / projDur)
        for (i in 0 until 3) projPos[i] = projFrom[i] + (projTo[i] - projFrom[i]) * k
        projPos[1] += sin(k * PI) * 0.7f
        if (k >= 1f) {
            projActive = false
            Audio.play("splat"); flash = 0.5f
            if (projHit) {
                mm = MM.HIT; phase = Phase.KEY; keyTimer = Tweak.keyTime; keyVisible = true
                say("Влучив! Монстр прикрив голову. Знайди ключ — ${Tweak.keyTime.toInt()} с!")
            } else say(if (projWeak) "Слабо! Тримай довше, до червоного" else "Промах!")
        }
    }

    fun update(dtIn: Float) {
        if (ckPending) { ckPending = false; if (!dead && phase != Phase.ENDED) Save.checkpoint(this) }
        val dt = min(dtIn, 0.05f) * timeScale; time += dt
        var ldx = 0f; var ldy = 0f
        synchronized(this) { ldx = lookDx; ldy = lookDy; lookDx = 0f; lookDy = 0f }
        if (msgT > 0f) msgT -= dt
        if (flash > 0f && grabT <= 0f) flash = max(0f, flash - dt * 2.5f)
        if (bigT > 0f) bigT -= dt

        val e = ePressed; ePressed = false
        val f = fPressed; fPressed = false
        val key = pendingKey; pendingKey = ' '
        val sh = shootPressed; shootPressed = false

        // door / fridge / cabinets animation
        val dstep = doorSpeed * dt
        if (doorAng < doorTarget) doorAng = min(doorTarget, doorAng + dstep) else if (doorAng > doorTarget) doorAng = max(doorTarget, doorAng - dstep)
        val ft = if (fridgeOpen) 95f else 0f
        fridgeAng += (ft - fridgeAng) * min(1f, dt * 6f)
        for (i in 0 until 4) cabAng[i] += ((if (cabOpen[i]) 100f else 0f) - cabAng[i]) * min(1f, dt * 7f)

        updateDialogue(dt)
        poseMonster(dt)
        monsterVisible = phase != Phase.STREET && mm != MM.GONE
        showF = phase == Phase.OUTSIDE && callState == 0 && !dead

        if (projActive) updateProjectile(dt)

        if (dead) { camRoll = 0f; return }
        if (phase == Phase.ENDED) {
            endT += dt
            if (endT < 1.5f) fade = endT / 1.5f else { fade = 1f; endScreen = true }
            return
        }
        if (phase == Phase.CUT) { updateCut(dt); return }
        if (toStreetT > 0f) { updateToStreet(dt); return }
        if (phase == Phase.DRIVE) { drive.update(dt, ldx, ldy); return }
        if (phase == Phase.CAMP || phase == Phase.BATTLE || phase == Phase.FINALE) { camp.update(dt, ldx, ldy, e, sh); return }

        // ---- scene transition: street -> room ----
        if (transT > 0f) {
            transT -= dt
            if (transT > 0.7f) { fade = (1.4f - transT) / 0.7f; doorTarget = 100f }
            else {
                if (!teleported) {
                    teleported = true; px = 0f; pz = 0.6f; yaw = 0f; pitch = 0f
                    doorAng = 0f; doorTarget = 0f; phase = Phase.ROOM
                    Audio.loop("drone", 0.6f)
                    mm = MM.WATCH; mx = -0.3f; mz = 4.6f; mYaw = 175f
                }
                fade = max(0f, transT / 0.7f)
            }
            return
        }

        // ---- look / move ----
        if (grabT > 0f) { updateGrab(dt); return }
        yaw -= ldx * Settings.sens; pitch -= ldy * Settings.sens
        if (pitch > 75f) pitch = 75f; if (pitch < -75f) pitch = -75f
        val mvx = moveX; val mvy = if (onBike) 1f else moveY
        val ml = min(1f, sqrt(mvx * mvx + mvy * mvy))
        val speed = if (onBike) 9.0f else if (phase == Phase.CHASE2 || phase == Phase.LAB || phase == Phase.LAB2 || phase == Phase.TOWER) 5.0f else if (limp) Tweak.limpSpeed else Tweak.walkSpeed
        val fx = sin(yaw / DEG); val fz = cos(yaw / DEG)
        val rx = -fz; val rz = fx
        if (ml > 0.05f) {
            val len = max(0.001f, sqrt(mvx * mvx + mvy * mvy))
            val dirx = (fx * mvy + rx * mvx) / len; val dirz = (fz * mvy + rz * mvx) / len
            val n = collide(px + dirx * speed * ml * dt, pz + dirz * speed * ml * dt)
            px = n[0]; pz = n[1]
            stepT += dt * ml
            if (stepT > 0.5f) { stepT = 0f; Audio.play("step", 0.5f) }
        }
        camYOff = sin(time * (if (limp) 6f else 9f)) * 0.03f * ml
        camRoll = if (limp) sin(time * 3f) * 1.2f * ml else 0f

        // ---- interactions ----
        findCandidate()
        if (e) doInteract()

        // ---- throwing melon ----
        if (holding) {
            if (throwHeld) {
                charging = true; charge += dt / MAX_CHARGE_SEC
                if (charge > 1.0f) {
                    holding = false; charging = false; charge = 0f; flash = 1f; Audio.play("splat")
                    say("Кавун вибухнув у руках!")
                    if (phase == Phase.ROOM && mm == MM.WATCH) mm = MM.RUSH
                }
            } else if (charging) {
                val fill = charge; charging = false; charge = 0f
                val inFront = facing(mx, mz) > 0.85f
                if (fill >= 0.8f && inFront && monsterVisible && (mm == MM.WATCH || mm == MM.RUSH)) spawnProjectile(true, false)
                else spawnProjectile(false, fill < 0.8f)
            }
        } else { charging = false; if (!throwHeld) charge = 0f }

        // ---- monster logic ----
        updateMonsterOnly(dt)
        if (phase == Phase.ROOM && !scared && isSeen() && dist(px, pz, mx, mz) < 9f) { scared = true; Audio.play("scare"); flash = 0.6f }

        // ---- key phase ----
        if (phase == Phase.KEY && keyTimer > 0f) {
            keyTimer -= dt
            if (keyTimer <= 0f) { keyTimer = 0f; mm = MM.RUSH; say("Час вийшов!") }
        }

        if (phase == Phase.STAIRS) {
            if (sh && canShoot) fireShot()
            updateStairs(dt)
        }
        if (phase == Phase.STREET2) updateStreet2(dt, sh)
        if (phase == Phase.CHASE2) updateChase2(dt, sh)
        if (phase == Phase.LAB) updateLab(dt, sh)
        if (phase == Phase.APT5) updateApt5(dt)
        if (phase == Phase.LAB2) updateLab2(dt)
        if (phase == Phase.BIKE) updateBike(dt)
        if (phase == Phase.ARENA) updateArena(dt)
        if (phase == Phase.TOWER) updateTower(dt)
        if (phase == Phase.BTN) updateBtn(dt)

        // ---- outside logic ----
        if (phase == Phase.OUTSIDE) {
            screamT -= dt
            if (screamT <= 0f) { screamT = 3f + (time * 7f) % 4f; Audio.play("scream", 0.5f) }
            if (mm == MM.HIT && pz < -0.7f && doorTarget != 0f) { doorTarget = 0f; doorSpeed = 160f }
            if (f && callState == 0) phoneOpen = !phoneOpen
            if (phoneOpen) updatePhone(key)
            if (callState >= 1) updateCall(dt)
            if (callMode == 911 && gunT <= 0f && !dead && mm == MM.CHASE && dist(px, pz, mx, mz) < 4f) { gunT = 0.001f; showFClear() }
            if (gunT > 0f) updateGun(dt)
        }
    }

    // Монстр проходить між кімнатою і вулицею лише через дверний отвір
    private fun pathTarget(): FloatArray {
        val mIn = mz > 0.05f; val pIn = pz > 0.05f
        if (mIn == pIn) return floatArrayOf(px, pz)
        val sgn = if (mIn) 1f else -1f
        if (mz * sgn > 0.5f && abs(mx) > 0.25f) return floatArrayOf(0f, 0.6f * sgn)
        if (mz * sgn > -0.8f) return floatArrayOf(0f, -0.9f * sgn)
        return floatArrayOf(px, pz)
    }

    private fun showFClear() { phoneOpen = false; throwHeld = false }

    private fun updateGun(dt: Float) {
        gunT += dt
        val want = atan2(mx - px, mz - pz) * DEG
        var dy = want - yaw
        while (dy > 180f) dy -= 360f
        while (dy < -180f) dy += 360f
        yaw += dy * min(1f, dt * 6f); pitch += (4f - pitch) * min(1f, dt * 6f)
        gunLevel = min(1f, gunT / 1.0f)
        if (!gunFired && gunT >= 1.3f) { gunFired = true; Audio.stopAll(); Audio.play("shot", 1f); flash = 1f; startCut1() }
    }

    // ---------------- продовження після пострілу (911): сцена, під'їзд ----------------
    private fun startCut1() {
        gunT = 0f; cut = true; phase = Phase.CUT; cutStep = 1; cutT = 0f; cutSub = 0; cutShock = false
        for (i in 0..2) cutFired[i] = false
        mm = MM.EARS
        Audio.play("scream", 1f); Audio.play("scare", 0.8f)
    }

    private fun updateCut(dt: Float) {
        cutT += dt
        when (cutStep) {
            1 -> cutShoot(dt)
            2 -> cutEyes()
            3 -> cutWake()
            4 -> cutRescue(dt)
            5 -> cutJumpKick(dt)
            6 -> cutWakeBlue()
            7 -> cutBlueDoor(dt)
            8 -> cutBlueOut(dt)
            9 -> cutMutant(dt)
            10 -> cutConfront(dt)
            11 -> cutAptWake()
            12 -> cutRevive(dt)
            14 -> cutDoor(dt)
            15 -> cutCarry(dt)
            16 -> cutAcid(dt)
            17 -> cutPin(dt)
            18 -> cutAmbush(dt)
            19 -> cutFinale(dt)
            20 -> cutBoom(dt)
            21 -> cutTrap(dt)
            22 -> cutReturn(dt)
            23 -> cutTowerBack(dt)
            24 -> cutRoof(dt)
            25 -> cutFall(dt)
            26 -> cutFinale2(dt)
            27 -> cutCarWalk(dt)
        }
    }

    private fun cutShoot(dt: Float) {
        val shotAt = floatArrayOf(0.7f, 1.3f, 1.9f)
        for (i in 0..2) if (!cutFired[i] && cutT >= shotAt[i]) { cutFired[i] = true; Audio.play("shot", 1f); flash = 1f }
        val dx = px - mx; val dz = pz - mz
        val d = max(0.01f, sqrt(dx * dx + dz * dz))
        mYaw = atan2(dx, dz) * DEG
        if (cutSub < 2) gunLevel = 1f
        if (cutSub == 0) {
            if (cutT >= 2.5f) { mm = MM.CHASE; cutSub = 1 }
        } else if (cutSub == 1) {
            if (d > 1.0f) { mx += dx / d * 3.8f * dt; mz += dz / d * 3.8f * dt }
            else { cutSub = 2; cutMark = cutT; gunLevel = 0f; Audio.play("thud"); flash = 1f }
        } else if (cutSub == 2) {
            val gt = cutT - cutMark
            py = min(0.6f, gt * 0.9f); pitch = 18f; camRoll = sin(time * 28f) * 2f
            if (gt > 1.0f && !cutShock) { cutShock = true; Audio.play("shock") }
            if (gt >= 2.6f) { cutSub = 3; cutMark = cutT; tdx = dx / d; tdz = dz / d; Audio.play("thud"); flash = 1f }
        } else {
            val gt = cutT - cutMark
            val n = collide(px + tdx * 7.5f * dt, pz + tdz * 7.5f * dt); px = n[0]; pz = n[1]
            py = max(0f, 0.6f * (1f - gt / 0.8f)); camRoll = 70f * min(1f, gt / 0.5f); pitch = -10f
            if (gt >= 0.9f) { cutStep = 2; cutT = 0f }
        }
    }

    private fun cutEyes() {
        eyes = min(1f, cutT / 3.5f)
        if (eyes >= 1f) {
            Audio.stopAll()
            scene = 1; px = 0.1f; pz = 1.2f; py = 6f; yaw = 180f; pitch = -15f
            camRoll = 75f; camLift = -1.2f; flash = 0f; fade = 0f
            mm = MM.GONE; canShoot = false; gunLevel = 0f; bloodLevel = 0; mBaseY = 0f
            wk1 = false; wk2 = false; chewOn = false
            cutStep = 3; cutT = 0f
        }
    }

    private fun cutWake() {
        eyes = max(0f, 1f - cutT / 2.5f)
        val k = max(0f, min(1f, (cutT - 1.5f) / 3.5f))
        val sm = k * k * (3f - 2f * k)
        camLift = -1.2f * (1f - sm); camRoll = 75f * (1f - sm); pitch = -15f * (1f - sm)
        if (!wk1 && cutT >= 1.0f) { wk1 = true; Audio.play("scream", 0.5f) }
        if (!wk2 && cutT >= 2.2f) { wk2 = true; Audio.play("scream", 0.7f) }
        if (!chewOn && cutT >= 3.4f) { chewOn = true; Audio.loop("chew", 0.8f) }
        bloodLevel = if (cutT >= 7f) 4 else if (cutT >= 6f) 3 else if (cutT >= 5f) 2 else if (cutT >= 4f) 1 else 0
        if (cutT >= 8f) {
            cut = false; phase = Phase.STAIRS; ck(); camLift = 0f; camRoll = 0f; eyes = 0f; pitch = 0f
            Audio.loop("drone", 0.5f)
        }
    }

    private fun groundY(x: Float, z: Float, cur: Float): Float {
        var best = cur; var bd = 99f
        val f0 = max(0, (cur / 3f).toInt() - 1); val f1 = (cur / 3f).toInt() + 2
        for (f in f0..f1) {
            val base = 3f * f
            val y = if (z < 1.5f) base
            else if (z <= 4.5f) { if (x < 0f) base + 1.5f * (z - 1.5f) / 3f else base + 1.5f + 1.5f * (4.5f - z) / 3f }
            else base + 1.5f
            val d = abs(y - cur)
            if (d < bd) { bd = d; best = y }
        }
        return best
    }

    // На другому поверсі: 4 секунди тиші, на 4-й секунді монстр з'являється, ~1 секунда на постріл.
    private fun updateStairs(dt: Float) {
        val gy = groundY(px, pz, py)
        if (stairTriggered && !stunDone && gy < 2.9f) { px = safeX; pz = safeZ } else { safeX = px; safeZ = pz }
        py += (groundY(px, pz, py) - py) * min(1f, dt * 12f)
        gunLevel += ((if (canShoot) 1f else 0f) - gunLevel) * min(1f, dt * 5f)
        if (!stairTriggered && py < 3.3f && pz < 1.6f) {
            stairTriggered = true; stairT = 0f; Audio.play("scream", 0.5f)
        }
        if (stairTriggered && !stairSpawned) {
            stairT += dt
            if (!st1 && stairT >= 1.4f) { st1 = true; Audio.play("thud", 0.5f) }
            if (!st2 && stairT >= 2.3f) { st2 = true; Audio.play("thud", 0.8f) }
            if (!st3 && stairT >= 3.0f) { st3 = true; Audio.play("scream", 0.8f); canShoot = true }
            if (stairT >= 3.0f) {
                val want = atan2(-0.8f - px, 4.5f - pz) * DEG
                var dy = want - yaw
                while (dy > 180f) dy -= 360f
                while (dy < -180f) dy += 360f
                yaw += dy * min(1f, dt * 4f); pitch += (6f - pitch) * min(1f, dt * 4f)
            }
            if (stairT >= 4.0f) startStairMonster()
        }
        if (mm == MM.STAIRRUN) moveStairMonster(dt)
        if (mm == MM.STUN) mYaw = atan2(px - mx, pz - mz) * DEG
        if (py < 5.5f && chewOn) { chewOn = false; Audio.stopLoop("chew") }
    }

    private fun startStairMonster() {
        stairSpawned = true; wpi = 0
        mx = stairPath[0][0]; mBaseY = stairPath[0][1]; mz = stairPath[0][2]; mm = MM.STAIRRUN
        Audio.play("scream", 1f); Audio.play("scare", 0.8f)
        canShoot = true; flash = 0.5f; say("Стріляй!")
    }

    private fun moveStairMonster(dt: Float) {
        if (wpi < stairPath.size - 1) {
            val a = stairPath[wpi + 1]
            val dx = a[0] - mx; val dy = a[1] - mBaseY; val dz = a[2] - mz
            val d = sqrt(dx * dx + dy * dy + dz * dz)
            val st = 3.6f * dt
            if (d <= st) { mx = a[0]; mBaseY = a[1]; mz = a[2]; wpi++ }
            else { mx += dx / d * st; mBaseY += dy / d * st; mz += dz / d * st }
            mYaw = atan2(dx, dz) * DEG
        }
        if (dist(px, pz, mx, mz) < 1.1f && abs(mBaseY - py) < 1.3f) die("Монстр дістав тебе")
    }

    private fun fireShot() {
        Audio.play("shot", 1f); flash = 1f
        if (mm == MM.STAIRRUN && dist(px, pz, mx, mz) < 16f && facing(mx, mz) > 0.15f) {
            mm = MM.STUN; stunDone = true; Audio.play("scream", 1f); say("Монстр зупинився! Тікай вниз!")
        }
    }

    // ---------------- двері під'їзду: синій монстр рятує нас ----------------
    private fun rescueAt(s0: Float): FloatArray {
        val n = rescuePath.size
        val s = max(0f, min(rescueCum[n - 1], s0))
        var i = 1
        while (i < n - 1 && rescueCum[i] < s) i++
        val a = rescuePath[i - 1]; val b = rescuePath[i]
        val seg = max(0.001f, rescueCum[i] - rescueCum[i - 1])
        val t = (s - rescueCum[i - 1]) / seg
        return floatArrayOf(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, atan2(b[0] - a[0], b[2] - a[2]) * DEG)
    }

    private fun lookAtPoint(tx: Float, ty: Float, tz: Float, k: Float) {
        val wy = atan2(tx - px, tz - pz) * DEG
        var dy = wy - yaw
        while (dy > 180f) dy -= 360f
        while (dy < -180f) dy += 360f
        yaw += dy * k
        val hd = max(0.1f, sqrt((tx - px) * (tx - px) + (tz - pz) * (tz - pz)))
        val wp = atan2(ty - (py + 1.6f), hd) * DEG
        pitch += (wp - pitch) * k
    }

    private fun startRescue() {
        cut = true; phase = Phase.CUT; cutStep = 4; cutT = 0f; rescueSub = 0; rs = 0f
        canShoot = false; gunLevel = 0f; nDoorOpen = false; bVisible = false
        yaw = 180f; pitch = 0f; wk1 = false
        val a = rescueAt(0f)
        mx = a[0]; mBaseY = a[1]; mz = a[2]; mm = MM.STAIRRUN
        Audio.play("scream", 0.8f)
    }

    private fun cutRescue(dt: Float) {
        val l6 = rescueCum[6]; val le = rescueCum[rescuePath.size - 1]
        val k3 = min(1f, dt * 3f); val k4 = min(1f, dt * 4f)
        when (rescueSub) {
            0 -> {
                yaw = 180f
                if (cutT >= 1.3f) { rescueSub = 1; Audio.play("scream", 1f) }
            }
            1 -> {
                rs += 6.0f * dt
                val a = rescueAt(rs); mx = a[0]; mBaseY = a[1]; mz = a[2]; mYaw = a[3]; mm = MM.STAIRRUN
                lookAtPoint(mx, mBaseY + 1.3f, mz, k4)
                if (rs >= l6 - 3.2f) {
                    rescueSub = 2; rescueMark = cutT; bVisible = true; mm = MM.EARS
                    Audio.play("scare", 0.9f); Audio.play("scream", 1f)
                }
            }
            2 -> {
                rs -= 2.4f * dt
                val a = rescueAt(rs); mx = a[0]; mBaseY = a[1]; mz = a[2]; mYaw = a[3]
                val b = rescueAt(rs - 0.9f); bx = b[0]; bBaseY = b[1]; bz = b[2]; bYaw = a[3]; bPitch = 8f
                lookAtPoint(mx, mBaseY + 1.3f, mz, k4)
                if (!wk1 && cutT - rescueMark > 1.0f) { wk1 = true; Audio.play("scream", 0.8f) }
                if (cutT - rescueMark >= 2.3f) { rescueSub = 3; rescueMark = cutT; mm = MM.FALLEN; Audio.play("thud"); flash = 0.8f }
            }
            3 -> {
                bYaw = atan2(px - bx, pz - bz) * DEG; bPitch = 0f
                mYaw = rescueAt(rs)[3] + 180f
                lookAtPoint(bx, bBaseY + 1.5f, bz, k3)
                if (cutT - rescueMark >= 1.6f) { rescueSub = 4; rescueMark = cutT; rb = rs - 0.9f }
            }
            4 -> {
                rb += 4.5f * dt
                val b = rescueAt(rb); bx = b[0]; bBaseY = b[1]; bz = b[2]; bYaw = b[3]; bPitch = 12f
                lookAtPoint(bx, bBaseY + 1.3f, bz, k3)
                if (rb >= rs - 0.1f) rescueSub = 5
            }
            5 -> {
                rs += 3.0f * dt
                val a = rescueAt(rs); mx = a[0]; mBaseY = a[1]; mz = a[2]; mYaw = a[3] + 180f
                val b = rescueAt(rs + 0.9f); bx = b[0]; bBaseY = b[1]; bz = b[2]; bYaw = b[3]; bPitch = 12f
                lookAtPoint(bx, bBaseY + 1.3f, bz, k3)
                nDoorOpen = bz < 1.2f && mz > -0.9f
                if (rs > le - 0.2f || mz < -0.9f) {
                    rescueSub = 6; rescueMark = cutT; nDoorOpen = false; bVisible = false; mm = MM.GONE
                    Audio.play("thud", 0.7f)
                }
            }
            else -> {
                yaw += (180f - yaw) * k3; pitch += (0f - pitch) * k3
                if (cutT - rescueMark >= 1.2f) { cut = false; phase = Phase.DOORHIT; doorHits = 0; nDoorOpen = false }
            }
        }
    }

    private fun hitDoor() {
        doorHits++
        Audio.play("thud", 1f); flash = 0.35f; say("Бий! " + doorHits + "/4")
        if (doorHits >= 4) { Audio.play("break"); toStreetT = 1.6f; streetTele = false }
    }

    private fun updateToStreet(dt: Float) {
        toStreetT -= dt
        if (toStreetT > 0.8f) fade = (1.6f - toStreetT) / 0.8f
        else {
            if (!streetTele) {
                streetTele = true
                Audio.stopAll(); Audio.loop("drone", 0.5f)
                scene = 0; phase = Phase.STREET2; ck(); px = 0f; pz = -1.3f; py = 0f; yaw = 180f; pitch = 0f
                mm = MM.GONE; mBaseY = 0f; hasTaser = false; canTaser = false; burst = false; stunT = 0f; chaseVisible = true; jumpT = 0f
                bVisible = false; nDoorOpen = false; canShoot = false; gunLevel = 0f
                doorAng = 0f; doorTarget = 0f
            }
            fade = max(0f, toStreetT / 0.8f)
        }
        if (toStreetT <= 0f) { toStreetT = 0f; fade = 0f }
    }

    // ---------------- вулиця наліво: електрошокер ----------------
    private fun updateStreet2(dt: Float, sh: Boolean) {
        canTaser = hasTaser
        if (hasTaser && !burst && px < -16f) {
            burst = true; mx = 0f; mz = -0.9f; mBaseY = 0f; mm = MM.CHASE
            Audio.play("break"); Audio.play("scream", 1f); flash = 0.6f; say("Він вибив двері!")
        }
        if (sh && hasTaser) { if (burst && px < -27f) startJumpKick() else useTaser() }
        if (mm == MM.STUN) {
            stunT -= dt; mYaw = atan2(px - mx, pz - mz) * DEG
            if (stunT <= 0f) { mm = MM.CHASE; say("Монстр знову біжить!") }
        }
    }

    private fun useTaser() {
        Audio.play("shock", 1f); flash = 0.7f
        if (mm == MM.CHASE && dist(px, pz, mx, mz) < 14f && facing(mx, mz) > 0.2f) {
            mm = MM.STUN; stunT = 10f; say("Шокер! Монстр зупинився на 10 с. Тікай!")
        } else say("Шокер не влучив")
    }

    // ================= ЕТАП 2: стрибок, удар ногою, квартира, гонитва =================
    private fun startJumpKick() {
        cut = true; phase = Phase.CUT; cutStep = 5; cutT = 0f; cutShock = false
        jx0 = px; yaw = 270f; pitch = 8f
        mx = px + 9f; mz = pz; mBaseY = 0f; mm = MM.TURBO
        Audio.play("scream", 0.9f)
    }

    private fun cutJumpKick(dt: Float) {
        val t = cutT
        mYaw = 270f
        if (t < 0.8f) {
            val k = t / 0.8f
            px = jx0 - 2.4f * k; py = 1.25f * sin(PI * 0.5f * k)
            mx = jx0 + 9f - 10.2f * k; mBaseY = sin(PI * 0.5f * k)
        } else if (t < 2.0f) {
            val k2 = (t - 0.8f) / 1.2f
            if (!cutShock) { cutShock = true; flash = 1f; Audio.play("thud"); Audio.play("shock", 0.6f) }
            px += 5.0f * dt; py = max(0f, 1.25f * (1f - k2 * 1.6f)); camRoll = 75f * min(1f, k2 * 2f); pitch = -25f
            mx -= 2.5f * dt; mBaseY = max(0f, mBaseY - 2.0f * dt)
        } else {
            eyes = min(1f, (t - 2.0f) / 1.4f)
            if (eyes >= 1f) toApartment()
        }
    }

    private fun toApartment() {
        Audio.stopAll(); Audio.loop("drone", 0.5f)
        scene = 0; chaseVisible = false
        px = 0f; pz = 0.9f; py = 0f; yaw = 0f; pitch = -15f; camRoll = 75f; camLift = -1.2f; flash = 0f; fade = 0f
        mm = MM.GONE; bVisible = true; bx = 0f; bz = 3.4f; bBaseY = 0f; bYaw = 180f; bPitch = 0f
        doorAng = 0f; doorTarget = 0f; doorSpeed = 160f
        cutStep = 6; cutT = 0f; wk1 = false
    }

    private fun cutWakeBlue() {
        eyes = max(0f, 1f - cutT / 2.2f)
        val k = max(0f, min(1f, (cutT - 1.2f) / 3.0f)); val sm = k * k * (3f - 2f * k)
        camLift = -1.2f * (1f - sm); camRoll = 75f * (1f - sm); pitch = -15f * (1f - sm)
        bYaw = 180f + sin(cutT * 6f) * 14f; bPitch = sin(cutT * 5f) * 6f
        if (!wk1 && cutT >= 3.0f) { wk1 = true; bigText = "За мною!"; bigT = 2.4f; Audio.play("scare", 0.5f) }
        if (cutT >= 5.0f) { cutStep = 7; cutT = 0f }
    }

    private fun cutBlueDoor(dt: Float) {
        bYaw = 180f; bPitch = 10f
        bz -= 2.6f * dt
        if (bz <= 0.5f) { Audio.play("break"); doorSpeed = 600f; doorTarget = 100f; flash = 0.5f; cutStep = 8; cutT = 0f }
    }

    private fun cutBlueOut(dt: Float) {
        bz -= 6f * dt; bPitch = 12f
        if (bz < -2.5f) {
            cut = false; phase = Phase.CHASE2; ck(); chaseState = 0; chaseT = 0f; chaseVisible = true
            bx = 2f; bz = -3.2f; bYaw = 90f; bPitch = 12f
            mx = -8f; mz = -3f; mm = MM.EARS; mBaseY = 0f
            yaw = 180f; pitch = 0f; camLift = 0f; camRoll = 0f; eyes = 0f; jumpT = 0f; canJump = false
            say("Монстр зліва! Тікай ПРАВОРУЧ!")
        }
    }

    private fun fenceArc(x: Float): Float {
        for (f in ChaseData.fences) { val d = abs(x - f); if (d < 1.6f) return 1.1f * cos(d / 1.6f * PI * 0.5f) }
        return 0f
    }

    private fun updateChase2(dt: Float, sh: Boolean) {
        if (jumpT > 0f) { jumpT -= dt; py = if (jumpT > 0f) 1.5f * sin(PI * (1f - jumpT / 0.8f)) else 0f }
        bVisible = true
        if (chaseState == 0) {
            if (pz < -1.2f) { chaseState = 1; chaseT = 0f; say("ТІКАЙ ПРАВОРУЧ!"); Audio.loop("tense", 0.8f) }
        } else {
            chaseT += dt
            if (chaseState == 1 && chaseT >= 3f) { chaseState = 2; mm = MM.TURBO; Audio.play("scream", 1f) }
        }
        // синій біжить попереду
        if (bx < px + 9f && bx < ChaseData.LAB_DOOR_X) bx += 5.4f * dt
        var lz = -6f
        for (l in ChaseData.lanes) if (bx >= l[0] && bx <= l[1]) lz = l[2]
        bz += (lz - bz) * min(1f, dt * 4f)
        bYaw = 90f; bPitch = 12f; bBaseY = fenceArc(bx)
        // монстр трохи повільніший за гравця
        if (mm == MM.TURBO) {
            val dx = px - mx; val dz = pz - mz; val d = max(0.01f, sqrt(dx * dx + dz * dz))
            mx += dx / d * 4.8f * dt; mz += dz / d * 4.8f * dt
            mYaw = atan2(dx, dz) * DEG; mBaseY = fenceArc(mx)
            if (d < 1.0f && abs(py - mBaseY) < 1.0f) die("Монстр тебе дістав")
        }
        // стрибок через загородження
        var near = false
        for (f in ChaseData.fences) if (f > px && f - px < 3.5f) near = true
        canJump = near && jumpT <= 0f
        if (sh && canJump) { jumpT = 0.8f; Audio.play("step", 1f) }
        if (px > ChaseData.LAB_DOOR_X - 2f) startLab()
    }

    // ================= ЕТАП 3: лабораторія =================
    private fun labPos(s0: Float): FloatArray {
        val r = curRoute; val n = r.size
        val s = max(0f, min(labCum[n - 1], s0))
        var i = 1
        while (i < n - 1 && labCum[i] < s) i++
        val a = r[i - 1]; val b = r[i]
        val seg = max(0.001f, labCum[i] - labCum[i - 1]); val t = (s - labCum[i - 1]) / seg
        return floatArrayOf(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, atan2(b[0] - a[0], b[1] - a[1]) * DEG)
    }

    private fun labProgress(x: Float, z: Float): Float {
        val r = curRoute; var best = 0f; var bd = 1e9f
        for (i in 1 until r.size) {
            val a = r[i - 1]; val b = r[i]
            val dx = b[0] - a[0]; val dz = b[1] - a[1]; val l2 = dx * dx + dz * dz
            val t = max(0f, min(1f, ((x - a[0]) * dx + (z - a[1]) * dz) / max(l2, 0.0001f)))
            val cx = a[0] + dx * t; val cz = a[1] + dz * t
            val d = (x - cx) * (x - cx) + (z - cz) * (z - cz)
            if (d < bd) { bd = d; best = labCum[i - 1] + t * sqrt(l2) }
        }
        return best
    }

    private fun stopS(): Float = labCum[6] + (LabData.STOP_X - LabData.route[6][0])

    private fun startLab() {
        Audio.stopAll(); Audio.loop("drone", 0.6f)
        scene = 2; phase = Phase.LAB; ck(); labState = 0
        curRoute = LabData.route; labCum = cumOf(curRoute); labLamps = LabData.lamps
        px = LabData.SPAWN_X; pz = LabData.SPAWN_Z; py = 0f; yaw = 180f; pitch = 0f
        ms = -24f; mm = MM.GONE; bs = 7f; bVisible = true
        hasSyringe = false; frozen = false; zapping = false; gibOn = false
        zapT = 0f; riseT = 0f; gibT = 0f
        canShoot = false; gunLevel = 0f; chaseVisible = false; jumpT = 0f; canJump = false
        fade = 0f; flash = 0.6f
        say("Біжи за синім!")
    }

    private fun updateLab(dt: Float, sh: Boolean) {
        val ps = labProgress(px, pz)
        val target = min(labCum[labCum.size - 1], ps + 8f)
        if (bs < target) bs += 5.3f * dt
        val bp = labPos(bs); bx = bp[0]; bz = bp[1]; bBaseY = 0f; bYaw = bp[2]; bPitch = 12f; bVisible = true
        zapping = labState == 2
        when (labState) {
            0 -> {
                ms += 4.8f * dt
                if (ms >= 0f) {
                    mm = MM.TURBO
                    val mp = labPos(ms); mx = mp[0]; mz = mp[1]; mBaseY = 0f; mYaw = mp[2]
                    if (ms >= stopS()) {
                        labState = 1; haltT = 3f; mm = MM.EARS
                        Audio.play("scream", 1f); say("Червона кнопка! Праворуч!")
                    } else if (dist(px, pz, mx, mz) < 1.0f) die("Монстр тебе дістав")
                }
            }
            1 -> {
                haltT -= dt
                if (haltT <= 0f) die("Не встиг натиснути кнопку")
            }
            2 -> {
                zapT += dt
                if (zapT >= 5f) { labState = 3; mm = MM.FALLEN; Audio.stopLoop("zap"); say("Монстр знепритомнів. Знайди синій шприц!") }
            }
            4 -> {
                if (sh && hasTaser) { if (dist(px, pz, mx, mz) < 3.2f) startRise() else say("Підійди ближче до монстра") }
            }
            5 -> {
                riseT += dt
                if (riseT >= 2.0f) {
                    labState = 6; gibT = 0f; spawnGibs(); mm = MM.GONE; flash = 1f
                    Audio.play("scare", 1f); Audio.play("splat", 1f); Audio.play("end", 1f)
                }
            }
            6 -> {
                gibT += dt; updateGibs(dt)
                if (gibT >= 3.0f) startMutant()
            }
        }
    }

    // ================= ЕТАП 4: монстр збирається в мутанта =================
    private fun startMutant() {
        cut = true; phase = Phase.CUT; cutStep = 9; cutT = 0f
        mutantOn = false; mutantScale = 0f; mutantSpikes = 0; wk1 = false; wk2 = false
        Audio.play("drone", 0.6f)
    }

    private fun cutMutant(dt: Float) {
        val t = cutT
        lookAtPoint(mx, 1.6f, mz, min(1f, dt * 2f))
        if (t < 2.8f) {
            val k = min(1f, dt * (1.2f + t))
            val sw = 0.4f * (1f - t / 2.8f)
            for (i in 0 until GIBN) {
                val o = i * 6
                val ang = t * 5f + i * 0.5f
                gib[o] += (mx + cos(ang) * sw - gib[o]) * k
                gib[o + 1] += (1.5f - gib[o + 1]) * k
                gib[o + 2] += (mz + sin(ang) * sw - gib[o + 2]) * k
            }
            if (!wk1 && t > 0.6f) { wk1 = true; Audio.play("shock", 0.6f) }
        } else {
            if (!mutantOn) { mutantOn = true; gibOn = false; flash = 0.8f; Audio.play("scare", 1f); Audio.play("end", 1f) }
            val k = max(0f, min(1f, (t - 2.8f) / 2.5f)); val sm = k * k * (3f - 2f * k)
            mutantScale = 0.15f + 0.85f * sm
            yaw += sin(time * 40f) * 0.25f
            val sp = if (t >= 4.6f) 3 else if (t >= 3.9f) 2 else if (t >= 3.2f) 1 else 0
            if (sp != mutantSpikes) { mutantSpikes = sp; Audio.play("splat", 0.8f); flash = 0.4f }
            if (!wk2 && t >= 4.6f) { wk2 = true; Audio.play("scream", 1f) }
            if (t >= 6.8f) startConfront()
        }
    }

    // ================= ЕТАП 5: мутант, тупик, бійка, квартира, діалог, двері =================
    fun startDialogue(lines: List<Pair<Int, String>>, auto: Boolean) {
        dlgQ.clear(); dlgQ.addAll(lines); dlgAuto = auto; dlgActive = true; nextLine()
    }

    private fun nextLine() {
        if (dlgQ.isEmpty()) { dlgActive = false; dlgSpeaker = 0; dlgFull = ""; dlgDone = false; return }
        val l = dlgQ.removeAt(0)
        dlgSpeaker = l.first; dlgFull = l.second; dlgShown = 0f; dlgDone = false; dlgWait = 0f
    }

    private fun updateDialogue(dt: Float) {
        val np = nextPressed; nextPressed = false
        if (!dlgActive) return
        if (!dlgDone) {
            val before = dlgShown.toInt()
            dlgShown += 30f * dt
            if (np) dlgShown = dlgFull.length.toFloat()
            if (dlgShown.toInt() / 3 != before / 3) Audio.play("beep", 0.1f)
            if (dlgShown >= dlgFull.length) { dlgShown = dlgFull.length.toFloat(); dlgDone = true; dlgWait = 0f }
        } else {
            dlgWait += dt
            if (np || (dlgAuto && dlgWait > 1.3f)) nextLine()
        }
    }

    fun dialogueText(): String = dlgFull.substring(0, max(0, min(dlgFull.length, dlgShown.toInt())))

    private fun startConfront() {
        cutStep = 10; cutT = 0f; confSub = 0; cutMark = 0f; cutShock = false; wk1 = false; wk2 = false
        px = 36.0f; pz = 10.5f; py = 0f; yaw = 270f; pitch = 0f; camRoll = 0f; camLift = 0f; eyes = 0f
        mx = 31.5f; mz = 10.5f
        bx = 27.5f; bz = 10.5f; bBaseY = 0f; bYaw = 90f; bPitch = 0f; bVisible = true
        mutantOn = true; mutantScale = 1f; mutantSpikes = 3; gibOn = false
        hasTaser = true; dropOn = false; caveOn = false; zapping = false
        Audio.stopAll(); Audio.loop("drone", 0.5f)
    }

    private fun cutConfront(dt: Float) {
        val t = cutT
        when (confSub) {
            0 -> {
                px -= 2.0f * dt
                lookAtPoint(mx, 2.2f, mz, min(1f, dt * 3f))
                if (px <= mx + 2.4f) { confSub = 1; cutMark = t; Audio.play("shock", 1f); flash = 1f }
            }
            1 -> {
                lookAtPoint(mx, 2.2f, mz, min(1f, dt * 3f))
                if (t - cutMark > 0.7f) {
                    confSub = 2; hasTaser = false; dropOn = true; dropX = px - 0.9f; dropZ = pz + 0.35f
                    Audio.play("thud", 0.7f)
                    startDialogue(listOf(2 to "На мене це більше не діє.", 2 to "Тікай. Рахую до 3."), true)
                }
            }
            2 -> { if (!dlgActive) { confSub = 3; cutMark = t; bigText = "1"; bigT = 0.9f; Audio.play("beep", 0.4f) } }
            3 -> {
                if (bx > 23.0f) { bx -= 6.0f * dt; bYaw = 270f; bPitch = 14f } else bPitch = 0f
                val c3 = t - cutMark
                if (c3 > 1.0f && !wk1) { wk1 = true; bigText = "2"; bigT = 0.9f; Audio.play("beep", 0.4f) }
                if (c3 > 2.0f && !wk2) { wk2 = true; bigText = "3"; bigT = 0.9f; Audio.play("beep", 0.4f) }
                if (c3 >= 3.0f) { confSub = 4; cutMark = t; Audio.play("scream", 0.8f) }
            }
            4 -> {
                if (bx > 23.0f) { bx -= 6.0f * dt; bYaw = 270f; bPitch = 14f } else bPitch = 0f
                if (mx < 32.6f) mx += 2.4f * dt
                if (mx >= 32.6f) { confSub = 5; cutMark = t; jx0 = px; Audio.play("step", 1f) }
            }
            5 -> {
                val k = min(1f, (t - cutMark) / 0.9f)
                px = jx0 - (jx0 - 30.8f) * k; py = 3.4f * sin(PI * k)
                pitch = 25f - 50f * k
                if (k >= 0.5f && !cutShock) { cutShock = true; flash = 0.5f; Audio.play("thud", 0.5f) }
                if (k >= 1f) { confSub = 6; cutMark = t; py = 0f; pitch = 0f }
            }
            6 -> {
                if (px > 24.4f) px -= 5.0f * dt
                if (px <= 26.5f && !caveOn) { caveOn = true; Audio.play("break", 1f); flash = 0.8f }
                if (px <= 24.4f) { confSub = 7; cutMark = t }
            }
            7 -> {
                if (mx - px > 1.3f) mx -= 6.0f * dt
                else { confSub = 8; cutMark = t; Audio.play("scream", 1f); flash = 0.6f }
            }
            8 -> {
                val g8 = t - cutMark
                py = min(0.6f, g8 * 0.6f); pitch = 14f; camRoll = sin(time * 28f) * 2f
                if (g8 >= 1.6f) { confSub = 9; cutMark = t; Audio.play("thud", 1f); flash = 1f }
            }
            9 -> {
                val g9 = t - cutMark
                px = max(22.6f, px - 4f * dt); py = max(0f, 0.6f * (1f - g9 / 0.5f)); camRoll = 70f * min(1f, g9 / 0.4f); pitch = -20f
                if (g9 >= 0.8f) { confSub = 10; cutMark = t; lastHit = 0f; Audio.play("scream", 0.8f) }
            }
            else -> cutFight(dt)
        }
    }

    private fun cutFight(dt: Float) {
        val f = cutT - cutMark
        val tx = px + 1.7f + sin(time * 9f) * 0.25f
        mx += (tx - mx) * min(1f, dt * 2f)
        bx += (mx - 0.9f - bx) * min(1f, dt * 4f); bz = pz + sin(time * 13f) * 0.35f
        bYaw = 90f + sin(time * 12f) * 30f; bPitch = sin(time * 10f) * 16f
        if (f - lastHit > 0.55f) { lastHit = f; Audio.play(if (((f * 3f).toInt() % 2) == 0) "scream" else "thud", 0.7f) }
        eyes = if (f < 0.8f) f / 0.8f * 0.9f
        else if (f < 1.5f) 0.9f * (1f - (f - 0.8f) / 0.7f)
        else if (f < 2.3f) (f - 1.5f) / 0.8f * 0.9f
        else if (f < 3.0f) 0.9f * (1f - (f - 2.3f) / 0.7f)
        else min(1f, 0.0f + (f - 3.0f) / 2.0f)
        if (f >= 6.0f) toApartment2()
    }

    private fun toApartment2() {
        Audio.stopAll(); Audio.loop("drone", 0.5f)
        scene = 0; chaseVisible = false; mutantOn = false; caveOn = false; dropOn = false; gibOn = false
        px = 0f; pz = 2.6f; py = 0f; yaw = 0f; pitch = -15f; camRoll = 75f; camLift = -1.2f; flash = 0f; fade = 0f
        mm = MM.GONE
        bVisible = true; bx = 1.2f; bz = 3.6f; bBaseY = 0.18f; bYaw = 60f; bPitch = -90f
        hasTaser = true
        doorAng = 0f; doorTarget = 0f; doorSpeed = 160f
        cutStep = 11; cutT = 0f
    }

    private fun cutAptWake() {
        eyes = max(0f, 1f - cutT / 2.2f)
        val k = max(0f, min(1f, (cutT - 1.2f) / 3.0f)); val sm = k * k * (3f - 2f * k)
        camLift = -1.2f * (1f - sm); camRoll = 75f * (1f - sm); pitch = -15f * (1f - sm)
        if (cutT >= 5.0f) {
            cut = false; phase = Phase.APT5; ck(); apState = 0; camLift = 0f; camRoll = 0f; eyes = 0f; pitch = 0f
            say("Синій без свідомості. Вдар його шокером")
        }
    }

    private fun reviveBlue() {
        Audio.play("shock", 1f); flash = 0.8f
        cut = true; phase = Phase.CUT; cutStep = 12; cutT = 0f; cutSub = 0
    }

    private fun cutRevive(dt: Float) {
        val t = cutT
        when (cutSub) {
            0 -> {
                val k = min(1f, t / 1.4f)
                bPitch = -90f * (1f - k); bBaseY = 0.18f * (1f - k)
                lookAtPoint(bx, 1.0f, bz, min(1f, dt * 3f))
                if (t >= 1.8f) { cutSub = 1; cutMark = t }
            }
            1 -> {
                val dx = 0.1f - bx; val dz = 1.0f - bz; val d = max(0.01f, sqrt(dx * dx + dz * dz))
                if (d > 0.08f) { bx += dx / d * 0.9f * dt; bz += dz / d * 0.9f * dt }
                bYaw = atan2(dx, dz) * DEG + sin(time * 3f) * 8f; bPitch = sin(time * 3f) * 6f
                lookAtPoint(bx, 1.4f, bz, min(1f, dt * 2f))
                if (d <= 0.08f || t - cutMark > 6f) { cutSub = 2; cutMark = t }
            }
            2 -> {
                var dy = 0f - bYaw
                while (dy > 180f) dy -= 360f
                while (dy < -180f) dy += 360f
                bYaw += dy * min(1f, dt * 4f); bPitch *= 0.9f
                lookAtPoint(bx, 1.5f, bz, min(1f, dt * 2f))
                if (t - cutMark > 1.0f) {
                    cutSub = 3
                    startDialogue(listOf(
                        1 to "Він мене покалічив...",
                        1 to "Коли ти нарешті прокинувся, я хотів підійти до тебе. З останніх сил я дотягнувся.",
                        1 to "Він побіг до твого іншого сусіда. Він уже вбив увесь будинок.",
                        1 to "Поліція його розслідує.",
                        1 to "Наша задача: прикінчити його. Раз і назавжди."
                    ), false)
                }
            }
            else -> {
                if (!dlgActive) {
                    cut = false; phase = Phase.APT5; apState = 1; apT = 0f; apKnock = 0f; bYaw = 0f; bPitch = 0f
                    say("Щось б'є у двері...")
                }
            }
        }
    }

    private fun updateApt5(dt: Float) {
        apT += dt
        if (apState == 1) {
            doorAng = 4f * sin(time * 35f) * min(1f, apT / 2f)
            if (apT - apKnock > 1.1f) { apKnock = apT; Audio.play("knock", 1f) }
        }
    }

    private fun startHold() {
        cut = true; phase = Phase.CUT; cutStep = 14; cutT = 0f; cutSub = 0; cutMark = 0f
        Audio.play("thud", 0.6f)
    }

    private fun cutDoor(dt: Float) {
        val t = cutT
        if (t < 2.8f) {
            doorAng = 6f * sin(time * 40f) * (0.4f + t / 2.8f)
            camRoll = sin(time * 33f) * 1.5f; pitch = 0f
            pz = max(1.4f, pz - 0.5f * dt)
            lookAtPoint(0f, 1.3f, 0f, min(1f, dt * 3f))
            if (t - cutMark > 0.5f) { cutMark = t; Audio.play("knock", 1f) }
        } else if (cutSub == 0) {
            cutSub = 1; cutMark = t
            doorSpeed = 600f; doorTarget = 100f; Audio.play("break", 1f); flash = 1f
            bPitch = -90f; bBaseY = 0.2f; bx = 0.1f; bz = 0.9f
            mutantOn = true; mutantScale = 0.85f; mutantSpikes = 3; mx = 0f; mz = -1.2f; mm = MM.GONE
            Audio.play("scream", 1f)
        } else if (cutSub == 1) {
            if (pz - mz > 1.1f) mz += 7f * dt
            else { cutSub = 2; cutMark = t; Audio.play("scare", 1f) }
        } else {
            val g2 = t - cutMark
            py = min(0.6f, g2 * 0.7f); pitch = 16f; camRoll = sin(time * 28f) * 2f
            if (g2 > 0.8f) fade = min(1f, (g2 - 0.8f) / 1.0f)
            if (g2 >= 2.0f) startCarry()
        }
    }

    // ================= ЕТАП 6: кислота, код 7812, погоня =================
    private fun startCarry() {
        cut = true; phase = Phase.CUT; cutStep = 15; cutT = 0f
        scene = 0; chaseVisible = true; dropOn = false
        Audio.stopAll(); Audio.loop("tense", 0.6f)
        px = 2f; pz = -3f; py = 0.6f; yaw = 90f; pitch = 5f; camRoll = 0f; camLift = 0f; eyes = 0f; fade = 0f
        mutantOn = true; mutantScale = 1f; mutantSpikes = 3; mutantTilt = 0f; mutantYawOff = 0f
        mx = px + 1.4f; mz = pz; mm = MM.GONE; bVisible = false
    }

    private fun cutCarry(dt: Float) {
        px += 6f * dt; mx = px + 1.4f
        camRoll = sin(time * 10f) * 1.5f
        lookAtPoint(mx, 2.4f, mz, min(1f, dt * 3f))
        if (cutT > 6f) { eyes = min(1f, (cutT - 6f) / 1.5f); if (eyes >= 1f) startAcid() }
    }

    private fun startAcid() {
        Audio.stopAll(); Audio.loop("drone", 0.6f)
        scene = 3; chaseVisible = false
        curRoute = Lab2Data.route; labCum = cumOf(curRoute); labLamps = Lab2Data.lamps
        cutStep = 16; cutT = 0f; cutSub = 0; eyes = 0f; redOverlay = 0f; fade = 0f; flash = 0f
        mutantOn = true; mutantScale = 1f; mutantSpikes = 3; mutantTilt = 0f; mutantYawOff = 0f
        mx = 9f; mz = 8.3f; mm = MM.GONE; mBaseY = 0f
        px = 9f; pz = 6.0f; py = 2.4f; yaw = 0f; pitch = 8f; camRoll = 0f; camLift = 0f
        bVisible = false; pdoorClosed = true; cdoorClosed = false; sparkOn = false
        Audio.play("scare", 0.6f)
    }

    private fun cutAcid(dt: Float) {
        val t = cutT
        if (t < 1.5f) {
            camRoll = sin(time * 20f) * 1.5f
        } else if (t < 2.5f) {
            mutantTilt = 25f * (t - 1.5f)
        } else if (t < 3.0f) {
            if (cutSub == 0) { cutSub = 1; Audio.play("splat", 1f) }
            val k = (t - 2.5f) / 0.5f
            py = 2.4f - 3.2f * k; pitch = 8f - 70f * k; redOverlay = 0.9f * k
        } else if (t < 6.0f) {
            py = -0.8f + sin(time * 2f) * 0.15f; pitch = -30f + sin(time * 1.3f) * 10f; camRoll = sin(time * 1.1f) * 8f
            redOverlay = 0.9f; mutantOn = false
            eyes = max(0f, min(1f, (t - 4.0f) / 2.0f))
        } else if (cutSub == 1) {
            cutSub = 2; eyes = 0f; mutantOn = false
            bVisible = true; bx = 9f; bz = 8.6f; bBaseY = 0f; bYaw = 180f; bPitch = 0f
            px = 9f; pz = 7.4f; py = 1.5f; yaw = 0f; pitch = 0f; camRoll = 0f
            Audio.play("scare", 0.7f); flash = 0.5f
        } else {
            redOverlay = max(0f, redOverlay - dt * 0.6f)
            lookAtPoint(bx, 1.6f, bz, min(1f, dt * 3f))
            py = max(0f, py - dt * 0.8f)
            if (cutSub == 2 && t > 7.2f) {
                cutSub = 3
                startDialogue(listOf(
                    1 to "Швидше за мною! Я знаю, як його знищити!",
                    1 to "Ми підірвемо всю лабораторію, де він мешкає. Це вб'є його помічників.",
                    1 to "І тоді ми зможемо це зупинити.",
                    3 to "Які ще помічники, до біса?!",
                    1 to "У нього кіборги-помічники. Після вибуху вони автоматично б'ються."
                ), false)
            }
            if (cutSub == 3 && !dlgActive) {
                cut = false; phase = Phase.LAB2; ck(); l2State = 0; py = 0f; pitch = 0f; camRoll = 0f
                bs = labProgress(bx, bz); say("Біжи за синім!")
            }
        }
    }

    private fun updateLab2(dt: Float) {
        val ps = labProgress(px, pz)
        val k = pendingPin; pendingPin = ' '
        if (pinMode == 2 && k != ' ') {
            when (k) {
                'X' -> pinMode = 0
                'B' -> if (pinShown.isNotEmpty()) pinShown = pinShown.dropLast(1)
                'C' -> { if (pinShown == "7812") startFinale() else { say("Невірний пароль"); pinShown = ""; Audio.play("thud", 0.5f) } }
                else -> if (pinShown.length < 4) { pinShown += k; Audio.play("beep", 0.5f) }
            }
        }
        when (l2State) {
            0 -> {
                val sPin = labProgress(Lab2Data.PDOOR_X, Lab2Data.PDOOR_Z)
                val target = min(sPin - 2.0f, ps + 8f)
                if (bs < target) bs += 5.3f * dt
                val bp = labPos(bs); bx = bp[0]; bz = bp[1]; bBaseY = 0f; bYaw = bp[2]; bPitch = 12f; bVisible = true
                if (ps >= sPin - 5f) startPin()
            }
            1 -> {
                val sPin = labProgress(Lab2Data.PDOOR_X, Lab2Data.PDOOR_Z)
                val sb = ps - 3.5f
                if (bs < sb) bs += 5.3f * dt
                val bp = labPos(bs); bx = bp[0]; bz = bp[1]; bBaseY = 0f; bYaw = bp[2]; bPitch = 12f
                if (ps >= sPin + 60f) startAmbush()
            }
            3 -> {
                ms += 4.9f * dt
                val sDoor = labProgress(Lab2Data.CDOOR_X, Lab2Data.CDOOR_Z)
                if (cdoorClosed && ms > sDoor - 1.4f) ms = sDoor - 1.4f
                val mp = labPos(ms); mx = mp[0]; mz = mp[1]; mBaseY = 0f
                if (!cdoorClosed && px > Lab2Data.CDOOR_X + 2.5f) { cdoorClosed = true; Audio.play("thud", 1f); l2State = 4; say("Двері зачинились! Знайди комп'ютер") }
                else if (!cdoorClosed && dist(px, pz, mx, mz) < 1.0f) die("Мутант тебе дістав")
            }
            4 -> {
                val sDoor = labProgress(Lab2Data.CDOOR_X, Lab2Data.CDOOR_Z)
                ms = min(ms + 4.9f * dt, sDoor - 1.4f)
                val mp = labPos(ms); mx = mp[0]; mz = mp[1]
                mutantYawOff = sin(time * 20f) * 6f
                if (time - apKnock > 0.9f) { apKnock = time; Audio.play("knock", 1f) }
            }
        }
    }

    private fun startPin() {
        cut = true; phase = Phase.CUT; cutStep = 17; cutT = 0f; cutSub = 0; cutMark = 0f; pinShown = ""
    }

    private fun cutPin(dt: Float) {
        val t = cutT
        lookAtPoint(bx, 1.4f, bz, min(1f, dt * 3f))
        when (cutSub) {
            0 -> {
                val dx = 21.2f - bx; val dz = 6.6f - bz; val d = max(0.01f, sqrt(dx * dx + dz * dz))
                if (d > 0.1f && t < 6f) { bx += dx / d * 3f * dt; bz += dz / d * 3f * dt; bYaw = atan2(dx, dz) * DEG; bPitch = 8f }
                else { cutSub = 1; cutMark = t; pinMode = 1; pinShown = ""; bYaw = 180f; bPitch = 0f }
            }
            1 -> {
                val n = ((t - cutMark) / 0.9f).toInt()
                val txt = "7812".substring(0, min(4, n))
                if (txt.length != pinShown.length) { pinShown = txt; Audio.play("beep", 0.6f) }
                if (t - cutMark >= 4.6f) { cutSub = 2; cutMark = t; pinMode = 0; pdoorClosed = false; Audio.play("thud", 1f); say("Двері відчинились") }
            }
            else -> {
                if (t - cutMark > 1.0f) { cut = false; phase = Phase.LAB2; l2State = 1; bs = labProgress(bx, bz) }
            }
        }
    }

    private fun startAmbush() {
        cut = true; phase = Phase.CUT; cutStep = 18; cutT = 0f; cutSub = 0
        ambS = labProgress(px, pz) - 3.5f
        val bp = labPos(ambS); bx = bp[0]; bz = bp[1]; bBaseY = 0f; bYaw = bp[2]; bPitch = 0f; bVisible = true
        ms = ambS - 8f
        val mp = labPos(ms); mx = mp[0]; mz = mp[1]
        mutantOn = true; mutantScale = 1f; mutantSpikes = 3; mm = MM.GONE; mBaseY = 0f
        Audio.play("break", 1f); Audio.play("scream", 1f); flash = 0.6f
    }

    private fun cutAmbush(dt: Float) {
        when (cutSub) {
            0 -> {
                ms += 8f * dt
                val mp = labPos(ms); mx = mp[0]; mz = mp[1]
                lookAtPoint(mx, 1.8f, mz, min(1f, dt * 3f))
                if (ms >= ambS - 1.0f) { cutSub = 1; cutMark = cutT; Audio.play("scream", 1f) }
            }
            1 -> {
                val g1 = cutT - cutMark
                bBaseY = min(1.0f, g1 * 1.2f); bPitch = -20f
                lookAtPoint(bx, 1.8f, bz, min(1f, dt * 3f))
                if (g1 >= 1.6f) { cutSub = 2; cutMark = cutT; bPitch = -90f; bBaseY = 0.2f; Audio.play("thud", 1f); Audio.play("shock", 0.7f); flash = 0.8f }
            }
            else -> {
                lookAtPoint(mx, 1.8f, mz, min(1f, dt * 3f))
                if (cutT - cutMark > 1.2f) {
                    cut = false; phase = Phase.LAB2; l2State = 3; ms = ambS - 3f
                    Audio.loop("tense", 0.7f); say("ТІКАЙ!")
                }
            }
        }
    }

    // ================= ЕТАП 7: комп'ютер, динаміт, велосипед, вибух =================
    private fun startFinale() {
        pinMode = 0
        cut = true; phase = Phase.CUT; cutStep = 19; cutT = 0f; cutSub = 0; cutMark = 0f; cutShock = false; wk1 = false
        cdoorClosed = false; Audio.play("break", 1f); flash = 0.8f
        mutantOn = true; mutantScale = 1f; mutantSpikes = 3; mm = MM.GONE; mBaseY = 0f; mutantYawOff = 0f
        mx = Lab2Data.CDOOR_X - 0.6f; mz = Lab2Data.CDOOR_Z
        px = 78.4f; pz = 61.5f; py = 0f; yaw = 270f; pitch = 0f
        Audio.play("scream", 1f)
    }

    private fun cutFinale(dt: Float) {
        val t = cutT
        when (cutSub) {
            0 -> {
                mx += 2.5f * dt
                lookAtPoint(mx, 2.0f, mz, min(1f, dt * 3f))
                if (mx >= 72.5f) {
                    cutSub = 1; cutMark = t; sparkOn = true; sparkT = 0f
                    Audio.loop("hiss", 0.7f); say("Чути шипіння... вогонь іде до динаміту")
                }
            }
            1 -> {
                mutantYawOff = sin((t - cutMark) * 3f) * 55f
                sparkT += dt
                lookAtPoint(mx, 2.0f, mz, min(1f, dt * 2f))
                if (t - cutMark >= 2.6f) { cutSub = 2; mutantYawOff = 0f }
            }
            2 -> {
                sparkT += dt
                px -= 5.0f * dt
                yaw += (270f - yaw) * min(1f, dt * 4f); pitch += (0f - pitch) * min(1f, dt * 4f)
                if (!cutShock && px < mx - 0.3f) { cutShock = true; Audio.play("scream", 1f) }
                if (cutShock && mx < 78.6f) mx += 6.5f * dt
                if (cutShock && mx >= 78.6f && !wk1) {
                    wk1 = true; mutantOn = false; mm = MM.EARS; mx = 78.8f; mz = 61.5f; mBaseY = 0f; mYaw = 270f
                    Audio.play("shock", 1f); flash = 0.8f
                }
                if (px <= 63.5f) { cutSub = 3; cutMark = t; cdoorClosed = true; Audio.play("thud", 1f) }
            }
            else -> {
                sparkT += dt
                fade = min(1f, (t - cutMark) / 1.0f)
                if (fade >= 1f) startBike()
            }
        }
    }

    private fun startBike() {
        Audio.stopAll(); Audio.loop("tense", 0.6f)
        scene = 0; chaseVisible = true; mutantOn = false; mm = MM.GONE; sparkOn = false; bVisible = false
        px = 228f; pz = -8f; py = 0f; yaw = 270f; pitch = 0f; camLift = 0f; camRoll = 0f; eyes = 0f; flash = 0f
        cut = false; phase = Phase.BIKE; ck(); onBike = false; boomT = 26f; fade = 1f
        say("Лабораторія зараз вибухне! До велосипеда!")
    }

    private fun updateBike(dt: Float) {
        if (fade > 0f) fade = max(0f, fade - dt)
        boomT -= dt; keyTimer = max(0f, boomT)
        if (onBike) py = fenceArc(px)
        if (boomT <= 0f) {
            if (px > 127f) die("Тебе зачепив вибух", true) else startBoom()
        }
    }

    private fun startBoom() {
        cut = true; phase = Phase.CUT; cutStep = 20; cutT = 0f; cutSub = 0; onBike = false; keyTimer = -1f; cutShock = false
        Audio.stopAll()
    }

    private fun cutBoom(dt: Float) {
        val t = cutT
        py = 0f
        lookAtPoint(247f, 6f, -9f, min(1f, dt * 5f))
        if (t >= 0.5f && cutSub == 0) {
            cutSub = 1; boomOn = true; boomScale = 1f; flash = 1f
            Audio.play("end", 1f); Audio.play("break", 1f); Audio.play("scare", 0.8f)
        }
        if (boomOn) { boomScale = 1f + 70f * min(1f, (t - 0.5f) / 2.5f); yaw += sin(time * 60f) * 0.4f }
        if (t >= 3.2f && cutSub == 1) { cutSub = 2; cutMark = t; remoteOn = true; remoteBtn = 0f; say("Пульт у кишені...") }
        if (cutSub == 2 && t - cutMark > 1.4f) { cutSub = 3; cutMark = t; remoteBtn = 1f; Audio.play("beep", 1f); Audio.play("thud", 0.6f) }
        if (cutSub == 3) {
            val g3 = t - cutMark
            if (g3 > 0.5f && !cutShock) { cutShock = true; boomOn = true; boomScale = 1f; flash = 1f; Audio.play("end", 1f); Audio.play("break", 1f) }
            if (cutShock) { boomScale = 1f + 110f * min(1f, (g3 - 0.5f) / 2.5f); yaw += sin(time * 60f) * 0.5f }
            if (g3 >= 3.6f) { remoteOn = false; startTrap() }
        }
    }

    // ================= ЕТАП 8: монстр на чотирьох, пастка, арена зі статуями =================
    private fun startTrap() {
        cutStep = 21; cutT = 0f; cutSub = 0; cutMark = 0f; lastHit = 0f; cutShock = false; boomOn = false
        flash = 0f; yaw = 90f; pitch = 0f; trapPx = px; trapPz = pz
        mx = px + 70f; mz = pz; mBaseY = 0f; mm = MM.CRAWL; mutantOn = false
        Audio.loop("tense", 0.8f)
    }

    private fun cutTrap(dt: Float) {
        val t = cutT
        mYaw = atan2(px - mx, pz - mz) * DEG
        when (cutSub) {
            0 -> {
                if (mx - px > 3.6f) mx -= 14f * dt else { cutSub = 1; cutMark = t }
                lookAtPoint(mx, 1.0f, mz, min(1f, dt * 4f))
            }
            1 -> {
                val g1 = t - cutMark
                if (g1 - lastHit > 0.35f) { lastHit = g1; Audio.play("thud", 0.9f); flash = 0.2f }
                camRoll = sin(time * 40f) * 1.2f
                if (g1 > 2.2f) { cutSub = 2; cutMark = t }
            }
            2 -> {
                val g2 = t - cutMark
                yaw += (270f - yaw) * min(1f, dt * 3f); camRoll = 0f
                if (g2 < 1.0f) px -= 4f * dt
                else if (!cutShock) { cutShock = true; Audio.play("thud", 1f); flash = 0.6f }
                if (mm == MM.CRAWL && t - cutMark - 0.0f > 0f && ((t * 3f).toInt() % 2) == 0 && t - lastHit > 0.35f) { lastHit = t; Audio.play("thud", 0.7f) }
                if (g2 > 2.0f) { cutSub = 3; cutMark = t }
            }
            else -> {
                val g3 = t - cutMark
                py = 9f * min(1f, g3 / 3f); pitch = 40f * min(1f, g3 / 1.5f); flash = min(1f, g3 / 3f)
                if (g3 > 3.2f) startArena()
            }
        }
    }

    private fun startArena() {
        Audio.stopAll(); Audio.loop("drone", 0.5f)
        scene = 4; chaseVisible = false; boomOn = false; mm = MM.GONE; mutantOn = false; bVisible = false
        labLamps = arrayOf(floatArrayOf(4f, 4f), floatArrayOf(24f, 4f), floatArrayOf(4f, 20f), floatArrayOf(24f, 20f))
        px = 12f; pz = 20.5f; py = 0f; yaw = 180f; pitch = 0f; camRoll = 0f; camLift = 0f; flash = 1f; fade = 0f
        cut = false; phase = Phase.ARENA; ck(); arenaDone = false
        for (i in 0..3) { stPos[i] = 6f; stTgt[i] = 6f; stPressed[i] = false }
        cubeX = 22.2f; cubeZ = 21.5f; cubeHeld = false
        say("Передвинь усі 4 статуї")
    }

    private fun pushStatue(i: Int) {
        val locked = (i == 0 && stPressed[1] && !stPressed[2]) || (i == 3 && stPressed[2] && !stPressed[0])
        if (stPressed[i]) say("Вона вже на місці")
        else if (locked) { Audio.play("thud", 0.8f); say("Статуя не рухається") }
        else { stPressed[i] = true; stTgt[i] = 9f; Audio.play("thud", 0.6f); say("Статуя ${i + 1} посунулась") }
    }

    private fun updateArena(dt: Float) {
        for (i in 0..3) { val d = stTgt[i] - stPos[i]; if (abs(d) > 0.01f) stPos[i] += max(-2.5f * dt, min(2.5f * dt, d)) }
        if (cubeHeld) { cubeX = px + sin(yaw / DEG) * 1.1f; cubeZ = pz + cos(yaw / DEG) * 1.1f }
        val cubeOn = !cubeHeld && dist(cubeX, cubeZ, stX[0], 9f) < 1.9f
        if (!stPressed[3] && stPressed[0] && !cubeOn && dist(px, pz, stX[3], 7.5f) < 4.2f) {
            stPressed[0] = false; stTgt[0] = 6f; Audio.play("thud", 0.9f); say("Перша статуя відсунулась назад!")
        }
        if (!arenaDone && stPressed[0] && stPressed[1] && stPressed[2] && stPressed[3]) {
            arenaDone = true
            cut = true; phase = Phase.CUT; cutStep = 22; cutT = 0f; cutSub = 0; lastHit = 0f
            Audio.play("end", 0.6f); say("Усі статуї на місці!")
        }
    }

    private fun cutReturn(dt: Float) {
        val t = cutT
        when (cutSub) {
            0 -> {
                flash = min(1f, t / 2f)
                if (t >= 2.2f) {
                    Audio.stopAll(); Audio.loop("tense", 0.7f)
                    scene = 0; chaseVisible = true
                    px = trapPx; pz = trapPz; py = 0f; yaw = 270f; pitch = 0f; camRoll = 0f
                    mm = MM.CRAWL; mx = px + 3.6f; mz = pz; mBaseY = 0f; flash = 0f
                    cutSub = 1; cutMark = t
                }
            }
            1 -> {
                mYaw = atan2(px - mx, pz - mz) * DEG
                if (t - cutMark - lastHit > 0.35f) { lastHit = t - cutMark; Audio.play("thud", 0.9f) }
                if (t - cutMark > 2.0f) { cutSub = 2; cutMark = t; mm = MM.GONE; flash = 1f; Audio.play("scare", 1f) }
            }
            else -> {
                if (t - cutMark > 1.5f) startTower()
            }
        }
    }

    // ================= ЕТАП 9: під'їзд, портал, 10 кнопок, головоломки =================
    private fun towerPos(s0: Float): FloatArray {
        val s = max(0f, s0)
        val fl = (s / perFloorLen).toInt(); var r = s - fl * perFloorLen
        for (i in 0 until 6) {
            val a = perFloorPts[i]; val b = if (i == 5) floatArrayOf(-0.8f, 3f, 1.5f) else perFloorPts[i + 1]
            val dx = b[0] - a[0]; val dy = b[1] - a[1]; val dz = b[2] - a[2]; val l = sqrt(dx * dx + dy * dy + dz * dz)
            if (r <= l || i == 5) {
                val t = if (l > 0.001f) min(1f, r / l) else 0f
                return floatArrayOf(a[0] + dx * t, a[1] + dy * t + 3f * fl, a[2] + dz * t, atan2(dx, dz) * DEG)
            }
            r -= l
        }
        return floatArrayOf(0f, 0f, 0f, 0f)
    }

    private fun startTower() {
        Audio.stopAll(); Audio.loop("drone", 0.6f)
        cut = false; phase = Phase.TOWER; ck(); scene = 1; towerMode = true; towerFloors = 5f; chaseOn = false; chaseVisible = false
        mm = MM.GONE; mutantOn = false; bVisible = false; boomOn = false
        px = 0f; pz = 1.2f; py = 0f; yaw = 180f; pitch = 0f; camRoll = 0f; camLift = 0f; flash = 0f; fade = 0f; timeScale = 1f
        for (i in 0..2) { dOpen4[i] = false; dOpen5[i] = false; doneDoor5[i] = false }
        exitDoor = rnd.nextInt(3); portalDoor = -1; chaseDelay = -1f; pzKind = 0
        say("Піднімайся на 5-й поверх і перевір усі двері")
    }

    private fun updateTower(dt: Float) {
        py += (groundY(px, pz, py) - py) * min(1f, dt * 12f)
        val lim = 3f * (towerFloors - 0.01f).toInt() + 0.4f
        if (py > lim) { px = tsx; pz = tsz } else { tsx = px; tsz = pz }
        if (pzKind > 0) { updatePuzzle(dt); return }
        if (chaseOn) { updateTowerChase(dt); return }
        if (chaseDelay >= 0f) { chaseDelay -= dt; if (chaseDelay < 0f) startTowerChase() }
    }

    private fun openDoor4(i: Int) {
        dOpen4[i] = true; Audio.play("thud", 0.8f)
        if (i == exitDoor) { portalDoor = i; Audio.play("scare", 0.5f); say("За дверима великий портал! Зайди в нього") }
        else say("Лежить сусід. Мертвий.")
    }

    private fun startButtons() {
        Audio.stopAll(); Audio.loop("drone", 0.6f)
        scene = 5; towerMode = false; phase = Phase.BTN
        labLamps = arrayOf(floatArrayOf(6f, 4f), floatArrayOf(3f, 7f), floatArrayOf(9f, 7f))
        px = 6f; pz = 1.5f; py = 0f; yaw = 0f; pitch = 0f; flash = 1f
        wallShrink = 0f; wallTarget = 0f; correctBtn = rnd.nextInt(10)
        for (i in 0..9) btnDown[i] = false
        say("Знайди одну правильну кнопку з десяти")
    }

    private fun pressButton(i: Int) {
        if (i == correctBtn) { Audio.play("end", 0.6f); cut = true; phase = Phase.CUT; cutStep = 23; cutT = 0f; cutSub = 0; return }
        btnDown[i] = true; wallTarget += 1.1f
        Audio.play("shock", 0.8f); Audio.play("thud", 1f); flash = 0.3f; say("Неправильно! Стіни зсуваються")
    }

    private fun updateBtn(dt: Float) {
        wallShrink += (wallTarget - wallShrink) * min(1f, dt * 3f)
        if (12f - wallShrink < 1.0f) die("Тебе розчавили стіни")
    }

    private fun cutTowerBack(dt: Float) {
        val t = cutT
        if (cutSub == 0) {
            flash = min(1f, t / 1.0f)
            if (t >= 1.0f) {
                Audio.stopAll(); Audio.loop("drone", 0.6f)
                scene = 1; towerMode = true; towerFloors = 5f
                px = 0f; pz = 1.0f; py = 12f; yaw = 180f; pitch = 20f; camRoll = 0f
                for (i in 0..2) dOpen5[i] = false
                tsx = px; tsz = pz; cutSub = 1; cutMark = t
            }
        } else {
            flash = max(0f, flash - dt)
            towerFloors = min(6f, towerFloors + dt / 3f)
            lookAtPoint(0f, 15f, 3f, min(1f, dt * 2f))
            if (towerFloors >= 6f && t - cutMark > 4.0f) {
                cut = false; phase = Phase.TOWER; ck(); pitch = 0f
                say("З'явились нові сходи й три двері. Піднімись і відчини їх")
            }
        }
    }

    private fun startPuzzle(i: Int) {
        pzDoor = i; pzKind = i + 1; pzPhase = 0; pzT = 0f; pzStep = 0; pzWait = 0f; pzFirst = -1
        pzCells.clear(); pzMarks.clear(); moveX = 0f; moveY = 0f
        when (pzKind) {
            1 -> {
                pzTitle = "Запам'ятай послідовність і повтори її"; pzCols = 2
                pzCells.addAll(listOf("ЧЕРВОНА", "ЗЕЛЕНА", "СИНЯ", "ЖОВТА")); for (k in 0..3) pzMarks.add(0)
                pzSeq = IntArray(5) { rnd.nextInt(4) }
            }
            2 -> {
                pzTitle = "Торкайся чисел від найменшого до найбільшого"; pzCols = 4
                val set = HashSet<Int>(); while (set.size < 8) set.add(10 + rnd.nextInt(90))
                pzVals = set.toIntArray(); for (v in pzVals) { pzCells.add(v.toString()); pzMarks.add(0) }
                pzOrder = pzVals.sortedArray()
            }
            else -> {
                pzTitle = "Знайди всі пари однакових карток"; pzCols = 4
                val sy = listOf("A", "B", "C", "D", "E", "F"); val l = ArrayList<String>(); l.addAll(sy); l.addAll(sy); l.shuffle(rnd)
                pzVals = IntArray(12) { sy.indexOf(l[it]) }; for (k in 0..11) { pzCells.add("?"); pzMarks.add(0) }
            }
        }
    }

    private fun pzDone() {
        val i = pzDoor; pzKind = 0; dOpen5[i] = true; doneDoor5[i] = true
        Audio.play("end", 0.6f); say("Головоломку розв'язано! Двері відчинились")
        if (doneDoor5[0] && doneDoor5[1] && doneDoor5[2]) chaseDelay = 2.5f
    }

    private fun updatePuzzle(dt: Float) {
        val tp = pendingPz; pendingPz = -999
        if (tp == 99) { pzKind = 0; return }
        when (pzKind) {
            1 -> {
                if (pzPhase == 0) {
                    pzT += dt
                    val idx = (pzT / 0.9f).toInt(); val ph = pzT - idx * 0.9f
                    for (k in 0..3) pzMarks[k] = 0
                    if (idx >= pzSeq.size) { pzPhase = 1; pzStep = 0 }
                    else if (idx >= 0 && ph < 0.6f) pzMarks[pzSeq[idx]] = 1
                } else {
                    if (pzWait > 0f) { pzWait -= dt; if (pzWait <= 0f) for (k in 0..3) pzMarks[k] = 0 }
                    if (tp in 0..3) {
                        Audio.play("beep", 0.7f); pzMarks[tp] = 1; pzWait = 0.25f
                        if (tp == pzSeq[pzStep]) { pzStep++; if (pzStep >= pzSeq.size) pzDone() }
                        else { say("Помилка! Дивись уважно ще раз"); pzPhase = 0; pzT = -0.9f; pzSeq = IntArray(5) { rnd.nextInt(4) } }
                    }
                }
            }
            2 -> {
                if (pzWait > 0f) { pzWait -= dt; if (pzWait <= 0f) for (k in pzMarks.indices) pzMarks[k] = 0; return }
                if (tp in 0..7) {
                    val dc = pzMarks.count { it == 2 }
                    if (pzMarks[tp] != 2 && pzVals[tp] == pzOrder[dc]) { pzMarks[tp] = 2; Audio.play("beep", 0.7f); if (dc + 1 >= 8) pzDone() }
                    else { for (k in pzMarks.indices) pzMarks[k] = 0; pzMarks[tp] = 3; pzWait = 0.6f; Audio.play("thud", 0.6f); say("Ні! Спочатку найменше") }
                }
            }
            else -> {
                if (pzWait > 0f) {
                    pzWait -= dt
                    if (pzWait <= 0f) { for (k in pzMarks.indices) if (pzMarks[k] == 1) { pzMarks[k] = 0; pzCells[k] = "?" }; pzFirst = -1 }
                    return
                }
                if (tp in 0..11 && pzMarks[tp] == 0) {
                    pzMarks[tp] = 1; pzCells[tp] = listOf("A", "B", "C", "D", "E", "F")[pzVals[tp]]; Audio.play("beep", 0.6f)
                    if (pzFirst < 0) pzFirst = tp
                    else if (pzVals[pzFirst] == pzVals[tp]) {
                        pzMarks[pzFirst] = 2; pzMarks[tp] = 2; pzFirst = -1
                        if (pzMarks.all { it == 2 }) pzDone()
                    } else pzWait = 0.9f
                }
            }
        }
    }

    // ================= ЕТАП 10: погоня сходами, дах, падіння, світанок, диван, лопата =================
    private fun startTowerChase() {
        chaseOn = true; Audio.stopLoop("drone"); Audio.loop("tense", 0.9f)
        tms = (py / 3f) * perFloorLen - 30f
        mm = MM.TURBO; flash = 0.5f; Audio.play("scream", 1f); say("Монстр повернувся! БІЖИ ВГОРУ!")
    }

    private fun updateTowerChase(dt: Float) {
        val tgt = min(23f, py / 3f + 4f)
        if (towerFloors < tgt) towerFloors = min(tgt, towerFloors + 2.5f * dt)
        tms += 4.9f * dt
        val mp = towerPos(tms); mx = mp[0]; mBaseY = mp[1]; mz = mp[2]; mYaw = mp[3]
        if (dist(px, pz, mx, mz) < 1.0f && abs(py - mBaseY) < 1.5f) die("Монстр тебе дістав")
        if (py >= 64.5f) startRoof()
    }

    private fun startRoof() {
        cut = true; phase = Phase.CUT; cutStep = 24; cutT = 0f; cutSub = 0
        Audio.stopAll(); Audio.loop("tense", 1f); Audio.loop("drone", 0.7f)
        scene = 6; towerMode = false; chaseOn = false; mutantOn = false
        labLamps = arrayOf(floatArrayOf(12f, 6f), floatArrayOf(12f, 15f), floatArrayOf(5f, 20f), floatArrayOf(19f, 20f))
        px = 12f; pz = 19f; py = 0f; yaw = 180f; pitch = 0f; camRoll = 0f; flash = 0.8f; fade = 0f; timeScale = 1f
        mm = MM.GONE; mx = 12f; mz = 2.2f; mBaseY = 0f; bVisible = false; dawn = 0.1f
        say("Дах...")
    }

    private fun cutRoof(dt: Float) {
        val t = cutT
        when (cutSub) {
            0 -> {
                flash = max(0f, flash - dt); lookAtPoint(12f, 1.5f, 3f, min(1f, dt * 2f))
                if (t > 2.2f) { cutSub = 1; mm = MM.CHASE; Audio.play("scream", 0.9f) }
            }
            1 -> {
                mz += 3.0f * dt; mYaw = 0f
                if (pz < 22.8f) pz += 1.0f * dt
                lookAtPoint(mx, 1.6f, mz, min(1f, dt * 3f))
                if (mz > pz - 4.2f) { cutSub = 2; cutMark = t; tdx = mz; timeScale = 0.2f; Audio.play("scream", 1f) }
            }
            2 -> {
                val k = min(1f, (t - cutMark) / 1.0f)
                mz = tdx + (pz - 0.3f - tdx) * k; mBaseY = 1.8f * sin(PI * k)
                lookAtPoint(mx, 1.8f, mz, min(1f, dt * 3f))
                if (k >= 1f) { cutSub = 3; cutMark = t; timeScale = 0.5f; flash = 0.6f; Audio.play("thud", 1f) }
            }
            else -> {
                val g3 = t - cutMark
                pz += 2.2f * dt; py -= 5.0f * g3 * dt; pitch = min(55f, pitch + 40f * dt)
                if (g3 > 1.2f) startFall()
            }
        }
    }

    private fun startFall() {
        timeScale = 1f; Audio.stopAll(); Audio.loop("wind", 0.45f); Audio.loop("drone", 0.35f)
        scene = 0; chaseVisible = false; highriseOn = true; mutantOn = false
        cutStep = 25; cutT = 0f; cutSub = 0; cutMark = 0f
        px = 0f; pz = -2.4f; py = 300f; yaw = 0f; pitch = -68f; camRoll = 0f; camLift = 0f; dawn = 0.15f
        mm = MM.CHASE; mx = 3.0f; mz = -3.6f; mBaseY = 300f; mYaw = 90f
        humanOn = false; sofaOn = false; shovelOn = false; hlook = 0f; sofaYaw = 90f; carStreetOn = true; fsA = false
        say("Падаєш зі 100-поверхівки...")
    }

    // Падіння: дивимось ВНИЗ; мисливець виходить із дому, дивиться вгору, витягує диван
    private fun cutFall(dt: Float) {
        val t = cutT
        dawn = min(1f, 0.15f + t / 11f)
        if (cutSub == 0) {
            py = 300f * Math.pow((1f - min(1f, t / 13f)).toDouble(), 2.4).toFloat()
            pitch = -68f + 40f * min(1f, t / 12f)
            mBaseY = py + 0.2f; mYaw += 55f * dt; mPitch = 50f * sin(t * 2.1f); mRoll = 40f * sin(t * 1.6f)
            if (py < 150f && !fsA) { fsA = true; humanOn = true; hx = 0f; hz = -0.7f; hy = 0f; hyaw = 180f; Audio.play("knock", 0.5f) }
            if (fsA) {
                doorAng = min(100f, doorAng + 90f * dt)
                val u = min(1f, max(0f, (150f - py) / 60f))
                hz = -0.7f - 2.2f * u; hx = -1.4f * u
                hlook = -22f * min(1f, max(0f, (100f - py) / 20f))
                hyaw = if (u < 1f) 180f else 160f
                if (py < 70f) {
                    sofaOn = true
                    val v = min(1f, max(0f, (70f - py) / 45f))
                    sofaX = 0f; sofaZ = -0.7f - 1.1f * v; sofaYaw = if (v < 0.7f) 90f else 90f * (1f - (v - 0.7f) / 0.3f)
                    hx = -1.4f + 0.3f * v; hz = -2.9f + 0.8f * v
                }
            }
            if (py <= 1.0f) {
                cutSub = 1; cutMark = t; py = 0.55f; pitch = 55f; mBaseY = 0f; flash = 0.8f
                mm = MM.FALLEN; mPitch = 0f; mRoll = 0f; mx = 3.0f; mz = -3.2f
                sofaOn = true; sofaYaw = 0f; sofaZ = -1.8f; sofaX = 0f; hx = -1.8f; hz = -2.6f; hyaw = 90f; hlook = 0f
                Audio.play("thud", 1f); Audio.play("shock", 0.6f)
            }
        } else {
            py = 0.55f
            if (t - cutMark > 0.9f) startFinale2()
        }
    }

    private fun startFinale2() {
        cutStep = 26; cutT = 0f; cutSub = 0; cutMark = 0f
        dawn = 1f; py = 0.55f; pitch = 55f; camLift = -1.4f
        humanOn = true; hx = -1.8f; hz = -2.6f; hyaw = 90f; hlook = 0f; sofaOn = true; sofaX = 0f; sofaZ = -1.8f; sofaYaw = 0f
        mm = MM.FALLEN; mx = 3.0f; mz = -3.2f; mBaseY = 0f; mYaw = 90f
        Audio.stopAll(); Audio.loop("drone", 0.3f); Audio.loop("wind", 0.2f)
    }

    // 5 с лежимо на дивані -> встаємо як людина -> стрибок -> розворот -> монстр хапає за горло до стіни (мисливця не видно)
    // -> гучний звук лопати -> монстр падає -> розмова -> йдемо до машини (cutCarWalk)
    private fun cutFinale2(dt: Float) {
        val t = cutT
        when (cutSub) {
            0 -> {
                camLift = -1.4f; pitch = 50f + 4f * sin(t * 1.3f); py = 0.55f
                if (t > 5f) { cutSub = 1; cutMark = t }
            }
            1 -> {
                val u = t - cutMark
                if (u < 1.0f) { val k = u; camLift = -1.4f + 0.7f * (k * k * (3f - 2f * k)); pitch = 50f - 40f * k; py = 0.55f }
                else if (u < 1.8f) { val k = (u - 1.0f) / 0.8f; camLift = -0.7f + 0.7f * (k * k * (3f - 2f * k)); pitch = 10f * (1f - k); py = 0.55f }
                else if (u < 2.4f) {
                    val k = (u - 1.8f) / 0.6f
                    camLift = 0f; py = 0.55f * (1f - k) + 0.5f * sin(3.14159f * k)
                } else { py = 0f; camLift = 0f; cutSub = 2; cutMark = t; Audio.play("thud", 0.7f); camYOff = -0.12f }
            }
            2 -> {
                camYOff *= 0.85f
                lookAtPoint(mx, 0.6f, mz, min(1f, dt * 3f))
                if (t - cutMark > 1.0f) { cutSub = 3; mm = MM.EARS; Audio.play("scream", 0.6f); say("Він піднявся...") }
            }
            3 -> {
                mYaw = atan2(px - mx, pz - mz) * DEG
                val dx = px - mx; val dz = pz - mz; val d = max(0.01f, sqrt(dx * dx + dz * dz))
                if (d > 1.1f) { mx += dx / d * 1.1f * dt; mz += dz / d * 1.1f * dt; mBaseY = sin(time * 6f) * 0.04f }
                else { cutSub = 4; cutMark = t; humanOn = false; Audio.play("thud", 1f); flash = 0.7f }
                lookAtPoint(mx, 1.6f, mz, min(1f, dt * 3f))
            }
            4 -> {
                val g2 = t - cutMark
                py = min(1.0f, 0.55f + g2 * 0.6f); camRoll = sin(time * 26f) * 2f
                px += (0f - px) * min(1f, dt * 1.5f); pz += (-0.8f - pz) * min(1f, dt * 1.5f)
                mx = px + 0.9f; mz = pz
                redOverlay = 0.15f + 0.1f * sin(time * 20f)
                lookAtPoint(mx, 1.8f, mz, min(1f, dt * 4f))
                if (g2 > 2.8f) {
                    cutSub = 5; cutMark = t; mm = MM.FALLEN; mx += 0.6f; py = 0f
                    flash = 1f; Audio.play("shovelhit", 1f); Audio.play("thud", 1f); redOverlay = 0f; camRoll = 0f
                    humanOn = true; shovelOn = true; shovelAng = 60f; hx = mx + 0.3f; hz = mz + 1.3f; hyaw = 200f
                }
            }
            5 -> {
                camRoll *= 0.9f
                lookAtPoint(hx, 1.5f, hz, min(1f, dt * 1.5f))
                if (t - cutMark > 1.4f && !dlgActive) { cutSub = 6; startDialogue(listOf(4 to "Ти в порядку?", 3 to "Чесно кажучи... не дуже.", 4 to "Ходімо за мною. Мені для вас новина."), false) }
            }
            else -> { if (!dlgActive) { cutStep = 27; cutT = 0f; cutSub = 0; humanOn = true; shovelOn = true; shovelAng = 20f } }
        }
    }

    // Мисливець іде до своєї машини, ми — за ним (без телепорту), потім сідаємо за кермо
    private fun cutCarWalk(dt: Float) {
        val t = cutT
        humanOn = true; carStreetOn = true
        var dx = 12.8f - hx; var dz = -3.6f - hz
        val hd = max(0.01f, sqrt(dx * dx + dz * dz))
        if (hd > 0.3f) { hx += dx / hd * 3.2f * dt; hz += dz / hd * 3.2f * dt; hyaw = atan2(dx, dz) * DEG }
        dx = 12.0f - px; dz = -6.0f - pz
        val pd = max(0.01f, sqrt(dx * dx + dz * dz))
        if (pd > 0.6f && t > 0.8f) {
            val gap = sqrt((hx - px) * (hx - px) + (hz - pz) * (hz - pz))
            val sp = if (gap > 2.2f) 3.4f else 2.0f
            px += dx / pd * sp * dt; pz += dz / pd * sp * dt
        }
        py = 0f; camLift = 0f; camRoll = 0f; camYOff = sin(time * 9f) * 0.03f
        if (pd > 2.5f) lookAtPoint(hx, 1.5f, hz, min(1f, dt * 3f)) else lookAtPoint(14f, 1.3f, -5.4f, min(1f, dt * 3f))
        if (pd <= 0.6f) {
            fade = min(1f, fade + dt * 1.3f)
            if (fade >= 1f) { Audio.stopAll(); camYOff = 0f; cut = false; shovelOn = false; sofaOn = false; drive.begin() }
        }
    }

    private fun pressRed() {
        labState = 2; zapT = 0f; mm = MM.EARS
        Audio.play("shock", 1f); Audio.loop("zap", 0.8f); flash = 0.6f
        say("Котушки б'ють по монстру!")
    }

    private fun inject() {
        labState = 4; frozen = true
        Audio.play("splat", 0.7f); say("Монстр заморозився! Вдар його шокером")
    }

    private fun startRise() {
        labState = 5; riseT = 0f; frozen = false; mm = MM.EARS
        Audio.play("shock", 1f); Audio.play("scream", 1f); flash = 0.8f
    }

    private fun spawnGibs() {
        for (i in 0 until GIBN) {
            val o = i * 6
            gib[o] = mx + (rnd.nextFloat() - 0.5f) * 0.5f; gib[o + 1] = 0.3f + rnd.nextFloat() * 1.9f; gib[o + 2] = mz + (rnd.nextFloat() - 0.5f) * 0.5f
            val a = rnd.nextFloat() * 6.2832f; val sp = 2f + rnd.nextFloat() * 4f
            gib[o + 3] = cos(a) * sp; gib[o + 4] = 2f + rnd.nextFloat() * 4f; gib[o + 5] = sin(a) * sp
        }
        gibOn = true
    }

    private fun updateGibs(dt: Float) {
        for (i in 0 until GIBN) {
            val o = i * 6
            gib[o + 4] -= 9.8f * dt
            gib[o] += gib[o + 3] * dt; gib[o + 1] += gib[o + 4] * dt; gib[o + 2] += gib[o + 5] * dt
            if (gib[o + 1] < 0.12f) { gib[o + 1] = 0.12f; gib[o + 4] = -gib[o + 4] * 0.3f; gib[o + 3] *= 0.7f; gib[o + 5] *= 0.7f }
        }
    }

    private fun finishStairs() {
        Audio.stopAll()
        canShoot = false; gunLevel = 0f
        endMsg = "Чекайте оновлення"
        phase = Phase.ENDED; endT = 0f
    }

    private fun updateMonsterOnly(dt: Float) {
        if (gunT > 0f) return
        if (!monsterVisible && mm != MM.GONE) return
        val d = dist(px, pz, mx, mz)
        val tg = pathTarget()
        val tx = tg[0] - mx; val tz = tg[1] - mz
        val l = max(0.01f, sqrt(tx * tx + tz * tz))
        when (mm) {
            MM.WATCH -> {
                mYaw = atan2(tx, tz) * DEG
                if (!isSeen() && !dead) {
                    mx += tx / l * Tweak.watchSpeed * dt; mz += tz / l * Tweak.watchSpeed * dt
                }
                if (d < 1.0f && grabT <= 0f && !dead) startGrab()
            }
            MM.RUSH -> {
                mYaw = atan2(tx, tz) * DEG
                mx += tx / l * Tweak.rushSpeed * dt; mz += tz / l * Tweak.rushSpeed * dt
                if (d < 1.0f) die("Монстр тебе дістав")
            }
            MM.CHASE -> {
                mYaw = atan2(tx, tz) * DEG
                val cs = if (phase == Phase.STREET2) 2.3f else Tweak.chaseSpeed
                mx += tx / l * cs * dt; mz += tz / l * cs * dt
                if (d < 0.95f) die("Монстр тебе спіймав")
            }
            MM.EARS, MM.KNEEL -> { mYaw = atan2(tx, tz) * DEG }
            MM.HIT -> { mYaw = atan2(tx, tz) * DEG }
            else -> {}
        }
    }

    private fun updatePhone(k: Char) {
        if (k == ' ') return
        if (callState != 0) return
        if (k == 'B') { if (phoneNum.isNotEmpty()) phoneNum = phoneNum.dropLast(1); return }
        if (k == 'C') {
            if (phoneNum == "911") { callMode = 911; callState = 1; callT = 0f; etaT = 0f; callLine = 0; phoneLines.clear(); Audio.play("ring") }
            else { say("Такого номера немає"); phoneNum = "" }
            return
        }
        if (phoneNum.length < 6) { phoneNum += k; Audio.play("beep", 0.6f) }
    }

    private fun updateCall(dt: Float) {
        etaT += dt
        val callScript = script911
        val breakAt = 14f
        if (callState == 1) {
            callT += dt
            while (callLine < callScript.size && callT >= callScript[callLine].first) { phoneLines.add(callScript[callLine].second); callLine++ }
            if (callT >= 9.6f) { callState = 2; phoneOpen = false; say("Ти нічого не зрозумів і поклав слухавку") }
        }
        if (!broke && etaT >= breakAt) {
            broke = true; Audio.play("break"); Audio.play("scare", 0.6f)
            doorSpeed = 600f; doorTarget = 100f
            mx = 0f; mz = 0.8f; mm = MM.CHASE; flash = 0.5f
        } else if (!broke && etaT >= breakAt - 4f && etaT < breakAt - 3.9f) Audio.play("knock")
    }

    private fun doInteract() {
        when (cType) {
            1 -> { if (transT <= 0f) { transT = 1.4f; teleported = false; Audio.play("thud", 0.6f) } }
            2 -> { fridgeOpen = true; Audio.play("thud", 0.5f); say("У холодильнику лежать кавуни") }
            3 -> { holding = true; melons--; say("Кавун у руках. Затисни кнопку кидка") }
            4 -> { val i = cIdx; cabOpen[i] = !cabOpen[i]; if (cabOpen[i]) say(CAB_TEXT[i]) }
            5 -> { hasKey = true; keyVisible = false; say("Ключ! Швидше до дверей!") }
            7 -> startRescue()
            8 -> hitDoor()
            9 -> { hasTaser = true; canTaser = true; Audio.play("shock"); say("Електрошокер! Кнопка ШОКЕР зупиняє монстра на 10 с") }
            10 -> pressRed()
            11 -> { hasSyringe = true; Audio.play("thud", 0.5f); say("Синій шприц! Вколи монстра") }
            12 -> inject()
            13 -> reviveBlue()
            14 -> startHold()
            16 -> { pinMode = 2; pinShown = "" }
            18 -> pushStatue(cIdx)
            19 -> { cubeHeld = true; Audio.play("thud", 0.5f); say("Куб у руках") }
            20 -> { cubeHeld = false; Audio.play("thud", 0.7f) }
            30 -> openDoor4(cIdx)
            31 -> startButtons()
            32 -> startPuzzle(cIdx)
            33 -> pressButton(cIdx)
            17 -> { onBike = true; Audio.play("step", 1f); say("Жми вперед! Подалі від лабораторії!") }
            6 -> {
                if (!hasKey) say("Двері замкнено")
                else {
                    doorSpeed = 160f; doorTarget = 100f; phase = Phase.OUTSIDE; keyTimer = -1f
                    Audio.stopLoop("drone"); Audio.loop("tense", 0.7f); screamT = 2f; Audio.play("scream", 0.6f)
                    if (mm == MM.RUSH) mm = MM.HIT
                }
            }
        }
    }
}
```

### FILE: app/src/main/java/com/bohdan/horror/GameRenderer.kt
```kotlin
package com.bohdan.horror

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.cos
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.math.sqrt

class GameHolder {
    @Volatile var g: Game = Game()
    @Volatile var hud: HudState? = null
    @Volatile var inMenu = true
    @Volatile var started = false
    @Volatile var menuMsg = ""
    @Volatile var modVersion = 0
    @Volatile var reloadModels = false
}

class GameRenderer(private val ctx: Context, private val holder: GameHolder) : GLSurfaceView.Renderer {
    private lateinit var shader: Shader
    private lateinit var world: GlbModel
    private lateinit var monster: GlbModel
    private lateinit var melon: GlbModel
    private lateinit var gun: GlbModel
    private lateinit var stairs: GlbModel
    private lateinit var taser: GlbModel
    private lateinit var chase: GlbModel
    private lateinit var lab: GlbModel
    private lateinit var syringe: GlbModel
    private lateinit var boltModel: GlbModel
    private lateinit var gibModel: GlbModel
    private lateinit var mutant: GlbModel
    private lateinit var lab2: GlbModel
    private lateinit var bike: GlbModel
    private lateinit var arena: GlbModel
    private lateinit var cube: GlbModel
    private lateinit var remote: GlbModel
    private lateinit var tower: GlbModel
    private lateinit var buttons: GlbModel
    private lateinit var roof: GlbModel
    private lateinit var highrise: GlbModel
    private lateinit var human: GlbModel
    private lateinit var sofa: GlbModel
    private lateinit var campM: GlbModel
    private lateinit var trainM: GlbModel
    private lateinit var miniM: GlbModel
    private lateinit var roadM: GlbModel
    private lateinit var trainP: GlbModel
    private lateinit var carM: GlbModel
    private lateinit var tilesM: GlbModel
    private var uTint = 0
    private var uBoost = 0
    private var w = 1; private var h = 1
    private var last = 0L
    private val proj = FloatArray(16); private val view = FloatArray(16); private val vp = FloatArray(16)
    private val lp = FloatArray(12); private val li = FloatArray(4)
    private var uCam = 0; private var uDir = 0; private var uFlash = 0; private var uAmb = 0; private var uMoon = 0
    private var uLP = 0; private var uLI = 0; private var uFogC = 0; private var uFogD = 0

    private val VS = """#version 300 es
layout(location=0) in vec3 aPos;
layout(location=1) in vec3 aNor;
layout(location=2) in vec2 aUv;
uniform mat4 uMVP;
uniform mat4 uModel;
out vec3 vW;
out vec3 vN;
out vec2 vUv;
void main() {
  vec4 w = uModel * vec4(aPos, 1.0);
  vW = w.xyz;
  vN = mat3(uModel) * aNor;
  vUv = aUv;
  gl_Position = uMVP * vec4(aPos, 1.0);
}
"""
    private val FS = """#version 300 es
precision mediump float;
in vec3 vW;
in vec3 vN;
in vec2 vUv;
uniform sampler2D uTex;
uniform float uUseTex;
uniform vec4 uColor;
uniform vec3 uEmis;
uniform vec3 uCam;
uniform vec3 uDir;
uniform float uFlash;
uniform vec3 uAmb;
uniform float uMoon;
uniform vec3 uLP[4];
uniform float uLI[4];
uniform vec3 uFogC;
uniform float uFogD;
uniform float uBoost;
uniform vec3 uTint;
out vec4 o;
void main() {
  vec3 n = normalize(vN);
  if (!gl_FrontFacing) n = -n;
  vec3 base = uColor.rgb;
  if (uUseTex > 0.5) base = texture(uTex, vUv).rgb;
  base *= uTint;
  vec3 L = uAmb + vec3(0.35, 0.42, 0.65) * uMoon * max(dot(n, normalize(vec3(-0.3, 0.8, -0.4))), 0.0);
  for (int i = 0; i < 4; i++) {
    vec3 d = uLP[i] - vW;
    float dist = length(d);
    float att = uLI[i] / (1.0 + 0.12 * dist * dist);
    L += vec3(1.0, 0.85, 0.6) * att * (0.35 + 0.65 * max(dot(n, d / dist), 0.0));
  }
  vec3 tf = vW - uCam;
  float fd = length(tf);
  vec3 tfn = tf / max(fd, 0.001);
  float cone = smoothstep(0.80, 0.93, dot(tfn, uDir));
  L += vec3(1.0, 0.95, 0.85) * uFlash * cone / (1.0 + 0.06 * fd * fd) * max(dot(n, -tfn), 0.25);
  L += vec3(uBoost);
  vec3 col = base * L + uEmis;
  float f = 1.0 - exp(-uFogD * fd);
  col = mix(col, uFogC, clamp(f, 0.0, 1.0));
  o = vec4(col, 1.0);
}
"""

    private fun compile(type: Int, src: String): Int {
        val s = GLES30.glCreateShader(type)
        GLES30.glShaderSource(s, src); GLES30.glCompileShader(s)
        val ok = IntArray(1); GLES30.glGetShaderiv(s, GLES30.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) throw RuntimeException("Shader error: " + GLES30.glGetShaderInfoLog(s))
        return s
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.01f, 0.015f, 0.04f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        val p = GLES30.glCreateProgram()
        GLES30.glAttachShader(p, compile(GLES30.GL_VERTEX_SHADER, VS))
        GLES30.glAttachShader(p, compile(GLES30.GL_FRAGMENT_SHADER, FS))
        GLES30.glLinkProgram(p)
        shader = Shader(p)
        uCam = GLES30.glGetUniformLocation(p, "uCam"); uDir = GLES30.glGetUniformLocation(p, "uDir")
        uFlash = GLES30.glGetUniformLocation(p, "uFlash"); uAmb = GLES30.glGetUniformLocation(p, "uAmb")
        uMoon = GLES30.glGetUniformLocation(p, "uMoon"); uLP = GLES30.glGetUniformLocation(p, "uLP")
        uLI = GLES30.glGetUniformLocation(p, "uLI"); uFogC = GLES30.glGetUniformLocation(p, "uFogC")
        uFogD = GLES30.glGetUniformLocation(p, "uFogD")
        uBoost = GLES30.glGetUniformLocation(p, "uBoost")
        uTint = GLES30.glGetUniformLocation(p, "uTint")
        loadModels()
        last = System.nanoTime()
    }

    private fun doLoad() {
        world = GlbModel(ctx, "world.glb")
        monster = GlbModel(ctx, "monster.glb")
        melon = GlbModel(ctx, "melon.glb")
        gun = GlbModel(ctx, "gun.glb")
        stairs = GlbModel(ctx, "stairs.glb")
        taser = GlbModel(ctx, "taser.glb")
        chase = GlbModel(ctx, "chase.glb")
        lab = GlbModel(ctx, "lab.glb")
        syringe = GlbModel(ctx, "syringe.glb")
        boltModel = GlbModel(ctx, "bolt.glb")
        gibModel = GlbModel(ctx, "gibs.glb")
        mutant = GlbModel(ctx, "mutant.glb")
        lab2 = GlbModel(ctx, "lab2.glb")
        bike = GlbModel(ctx, "bike.glb")
        arena = GlbModel(ctx, "arena.glb")
        cube = GlbModel(ctx, "cube.glb")
        remote = GlbModel(ctx, "remote.glb")
        tower = GlbModel(ctx, "tower.glb")
        buttons = GlbModel(ctx, "buttons.glb")
        roof = GlbModel(ctx, "roof.glb")
        highrise = GlbModel(ctx, "highrise.glb")
        human = GlbModel(ctx, "human.glb")
        sofa = GlbModel(ctx, "sofa.glb")
        campM = GlbModel(ctx, "camp.glb")
        trainM = GlbModel(ctx, "train.glb")
        miniM = GlbModel(ctx, "minigun.glb")
        roadM = GlbModel(ctx, "road.glb")
        trainP = GlbModel(ctx, "trainpaint.glb")
        carM = GlbModel(ctx, "car.glb")
        tilesM = GlbModel(ctx, "roadtiles.glb")
        human.node("rifle")?.visible = false
    }

    private fun loadModels() {
        try { doLoad() } catch (e: Exception) {
            Mod.clear(ctx); holder.menuMsg = "Мод пошкоджено й вимкнено"; holder.modVersion++
            doLoad()
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        w = width; h = height
        GLES30.glViewport(0, 0, width, height)
    }

    private fun drawTower(g: Game) {
        val kp = (g.py / 3f).toInt()
        for (k in max(0, kp - 2)..kp + 3) {
            if (g.towerFloors <= k) continue
            val appear = min(1f, g.towerFloors - k)
            val m = FloatArray(16); Matrix.setIdentityM(m, 0); Matrix.translateM(m, 0, 0f, 3f * k - (1f - appear) * 3f, 0f)
            for (i in 0..2) tower.node("door$i")?.visible = if (k == 4) !g.dOpen4[i] else if (k == 5) !g.dOpen5[i] else true
            tower.draw(shader, vp, m)
        }
    }

    private fun drawCamp(g: Game) {
        val cp = g.camp
        val id = FloatArray(16); Matrix.setIdentityM(id, 0)
        for (i in 0 until 36) {
            val a = cp.alive[i]
            val n = campM.node("tree$i")
            n?.visible = a
            n?.az = sin(g.time * 55f) * cp.shake[i] * 5f
            n?.ax = cos(g.time * 47f) * cp.shake[i] * 3f
            campM.node("stump$i")?.visible = !a
        }
        for (i in 0 until 24) {
            val n = campM.node("iron$i")
            n?.visible = cp.alive[36 + i]
            n?.py = sin(g.time * 60f) * cp.shake[36 + i] * 0.06f
        }
        for (i in 0 until 16) {
            val n = campM.node("stone$i")
            n?.visible = cp.alive[60 + i]
            n?.py = sin(g.time * 60f) * cp.shake[60 + i] * 0.06f
        }
        campM.draw(shader, vp, id)
        for (i in 0..2) {
            val building = cp.buildT > 0f && cp.buildIdx == i
            val show = cp.built[i] && !building
            trainM.node("tr${i + 1}")?.visible = show
            trainM.node("sc${i + 1}")?.visible = !cp.built[i] || building
            trainP.node("tr${i + 1}")?.visible = show
        }
        trainM.node("lvG")?.az = if (cp.lever == 1) -28f else 0f
        trainM.node("lvR")?.az = if (cp.lever == 0) -28f else 0f
        trainM.node("lvY")?.az = if (cp.lever == 2) -28f else 0f
        val m = FloatArray(16); Matrix.setIdentityM(m, 0)
        Matrix.translateM(m, 0, Camp.TX + cp.trainX, 0f, Camp.TZ)
        trainM.draw(shader, vp, m)
        val pc = Camp.PCOL[cp.paint]
        GLES30.glUniform3f(uTint, pc[0], pc[1], pc[2])
        trainP.draw(shader, vp, m)
        GLES30.glUniform3f(uTint, 1f, 1f, 1f)
        if (!(cp.stage == 2 && cp.seated)) {
            val gm = FloatArray(16); Matrix.setIdentityM(gm, 0)
            Matrix.translateM(gm, 0, Camp.TX + cp.trainX - 5.0f, 2.3f, Camp.TZ)
            Matrix.rotateM(gm, 0, cp.gunYaw, 0f, 1f, 0f)
            Matrix.rotateM(gm, 0, -cp.gunPitch, 1f, 0f, 0f)
            miniM.node("flash")?.visible = false
            miniM.draw(shader, vp, gm)
        }
        if (cp.carOn) {
            val cm = FloatArray(16); Matrix.setIdentityM(cm, 0)
            Matrix.translateM(cm, 0, -44.4f, 0f, 39.2f)
            Matrix.rotateM(cm, 0, 150f, 0f, 1f, 0f)
            carM.node("wheel")?.az = 0f
            carM.draw(shader, vp, cm)
        }
    }

    private val TILE_NAMES = arrayOf("A0", "A1", "A2", "B0", "B1", "C0", "C1", "D", "E", "F0", "F1")

    // Поїздка: плитки дороги вздовж маршруту + жовта лінія + машина (камера всередині)
    private fun drawDrive(g: Game) {
        val dv = g.drive
        val k0 = Math.floor(((dv.s - 40f) / Drive.TILE).toDouble()).toInt()
        for (k in max(0, k0)..(k0 + 20)) {
            val sm = k * Drive.TILE + Drive.TILE / 2f
            if (sm > Drive.TOTAL + 160f) break
            val v = dv.variant(k)
            for (nm in TILE_NAMES) tilesM.node(nm)?.visible = (nm == v)
            tilesM.node("yl")?.visible = dv.lineOn && sm < Drive.TOTAL + 6f
            tilesM.node("gate")?.visible = false
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, dv.posX(sm), 0f, dv.posZ(sm))
            Matrix.rotateM(m, 0, dv.heading(sm) * Game.DEG, 0f, 1f, 0f)
            tilesM.draw(shader, vp, m)
        }
        if (dv.s > Drive.TOTAL - 320f) {
            for (nm in TILE_NAMES) tilesM.node(nm)?.visible = false
            tilesM.node("yl")?.visible = false
            tilesM.node("gate")?.visible = true
            val gm = FloatArray(16); Matrix.setIdentityM(gm, 0)
            Matrix.translateM(gm, 0, dv.posX(Drive.TOTAL), 0f, dv.posZ(Drive.TOTAL))
            Matrix.rotateM(gm, 0, dv.heading(Drive.TOTAL) * Game.DEG, 0f, 1f, 0f)
            tilesM.draw(shader, vp, gm)
        }
        val cm = FloatArray(16); Matrix.setIdentityM(cm, 0)
        Matrix.translateM(cm, 0, dv.cx, 0f, dv.cz)
        Matrix.rotateM(cm, 0, dv.cyaw, 0f, 1f, 0f)
        Matrix.translateM(cm, 0, -0.40f, 0f, 0.20f)
        carM.node("wheel")?.az = dv.steer * 60f
        carM.draw(shader, vp, cm)
    }

    private fun drawRoad(g: Game) {
        val id = FloatArray(16); Matrix.setIdentityM(id, 0)
        roadM.draw(shader, vp, id)
        val cp = g.camp
        for (i in Camp.PEOPLE.indices) {
            val pr = Camp.PEOPLE[i]
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, pr[0], 0f, pr[1] + pr[3] * cp.rt)
            Matrix.rotateM(m, 0, pr[2], 0f, 1f, 0f)
            GLES30.glUniform3f(uTint, 0.6f + 0.15f * (i % 4), 0.7f + 0.1f * (i % 3), 1.2f - 0.12f * (i % 5))
            human.node("shovel")?.visible = false
            human.draw(shader, vp, m)
        }
        GLES30.glUniform3f(uTint, 1f, 1f, 1f)
    }

    private fun drawCampExtras(g: Game, ex: Float, ey: Float, ez: Float, fx: Float, fy: Float, fz: Float, ux: Float, uy: Float, uz: Float) {
        val cp = g.camp
        if (cp.ymOn) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, cp.ymX, cp.ymY, cp.ymZ)
            Matrix.rotateM(m, 0, cp.ymYaw, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, 30f, 1f, 0f, 0f)
            Matrix.scaleM(m, 0, cp.ymScale, cp.ymScale, cp.ymScale)
            GLES30.glUniform3f(uTint, 1.7f, 1.35f, 0.05f); GLES30.glUniform1f(uBoost, 0.3f)
            monster.draw(shader, vp, m)
            GLES30.glUniform3f(uTint, 1f, 1f, 1f); GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.phase == Phase.BATTLE && !g.dead) {
            for (i in 0 until 6) {
                val o = i * 7
                if (cp.trc[o + 6] < 0.07f) {
                    GLES30.glUniform3f(uTint, 1f, 0.85f, 0.4f); GLES30.glUniform1f(uBoost, 1.6f)
                    drawBolt(cp.trc[o], cp.trc[o + 1], cp.trc[o + 2], cp.trc[o + 3], cp.trc[o + 4], cp.trc[o + 5])
                    GLES30.glUniform3f(uTint, 1f, 1f, 1f); GLES30.glUniform1f(uBoost, 0f)
                }
            }
            if (cp.htr[6] < 0.08f) {
                GLES30.glUniform3f(uTint, 0.8f, 0.9f, 1f); GLES30.glUniform1f(uBoost, 1.4f)
                drawBolt(cp.htr[0], cp.htr[1], cp.htr[2], cp.htr[3], cp.htr[4], cp.htr[5])
                GLES30.glUniform3f(uTint, 1f, 1f, 1f); GLES30.glUniform1f(uBoost, 0f)
            }
            if (cp.seated) {
            val jit = if (cp.firing) 0.012f else 0f
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0,
                ex + fx * 0.72f - ux * 0.30f + (Math.random().toFloat() - 0.5f) * jit,
                ey + fy * 0.72f - uy * 0.30f + (Math.random().toFloat() - 0.5f) * jit,
                ez + fz * 0.72f - uz * 0.30f + (Math.random().toFloat() - 0.5f) * jit)
            Matrix.rotateM(m, 0, g.yaw, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, -g.pitch, 1f, 0f, 0f)
            miniM.node("barrels")?.az = cp.barrelAng
            miniM.node("flash")?.visible = cp.firing && ((g.time * 70f).toInt() % 2 == 0)
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUniform1f(uBoost, 0.35f)
            miniM.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
            }
        }
    }

    private fun drawBolt(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float) {
        val dx = x1 - x0; val dy = y1 - y0; val dz = z1 - z0
        val hd = sqrt(dx * dx + dz * dz)
        val len = sqrt(hd * hd + dy * dy)
        val m = FloatArray(16); Matrix.setIdentityM(m, 0)
        Matrix.translateM(m, 0, x0, y0, z0)
        Matrix.rotateM(m, 0, atan2(dx, dz) * Game.DEG, 0f, 1f, 0f)
        Matrix.rotateM(m, 0, -atan2(dy, hd) * Game.DEG, 1f, 0f, 0f)
        Matrix.scaleM(m, 0, 1f, 1f, len)
        boltModel.draw(shader, vp, m)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (holder.reloadModels) { holder.reloadModels = false; loadModels() }
        var g = holder.g
        if (g.wantRestart) { Audio.stopAll(); val ng = Game(); Save.load(ng); holder.g = ng; g = ng; ng.resumeAudio() }
        val now = System.nanoTime()
        val dt = ((now - last) / 1e9f).coerceIn(0.001f, 0.1f)
        last = now
        if (holder.inMenu) { GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT); return }
        g.update(dt)
        holder.hud = g.hudSnapshot()

        val dn = g.dawn
        GLES30.glClearColor(0.01f + 0.55f * dn, 0.015f + 0.6f * dn, 0.04f + 0.7f * dn, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        val yawR = g.yaw / Game.DEG; val pitR = g.pitch / Game.DEG; val rollR = g.camRoll / Game.DEG
        val ex = g.px; val ey = 1.6f + g.py + g.camYOff + g.camLift; val ez = g.pz
        val fx = cos(pitR) * sin(yawR); val fy = sin(pitR); val fz = cos(pitR) * cos(yawR)
        val rx = -cos(yawR); val rz = sin(yawR)
        val ux = sin(rollR) * rx; val uy = cos(rollR); val uz = sin(rollR) * rz
        Matrix.setLookAtM(view, 0, ex, ey, ez, ex + fx, ey + fy, ez + fz, ux, uy, uz)
        Matrix.perspectiveM(proj, 0, 58f, w.toFloat() / h.toFloat(), 0.05f, 300f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        GLES30.glUseProgram(shader.prog)
        val inside = (g.pz > 0.1f && g.scene != 6 && g.scene != 7 && g.scene != 8 && g.scene != 9) || g.scene == 1 || g.scene == 2 || g.scene == 3 || g.scene == 5
        GLES30.glUniform3f(uCam, ex, ey, ez)
        GLES30.glUniform3f(uDir, fx, fy, fz)
        GLES30.glUniform1f(uFlash, 0.9f)
        if (inside) { GLES30.glUniform3f(uAmb, 0.10f, 0.09f, 0.08f); GLES30.glUniform1f(uMoon, 0f) }
        else { GLES30.glUniform3f(uAmb, 0.07f + 0.45f * dn, 0.08f + 0.42f * dn, 0.13f + 0.32f * dn); GLES30.glUniform1f(uMoon, 0.6f + 0.6f * dn) }
        GLES30.glUniform3f(uFogC, 0.01f + 0.55f * dn, 0.015f + 0.6f * dn, 0.04f + 0.7f * dn)
        GLES30.glUniform1f(uFogD, if (g.boomOn) 0.004f else if (g.py > 20f) 0.006f else if (g.scene == 7) 0.012f + 0.012f * (1f - dn) else if (g.scene == 8) 0.006f else if (g.scene == 9) 0.008f else 0.03f)
        val flick = if (((g.time * 9f).toInt() * 7) % 11 == 0) 0.3f else 1f
        lp[0] = 0f; lp[1] = 2.1f; lp[2] = 3f; li[0] = 1.5f * flick
        lp[3] = -7f; lp[4] = 3.4f; lp[5] = -1.9f; li[1] = 2.5f
        lp[6] = 7f; lp[7] = 3.4f; lp[8] = -1.9f; li[2] = 2.5f
        lp[9] = 0f; lp[10] = 0f; lp[11] = 0f; li[3] = 0f
        if (g.phase == Phase.STREET2 && !g.hasTaser) { lp[9] = -13f; lp[10] = 2.2f; lp[11] = -2.8f; li[3] = 2.2f }
        if (g.scene == 1) {
            val fb = Math.floor((g.py / 3f).toDouble()).toFloat() * 3f
            lp[0] = 0f; lp[1] = fb + 2.5f; lp[2] = 0.8f; li[0] = 1.8f * flick
            lp[3] = 0f; lp[4] = fb + 4.0f; lp[5] = 5.0f; li[1] = 1.4f
            lp[6] = 0f; lp[7] = fb + 5.5f; lp[8] = 0.8f; li[2] = 1.1f
            lp[9] = 0f; lp[10] = fb - 0.5f; lp[11] = 0.8f; li[3] = 1.0f
        }
        if (g.scene == 2 || g.scene == 3 || g.scene == 4 || g.scene == 5 || g.scene == 6 || g.scene == 7) {
            val idx = IntArray(4) { -1 }; val dd = FloatArray(4) { 1e9f }
            for (k in g.labLamps.indices) {
                val l = g.labLamps[k]; val dx = l[0] - g.px; val dz = l[1] - g.pz; val d = dx * dx + dz * dz
                var slot = -1
                for (s in 0 until 4) if (d < dd[s]) { slot = s; break }
                if (slot >= 0) {
                    for (s in 3 downTo slot + 1) { dd[s] = dd[s - 1]; idx[s] = idx[s - 1] }
                    dd[slot] = d; idx[slot] = k
                }
            }
            for (s in 0 until 4) {
                if (idx[s] >= 0) {
                    val l = g.labLamps[idx[s]]
                    lp[s * 3] = l[0]; lp[s * 3 + 1] = 2.7f; lp[s * 3 + 2] = l[1]; li[s] = 1.6f * (if (s == 0) flick else 1f)
                } else li[s] = 0f
            }
        } else if (g.chaseVisible && g.px > 40f) {
            val lxc = Math.round(g.px / 14f) * 14f
            lp[0] = lxc - 14f; lp[1] = 3.4f; lp[2] = -2f; li[0] = 2.2f
            lp[3] = lxc; lp[4] = 3.4f; lp[5] = -2f; li[1] = 2.2f
            lp[6] = lxc + 14f; lp[7] = 3.4f; lp[8] = -2f; li[2] = 2.2f
        }
        GLES30.glUniform3fv(uLP, 4, lp, 0)
        GLES30.glUniform1fv(uLI, 4, li, 0)
        GLES30.glUniform1f(uBoost, 0f)
        GLES30.glUniform3f(uTint, 1f, 1f, 1f)

        val id = FloatArray(16); Matrix.setIdentityM(id, 0)
        world.node("door")?.ay = g.doorAng
        world.node("fridgedoor")?.ay = -g.fridgeAng
        for (i in 0 until 4) world.node("cab${i + 1}")?.ay = g.cabAng[i]
        world.node("keyobj")?.visible = g.keyVisible
        if (g.scene == 1) {
            for (i in 1..4) stairs.node("blood$i")?.visible = g.bloodLevel >= i
            stairs.node("ndoorC")?.visible = !g.nDoorOpen
            stairs.node("ndoorO")?.visible = g.nDoorOpen
            if (g.towerMode) drawTower(g) else stairs.draw(shader, vp, id)
        } else if (g.scene == 5) {
            buttons.node("wallL")?.px = g.wallShrink / 2f
            buttons.node("wallR")?.px = -g.wallShrink / 2f
            for (i in 0..9) buttons.node("b$i")?.visible = !g.btnDown[i]
            buttons.draw(shader, vp, id)
        } else if (g.scene == 6) {
            roof.draw(shader, vp, id)
        } else if (g.scene == 4) {
            for (i in 0..3) arena.node("on$i")?.visible = g.stPressed[i]
            arena.draw(shader, vp, id)
        } else if (g.scene == 3) {
            lab2.node("pdoor")?.visible = g.pdoorClosed
            lab2.node("cdoor")?.visible = g.cdoorClosed
            lab2.draw(shader, vp, id)
        } else if (g.scene == 2) {
            lab.node("cave")?.visible = g.caveOn
            lab.draw(shader, vp, id)
        } else if (g.scene == 7) {
            drawCamp(g)
        } else if (g.scene == 8) {
            drawRoad(g)
        } else if (g.scene == 9) {
            drawDrive(g)
        } else {
            world.draw(shader, vp, id)
            if (g.chaseVisible) chase.draw(shader, vp, id)
            if (g.highriseOn) highrise.draw(shader, vp, id)
            if (g.carStreetOn) {
                val cm = FloatArray(16); Matrix.setIdentityM(cm, 0)
                Matrix.translateM(cm, 0, 14f, 0f, -5f)
                Matrix.rotateM(cm, 0, 90f, 0f, 1f, 0f)
                carM.node("wheel")?.az = 0f
                carM.draw(shader, vp, cm)
            }
        }

        if (g.monsterVisible) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.mx, g.mBaseY + g.mYOff, g.mz)
            Matrix.rotateM(m, 0, g.mYaw, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, g.mPitch, 1f, 0f, 0f)
            Matrix.rotateM(m, 0, g.mRoll, 0f, 0f, 1f)
            Matrix.scaleM(m, 0, 1f, g.mSY, 1f)
            if (g.frozen) { GLES30.glUniform3f(uTint, 0.45f, 0.8f, 1.7f); GLES30.glUniform1f(uBoost, 0.25f) }
            if (g.phase == Phase.BATTLE) GLES30.glUniform1f(uBoost, 0.45f)
            monster.draw(shader, vp, m)
            if (g.phase == Phase.BATTLE) GLES30.glUniform1f(uBoost, 0f)
            if (g.frozen) { GLES30.glUniform3f(uTint, 1f, 1f, 1f); GLES30.glUniform1f(uBoost, 0f) }
        }

        if (g.mutantOn) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.mx, 0f, g.mz)
            Matrix.rotateM(m, 0, atan2(g.px - g.mx, g.pz - g.mz) * Game.DEG + g.mutantYawOff, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, sin(g.time * 30f) * 2f + g.mutantTilt, 0f, 0f, 1f)
            Matrix.scaleM(m, 0, g.mutantScale, g.mutantScale, g.mutantScale)
            mutant.node("spk1")?.visible = g.mutantSpikes >= 1
            mutant.node("spk2")?.visible = g.mutantSpikes >= 2
            mutant.node("spk3")?.visible = g.mutantSpikes >= 3
            GLES30.glUniform1f(uBoost, 0.3f)
            mutant.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.bVisible) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.bx, g.bBaseY, g.bz)
            Matrix.rotateM(m, 0, g.bYaw, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, g.bPitch, 1f, 0f, 0f)
            GLES30.glUniform3f(uTint, 0.35f, 0.6f, 1.7f)
            monster.draw(shader, vp, m)
            GLES30.glUniform3f(uTint, 1f, 1f, 1f)
        }

        if (g.holding && !g.projActive && !g.dead) {
            val fill = g.charge
            val shake = if (g.charging) fill * 0.02f else 0f
            val bx = ex + fx * 0.55f + rx * (0.24f + shake * sin(g.time * 60f)) + ux * 0f
            val by = ey + fy * 0.55f - 0.22f + shake * cos(g.time * 55f)
            val bz = ez + fz * 0.55f + rz * (0.24f + shake * sin(g.time * 60f))
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, bx, by, bz)
            Matrix.rotateM(m, 0, g.yaw, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, -g.pitch, 1f, 0f, 0f)
            Matrix.rotateM(m, 0, 20f, 0f, 0f, 1f)
            Matrix.scaleM(m, 0, 1.3f + fill * 0.3f, 1.3f + fill * 0.3f, 1.3f + fill * 0.3f)
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUniform1f(uBoost, 0.5f)
            melon.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.gunLevel > 0.01f && !g.dead) {
            val gux = -sin(pitR) * sin(yawR); val guy = cos(pitR); val guz = -sin(pitR) * cos(yawR)
            val lv = g.gunLevel
            val off = -0.55f + 0.34f * lv
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, ex + fx * 0.62f + rx * 0.22f + gux * off, ey + fy * 0.62f + guy * off, ez + fz * 0.62f + rz * 0.22f + guz * off)
            Matrix.rotateM(m, 0, g.yaw + 5f, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, -g.pitch - (if (g.flash > 0.4f) 12f else 0f), 1f, 0f, 0f)
            Matrix.scaleM(m, 0, 1.7f, 1.7f, 1.7f)
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUniform1f(uBoost, 0.55f)
            gun.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.phase == Phase.STREET2 && !g.hasTaser) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, -13f, 0.25f + 0.04f * sin(g.time * 2f), -2.8f)
            Matrix.rotateM(m, 0, g.time * 50f, 0f, 1f, 0f)
            Matrix.scaleM(m, 0, 2.6f, 2.6f, 2.6f)
            GLES30.glUniform1f(uBoost, 0.8f)
            taser.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.hasTaser && (g.phase == Phase.STREET2 || g.phase == Phase.CHASE2 || (g.phase == Phase.LAB && g.labState == 4)) && !g.dead) {
            val tux = -sin(pitR) * sin(yawR); val tuy = cos(pitR); val tuz = -sin(pitR) * cos(yawR)
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, ex + fx * 0.5f + rx * 0.2f + tux * -0.22f, ey + fy * 0.5f + tuy * -0.22f, ez + fz * 0.5f + rz * 0.2f + tuz * -0.22f)
            Matrix.rotateM(m, 0, g.yaw + 6f, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, -g.pitch, 1f, 0f, 0f)
            Matrix.scaleM(m, 0, 3.2f, 3.2f, 3.2f)
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUniform1f(uBoost, if (g.flash > 0.3f) 1.1f else 0.5f)
            taser.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.scene == 2 && g.phase == Phase.LAB && !g.hasSyringe) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, LabData.SYR_X, 0.95f + 0.03f * sin(g.time * 2f), LabData.SYR_Z)
            Matrix.rotateM(m, 0, g.time * 40f, 0f, 1f, 0f)
            Matrix.scaleM(m, 0, 2.2f, 2.2f, 2.2f)
            GLES30.glUniform1f(uBoost, 0.9f)
            syringe.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.zapping) {
            val rnd = kotlin.random.Random((g.time * 30f).toInt())
            GLES30.glUniform1f(uBoost, 1.5f)
            for (coil in 0..1) {
                val cx0 = if (coil == 0) LabData.COIL_AX else LabData.COIL_BX
                val cz0 = if (coil == 0) LabData.COIL_AZ else LabData.COIL_BZ
                var qx = cx0; var qy = 2.8f; var qz = cz0
                for (seg in 1..3) {
                    val t = seg / 3f
                    val jx = if (seg < 3) (rnd.nextFloat() - 0.5f) * 0.8f else 0f
                    val jy = if (seg < 3) (rnd.nextFloat() - 0.5f) * 0.6f else 0f
                    val jz = if (seg < 3) (rnd.nextFloat() - 0.5f) * 0.8f else 0f
                    val tx = cx0 + (g.mx - cx0) * t + jx
                    val ty = 2.8f + (1.3f - 2.8f) * t + jy
                    val tz = cz0 + (g.mz - cz0) * t + jz
                    drawBolt(qx, qy, qz, tx, ty, tz)
                    qx = tx; qy = ty; qz = tz
                }
            }
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.gibOn) {
            GLES30.glUniform3f(uTint, 0.85f, 0.5f, 0.45f)
            for (i in 0 until Game.GIBN) {
                val o = i * 6
                val m = FloatArray(16); Matrix.setIdentityM(m, 0)
                Matrix.translateM(m, 0, g.gib[o], g.gib[o + 1], g.gib[o + 2])
                Matrix.rotateM(m, 0, g.time * 120f + i * 37f, 1f, 0.4f, 0.2f)
                val sc = 0.6f + (i % 5) * 0.25f
                Matrix.scaleM(m, 0, sc, sc, sc)
                gibModel.draw(shader, vp, m)
            }
            GLES30.glUniform3f(uTint, 1f, 1f, 1f)
        }
        if (g.dropOn && g.scene == 2) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.dropX, 0.06f, g.dropZ)
            Matrix.rotateM(m, 0, 90f, 0f, 0f, 1f)
            Matrix.rotateM(m, 0, 30f, 0f, 1f, 0f)
            Matrix.scaleM(m, 0, 2.6f, 2.6f, 2.6f)
            GLES30.glUniform1f(uBoost, 0.6f)
            taser.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.sparkOn && g.scene == 3) {
            GLES30.glUniform3f(uTint, 1f, 0.7f, 0.2f); GLES30.glUniform1f(uBoost, 2f)
            val u = min(1f, g.sparkT / 10f)
            for (d in Lab2Data.dyna) {
                val m = FloatArray(16); Matrix.setIdentityM(m, 0)
                Matrix.translateM(m, 0, Lab2Data.COMP_X - 0.2f + (d[0] - Lab2Data.COMP_X + 0.2f) * u, 0.7f, Lab2Data.COMP_Z + (d[1] - Lab2Data.COMP_Z) * u)
                Matrix.scaleM(m, 0, 0.35f, 0.35f, 0.35f)
                gibModel.draw(shader, vp, m)
            }
            GLES30.glUniform3f(uTint, 1f, 1f, 1f); GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.boomOn) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.px + (247f - g.px) * 0.4f, 4f, -9f)
            Matrix.rotateM(m, 0, g.time * 30f, 0f, 1f, 0f)
            Matrix.scaleM(m, 0, g.boomScale * 3f, g.boomScale * 2f, g.boomScale * 3f)
            GLES30.glUniform3f(uTint, 1f, 0.55f, 0.15f); GLES30.glUniform1f(uBoost, 1.8f)
            gibModel.draw(shader, vp, m)
            GLES30.glUniform3f(uTint, 1f, 1f, 1f); GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.eggOn) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.eggX, g.eggY, g.eggZ)
            Matrix.rotateM(m, 0, g.time * 200f, 1f, 0.3f, 0.5f)
            Matrix.scaleM(m, 0, 4f, 4f, 4f)
            GLES30.glUniform3f(uTint, 0.12f, 0.12f, 0.15f)
            gibModel.draw(shader, vp, m)
            GLES30.glUniform3f(uTint, 1f, 1f, 1f)
        }
        if (g.phase == Phase.BIKE && !g.onBike) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, 226f, 0f, -8f)
            Matrix.rotateM(m, 0, 90f, 0f, 1f, 0f)
            Matrix.scaleM(m, 0, 1.2f, 1.2f, 1.2f)
            GLES30.glUniform1f(uBoost, 0.5f)
            bike.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.onBike) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, ex + fx * 0.25f, g.py, ez + fz * 0.25f)
            Matrix.rotateM(m, 0, g.yaw, 0f, 1f, 0f)
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUniform1f(uBoost, 0.5f)
            bike.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.scene == 4) {
            GLES30.glUniform3f(uTint, 0.55f, 0.55f, 0.62f)
            for (i in 0..3) {
                val m = FloatArray(16); Matrix.setIdentityM(m, 0)
                Matrix.translateM(m, 0, g.stX[i], 0f, g.stPos[i])
                monster.draw(shader, vp, m)
            }
            GLES30.glUniform3f(uTint, 1f, 1f, 1f)
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.cubeX, if (g.cubeHeld) 0.5f else 0f, g.cubeZ)
            cube.draw(shader, vp, m)
        }
        if (g.remoteOn) {
            val rux = -sin(pitR) * sin(yawR); val ruy = cos(pitR); val ruz = -sin(pitR) * cos(yawR)
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            val dn = -0.2f + 0.015f * g.remoteBtn
            Matrix.translateM(m, 0, ex + fx * 0.45f + rx * 0.12f + rux * dn, ey + fy * 0.45f + ruy * dn, ez + fz * 0.45f + rz * 0.12f + ruz * dn)
            Matrix.rotateM(m, 0, g.yaw, 0f, 1f, 0f)
            Matrix.rotateM(m, 0, -g.pitch + 20f, 1f, 0f, 0f)
            Matrix.scaleM(m, 0, 3.2f, 3.2f, 3.2f)
            GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glUniform1f(uBoost, 0.6f)
            remote.draw(shader, vp, m)
            GLES30.glUniform1f(uBoost, 0f)
        }
        if (g.scene == 1 && g.towerMode) {
            if (g.portalDoor >= 0) {
                val m = FloatArray(16); Matrix.setIdentityM(m, 0)
                Matrix.translateM(m, 0, -1.2f + 1.2f * g.portalDoor, 13.05f, -0.2f)
                val pul = 1f + 0.08f * sin(g.time * 6f)
                Matrix.scaleM(m, 0, 2.6f * pul, 10f * pul, 0.3f)
                GLES30.glUniform3f(uTint, 0.6f, 0.2f, 1.0f); GLES30.glUniform1f(uBoost, 2.2f)
                gibModel.draw(shader, vp, m)
                GLES30.glUniform3f(uTint, 1f, 1f, 1f); GLES30.glUniform1f(uBoost, 0f)
            }
            for (i in 0..2) if (g.dOpen4[i] && i != g.portalDoor) {
                val m = FloatArray(16); Matrix.setIdentityM(m, 0)
                Matrix.translateM(m, 0, -1.2f + 1.2f * i, 12.2f, -1.2f)
                Matrix.rotateM(m, 0, -90f, 1f, 0f, 0f)
                GLES30.glUniform3f(uTint, 0.7f, 0.7f, 0.75f)
                human.node("shovel")?.visible = false
                human.draw(shader, vp, m)
                GLES30.glUniform3f(uTint, 1f, 1f, 1f)
            }
        }
        drawCampExtras(g, ex, ey, ez, fx, fy, fz, ux, uy, uz)
        if (g.humanOn) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.hx, g.hy, g.hz)
            Matrix.rotateM(m, 0, g.hyaw, 0f, 1f, 0f)
            if (g.hlook != 0f) Matrix.rotateM(m, 0, g.hlook, 1f, 0f, 0f)
            human.node("shovel")?.visible = g.shovelOn
            human.node("shovel")?.ax = g.shovelAng
            human.node("rifle")?.visible = g.phase == Phase.BATTLE
            human.draw(shader, vp, m)
            human.node("rifle")?.visible = false
        }
        if (g.sofaOn) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.sofaX, 0f, g.sofaZ)
            Matrix.rotateM(m, 0, g.sofaYaw, 0f, 1f, 0f)
            sofa.draw(shader, vp, m)
        }
        if (g.projActive) {
            val m = FloatArray(16); Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, g.projPos[0], g.projPos[1], g.projPos[2])
            Matrix.rotateM(m, 0, g.time * 500f, 1f, 0.3f, 0f)
            Matrix.scaleM(m, 0, 1.4f, 1.4f, 1.4f)
            melon.draw(shader, vp, m)
        }
    }
}
```

### FILE: app/src/main/java/com/bohdan/horror/GlbModel.kt
```kotlin
package com.bohdan.horror

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import android.opengl.Matrix
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

class Shader(val prog: Int) {
    val uMVP = GLES30.glGetUniformLocation(prog, "uMVP")
    val uModel = GLES30.glGetUniformLocation(prog, "uModel")
    val uColor = GLES30.glGetUniformLocation(prog, "uColor")
    val uEmis = GLES30.glGetUniformLocation(prog, "uEmis")
    val uUseTex = GLES30.glGetUniformLocation(prog, "uUseTex")
    val uTex = GLES30.glGetUniformLocation(prog, "uTex")
}

class Prim(val vbo: Int, val ibo: Int, val count: Int, val color: FloatArray, val emis: FloatArray, val tex: Int)

class GNode(val name: String) {
    val kids = ArrayList<GNode>()
    val prims = ArrayList<Prim>()
    val local = FloatArray(16)
    var ax = 0f
    var ay = 0f
    var az = 0f
    var px = 0f
    var py = 0f
    var pz = 0f
    var visible = true
}

class GlbModel(ctx: Context, asset: String) {
    val nodes = HashMap<String, GNode>()
    lateinit var root: GNode
    private val texCache = HashMap<Int, Int>()
    private val tmpA = FloatArray(16)
    private val tmpM = FloatArray(16)
    private val tmpMVP = FloatArray(16)

    init {
        val bytes = Mod.open(ctx, asset).use { it.readBytes() }
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val jsonLen = bb.getInt(12)
        val json = JSONObject(String(bytes, 20, jsonLen, Charsets.UTF_8))
        val binStart = 20 + jsonLen + 8
        val bin = ByteBuffer.wrap(bytes, binStart, bytes.size - binStart).slice().order(ByteOrder.LITTLE_ENDIAN)
        val jNodes = json.getJSONArray("nodes")
        val built = ArrayList<GNode>()
        for (i in 0 until jNodes.length()) {
            val jn = jNodes.getJSONObject(i)
            val n = GNode(jn.optString("name", "n$i"))
            readLocal(jn, n.local)
            built.add(n)
            nodes[n.name] = n
        }
        for (i in 0 until jNodes.length()) {
            val jn = jNodes.getJSONObject(i)
            if (jn.has("children")) {
                val ch = jn.getJSONArray("children")
                for (k in 0 until ch.length()) built[i].kids.add(built[ch.getInt(k)])
            }
            if (jn.has("mesh")) {
                val mesh = json.getJSONArray("meshes").getJSONObject(jn.getInt("mesh"))
                val prims = mesh.getJSONArray("primitives")
                for (p in 0 until prims.length()) built[i].prims.add(buildPrim(json, bin, prims.getJSONObject(p)))
            }
        }
        val sceneNodes = json.getJSONArray("scenes").getJSONObject(0).getJSONArray("nodes")
        root = built[sceneNodes.getInt(0)]
    }

    fun node(name: String): GNode? = nodes[name]

    private fun readLocal(jn: JSONObject, out: FloatArray) {
        Matrix.setIdentityM(out, 0)
        if (jn.has("matrix")) {
            val a = jn.getJSONArray("matrix")
            for (i in 0 until 16) out[i] = a.getDouble(i).toFloat()
            return
        }
        if (jn.has("translation")) {
            val t = jn.getJSONArray("translation")
            Matrix.translateM(out, 0, t.getDouble(0).toFloat(), t.getDouble(1).toFloat(), t.getDouble(2).toFloat())
        }
        if (jn.has("rotation")) {
            val q = jn.getJSONArray("rotation")
            val r = quatToMat(q.getDouble(0).toFloat(), q.getDouble(1).toFloat(), q.getDouble(2).toFloat(), q.getDouble(3).toFloat())
            val res = FloatArray(16)
            Matrix.multiplyMM(res, 0, out, 0, r, 0)
            System.arraycopy(res, 0, out, 0, 16)
        }
        if (jn.has("scale")) {
            val s = jn.getJSONArray("scale")
            Matrix.scaleM(out, 0, s.getDouble(0).toFloat(), s.getDouble(1).toFloat(), s.getDouble(2).toFloat())
        }
    }

    private fun quatToMat(x: Float, y: Float, z: Float, w: Float): FloatArray {
        val m = FloatArray(16)
        m[0] = 1 - 2 * (y * y + z * z); m[4] = 2 * (x * y - z * w); m[8] = 2 * (x * z + y * w); m[12] = 0f
        m[1] = 2 * (x * y + z * w); m[5] = 1 - 2 * (x * x + z * z); m[9] = 2 * (y * z - x * w); m[13] = 0f
        m[2] = 2 * (x * z - y * w); m[6] = 2 * (y * z + x * w); m[10] = 1 - 2 * (x * x + y * y); m[14] = 0f
        m[3] = 0f; m[7] = 0f; m[11] = 0f; m[15] = 1f
        return m
    }

    private fun accessorInfo(json: JSONObject, idx: Int): IntArray {
        val acc = json.getJSONArray("accessors").getJSONObject(idx)
        val bv = json.getJSONArray("bufferViews").getJSONObject(acc.getInt("bufferView"))
        val comps = when (acc.getString("type")) { "SCALAR" -> 1; "VEC2" -> 2; "VEC3" -> 3; "VEC4" -> 4; else -> 1 }
        val off = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val ct = acc.getInt("componentType")
        val csize = if (ct == 5126 || ct == 5125) 4 else if (ct == 5123) 2 else 1
        val stride = bv.optInt("byteStride", comps * csize)
        return intArrayOf(acc.getInt("count"), comps, off, stride, ct)
    }

    private fun readFloats(json: JSONObject, bin: ByteBuffer, idx: Int): FloatArray {
        val i = accessorInfo(json, idx)
        val out = FloatArray(i[0] * i[1])
        for (n in 0 until i[0]) for (c in 0 until i[1]) out[n * i[1] + c] = bin.getFloat(i[2] + n * i[3] + c * 4)
        return out
    }

    private fun readIndices(json: JSONObject, bin: ByteBuffer, idx: Int): IntArray {
        val i = accessorInfo(json, idx)
        val out = IntArray(i[0])
        for (n in 0 until i[0]) {
            out[n] = when (i[4]) {
                5125 -> bin.getInt(i[2] + n * i[3])
                5123 -> bin.getShort(i[2] + n * i[3]).toInt() and 0xFFFF
                else -> bin.get(i[2] + n * i[3]).toInt() and 0xFF
            }
        }
        return out
    }

    private fun buildPrim(json: JSONObject, bin: ByteBuffer, jp: JSONObject): Prim {
        val at = jp.getJSONObject("attributes")
        val pos = readFloats(json, bin, at.getInt("POSITION"))
        val vc = pos.size / 3
        val nor = if (at.has("NORMAL")) readFloats(json, bin, at.getInt("NORMAL")) else FloatArray(vc * 3)
        val uv = if (at.has("TEXCOORD_0")) readFloats(json, bin, at.getInt("TEXCOORD_0")) else FloatArray(vc * 2)
        val idx = readIndices(json, bin, jp.getInt("indices"))
        val inter = FloatArray(vc * 8)
        for (v in 0 until vc) {
            inter[v * 8] = pos[v * 3]; inter[v * 8 + 1] = pos[v * 3 + 1]; inter[v * 8 + 2] = pos[v * 3 + 2]
            inter[v * 8 + 3] = nor[v * 3]; inter[v * 8 + 4] = nor[v * 3 + 1]; inter[v * 8 + 5] = nor[v * 3 + 2]
            inter[v * 8 + 6] = uv[v * 2]; inter[v * 8 + 7] = uv[v * 2 + 1]
        }
        val ids = IntArray(2)
        GLES30.glGenBuffers(2, ids, 0)
        val fb = ByteBuffer.allocateDirect(inter.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(inter).position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, ids[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, inter.size * 4, fb, GLES30.GL_STATIC_DRAW)
        val ib = ByteBuffer.allocateDirect(idx.size * 4).order(ByteOrder.nativeOrder()).asIntBuffer()
        ib.put(idx).position(0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ids[1])
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, idx.size * 4, ib, GLES30.GL_STATIC_DRAW)
        var color = floatArrayOf(1f, 1f, 1f, 1f)
        var emis = floatArrayOf(0f, 0f, 0f)
        var tex = 0
        if (jp.has("material")) {
            val mat = json.getJSONArray("materials").getJSONObject(jp.getInt("material"))
            if (mat.has("pbrMetallicRoughness")) {
                val pbr = mat.getJSONObject("pbrMetallicRoughness")
                if (pbr.has("baseColorFactor")) {
                    val c = pbr.getJSONArray("baseColorFactor")
                    color = floatArrayOf(c.getDouble(0).toFloat(), c.getDouble(1).toFloat(), c.getDouble(2).toFloat(), 1f)
                }
                if (pbr.has("baseColorTexture")) tex = loadTexture(json, bin, pbr.getJSONObject("baseColorTexture").getInt("index"))
            }
            if (mat.has("emissiveFactor")) {
                val e = mat.getJSONArray("emissiveFactor")
                emis = floatArrayOf(e.getDouble(0).toFloat(), e.getDouble(1).toFloat(), e.getDouble(2).toFloat())
            }
        }
        return Prim(ids[0], ids[1], idx.size, color, emis, tex)
    }

    private fun loadTexture(json: JSONObject, bin: ByteBuffer, texIndex: Int): Int {
        val src = json.getJSONArray("textures").getJSONObject(texIndex).getInt("source")
        if (texCache.containsKey(src)) return texCache[src]!!
        val img = json.getJSONArray("images").getJSONObject(src)
        val bv = json.getJSONArray("bufferViews").getJSONObject(img.getInt("bufferView"))
        val off = bv.optInt("byteOffset", 0)
        val len = bv.getInt("byteLength")
        val data = ByteArray(len)
        for (i in 0 until len) data[i] = bin.get(off + i)
        val bmp = BitmapFactory.decodeByteArray(data, 0, len)
        val t = IntArray(1)
        GLES30.glGenTextures(1, t, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, t[0])
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        bmp.recycle()
        texCache[src] = t[0]
        return t[0]
    }

    fun draw(sh: Shader, vp: FloatArray, model: FloatArray) {
        drawNode(sh, vp, root, model)
    }

    private fun drawNode(sh: Shader, vp: FloatArray, n: GNode, parent: FloatArray) {
        if (!n.visible) return
        val m = FloatArray(16)
        Matrix.multiplyMM(tmpM, 0, parent, 0, n.local, 0)
        Matrix.setIdentityM(tmpA, 0)
        Matrix.translateM(tmpA, 0, n.px, n.py, n.pz)
        Matrix.rotateM(tmpA, 0, n.ay, 0f, 1f, 0f)
        Matrix.rotateM(tmpA, 0, n.ax, 1f, 0f, 0f)
        Matrix.rotateM(tmpA, 0, n.az, 0f, 0f, 1f)
        Matrix.multiplyMM(m, 0, tmpM, 0, tmpA, 0)
        if (n.prims.isNotEmpty()) {
            Matrix.multiplyMM(tmpMVP, 0, vp, 0, m, 0)
            GLES30.glUniformMatrix4fv(sh.uMVP, 1, false, tmpMVP, 0)
            GLES30.glUniformMatrix4fv(sh.uModel, 1, false, m, 0)
            for (p in n.prims) {
                GLES30.glUniform4fv(sh.uColor, 1, p.color, 0)
                GLES30.glUniform3fv(sh.uEmis, 1, p.emis, 0)
                if (p.tex != 0) {
                    GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
                    GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, p.tex)
                    GLES30.glUniform1i(sh.uTex, 0)
                    GLES30.glUniform1f(sh.uUseTex, 1f)
                } else {
                    GLES30.glUniform1f(sh.uUseTex, 0f)
                }
                GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, p.vbo)
                GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, p.ibo)
                GLES30.glEnableVertexAttribArray(0)
                GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 32, 0)
                GLES30.glEnableVertexAttribArray(1)
                GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 32, 12)
                GLES30.glEnableVertexAttribArray(2)
                GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, 32, 24)
                GLES30.glDrawElements(GLES30.GL_TRIANGLES, p.count, GLES30.GL_UNSIGNED_INT, 0)
            }
        }
        for (k in n.kids) drawNode(sh, vp, k, m)
    }
}
```

### FILE: app/src/main/java/com/bohdan/horror/HudState.kt
```kotlin
package com.bohdan.horror

// Незмінний "знімок" стану для інтерфейсу. Створюється в потоці гри, інтерфейс лише читає.
class HudState(
    val prompt: String?,
    val msg: String, val msgT: Float,
    val fade: Float, val flash: Float,
    val bigText: String, val bigT: Float,
    val keyTimer: Float, val keyPhase: Boolean,
    val holding: Boolean, val charging: Boolean, val charge: Float,
    val showF: Boolean,
    val phoneOpen: Boolean, val phoneNum: String, val phoneLines: List<String>,
    val dead: Boolean, val deadText: String, val endScreen: Boolean,
    val gun: Float, val endBlack: Boolean,
    val cut: Boolean, val eyes: Float, val canShoot: Boolean, val endMsg: String,
    val canTaser: Boolean,
    val actionLabel: String,
    val dlgSpeaker: Int, val dlgText: String, val dlgDone: Boolean,
    val redOverlay: Float, val pinMode: Int, val pinShown: String, val dark: Float,
    val pzKind: Int, val pzTitle: String, val pzCells: List<String>, val pzMarks: List<Int>, val pzCols: Int,
    val camp: CampHud?,
    val drive: DriveHud?
)
```

### FILE: app/src/main/java/com/bohdan/horror/HudView.kt
```kotlin
package com.bohdan.horror

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

// Інтерфейс не читає стан гри напряму: лише незмінний знімок holder.hud. Кнопки завжди на екрані.
class HudView(
    ctx: Context,
    private val holder: GameHolder,
    private val onImport: () -> Unit,
    private val onExit: () -> Unit,
    private val onClearMod: () -> Unit
) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; color = Color.WHITE }
    private val rect = RectF()

    private val ROLE_JOY = 1; private val ROLE_LOOK = 2; private val ROLE_E = 3
    private val ROLE_X = 9
    private val ROLE_PAUSE = 8; private val ROLE_F = 4; private val ROLE_C = 5; private val ROLE_T = 6; private val ROLE_PHONE = 7
    private val roles = HashMap<Int, Int>()
    private val lastX = HashMap<Int, Float>()
    private val lastY = HashMap<Int, Float>()
    private var knobX = 0f
    private var knobY = 0f

    private fun joyCx() = width * 0.13f
    private fun joyCy() = height * 0.72f
    private fun joyR() = height * 0.2f
    private fun eX() = width * 0.90f; private fun eY() = height * 0.40f; private fun eR() = height * 0.11f
    private fun tX() = width * 0.86f; private fun tY() = height * 0.72f; private fun tR() = height * 0.15f
    private fun fX() = width * 0.60f; private fun fY() = height * 0.85f; private fun fR() = height * 0.09f

    private fun pauseX() = width * 0.05f
    private fun pauseY() = height * 0.11f
    private fun pauseR() = height * 0.055f

    private fun hit(x: Float, y: Float, cx: Float, cy: Float, r: Float): Boolean {
        val dx = x - cx; val dy = y - cy
        return dx * dx + dy * dy <= r * r * 1.4f
    }

    private fun panel(): RectF = RectF(width * 0.26f, height * 0.04f, width * 0.74f, height * 0.96f)
    private fun keyRect(i: Int): RectF {
        val pn = panel()
        val col = i % 3; val row = i / 3
        val kw = (pn.width() - 4 * 14f) / 3f
        val top = pn.top + pn.height() * 0.36f
        val kh = (pn.bottom - top - 5 * 14f) / 4f
        val l = pn.left + 14f + col * (kw + 14f)
        val t = top + 14f + row * (kh + 14f)
        return RectF(l, t, l + kw, t + kh)
    }
    private val keyChars = charArrayOf('1', '2', '3', '4', '5', '6', '7', '8', '9', 'B', '0', 'C')
    private val keyLabels = arrayOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "←", "0", "Дзвінок")

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (holder.inMenu) return menuTouch(ev)
        val g = holder.g
        val s = holder.hud
        val act = ev.actionMasked
        val idx = ev.actionIndex
        if (s != null && (s.dead || s.endScreen)) {
            if (act == MotionEvent.ACTION_UP) g.wantRestart = true
            return true
        }
        if (s != null && s.dlgSpeaker > 0) { if (act == MotionEvent.ACTION_DOWN) g.pressNext(); return true }
        if (s != null && s.pinMode == 2) {
            if (act == MotionEvent.ACTION_DOWN) {
                val px0 = ev.getX(idx); val py0 = ev.getY(idx)
                if (panel().contains(px0, py0)) { for (i in 0 until 12) if (keyRect(i).contains(px0, py0)) g.pinKey(keyChars[i]) } else g.pinKey('X')
            }
            return true
        }
        if (s != null && s.pzKind > 0) {
            g.moveX = 0f; g.moveY = 0f
            if (act == MotionEvent.ACTION_DOWN) {
                val tx = ev.getX(idx); val ty = ev.getY(idx)
                if (xRect().contains(tx, ty)) g.pzTap(99)
                else for (i in s.pzCells.indices) if (pzRect(i, s.pzCols, s.pzCells.size).contains(tx, ty)) g.pzTap(i)
            }
            return true
        }
        val cpT = s?.camp
        if (cpT != null && cpT.menuKind > 0) {
            g.moveX = 0f; g.moveY = 0f
            if (act == MotionEvent.ACTION_DOWN) {
                val tx = ev.getX(idx); val ty = ev.getY(idx)
                if (menuX().contains(tx, ty)) g.camp.menuTap(99)
                else for (i in cpT.menuRows.indices) if (menuRow(i).contains(tx, ty)) g.camp.menuTap(i)
            }
            return true
        }
        val dvT = s?.drive
        if (dvT != null) return driveTouch(ev, g)
        if (s != null && s.cut) { g.moveX = 0f; g.moveY = 0f; return true }
        val phoneOpen = s != null && s.phoneOpen
        when (act) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val id = ev.getPointerId(idx); val x = ev.getX(idx); val y = ev.getY(idx)
                lastX[id] = x; lastY[id] = y
                var role: Int
                if (hit(x, y, pauseX(), pauseY(), pauseR())) {
                    role = ROLE_PAUSE; g.moveX = 0f; g.moveY = 0f; g.throwHeld = false
                    holder.inMenu = true; menuScreen = 0; Audio.stopAll()
                } else if (exitShown(s) && hit(x, y, exX(), exY(), exR())) {
                    role = ROLE_X; g.camp.exitReq = true
                } else if (phoneOpen && panel().contains(x, y)) {
                    for (i in 0 until 12) if (keyRect(i).contains(x, y)) g.phoneKey(keyChars[i])
                    role = ROLE_PHONE
                } else if (hit(x, y, tX(), tY(), tR())) { role = ROLE_T; g.throwHeld = true; g.pressShoot() }
                else if (hit(x, y, eX(), eY(), eR())) { role = ROLE_E; g.pressE() }
                else if (hit(x, y, fX(), fY(), fR())) { role = ROLE_F; g.pressF() }
                else if (x < width * 0.32f && y > height * 0.3f) { role = ROLE_JOY; updateJoy(g, x, y) }
                else role = ROLE_LOOK
                roles[id] = role
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until ev.pointerCount) {
                    val id = ev.getPointerId(i); val x = ev.getX(i); val y = ev.getY(i)
                    when (roles[id]) {
                        ROLE_JOY -> updateJoy(g, x, y)
                        ROLE_LOOK -> g.addLook(x - (lastX[id] ?: x), y - (lastY[id] ?: y))
                    }
                    lastX[id] = x; lastY[id] = y
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val id = ev.getPointerId(idx)
                when (roles[id]) {
                    ROLE_JOY -> { g.moveX = 0f; g.moveY = 0f; knobX = 0f; knobY = 0f }
                    ROLE_T -> g.throwHeld = false
                }
                roles.remove(id); lastX.remove(id); lastY.remove(id)
                if (act == MotionEvent.ACTION_CANCEL) { g.moveX = 0f; g.moveY = 0f; g.throwHeld = false; knobX = 0f; knobY = 0f }
            }
        }
        return true
    }

    private fun updateJoy(g: Game, x: Float, y: Float) {
        var dx = x - joyCx(); var dy = y - joyCy()
        val r = joyR()
        val len = sqrt(dx * dx + dy * dy)
        if (len > r) { dx = dx / len * r; dy = dy / len * r }
        g.moveX = dx / r          // вправо = крок вправо
        g.moveY = -dy / r         // ВГОРУ на екрані = ВПЕРЕД
        knobX = dx / r; knobY = dy / r
    }

    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int = Color.WHITE, bold: Boolean = true, align: Paint.Align = Paint.Align.CENTER) {
        tp.textSize = size; tp.color = color; tp.isFakeBoldText = bold; tp.textAlign = align
        c.drawText(s, x, y, tp)
        tp.textAlign = Paint.Align.CENTER
    }

    private fun button(c: Canvas, cx: Float, cy: Float, r: Float, label: String, on: Boolean, size: Float) {
        p.style = Paint.Style.FILL; p.color = if (on) Color.argb(160, 225, 225, 235) else Color.argb(55, 120, 120, 130)
        c.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = if (on) Color.argb(230, 255, 255, 255) else Color.argb(90, 255, 255, 255)
        c.drawCircle(cx, cy, r, p)
        text(c, label, cx, cy + size * 0.35f, size, if (on) Color.WHITE else Color.argb(120, 255, 255, 255))
    }

    // ---------------- головне меню ----------------
    private var menuScreen = 0
    private var bg: Bitmap? = null
    private var bgVer = -1
    private var pressed = -1
    private var slider = -1

    private fun canContinue(): Boolean { val g = holder.g; return holder.started && !g.dead && !g.endScreen }

    private fun menuLabels(): List<String> {
        val l = ArrayList<String>()
        if (canContinue() || Save.exists()) { l.add("Продовжити"); l.add("Нова гра") } else l.add("Грати")
        l.add("Налаштування"); l.add("Імпортувати мод")
        if (Mod.name != null) l.add("Вимкнути мод")
        l.add("Вийти")
        return l
    }

    private fun btnRect(i: Int): RectF {
        val bh = height * 0.085f; val gap = height * 0.02f
        val t = height * 0.30f + i * (bh + gap)
        return RectF(width * 0.07f, t, width * 0.41f, t + bh)
    }
    private fun sliderRect(i: Int): RectF {
        val t = height * (0.38f + i * 0.17f)
        return RectF(width * 0.07f, t, width * 0.50f, t + height * 0.05f)
    }
    private fun backRect(): RectF = RectF(width * 0.07f, height * 0.76f, width * 0.30f, height * 0.76f + height * 0.085f)

    private fun setSlider(i: Int, x: Float) {
        val r = sliderRect(i)
        val k = ((x - r.left) / r.width()).coerceIn(0f, 1f)
        if (i == 0) Settings.sens = 0.05f + k * 0.35f else { Settings.volume = k; Audio.setMaster(k) }
    }

    private fun menuAction(label: String) {
        when (label) {
            "Продовжити" -> {
                if (canContinue()) { holder.g.resumeAudio(); holder.inMenu = false }
                else { Audio.stopAll(); holder.hud = null; val ng = Game(); Save.load(ng); holder.g = ng; ng.resumeAudio(); holder.started = true; holder.inMenu = false }
            }
            "Грати" -> { Audio.stopAll(); holder.hud = null; holder.g = Game(); holder.started = true; holder.inMenu = false }
            "Нова гра" -> { Save.clear(); Audio.stopAll(); holder.hud = null; holder.g = Game(); holder.started = true; holder.inMenu = false }
            "Налаштування" -> menuScreen = 1
            "Імпортувати мод" -> { holder.menuMsg = "Вибери .zip з модом"; onImport() }
            "Вимкнути мод" -> onClearMod()
            "Вийти" -> onExit()
        }
    }

    private fun menuTouch(ev: MotionEvent): Boolean {
        val act = ev.actionMasked
        val x = ev.getX(0); val y = ev.getY(0)
        if (act == MotionEvent.ACTION_DOWN) {
            pressed = -1; slider = -1
            if (menuScreen == 0) {
                val labels = menuLabels()
                for (i in labels.indices) if (btnRect(i).contains(x, y)) pressed = i
            } else {
                for (i in 0 until 2) {
                    val r = RectF(sliderRect(i)); r.inset(0f, -height * 0.04f)
                    if (r.contains(x, y)) { slider = i; setSlider(i, x) }
                }
                if (backRect().contains(x, y)) pressed = 102
            }
        } else if (act == MotionEvent.ACTION_MOVE) {
            if (slider >= 0) setSlider(slider, x)
        } else if (act == MotionEvent.ACTION_UP) {
            if (slider >= 0) { Settings.save(context); slider = -1 }
            else if (menuScreen == 0 && pressed >= 0) {
                val labels = menuLabels()
                if (pressed < labels.size && btnRect(pressed).contains(x, y)) menuAction(labels[pressed])
            } else if (menuScreen == 1 && pressed == 102 && backRect().contains(x, y)) menuScreen = 0
            pressed = -1
        }
        return true
    }

    private fun menuButton(c: Canvas, r: RectF, label: String, down: Boolean) {
        p.style = Paint.Style.FILL; p.color = if (down) Color.argb(200, 90, 20, 20) else Color.argb(150, 10, 10, 14)
        c.drawRoundRect(r, 22f, 22f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = Color.argb(170, 255, 255, 255)
        c.drawRoundRect(r, 22f, 22f, p)
        text(c, label, r.centerX(), r.centerY() + height * 0.02f, height * 0.05f)
    }

    private fun drawMenu(c: Canvas, w: Float, h: Float) {
        if (bg == null || bgVer != holder.modVersion) {
            bg = try { BitmapFactory.decodeStream(Mod.open(context, "menu_bg.jpg")) } catch (e: Exception) { null }
            bgVer = holder.modVersion
        }
        val b = bg
        if (b != null) {
            val sc = max(w / b.width, h / b.height)
            val dw = b.width * sc; val dh = b.height * sc
            c.drawBitmap(b, null, RectF((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2), p)
        } else c.drawColor(Color.BLACK)
        val x = w * 0.07f
        text(c, "INSTRUCTION:", x, h * 0.14f, h * 0.06f, Color.rgb(205, 205, 215), true, Paint.Align.LEFT)
        text(c, "DON'T BLINK", x, h * 0.26f, h * 0.11f, Color.WHITE, true, Paint.Align.LEFT)
        val modName = Mod.name
        if (modName != null) text(c, "Мод: " + modName, w * 0.97f, h * 0.06f, h * 0.04f, Color.rgb(160, 230, 160), true, Paint.Align.RIGHT)
        if (menuScreen == 0) {
            val labels = menuLabels()
            for (i in labels.indices) menuButton(c, btnRect(i), labels[i], pressed == i)
        } else {
            text(c, "Налаштування", x, h * 0.34f - h * 0.0f, h * 0.045f, Color.rgb(205, 205, 215), true, Paint.Align.LEFT)
            for (i in 0 until 2) {
                val r = sliderRect(i)
                val k = if (i == 0) ((Settings.sens - 0.05f) / 0.35f).coerceIn(0f, 1f) else Settings.volume
                text(c, if (i == 0) "Чутливість огляду" else "Гучність", r.left, r.top - h * 0.02f, h * 0.04f, Color.WHITE, true, Paint.Align.LEFT)
                p.style = Paint.Style.FILL; p.color = Color.argb(120, 255, 255, 255)
                c.drawRoundRect(RectF(r.left, r.centerY() - h * 0.008f, r.right, r.centerY() + h * 0.008f), 8f, 8f, p)
                p.color = Color.rgb(200, 40, 40)
                c.drawRoundRect(RectF(r.left, r.centerY() - h * 0.008f, r.left + r.width() * k, r.centerY() + h * 0.008f), 8f, 8f, p)
                p.color = Color.WHITE
                c.drawCircle(r.left + r.width() * k, r.centerY(), h * 0.03f, p)
            }
            menuButton(c, backRect(), "Назад", pressed == 102)
        }
        val msg = holder.menuMsg
        if (msg.isNotEmpty()) text(c, msg, w * 0.07f, h * 0.97f, h * 0.04f, Color.rgb(230, 230, 160), false, Paint.Align.LEFT)
        text(c, "IDB 15.0.1", w * 0.97f, h * 0.97f, h * 0.03f, Color.GRAY, false, Paint.Align.RIGHT)
    }

    private var portBlue: Bitmap? = null
    private var portMut: Bitmap? = null
    private var portPlayer: Bitmap? = null
    private var portPerson: Bitmap? = null

    private fun portrait(sp: Int): Bitmap? {
        if (sp == 4) {
            if (portPerson == null) portPerson = try { BitmapFactory.decodeStream(context.assets.open("portrait_person.png")) } catch (e: Exception) { null }
            return portPerson
        }
        if (sp == 1) {
            if (portBlue == null) portBlue = try { BitmapFactory.decodeStream(context.assets.open("portrait_blue.png")) } catch (e: Exception) { null }
            return portBlue
        }
        if (sp == 3) {
            if (portPlayer == null) portPlayer = try { BitmapFactory.decodeStream(context.assets.open("portrait_player.png")) } catch (e: Exception) { null }
            return portPlayer
        }
        if (portMut == null) portMut = try { BitmapFactory.decodeStream(context.assets.open("portrait_mutant.png")) } catch (e: Exception) { null }
        return portMut
    }

    private fun drawDialogue(c: Canvas, s: HudState, w: Float, h: Float) {
        val side = h * 0.22f
        val totalW = w * 0.62f
        val boxW = totalW - side
        val left = (w - totalW) / 2f
        val top = h * 0.74f
        val box = RectF(left, top, left + boxW, top + side)
        val pr = RectF(left + boxW, top, left + totalW, top + side)
        val accent = if (s.dlgSpeaker == 1) Color.rgb(90, 150, 255) else if (s.dlgSpeaker == 3) Color.rgb(220, 220, 230) else if (s.dlgSpeaker == 4) Color.rgb(255, 200, 90) else Color.rgb(230, 60, 60)
        p.style = Paint.Style.FILL; p.color = Color.argb(230, 12, 12, 18); c.drawRoundRect(box, 18f, 18f, p)
        p.color = Color.argb(245, 8, 8, 12); c.drawRect(pr, p)
        val bmp = portrait(s.dlgSpeaker)
        if (bmp != null) c.drawBitmap(bmp, null, pr, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = accent
        c.drawRoundRect(box, 18f, 18f, p); c.drawRect(pr, p)
        text(c, if (s.dlgSpeaker == 1) "Синій" else if (s.dlgSpeaker == 3) "Ти" else if (s.dlgSpeaker == 4) "Людина" else "Мутант", box.left + w * 0.015f, box.top + h * 0.05f, h * 0.04f, accent, true, Paint.Align.LEFT)
        tp.textSize = h * 0.045f; tp.isFakeBoldText = false; tp.color = Color.WHITE; tp.textAlign = Paint.Align.LEFT
        val maxW = boxW - w * 0.03f
        var line = ""; var y = box.top + h * 0.105f
        for (word in s.dlgText.split(" ")) {
            val tryLine = if (line.isEmpty()) word else line + " " + word
            if (tp.measureText(tryLine) > maxW && line.isNotEmpty()) { c.drawText(line, box.left + w * 0.015f, y, tp); y += h * 0.055f; line = word } else line = tryLine
        }
        if (line.isNotEmpty()) c.drawText(line, box.left + w * 0.015f, y, tp)
        tp.textAlign = Paint.Align.CENTER
        if (s.dlgDone) text(c, "ДАЛІ ▶", box.right - w * 0.015f, box.bottom - h * 0.02f, h * 0.032f, Color.GRAY, true, Paint.Align.RIGHT)
    }

    private fun pzPanel() = RectF(width * 0.16f, height * 0.08f, width * 0.84f, height * 0.94f)
    private fun xRect(): RectF { val pn = pzPanel(); return RectF(pn.right - height * 0.14f, pn.top + 6f, pn.right - 6f, pn.top + height * 0.12f) }
    private fun pzRect(i: Int, cols: Int, n: Int): RectF {
        val pn = pzPanel(); val rows = (n + cols - 1) / cols; val gap = height * 0.02f
        val topArea = pn.top + height * 0.2f; val availH = pn.bottom - topArea - gap; val availW = pn.width() - gap * 2
        val cell = min((availW - gap * (cols - 1)) / cols, (availH - gap * (rows - 1)) / rows)
        val gridW = cell * cols + gap * (cols - 1); val left0 = pn.centerX() - gridW / 2
        val l = left0 + (i % cols) * (cell + gap); val t = topArea + (i / cols) * (cell + gap)
        return RectF(l, t, l + cell, t + cell)
    }

    // ---------------- табір / бій / титри ----------------
    private fun menuPanel(): RectF = RectF(width * 0.14f, height * 0.08f, width * 0.86f, height * 0.92f)
    private fun menuRow(i: Int): RectF {
        val pn = menuPanel(); val rh = height * 0.13f; val gap = height * 0.02f
        val top = pn.top + height * 0.17f + i * (rh + gap)
        return RectF(pn.left + width * 0.02f, top, pn.right - width * 0.02f, top + rh)
    }
    private fun menuX(): RectF { val pn = menuPanel(); return RectF(pn.right - height * 0.14f, pn.top + 6f, pn.right - 6f, pn.top + height * 0.12f) }

    private fun hbar(c: Canvas, x: Float, y: Float, bw: Float, bh: Float, k: Float, col: Int) {
        p.style = Paint.Style.FILL; p.color = Color.argb(150, 0, 0, 0); c.drawRect(x, y, x + bw, y + bh, p)
        p.color = col; c.drawRect(x, y, x + bw * max(0f, min(1f, k)), y + bh, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = Color.argb(200, 255, 255, 255); c.drawRect(x, y, x + bw, y + bh, p)
    }

    // ---------- кнопка виходу з кулемета, стрілка на монстра, статус потяга ----------
    private fun exX() = width * 0.05f
    private fun exY() = height * 0.27f
    private fun exR() = height * 0.065f
    private fun exitShown(s: HudState?): Boolean { val cp = s?.camp; return cp != null && cp.stage == 2 && cp.seated }

    private fun drawBattleExtras(c: Canvas, cp: CampHud, w: Float, h: Float) {
        if (cp.seated) {
            val r = exR(); val x = exX(); val y = exY()
            p.style = Paint.Style.FILL; p.color = Color.argb(120, 30, 30, 40); c.drawCircle(x, y, r, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = Color.argb(230, 255, 255, 255); c.drawCircle(x, y, r, p)
            p.strokeWidth = r * 0.14f; p.strokeCap = Paint.Cap.ROUND
            c.drawLine(x + r * 0.38f, y, x - r * 0.38f, y, p)
            c.drawLine(x - r * 0.38f, y, x - r * 0.06f, y - r * 0.3f, p)
            c.drawLine(x - r * 0.38f, y, x - r * 0.06f, y + r * 0.3f, p)
            p.strokeCap = Paint.Cap.BUTT
        }
        if (cp.monAng != 999f && Math.abs(cp.monAng) > 30f) {
            val left = cp.monAng > 0f
            val ax = if (left) w * 0.05f else w * 0.95f; val dir = if (left) -1f else 1f; val ay = h * 0.5f
            val path = android.graphics.Path()
            path.moveTo(ax + dir * h * 0.05f, ay); path.lineTo(ax - dir * h * 0.03f, ay - h * 0.05f); path.lineTo(ax - dir * h * 0.03f, ay + h * 0.05f); path.close()
            p.style = Paint.Style.FILL; p.color = Color.argb(210, 255, 60, 50); c.drawPath(path, p)
            text(c, "МОНСТР " + cp.monDist.toInt() + " м", if (left) w * 0.13f else w * 0.87f, ay + h * 0.012f, h * 0.03f, Color.rgb(255, 120, 110))
        }
        val ls = if (cp.lever == 1) "вперед" else if (cp.lever == 2) "назад" else "стоп"
        text(c, "ПОТЯГ: " + ls + "  " + (Math.abs(cp.trainV) * 3.6f).toInt() + " км/год", w / 2, h * 0.185f, h * 0.028f, Color.rgb(200, 210, 230))
    }

    // ---------- поїздка на машині ----------
    private fun dvL() = floatArrayOf(width * 0.09f, height * 0.80f, height * 0.12f)
    private fun dvR() = floatArrayOf(width * 0.25f, height * 0.80f, height * 0.12f)
    private fun dvGas() = floatArrayOf(width * 0.91f, height * 0.77f, height * 0.15f)
    private fun dvBrake() = floatArrayOf(width * 0.75f, height * 0.84f, height * 0.10f)
    private fun dvCruise() = floatArrayOf(width * 0.91f, height * 0.49f, height * 0.075f)
    private fun hitB(x: Float, y: Float, b: FloatArray) = hit(x, y, b[0], b[1], b[2])

    private fun driveTouch(ev: MotionEvent, g: Game): Boolean {
        val act = ev.actionMasked; val idx = ev.actionIndex
        val dv = g.drive
        var l = false; var r = false; var gas = false; var br = false
        for (i in 0 until ev.pointerCount) {
            if ((act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_POINTER_UP) && i == idx) continue
            if (act == MotionEvent.ACTION_CANCEL) continue
            val x = ev.getX(i); val y = ev.getY(i)
            if (hitB(x, y, dvL())) l = true else if (hitB(x, y, dvR())) r = true else if (hitB(x, y, dvGas())) gas = true else if (hitB(x, y, dvBrake())) br = true
        }
        dv.inSteer = (if (r) 1f else 0f) - (if (l) 1f else 0f)
        dv.inGas = gas; dv.inBrake = br
        when (act) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val id = ev.getPointerId(idx); val x = ev.getX(idx); val y = ev.getY(idx)
                lastX[id] = x; lastY[id] = y
                if (hit(x, y, pauseX(), pauseY(), pauseR())) {
                    dv.inSteer = 0f; dv.inGas = false; dv.inBrake = false
                    holder.inMenu = true; menuScreen = 0; Audio.stopAll()
                } else if (hitB(x, y, dvCruise())) dv.cruiseReq = true
                else if (!(hitB(x, y, dvL()) || hitB(x, y, dvR()) || hitB(x, y, dvGas()) || hitB(x, y, dvBrake()))) roles[id] = ROLE_LOOK
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until ev.pointerCount) {
                    val id = ev.getPointerId(i); val x = ev.getX(i); val y = ev.getY(i)
                    if (roles[id] == ROLE_LOOK) g.addLook(x - (lastX[id] ?: x), y - (lastY[id] ?: y))
                    lastX[id] = x; lastY[id] = y
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val id = ev.getPointerId(idx)
                roles.remove(id); lastX.remove(id); lastY.remove(id)
            }
        }
        return true
    }

    private fun roundBtn(c: Canvas, b: FloatArray, label: String, on: Boolean, size: Float) {
        p.style = Paint.Style.FILL; p.color = if (on) Color.argb(170, 255, 200, 60) else Color.argb(90, 255, 255, 255); c.drawCircle(b[0], b[1], b[2], p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = Color.argb(200, 255, 255, 255); c.drawCircle(b[0], b[1], b[2], p)
        text(c, label, b[0], b[1] + size * 0.35f, size, Color.WHITE)
    }

    private fun drawDrive(c: Canvas, dv: DriveHud, w: Float, h: Float) {
        if (dv.sub >= 1) {
            roundBtn(c, dvL(), "◀", dv.steer < -0.3f, h * 0.09f)
            roundBtn(c, dvR(), "▶", dv.steer > 0.3f, h * 0.09f)
            roundBtn(c, dvGas(), "ГАЗ", dv.gas, h * 0.06f)
            roundBtn(c, dvBrake(), "СТОП", dv.brake, h * 0.04f)
            roundBtn(c, dvCruise(), "АВТО", dv.cruise, h * 0.03f)
        }
        text(c, dv.kmh.toInt().toString() + " км/год", w / 2, h * 0.12f, h * 0.05f, if (dv.off) Color.rgb(255, 110, 100) else Color.WHITE)
        text(c, "До табору: " + "%.1f".format(dv.remainKm) + " км", w / 2, h * 0.175f, h * 0.034f, Color.rgb(255, 225, 140))
        hbar(c, w * 0.3f, h * 0.19f, w * 0.4f, h * 0.018f, dv.prog, Color.rgb(255, 210, 40))
        p.style = Paint.Style.FILL; p.color = Color.argb(90, 120, 120, 130); c.drawCircle(pauseX(), pauseY(), pauseR(), p)
        p.color = Color.argb(220, 255, 255, 255)
        c.drawRect(pauseX() - pauseR() * 0.38f, pauseY() - pauseR() * 0.4f, pauseX() - pauseR() * 0.1f, pauseY() + pauseR() * 0.4f, p)
        c.drawRect(pauseX() + pauseR() * 0.1f, pauseY() - pauseR() * 0.4f, pauseX() + pauseR() * 0.38f, pauseY() + pauseR() * 0.4f, p)
    }

    private fun drawCamp(c: Canvas, cp: CampHud, w: Float, h: Float) {
        if (cp.stage >= 3) return
        if (cp.stage == 2) drawBattleExtras(c, cp, w, h)
        val sec = max(0f, cp.left).toInt()
        val tm = "%02d:%02d".format(sec / 60, sec % 60)
        val head = if (cp.night) "НІЧ " + cp.day + " з 5" else "ДЕНЬ " + cp.day + " з 5"
        val tail = if (cp.inf) "до перемоги" else if (cp.night) "до ранку " + tm else "до вечора " + tm
        text(c, head + "  ·  " + tail, w / 2, h * 0.065f, h * 0.036f, if (cp.night) Color.rgb(150, 170, 255) else Color.rgb(255, 225, 140))
        if (cp.stage == 2) {
            text(c, "МОНСТР  " + cp.bossHp.toInt() + "%", w / 2, h * 0.115f, h * 0.034f, Color.rgb(255, 120, 110))
            hbar(c, w * 0.25f, h * 0.13f, w * 0.5f, h * 0.03f, cp.bossHp / cp.bossMax, Color.rgb(200, 30, 30))
            hbar(c, w * 0.35f, h * 0.18f, w * 0.3f, h * 0.022f, cp.heat / 400f, if (cp.cool > 0f) Color.rgb(255, 80, 40) else Color.rgb(255, 170, 40))
            val st = if (cp.cool > 0f) "ПЕРЕГРІВ  " + (cp.cool + 0.5f).toInt() + " с" else "кулемет " + cp.spin.toInt() + " км/год"
            text(c, st, w / 2, h * 0.225f, h * 0.03f, if (cp.cool > 0f) Color.rgb(255, 90, 60) else Color.WHITE)
            text(c, "Потяг", w * 0.11f, h * 0.115f, h * 0.028f, Color.WHITE, false, Paint.Align.LEFT)
            hbar(c, w * 0.11f, h * 0.125f, w * 0.13f, h * 0.02f, cp.trainHp / max(1f, cp.trainMax), Color.rgb(90, 170, 255))
            text(c, "Здоров'я", w * 0.11f, h * 0.18f, h * 0.028f, Color.WHITE, false, Paint.Align.LEFT)
            hbar(c, w * 0.11f, h * 0.19f, w * 0.13f, h * 0.02f, cp.hp / 100f, Color.rgb(90, 220, 110))
        } else {
            text(c, "Дер " + cp.wood + "   Зал " + cp.iron + "   Кам " + cp.stone, w * 0.11f, h * 0.065f, h * 0.034f, Color.WHITE, true, Paint.Align.LEFT)
        }
        if (cp.boardLeft > 0f) text(c, "Він іде! До потяга: " + (cp.boardLeft.toInt() + 1) + " с", w / 2, h * 0.30f, h * 0.045f, Color.rgb(255, 90, 70))
        if (cp.menuKind > 0) drawMenu(c, cp, w, h)
    }

    private fun drawMenu(c: Canvas, cp: CampHud, w: Float, h: Float) {
        val pn = menuPanel()
        p.style = Paint.Style.FILL; p.color = Color.argb(238, 15, 15, 22); c.drawRoundRect(pn, 34f, 34f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = Color.argb(255, 110, 100, 70); c.drawRoundRect(pn, 34f, 34f, p)
        text(c, cp.menuTitle, pn.centerX(), pn.top + h * 0.075f, h * 0.06f, Color.rgb(255, 210, 120))
        text(c, "Дер " + cp.wood + "   Зал " + cp.iron + "   Кам " + cp.stone, pn.centerX(), pn.top + h * 0.135f, h * 0.04f, Color.WHITE, false)
        for (i in cp.menuRows.indices) {
            val r = menuRow(i); val st = cp.menuState[i]
            p.style = Paint.Style.FILL
            p.color = if (st == 2) Color.rgb(30, 70, 40) else if (st == 1) Color.rgb(50, 60, 100) else Color.rgb(40, 40, 46)
            c.drawRoundRect(r, 22f, 22f, p)
            text(c, cp.menuRows[i], r.centerX(), r.centerY() + h * 0.012f, h * 0.033f, if (st == 0) Color.GRAY else Color.WHITE, st != 0)
        }
        val xr = menuX()
        p.style = Paint.Style.FILL; p.color = Color.rgb(150, 40, 40); c.drawRoundRect(xr, 18f, 18f, p)
        text(c, "X", xr.centerX(), xr.centerY() + h * 0.02f, h * 0.06f)
    }

    private fun drawCampTop(c: Canvas, cp: CampHud, w: Float, h: Float) {
        if (cp.title.isNotEmpty()) {
            p.style = Paint.Style.FILL; p.color = Color.BLACK; c.drawRect(0f, 0f, w, h, p)
            text(c, cp.title, w / 2, h * 0.52f, h * 0.10f, Color.WHITE)
        }
        if (cp.credits) {
            p.style = Paint.Style.FILL; p.color = Color.BLACK; c.drawRect(0f, 0f, w, h, p)
            val lh = h * 0.075f
            val lines = Credits.lines
            for (i in lines.indices) {
                val y = h - cp.credT * lh + i * lh
                if (y < -lh || y > h + lh) continue
                val ln = lines[i]
                if (ln.isEmpty()) continue
                if (ln.startsWith("!")) text(c, ln.substring(1), w / 2, y, h * 0.075f, Color.WHITE)
                else if (ln.startsWith("#")) text(c, ln.substring(1), w / 2, y, h * 0.04f, Color.rgb(255, 205, 100))
                else text(c, ln, w / 2, y, h * 0.045f, Color.rgb(235, 235, 240), false)
            }
        }
    }

    private fun drawPuzzle(c: Canvas, s: HudState, w: Float, h: Float) {
        val pn = pzPanel()
        p.style = Paint.Style.FILL; p.color = Color.argb(242, 12, 12, 18); c.drawRoundRect(pn, 30f, 30f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = Color.rgb(160, 160, 200); c.drawRoundRect(pn, 30f, 30f, p)
        text(c, s.pzTitle, pn.centerX(), pn.top + h * 0.11f, h * 0.045f, Color.WHITE)
        val xr = xRect(); p.style = Paint.Style.FILL; p.color = Color.argb(220, 120, 30, 30); c.drawRoundRect(xr, 12f, 12f, p)
        text(c, "X", xr.centerX(), xr.centerY() + h * 0.02f, h * 0.06f)
        val base = intArrayOf(Color.rgb(150, 30, 30), Color.rgb(30, 130, 50), Color.rgb(40, 60, 170), Color.rgb(190, 160, 20))
        val bright = intArrayOf(Color.rgb(255, 70, 70), Color.rgb(70, 255, 110), Color.rgb(90, 130, 255), Color.rgb(255, 235, 60))
        for (i in s.pzCells.indices) {
            if (i >= s.pzMarks.size) break
            val r = pzRect(i, s.pzCols, s.pzCells.size); val mk = s.pzMarks[i]
            p.style = Paint.Style.FILL
            p.color = if (s.pzKind == 1) (if (mk == 1) bright[i % 4] else base[i % 4]) else when (mk) {
                1 -> Color.rgb(230, 230, 240); 2 -> Color.rgb(40, 160, 70); 3 -> Color.rgb(200, 40, 40); else -> Color.rgb(45, 45, 60)
            }
            c.drawRoundRect(r, 18f, 18f, p)
            text(c, s.pzCells[i], r.centerX(), r.centerY() + h * 0.02f, if (s.pzKind == 1) h * 0.035f else h * 0.065f, if (s.pzKind != 1 && mk == 1) Color.BLACK else Color.WHITE)
        }
    }

    private fun drawPin(c: Canvas, s: HudState, w: Float, h: Float) {
        if (s.pinMode == 1) {
            val r = RectF(w * 0.35f, h * 0.05f, w * 0.65f, h * 0.2f)
            p.style = Paint.Style.FILL; p.color = Color.argb(220, 10, 10, 14); c.drawRoundRect(r, 16f, 16f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = Color.rgb(90, 150, 255); c.drawRoundRect(r, 16f, 16f, p)
            text(c, if (s.pinShown.isEmpty()) "- - - -" else s.pinShown.toCharArray().joinToString(" "), r.centerX(), r.centerY() + h * 0.035f, h * 0.1f, Color.rgb(120, 255, 150))
        } else if (s.pinMode == 2) {
            val pn = panel()
            p.style = Paint.Style.FILL; p.color = Color.argb(240, 10, 14, 10); c.drawRoundRect(pn, 40f, 40f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = Color.rgb(60, 200, 90); c.drawRoundRect(pn, 40f, 40f, p)
            text(c, "ВВЕДІТЬ ПАРОЛЬ", w / 2, pn.top + pn.height() * 0.08f, h * 0.05f, Color.rgb(120, 255, 150))
            text(c, if (s.pinShown.isEmpty()) "____" else s.pinShown, w / 2, pn.top + pn.height() * 0.2f, h * 0.1f, Color.WHITE)
            for (i in 0 until 12) {
                val k = keyRect(i)
                p.style = Paint.Style.FILL; p.color = if (i == 11) Color.rgb(30, 140, 60) else Color.rgb(35, 45, 38)
                c.drawRoundRect(k, 24f, 24f, p)
                text(c, if (i == 11) "OK" else keyLabels[i], k.centerX(), k.centerY() + h * 0.02f, h * 0.07f)
            }
        }
    }

    override fun onDraw(c: Canvas) {
        val s = holder.hud
        val w = width.toFloat(); val h = height.toFloat()
        if (w < 10f) { postInvalidateOnAnimation(); return }
        if (holder.inMenu) { drawMenu(c, w, h); postInvalidateOnAnimation(); return }

        // приціл
        p.style = Paint.Style.FILL; p.color = Color.argb(160, 255, 255, 255)
        c.drawCircle(w / 2, h / 2, 4f, p)

        // кружечок заряду кавуна
        if (s != null && s.holding && s.charging) {
            val col = if (s.charge < 0.55f) Color.rgb(60, 220, 80) else if (s.charge < 0.8f) Color.rgb(240, 220, 40) else Color.rgb(240, 50, 40)
            val r = h * 0.2f
            rect.set(w / 2 - r, h / 2 - r, w / 2 + r, h / 2 + r)
            p.style = Paint.Style.STROKE; p.strokeWidth = h * 0.03f; p.color = Color.argb(70, 255, 255, 255)
            c.drawCircle(w / 2, h / 2, r, p)
            p.color = col
            c.drawArc(rect, -90f, min(1f, s.charge) * 360f, false, p)
        }

        if ((s == null || !s.cut) && s?.drive == null) {
        // джойстик
        p.style = Paint.Style.FILL; p.color = Color.argb(60, 255, 255, 255)
        c.drawCircle(joyCx(), joyCy(), joyR(), p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = Color.argb(140, 255, 255, 255)
        c.drawCircle(joyCx(), joyCy(), joyR(), p)
        p.style = Paint.Style.FILL; p.color = Color.argb(170, 255, 255, 255)
        c.drawCircle(joyCx() + knobX * joyR(), joyCy() + knobY * joyR(), joyR() * 0.38f, p)

        // кнопки завжди на екрані; блідні, коли недоступні
        val prompt = s?.prompt
        button(c, eX(), eY(), eR(), "E", prompt != null, h * 0.07f)
        if (prompt != null) text(c, prompt, eX() - eR() * 1.3f, eY() + h * 0.018f, h * 0.05f, Color.WHITE, true, Paint.Align.RIGHT)
        button(c, tX(), tY(), tR(), if (s != null && s.actionLabel.isNotEmpty()) s.actionLabel else "КИНУТИ", s != null && (s.holding || s.actionLabel.isNotEmpty()), h * 0.035f)
        button(c, fX(), fY(), fR(), "F", s != null && (s.showF || s.phoneOpen), h * 0.06f)
        p.style = Paint.Style.FILL; p.color = Color.argb(90, 120, 120, 130); c.drawCircle(pauseX(), pauseY(), pauseR(), p)
        p.color = Color.argb(220, 255, 255, 255)
        c.drawRect(pauseX() - pauseR() * 0.38f, pauseY() - pauseR() * 0.4f, pauseX() - pauseR() * 0.1f, pauseY() + pauseR() * 0.4f, p)
        c.drawRect(pauseX() + pauseR() * 0.1f, pauseY() - pauseR() * 0.4f, pauseX() + pauseR() * 0.38f, pauseY() + pauseR() * 0.4f, p)

        }

        if (s != null) {
            if (s.keyTimer >= 0f && s.keyPhase) {
                val t = s.keyTimer.toInt() + 1
                text(c, "$t", w / 2, h * 0.12f, h * 0.12f, if (t <= 15) Color.rgb(255, 60, 50) else Color.WHITE)
            }
            if (s.msgT > 0f && s.msg.isNotEmpty()) text(c, s.msg, w / 2, h * 0.2f, h * 0.05f, Color.argb(min(255, (s.msgT * 255).toInt()), 255, 255, 255))

            if (s.phoneOpen) {
                val pn = panel()
                p.style = Paint.Style.FILL; p.color = Color.argb(235, 15, 15, 20); c.drawRoundRect(pn, 40f, 40f, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = Color.argb(255, 90, 90, 110); c.drawRoundRect(pn, 40f, 40f, p)
                text(c, if (s.phoneNum.isEmpty()) "Введи номер" else s.phoneNum, w / 2, pn.top + pn.height() * 0.1f, h * 0.09f, if (s.phoneNum.isEmpty()) Color.GRAY else Color.WHITE)
                var ly = pn.top + pn.height() * 0.17f
                for (ln in s.phoneLines) { text(c, ln, w / 2, ly, h * 0.04f, Color.rgb(150, 230, 160), false); ly += h * 0.055f }
                for (i in 0 until 12) {
                    val k = keyRect(i)
                    p.style = Paint.Style.FILL
                    p.color = if (i == 11) Color.rgb(30, 140, 60) else Color.rgb(45, 45, 58)
                    c.drawRoundRect(k, 24f, 24f, p)
                    text(c, keyLabels[i], k.centerX(), k.centerY() + h * 0.02f, if (i == 11) h * 0.04f else h * 0.07f)
                }
            }

            if (s.bigT > 0f && s.bigText.isNotEmpty()) text(c, s.bigText, w / 2, h * 0.45f, h * 0.15f, Color.argb(min(255, (s.bigT * 255).toInt()), 200, 0, 0))
            if (s.redOverlay > 0.01f) { p.style = Paint.Style.FILL; p.color = Color.argb((min(1f, s.redOverlay) * 255).toInt(), 190, 10, 10); c.drawRect(0f, 0f, w, h, p) }
            if (s.dark > 0.01f) { p.style = Paint.Style.FILL; p.color = Color.argb((min(1f, s.dark) * 255).toInt(), 0, 0, 0); c.drawRect(0f, 0f, w, h, p) }
            if (s.pinMode > 0) drawPin(c, s, w, h)
            if (s.pzKind > 0) drawPuzzle(c, s, w, h)
            val cpD = s.camp
            if (cpD != null) drawCamp(c, cpD, w, h)
            val dvD = s.drive
            if (dvD != null) drawDrive(c, dvD, w, h)
            if (s.dlgSpeaker > 0) drawDialogue(c, s, w, h)
            if (s.eyes > 0.001f) {
                p.style = Paint.Style.FILL; p.color = Color.BLACK
                val eh = h / 2f * min(1f, s.eyes)
                c.drawRect(0f, 0f, w, eh, p); c.drawRect(0f, h - eh, w, h, p)
            }
            if (s.flash > 0.01f) { p.style = Paint.Style.FILL; p.color = Color.argb((min(1f, s.flash) * 255).toInt(), 255, 255, 255); c.drawRect(0f, 0f, w, h, p) }
            if (s.fade > 0.01f) { p.style = Paint.Style.FILL; p.color = Color.argb((min(1f, s.fade) * 255).toInt(), 0, 0, 0); c.drawRect(0f, 0f, w, h, p) }

            val cpT2 = s.camp
            if (cpT2 != null) drawCampTop(c, cpT2, w, h)
            if (s.dead) {
                p.style = Paint.Style.FILL; p.color = Color.argb(150, 40, 0, 0); c.drawRect(0f, 0f, w, h, p)
                text(c, "ТИ ПРОГРАВ", w / 2, h * 0.42f, h * 0.10f, Color.rgb(230, 30, 30))
                text(c, s.deadText, w / 2, h * 0.49f, h * 0.045f)
                text(c, "Торкнись екрана, щоб почати знову", w / 2, h * 0.6f, h * 0.04f, Color.LTGRAY, false)
            }
            if (s.endScreen) {
                p.style = Paint.Style.FILL; p.color = Color.BLACK; c.drawRect(0f, 0f, w, h, p)
                if (s.endMsg.isNotEmpty()) text(c, s.endMsg, w / 2, h * 0.48f, h * 0.11f, Color.WHITE)
                text(c, "Торкнись екрана, щоб зіграти знову", w / 2, h * 0.9f, h * 0.035f, Color.GRAY, false)
            }
        }
        postInvalidateOnAnimation()
    }
}
```

### FILE: app/src/main/java/com/bohdan/horror/Lab2Data.kt
```kotlin
package com.bohdan.horror

object Lab2Data {
    const val PDOOR_X = 22.5f
    const val PDOOR_Z = 7.5f
    const val CDOOR_X = 64.5f
    const val CDOOR_Z = 61.5f
    const val COMP_X = 80.0f
    const val COMP_Z = 61.5f
    val dyna = arrayOf(
        floatArrayOf(69.0f, 55.5f),
        floatArrayOf(69.0f, 67.5f),
        floatArrayOf(79.5f, 56.0f),
        floatArrayOf(79.5f, 67.0f)
    )
    val route = arrayOf(
        floatArrayOf(7.50f, 7.50f),
        floatArrayOf(64.50f, 7.50f),
        floatArrayOf(64.50f, 16.50f),
        floatArrayOf(16.50f, 16.50f),
        floatArrayOf(16.50f, 25.50f),
        floatArrayOf(64.50f, 25.50f),
        floatArrayOf(64.50f, 34.50f),
        floatArrayOf(16.50f, 34.50f),
        floatArrayOf(16.50f, 43.50f),
        floatArrayOf(64.50f, 43.50f),
        floatArrayOf(64.50f, 52.50f),
        floatArrayOf(16.50f, 52.50f),
        floatArrayOf(16.50f, 61.50f),
        floatArrayOf(64.50f, 61.50f),
        floatArrayOf(73.50f, 61.50f)
    )
    val lamps = arrayOf(
        floatArrayOf(10.67f, 7.50f),
        floatArrayOf(17.00f, 7.50f),
        floatArrayOf(23.33f, 7.50f),
        floatArrayOf(29.67f, 7.50f),
        floatArrayOf(36.00f, 7.50f),
        floatArrayOf(42.33f, 7.50f),
        floatArrayOf(48.67f, 7.50f),
        floatArrayOf(55.00f, 7.50f),
        floatArrayOf(61.33f, 7.50f),
        floatArrayOf(64.50f, 12.00f),
        floatArrayOf(61.50f, 16.50f),
        floatArrayOf(55.50f, 16.50f),
        floatArrayOf(49.50f, 16.50f),
        floatArrayOf(43.50f, 16.50f),
        floatArrayOf(37.50f, 16.50f),
        floatArrayOf(31.50f, 16.50f),
        floatArrayOf(25.50f, 16.50f),
        floatArrayOf(19.50f, 16.50f),
        floatArrayOf(16.50f, 21.00f),
        floatArrayOf(19.50f, 25.50f),
        floatArrayOf(25.50f, 25.50f),
        floatArrayOf(31.50f, 25.50f),
        floatArrayOf(37.50f, 25.50f),
        floatArrayOf(43.50f, 25.50f),
        floatArrayOf(49.50f, 25.50f),
        floatArrayOf(55.50f, 25.50f),
        floatArrayOf(61.50f, 25.50f),
        floatArrayOf(64.50f, 30.00f),
        floatArrayOf(61.50f, 34.50f),
        floatArrayOf(55.50f, 34.50f),
        floatArrayOf(49.50f, 34.50f),
        floatArrayOf(43.50f, 34.50f),
        floatArrayOf(37.50f, 34.50f),
        floatArrayOf(31.50f, 34.50f),
        floatArrayOf(25.50f, 34.50f),
        floatArrayOf(19.50f, 34.50f),
        floatArrayOf(16.50f, 39.00f),
        floatArrayOf(19.50f, 43.50f),
        floatArrayOf(25.50f, 43.50f),
        floatArrayOf(31.50f, 43.50f),
        floatArrayOf(37.50f, 43.50f),
        floatArrayOf(43.50f, 43.50f),
        floatArrayOf(49.50f, 43.50f),
        floatArrayOf(55.50f, 43.50f),
        floatArrayOf(61.50f, 43.50f),
        floatArrayOf(64.50f, 48.00f),
        floatArrayOf(61.50f, 52.50f),
        floatArrayOf(55.50f, 52.50f),
        floatArrayOf(49.50f, 52.50f),
        floatArrayOf(43.50f, 52.50f),
        floatArrayOf(37.50f, 52.50f),
        floatArrayOf(31.50f, 52.50f),
        floatArrayOf(25.50f, 52.50f),
        floatArrayOf(19.50f, 52.50f),
        floatArrayOf(16.50f, 57.00f),
        floatArrayOf(19.50f, 61.50f),
        floatArrayOf(25.50f, 61.50f),
        floatArrayOf(31.50f, 61.50f),
        floatArrayOf(37.50f, 61.50f),
        floatArrayOf(43.50f, 61.50f),
        floatArrayOf(49.50f, 61.50f),
        floatArrayOf(55.50f, 61.50f),
        floatArrayOf(61.50f, 61.50f),
        floatArrayOf(69.00f, 61.50f),
        floatArrayOf(9.00f, 9.00f),
        floatArrayOf(70.00f, 61.50f),
        floatArrayOf(76.00f, 56.00f),
        floatArrayOf(76.00f, 67.00f)
    )
    val solids = arrayOf(
        floatArrayOf(0.0f, 0.0f, 18.0f, 3.0f),
        floatArrayOf(0.0f, 3.0f, 3.0f, 6.0f),
        floatArrayOf(15.0f, 3.0f, 69.0f, 6.0f),
        floatArrayOf(0.0f, 6.0f, 3.0f, 9.0f),
        floatArrayOf(66.0f, 6.0f, 69.0f, 9.0f),
        floatArrayOf(0.0f, 9.0f, 3.0f, 12.0f),
        floatArrayOf(15.0f, 9.0f, 63.0f, 12.0f),
        floatArrayOf(66.0f, 9.0f, 69.0f, 12.0f),
        floatArrayOf(0.0f, 12.0f, 3.0f, 15.0f),
        floatArrayOf(15.0f, 12.0f, 63.0f, 15.0f),
        floatArrayOf(66.0f, 12.0f, 69.0f, 15.0f),
        floatArrayOf(0.0f, 15.0f, 15.0f, 18.0f),
        floatArrayOf(66.0f, 15.0f, 69.0f, 18.0f),
        floatArrayOf(12.0f, 18.0f, 15.0f, 21.0f),
        floatArrayOf(18.0f, 18.0f, 69.0f, 21.0f),
        floatArrayOf(12.0f, 21.0f, 15.0f, 24.0f),
        floatArrayOf(18.0f, 21.0f, 69.0f, 24.0f),
        floatArrayOf(12.0f, 24.0f, 15.0f, 27.0f),
        floatArrayOf(66.0f, 24.0f, 69.0f, 27.0f),
        floatArrayOf(12.0f, 27.0f, 63.0f, 30.0f),
        floatArrayOf(66.0f, 27.0f, 69.0f, 30.0f),
        floatArrayOf(12.0f, 30.0f, 63.0f, 33.0f),
        floatArrayOf(66.0f, 30.0f, 69.0f, 33.0f),
        floatArrayOf(12.0f, 33.0f, 15.0f, 36.0f),
        floatArrayOf(66.0f, 33.0f, 69.0f, 36.0f),
        floatArrayOf(12.0f, 36.0f, 15.0f, 39.0f),
        floatArrayOf(18.0f, 36.0f, 69.0f, 39.0f),
        floatArrayOf(12.0f, 39.0f, 15.0f, 42.0f),
        floatArrayOf(18.0f, 39.0f, 69.0f, 42.0f),
        floatArrayOf(12.0f, 42.0f, 15.0f, 45.0f),
        floatArrayOf(66.0f, 42.0f, 69.0f, 45.0f),
        floatArrayOf(12.0f, 45.0f, 63.0f, 48.0f),
        floatArrayOf(66.0f, 45.0f, 69.0f, 48.0f),
        floatArrayOf(12.0f, 48.0f, 63.0f, 51.0f),
        floatArrayOf(66.0f, 48.0f, 69.0f, 51.0f),
        floatArrayOf(12.0f, 51.0f, 15.0f, 54.0f),
        floatArrayOf(66.0f, 51.0f, 84.0f, 54.0f),
        floatArrayOf(12.0f, 54.0f, 15.0f, 57.0f),
        floatArrayOf(18.0f, 54.0f, 66.0f, 57.0f),
        floatArrayOf(81.0f, 54.0f, 84.0f, 57.0f),
        floatArrayOf(12.0f, 57.0f, 15.0f, 60.0f),
        floatArrayOf(18.0f, 57.0f, 66.0f, 60.0f),
        floatArrayOf(81.0f, 57.0f, 84.0f, 60.0f),
        floatArrayOf(12.0f, 60.0f, 15.0f, 63.0f),
        floatArrayOf(81.0f, 60.0f, 84.0f, 63.0f),
        floatArrayOf(12.0f, 63.0f, 66.0f, 66.0f),
        floatArrayOf(81.0f, 63.0f, 84.0f, 66.0f),
        floatArrayOf(63.0f, 66.0f, 66.0f, 69.0f),
        floatArrayOf(81.0f, 66.0f, 84.0f, 69.0f),
        floatArrayOf(63.0f, 69.0f, 84.0f, 72.0f),
        floatArrayOf(8.1f, 5.1f, 9.9f, 6.9f),
        floatArrayOf(79.6f, 60.5f, 80.8f, 62.5f)
    )
}
```

### FILE: app/src/main/java/com/bohdan/horror/LabData.kt
```kotlin
package com.bohdan.horror

object LabData {
    const val SPAWN_X = 4.50f
    const val SPAWN_Z = 40.50f
    const val COIL_AX = 31.50f
    const val COIL_AZ = 7.50f
    const val COIL_BX = 31.50f
    const val COIL_BZ = 13.50f
    const val STOP_X = 31.5f
    const val BTN_X = 36.50f
    const val BTN_Z = 17.80f
    const val SYR_X = 27f
    const val SYR_Z = 4.0f
    val route = arrayOf(
        floatArrayOf(4.50f, 40.50f),
        floatArrayOf(4.50f, 34.50f),
        floatArrayOf(37.50f, 34.50f),
        floatArrayOf(37.50f, 25.50f),
        floatArrayOf(7.50f, 25.50f),
        floatArrayOf(7.50f, 10.50f),
        floatArrayOf(25.50f, 10.50f),
        floatArrayOf(37.50f, 10.50f)
    )
    val lamps = arrayOf(
        floatArrayOf(4.50f, 37.50f),
        floatArrayOf(7.80f, 34.50f),
        floatArrayOf(14.40f, 34.50f),
        floatArrayOf(21.00f, 34.50f),
        floatArrayOf(27.60f, 34.50f),
        floatArrayOf(34.20f, 34.50f),
        floatArrayOf(37.50f, 30.00f),
        floatArrayOf(34.50f, 25.50f),
        floatArrayOf(28.50f, 25.50f),
        floatArrayOf(22.50f, 25.50f),
        floatArrayOf(16.50f, 25.50f),
        floatArrayOf(10.50f, 25.50f),
        floatArrayOf(7.50f, 21.75f),
        floatArrayOf(7.50f, 14.25f),
        floatArrayOf(10.50f, 10.50f),
        floatArrayOf(16.50f, 10.50f),
        floatArrayOf(22.50f, 10.50f),
        floatArrayOf(28.50f, 10.50f),
        floatArrayOf(34.50f, 10.50f),
        floatArrayOf(28.50f, 7.50f),
        floatArrayOf(28.50f, 13.50f),
        floatArrayOf(34.50f, 7.50f),
        floatArrayOf(34.50f, 13.50f),
        floatArrayOf(40.50f, 7.50f),
        floatArrayOf(40.50f, 13.50f),
        floatArrayOf(31.50f, 10.50f)
    )
    val solids = arrayOf(
        floatArrayOf(21.0f, 0.0f, 45.0f, 3.0f),
        floatArrayOf(21.0f, 3.0f, 24.0f, 6.0f),
        floatArrayOf(42.0f, 3.0f, 45.0f, 6.0f),
        floatArrayOf(3.0f, 6.0f, 24.0f, 9.0f),
        floatArrayOf(42.0f, 6.0f, 45.0f, 9.0f),
        floatArrayOf(3.0f, 9.0f, 6.0f, 12.0f),
        floatArrayOf(42.0f, 9.0f, 45.0f, 12.0f),
        floatArrayOf(3.0f, 12.0f, 6.0f, 15.0f),
        floatArrayOf(9.0f, 12.0f, 24.0f, 15.0f),
        floatArrayOf(42.0f, 12.0f, 45.0f, 15.0f),
        floatArrayOf(3.0f, 15.0f, 6.0f, 18.0f),
        floatArrayOf(9.0f, 15.0f, 12.0f, 18.0f),
        floatArrayOf(21.0f, 15.0f, 24.0f, 18.0f),
        floatArrayOf(42.0f, 15.0f, 45.0f, 18.0f),
        floatArrayOf(3.0f, 18.0f, 6.0f, 21.0f),
        floatArrayOf(9.0f, 18.0f, 12.0f, 21.0f),
        floatArrayOf(21.0f, 18.0f, 45.0f, 21.0f),
        floatArrayOf(3.0f, 21.0f, 6.0f, 24.0f),
        floatArrayOf(9.0f, 21.0f, 42.0f, 24.0f),
        floatArrayOf(3.0f, 24.0f, 6.0f, 27.0f),
        floatArrayOf(39.0f, 24.0f, 42.0f, 27.0f),
        floatArrayOf(3.0f, 27.0f, 36.0f, 30.0f),
        floatArrayOf(39.0f, 27.0f, 42.0f, 30.0f),
        floatArrayOf(0.0f, 30.0f, 36.0f, 33.0f),
        floatArrayOf(39.0f, 30.0f, 42.0f, 33.0f),
        floatArrayOf(0.0f, 33.0f, 3.0f, 36.0f),
        floatArrayOf(39.0f, 33.0f, 42.0f, 36.0f),
        floatArrayOf(0.0f, 36.0f, 3.0f, 39.0f),
        floatArrayOf(6.0f, 36.0f, 42.0f, 39.0f),
        floatArrayOf(0.0f, 39.0f, 3.0f, 42.0f),
        floatArrayOf(6.0f, 39.0f, 9.0f, 42.0f),
        floatArrayOf(0.0f, 42.0f, 9.0f, 45.0f)
    )
}
```

### FILE: app/src/main/java/com/bohdan/horror/MainActivity.kt
```kotlin
package com.bohdan.horror

import android.app.Activity
import android.content.Intent
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout

class MainActivity : Activity() {
    private lateinit var glView: GLSurfaceView
    private val holder = GameHolder()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val crashFile = java.io.File(filesDir, "crash.txt")
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { crashFile.writeText(android.util.Log.getStackTraceString(e)) } catch (ex: Exception) { }
            prevHandler?.uncaughtException(t, e)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Settings.load(this)
        Save.init(filesDir)
        Audio.init(this)
        Mod.load(this)
        glView = GLSurfaceView(this)
        glView.setEGLContextClientVersion(3)
        glView.setEGLConfigChooser(8, 8, 8, 8, 24, 0)
        glView.setRenderer(GameRenderer(this, holder))
        val root = FrameLayout(this)
        root.addView(glView)
        root.addView(HudView(this, holder, { pickMod() }, { finish() }, { clearMod() }))
        setContentView(root)
        hideBars()
        if (crashFile.exists()) {
            val txt = try { crashFile.readText() } catch (ex: Exception) { "" }
            crashFile.delete()
            val tv = android.widget.TextView(this)
            tv.text = "Минулого разу гра вилетіла. Сфотографуй цей текст і скинь Claude (торкнись, щоб закрити):\n\n" + txt.take(2500)
            tv.setTextColor(0xFFFFFFFF.toInt()); tv.setBackgroundColor(0xEE000000.toInt()); tv.textSize = 11f
            tv.setPadding(24, 24, 24, 24)
            tv.setOnClickListener { root.removeView(tv) }
            root.addView(tv)
        }
    }

    private fun pickMod() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT)
        i.addCategory(Intent.CATEGORY_OPENABLE)
        i.type = "*/*"
        startActivityForResult(i, 77)
    }

    private fun clearMod() {
        Mod.clear(this)
        holder.menuMsg = "Мод вимкнено"
        holder.modVersion++
        holder.reloadModels = true
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (requestCode == 77 && resultCode == RESULT_OK && uri != null) {
            Thread {
                val msg = Mod.import(this, uri)
                holder.menuMsg = msg
                holder.modVersion++
                holder.reloadModels = true
            }.start()
        }
    }

    private fun hideBars() {
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onBackPressed() {
        if (!holder.inMenu) { holder.inMenu = true; Audio.stopAll() } else finish()
    }

    override fun onResume() { super.onResume(); glView.onResume() }
    override fun onPause() {
        super.onPause()
        if (holder.started) holder.inMenu = true
        glView.onPause()
        Audio.stopAll()
    }
}
```

### FILE: app/src/main/java/com/bohdan/horror/Save.kt
```kotlin
package com.bohdan.horror

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.lang.reflect.Field
import java.lang.reflect.Modifier

// Маркер: об'єкт зі станом, який потрапляє в чекпоінт разом з Game
interface Snap

// Чекпоінти: знімок усіх полів Game (і вкладених Snap-об'єктів) у файл, відновлення назад
object Save {
    @Volatile private var dir: File? = null
    private const val NAME = "checkpoint.json"
    private const val VER = 1

    fun init(d: File) { dir = d }

    fun exists(): Boolean {
        val d = dir ?: return false
        return File(d, NAME).exists()
    }

    fun clear() {
        val d = dir ?: return
        try { File(d, NAME).delete() } catch (e: Exception) { }
    }

    fun checkpoint(g: Game) {
        val d = dir ?: return
        try {
            val js = JSONObject()
            js.put("v", VER)
            js.put("game", dump(g))
            val tmp = File(d, NAME + ".tmp")
            tmp.writeText(js.toString())
            val f = File(d, NAME)
            if (f.exists()) f.delete()
            tmp.renameTo(f)
        } catch (e: Throwable) { }
    }

    fun load(g: Game): Boolean {
        val d = dir ?: return false
        val f = File(d, NAME)
        if (!f.exists()) return false
        try {
            val js = JSONObject(f.readText())
            if (js.optInt("v", 0) != VER) return false
            restore(g, js.getJSONObject("game"))
            return true
        } catch (e: Throwable) {
            return false
        }
    }

    private val SKIP = setOf("moveX", "moveY", "throwHeld", "wantRestart", "ePressed", "fPressed", "pendingKey", "shootPressed", "nextPressed", "lookDx", "lookDy", "ckPending", "tapReq", "exitReq", "inSteer", "inGas", "inBrake", "cruiseReq")

    private fun fin(x: Float): Double = if (x.isNaN() || x.isInfinite()) 0.0 else x.toDouble()

    private fun fieldsOf(o: Any): List<Field> {
        val out = ArrayList<Field>()
        var c: Class<*>? = o.javaClass
        while (c != null && c != Any::class.java) {
            for (f in c.declaredFields) {
                val m = f.modifiers
                if (Modifier.isStatic(m) || Modifier.isTransient(m) || f.isSynthetic || SKIP.contains(f.name)) continue
                out.add(f)
            }
            c = c.superclass
        }
        return out
    }

    private fun dump(o: Any): JSONObject {
        val js = JSONObject()
        for (f in fieldsOf(o)) {
            try {
                f.isAccessible = true
                val v = f.get(o)
                if (v == null) continue
                val k = f.name
                if (v is Float) { js.put(k, fin(v)) }
                else if (v is Double) { js.put(k, fin(v.toFloat())) }
                else if (v is Int) { js.put(k, v) }
                else if (v is Long) { js.put(k, v) }
                else if (v is Boolean) { js.put(k, v) }
                else if (v is String) { js.put(k, v) }
                else if (v is Enum<*>) { js.put(k, v.name) }
                else if (v is FloatArray) { val a = JSONArray(); for (x in v) a.put(fin(x)); js.put(k, a) }
                else if (v is IntArray) { val a = JSONArray(); for (x in v) a.put(x); js.put(k, a) }
                else if (v is BooleanArray) { val a = JSONArray(); for (x in v) a.put(x); js.put(k, a) }
                else if (v is Array<*>) {
                    if (!Modifier.isFinal(f.modifiers)) {
                        val a = JSONArray(); var allOk = true
                        for (e in v) {
                            if (e is FloatArray) { val b = JSONArray(); for (x in e) b.put(fin(x)); a.put(b) } else allOk = false
                        }
                        if (allOk) js.put(k, a)
                    }
                }
                else if (v is List<*>) {
                    val a = JSONArray(); var allOk = true
                    for (e in v) {
                        if (e is Int) { a.put(e) }
                        else if (e is String) { a.put(e) }
                        else if (e is Float) { a.put(fin(e)) }
                        else if (e is Pair<*, *>) {
                            val p = JSONObject()
                            val fa = e.first; val sb = e.second
                            p.put("a", if (fa is Int) fa else 0)
                            p.put("b", if (sb is String) sb else "")
                            a.put(p)
                        }
                        else allOk = false
                    }
                    if (allOk) js.put(k, a)
                }
                else if (v is Snap) { js.put(k, dump(v)) }
            } catch (e: Throwable) { }
        }
        return js
    }

    @Suppress("UNCHECKED_CAST")
    private fun restore(o: Any, js: JSONObject) {
        for (f in fieldsOf(o)) {
            try {
                val k = f.name
                if (!js.has(k)) continue
                f.isAccessible = true
                val t = f.type
                val isFinal = Modifier.isFinal(f.modifiers)
                if (t == Float::class.javaPrimitiveType) { if (!isFinal) f.setFloat(o, js.getDouble(k).toFloat()) }
                else if (t == Int::class.javaPrimitiveType) { if (!isFinal) f.setInt(o, js.getInt(k)) }
                else if (t == Boolean::class.javaPrimitiveType) { if (!isFinal) f.setBoolean(o, js.getBoolean(k)) }
                else if (t == Long::class.javaPrimitiveType) { if (!isFinal) f.setLong(o, js.getLong(k)) }
                else if (t == Double::class.javaPrimitiveType) { if (!isFinal) f.setDouble(o, js.getDouble(k)) }
                else if (t == String::class.java) { if (!isFinal) f.set(o, js.getString(k)) }
                else if (t.isEnum) {
                    if (!isFinal) {
                        val nm = js.getString(k)
                        for (c in t.enumConstants) { if ((c as Enum<*>).name == nm) { f.set(o, c); break } }
                    }
                }
                else if (t == FloatArray::class.java) {
                    val a = js.getJSONArray(k)
                    val cur = f.get(o) as FloatArray?
                    if (cur != null && cur.size == a.length()) { for (i in 0 until a.length()) cur[i] = a.getDouble(i).toFloat() }
                    else if (!isFinal) { val n = FloatArray(a.length()); for (i in 0 until n.size) n[i] = a.getDouble(i).toFloat(); f.set(o, n) }
                }
                else if (t == IntArray::class.java) {
                    val a = js.getJSONArray(k)
                    val cur = f.get(o) as IntArray?
                    if (cur != null && cur.size == a.length()) { for (i in 0 until a.length()) cur[i] = a.getInt(i) }
                    else if (!isFinal) { val n = IntArray(a.length()); for (i in 0 until n.size) n[i] = a.getInt(i); f.set(o, n) }
                }
                else if (t == BooleanArray::class.java) {
                    val a = js.getJSONArray(k)
                    val cur = f.get(o) as BooleanArray?
                    if (cur != null && cur.size == a.length()) { for (i in 0 until a.length()) cur[i] = a.getBoolean(i) }
                    else if (!isFinal) { val n = BooleanArray(a.length()); for (i in 0 until n.size) n[i] = a.getBoolean(i); f.set(o, n) }
                }
                else if (t.isArray && t.componentType == FloatArray::class.java) {
                    if (!isFinal) {
                        val a = js.getJSONArray(k)
                        val n = Array(a.length()) { i ->
                            val b = a.getJSONArray(i)
                            FloatArray(b.length()) { j -> b.getDouble(j).toFloat() }
                        }
                        f.set(o, n)
                    }
                }
                else if (List::class.java.isAssignableFrom(t)) {
                    val cur = f.get(o) as MutableList<Any?>?
                    if (cur != null) {
                        val a = js.getJSONArray(k)
                        cur.clear()
                        for (i in 0 until a.length()) {
                            val e = a.get(i)
                            if (e is JSONObject) { cur.add(Pair(e.optInt("a", 0), e.optString("b", ""))) }
                            else if (e is Int) { cur.add(e) }
                            else if (e is String) { cur.add(e) }
                            else if (e is Double) { cur.add(e.toFloat()) }
                        }
                    }
                }
                else if (Snap::class.java.isAssignableFrom(t)) {
                    val sub = f.get(o)
                    if (sub != null) restore(sub, js.getJSONObject(k))
                }
            } catch (e: Throwable) { }
        }
    }
}
```

### FILE: app/src/main/java/com/bohdan/horror/Settings.kt
```kotlin
package com.bohdan.horror

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

object Settings {
    @Volatile var sens = 0.16f
    @Volatile var volume = 1f
    fun load(ctx: Context) {
        val p = ctx.getSharedPreferences("idb", Context.MODE_PRIVATE)
        sens = p.getFloat("sens", 0.16f); volume = p.getFloat("vol", 1f)
        Audio.setMaster(volume)
    }
    fun save(ctx: Context) {
        ctx.getSharedPreferences("idb", Context.MODE_PRIVATE).edit().putFloat("sens", sens).putFloat("vol", volume).apply()
    }
}

// Числа гри, які може змінити мод (mod.json)
object Tweak {
    @Volatile var watchSpeed = 0.5f
    @Volatile var rushSpeed = 1.7f
    @Volatile var chaseSpeed = 1.05f
    @Volatile var keyTime = 60f
    @Volatile var walkSpeed = 2.6f
    @Volatile var limpSpeed = 1.5f
    @Volatile var melons = 5
    fun reset() { watchSpeed = 0.5f; rushSpeed = 1.7f; chaseSpeed = 1.05f; keyTime = 60f; walkSpeed = 2.6f; limpSpeed = 1.5f; melons = 5 }
    private fun f(js: JSONObject, k: String, cur: Float, lo: Float, hi: Float): Float =
        js.optDouble(k, cur.toDouble()).toFloat().coerceIn(lo, hi)
    fun apply(js: JSONObject) {
        watchSpeed = f(js, "watchSpeed", watchSpeed, 0f, 6f)
        rushSpeed = f(js, "rushSpeed", rushSpeed, 0f, 6f)
        chaseSpeed = f(js, "chaseSpeed", chaseSpeed, 0f, 6f)
        keyTime = f(js, "keyTime", keyTime, 5f, 600f)
        walkSpeed = f(js, "walkSpeed", walkSpeed, 0.5f, 8f)
        limpSpeed = f(js, "limpSpeed", limpSpeed, 0.5f, 8f)
        melons = js.optInt("melons", melons).coerceIn(1, 20)
    }
}

object Mod {
    @Volatile var name: String? = null
    private val allowed = setOf("monster.glb", "melon.glb", "world.glb", "gun.glb", "stairs.glb", "taser.glb", "chase.glb", "lab.glb", "syringe.glb", "bolt.glb", "gibs.glb", "mutant.glb", "lab2.glb", "bike.glb", "arena.glb", "cube.glb", "remote.glb", "menu_bg.jpg", "mod.json")
    private fun dir(ctx: Context) = File(ctx.filesDir, "mod")

    fun open(ctx: Context, asset: String): InputStream {
        val f = File(dir(ctx), asset)
        return if (name != null && f.exists()) FileInputStream(f) else ctx.assets.open(asset)
    }

    fun load(ctx: Context) {
        Tweak.reset(); name = null
        val d = dir(ctx)
        if (!d.exists()) return
        var nm = "Мод"
        val j = File(d, "mod.json")
        if (j.exists()) {
            try { val js = JSONObject(j.readText()); nm = js.optString("name", "Мод"); Tweak.apply(js) } catch (e: Exception) { }
        }
        name = nm
    }

    fun clear(ctx: Context) { dir(ctx).deleteRecursively(); name = null; Tweak.reset() }

    fun import(ctx: Context, uri: Uri): String {
        try {
            val tmp = File(ctx.filesDir, "mod_tmp")
            tmp.deleteRecursively(); tmp.mkdirs()
            var count = 0
            var total = 0L
            val ins = ctx.contentResolver.openInputStream(uri) ?: return "Не вдалося відкрити файл"
            ZipInputStream(ins).use { zin ->
                var e = zin.nextEntry
                while (e != null) {
                    val n = e.name.substringAfterLast('/')
                    if (!e.isDirectory && n in allowed) {
                        File(tmp, n).outputStream().use { o ->
                            val buf = ByteArray(65536)
                            while (true) {
                                val r = zin.read(buf)
                                if (r < 0) break
                                total += r
                                if (total > 120L * 1024 * 1024) throw RuntimeException("файл завеликий")
                                o.write(buf, 0, r)
                            }
                        }
                        count++
                    }
                    e = zin.nextEntry
                }
            }
            if (count == 0) { tmp.deleteRecursively(); return "У .zip немає файлів мода" }
            val d = dir(ctx)
            d.deleteRecursively(); tmp.renameTo(d)
            load(ctx)
            return "Мод імпортовано: " + (name ?: "без назви")
        } catch (e: Exception) {
            return "Помилка імпорту: " + (e.message ?: "невідома")
        }
    }
}
```

### FILE: app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>
```

### FILE: app/src/main/res/values/ic_colors.xml
```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_background">#2A2C33</color>
</resources>
```

### FILE: build.gradle.kts
```kotlin
plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}
```

### FILE: gradle.properties
```properties
org.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8
android.useAndroidX=false
kotlin.code.style=official
android.nonTransitiveRClass=true
```

### FILE: settings.gradle.kts
```kotlin
pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "InstructionDontBlink"
include(":app")
```

### FILE: tools/arena_build.py
```python
import sys; sys.path.insert(0,'/home/claude/proj/tools')
from glbkit import *
A='/home/claude/proj/app/src/main/assets/'
SX=[5,9,15,19]
ar=N('Arena')
ar.box((28,0.2,24),(14,-0.1,12),(0.13,0.30,0.10))
STONE=(0.34,0.33,0.31)
ar.box((30,5,1),(14,2.5,-0.5),STONE); ar.box((30,5,1),(14,2.5,24.5),STONE); ar.box((1,5,26),(-0.5,2.5,12),STONE); ar.box((1,5,26),(28.5,2.5,12),STONE)
for x in range(2,28,4): ar.box((0.8,5.4,0.8),(x,2.7,0.1),(0.28,0.27,0.26)); ar.box((0.8,5.4,0.8),(x,2.7,23.9),(0.28,0.27,0.26))
for x in SX:
    ar.box((1.7,0.05,1.7),(x,0.03,9),(0.10,0.10,0.12)); ar.box((1.5,0.04,1.5),(x,0.03,6),(0.22,0.22,0.22))
for i,x in enumerate(SX):
    n=ar.node('on%d'%i); n.box((1.5,0.06,1.5),(x,0.05,9),(0.2,0.9,0.3),emis=(0.15,0.8,0.25))
for (lx,lz) in [(4,4),(24,4),(4,20),(24,20)]:
    ar.cyl(0.08,4.0,(lx,2.0,lz),(0.12,0.12,0.14)); ar.sph(0.3,(lx,4.1,lz),(1,0.9,0.6),emis=(1.0,0.85,0.5))
for (rx,rz,rs) in [(2,12,0.8),(26,10,1.0),(13,2.5,0.7),(10,22,0.9)]: ar.box((rs,rs*0.7,rs),(rx,rs*0.35,rz),(0.3,0.3,0.28))
write_glb(ar,A+'arena.glb')
cu=N('Cube'); cu.box((0.9,0.9,0.9),(0,0.45,0),(0.42,0.28,0.14))
for dx in (-0.45,0.45):
    for dz in (-0.45,0.45): cu.box((0.1,0.92,0.1),(dx,0.46,dz),(0.15,0.15,0.16))
cu.box((0.92,0.1,0.92),(0,0.9,0),(0.15,0.15,0.16)); cu.box((0.92,0.1,0.92),(0,0.0,0),(0.15,0.15,0.16))
write_glb(cu,A+'cube.glb')
rm=N('Remote'); rm.box((0.07,0.025,0.13),(0,0,0),(0.06,0.06,0.07)); rm.cyl(0.018,0.02,(0,0.018,0.02),(0.9,0.05,0.05),emis=(0.9,0.05,0.05)); rm.box((0.02,0.01,0.05),(0,0.014,-0.04),(0.1,0.8,0.2),emis=(0.1,0.6,0.15)); rm.box((0.005,0.04,0.005),(0.025,0.03,-0.06),(0.2,0.2,0.2))
write_glb(rm,A+'remote.glb')
import os; print([ (f,os.path.getsize(A+f)//1024) for f in ('arena.glb','cube.glb','remote.glb')])
```

### FILE: tools/camp_build.py
```python
import sys, math, random; sys.path.insert(0, '/home/claude/proj/tools')
from glbkit import *
A = '/home/claude/proj/app/src/main/assets/'
K = '/home/claude/proj/app/src/main/java/com/bohdan/horror/'
random.seed(1303)

BARK = (0.30, 0.20, 0.10); STEEL = (0.16, 0.17, 0.19); WOOD = (0.50, 0.36, 0.17); DIRT = (0.36, 0.30, 0.20)

# ============ розстановка ресурсів ============
fixed = [(0, 0, 2.2), (-6, 3, 2.6), (-6, -3, 3.0), (-3.8, -3, 1.2), (9, 6, 3.4)]
for x in range(-4, 28, 3): fixed.append((float(x), -20.0, 3.2))
ENT = (-40.0, 36.0); HUB = (-3.0, 3.0)
for i in range(18): fixed.append((ENT[0] + (HUB[0] - ENT[0]) * i / 17, ENT[1] + (HUB[1] - ENT[1]) * i / 17, 2.6))
placed = []
def ok(x, z, r):
    for (px, pz, pr) in fixed + placed:
        if math.hypot(x - px, z - pz) < r + pr + 0.8: return False
    return True
def scatter(n, x0, x1, z0, z1, r):
    out = []; tries = 0
    while len(out) < n and tries < 40000:
        tries += 1; x = random.uniform(x0, x1); z = random.uniform(z0, z1)
        if ok(x, z, r) and math.hypot(x, z) <= 54: out.append((round(x, 2), round(z, 2))); placed.append((x, z, r))
    assert len(out) == n, (n, len(out))
    return out
trees = scatter(36, 14, 58, 8, 58, 1.0)
iron = scatter(24, -58, -16, -56, -26, 1.1)
stone = scatter(16, 28, 58, -56, -28, 1.1)
lamps = [(0.0, 0.0), (-6.0, -3.0), (-6.0, 3.0), (9.0, 6.0), (6.0, -17.0), (18.0, -17.0), (-14.0, 12.0), (-30.0, 28.0), (-44.0, 40.0)]
posts = [(-6.0, 5.2), (9.0, 8.0), (6.0, -17.0), (18.0, -17.0), (-14.0, 12.0), (-30.0, 28.0), (-44.0, 40.0)]
boxes = [(-7.2, 2.3, -4.8, 3.7), (-7.1, -3.8, -4.9, -2.2), (7.4, 4.6, 10.6, 7.4), (1.0, -21.7, 23.0, -18.3)]

# ============ camp.glb ============
r = N('Camp')
r.box((240, 0.4, 240), (0, -0.2, 0), (0.17, 0.27, 0.12))
r.cyl(9.0, 0.06, (0, 0.03, 0), DIRT, n=28)
r.box((70, 0.05, 9), (25, 0.025, -20), DIRT)
dx = HUB[0] - ENT[0]; dz = HUB[1] - ENT[1]; ln = math.hypot(dx, dz); ang = math.degrees(math.atan2(dx, dz))
r.box((3.2, 0.05, ln), ((ENT[0] + HUB[0]) / 2, 0.026, (ENT[1] + HUB[1]) / 2), DIRT, rot=(0, ang, 0))
# вогнище
fr = r.node('Fire')
for i in range(8):
    a = 2 * math.pi * i / 8
    fr.box((0.45, 0.3, 0.4), (1.0 * math.cos(a), 0.15, 1.0 * math.sin(a)), (0.40, 0.40, 0.42), rot=(0, -math.degrees(a), 0))
for yy in (0, 60, 120): fr.box((1.4, 0.2, 0.2), (0, 0.3, 0), (0.30, 0.18, 0.08), rot=(0, yy, 8))
fr.box((0.5, 0.9, 0.5), (0, 0.7, 0), (1, 0.5, 0.1), emis=(1, 0.45, 0.05), rot=(0, 45, 0))
fr.box((0.3, 0.7, 0.3), (0, 1.0, 0), (1, 0.8, 0.2), emis=(1, 0.75, 0.2))
# верстак
b = r.node('Bench', (-6, 0, 3))
b.box((2.2, 0.12, 1.0), (0, 0.95, 0), WOOD)
for sx in (-1.0, 1.0):
    for sz in (-0.4, 0.4): b.box((0.12, 0.95, 0.12), (sx, 0.47, sz), (0.35, 0.25, 0.12))
b.box((2.0, 0.08, 0.8), (0, 0.4, 0), (0.40, 0.28, 0.14))
b.box((0.5, 0.3, 0.4), (-0.7, 1.16, 0), STEEL); b.box((0.08, 0.08, 0.5), (0.2, 1.05, 0.1), (0.4, 0.28, 0.12)); b.box((0.25, 0.14, 0.12), (0.2, 1.1, 0.35), (0.5, 0.5, 0.52))
b.box((0.6, 0.04, 0.2), (0.6, 1.03, -0.2), (0.7, 0.7, 0.72)); b.box((0.2, 0.25, 0.2), (0.8, 1.15, 0.2), (1, 0.85, 0.5), emis=(0.8, 0.6, 0.3))
# кузня
f = r.node('Forge', (-6, 0, -3))
f.box((1.8, 1.0, 1.2), (0, 0.5, 0), (0.45, 0.2, 0.15)); f.box((1.2, 0.1, 0.8), (0, 1.02, 0), (0.12, 0.1, 0.1))
f.box((1.0, 0.06, 0.6), (0, 1.08, 0), (1, 0.35, 0.05), emis=(0.9, 0.25, 0.05)); f.box((0.5, 1.8, 0.5), (0.5, 1.9, -0.3), (0.35, 0.18, 0.14))
f.box((0.5, 0.35, 0.8), (-0.9, 0.9, 0.9), (0.30, 0.2, 0.1), rot=(0, 20, 0))
an = r.node('Anvil', (-3.8, 0, -3))
an.box((0.5, 0.5, 0.4), (0, 0.25, 0), STEEL); an.box((0.9, 0.2, 0.32), (0, 0.6, 0), (0.22, 0.22, 0.25)); an.box((0.4, 0.12, 0.18), (0.62, 0.62, 0), (0.22, 0.22, 0.25))
# халупа з ліжком
h = r.node('Hut', (9, 0, 6))
for sx in (-1.6, 1.6):
    for sz in (-1.4, 1.4): h.box((0.2, 2.2, 0.2), (sx, 1.1, sz), (0.35, 0.25, 0.12))
h.box((3.6, 0.15, 3.4), (0, 2.3, 0), (0.30, 0.22, 0.10), rot=(0, 0, 5)); h.box((3.2, 2.0, 0.12), (0, 1.0, 1.45), (0.38, 0.28, 0.14)); h.box((0.12, 2.0, 2.8), (-1.55, 1.0, 0), (0.38, 0.28, 0.14))
h.box((1.0, 0.25, 2.0), (-0.6, 0.3, -0.1), (0.35, 0.25, 0.12)); h.box((0.9, 0.15, 1.9), (-0.6, 0.48, -0.1), (0.55, 0.15, 0.12)); h.box((0.6, 0.12, 0.35), (-0.6, 0.62, 0.75), (0.85, 0.85, 0.8))
h.box((0.2, 0.3, 0.2), (1.0, 1.7, 0.6), (1, 0.85, 0.5), emis=(0.9, 0.7, 0.35))
# рейки
rl = r.node('Rails', (0, 0, -20))
rl.box((85, 0.12, 0.12), (17.5, 0.16, -0.72), (0.45, 0.45, 0.48)); rl.box((85, 0.12, 0.12), (17.5, 0.16, 0.72), (0.45, 0.45, 0.48))
for x in range(-25, 61): rl.box((0.3, 0.1, 2.2), (float(x), 0.05, 0), (0.30, 0.20, 0.10))
# ліхтарі
for (x, z) in posts:
    r.cyl(0.06, 3.0, (x, 1.5, z), STEEL, n=6); r.box((0.35, 0.35, 0.35), (x, 3.1, z), (1, 0.85, 0.5), emis=(1, 0.8, 0.4))
# дерева
for i, (x, z) in enumerate(trees):
    g = (0.08 + random.random() * 0.08, 0.26 + random.random() * 0.12, 0.10 + random.random() * 0.06)
    t = r.node('tree%d' % i, (x, 0, z))
    t.cyl(0.28, 3.2, (0, 1.6, 0), BARK, n=7); t.sph(1.7, (0, 3.9, 0), g, la=6, lo=9); t.sph(1.25, (0.2, 5.2, 0.1), (g[0] + 0.03, g[1] + 0.05, g[2]), la=6, lo=9)
    s = r.node('stump%d' % i, (x, 0, z)); s.cyl(0.3, 0.5, (0, 0.25, 0), BARK, n=7)
# залізна руда
for i, (x, z) in enumerate(iron):
    n = r.node('iron%d' % i, (x, 0, z))
    n.sph(0.9, (0, 0.45, 0), (0.26, 0.27, 0.32), sy=0.75, la=5, lo=8); n.sph(0.55, (0.7, 0.3, 0.2), (0.24, 0.25, 0.30), sy=0.8, la=5, lo=8)
    for k in range(5):
        a = random.random() * 6.28; n.box((0.16, 0.16, 0.16), (0.7 * math.cos(a), 0.45 + random.random() * 0.35, 0.7 * math.sin(a)), (0.85, 0.45, 0.2), emis=(0.25, 0.1, 0.02), rot=(random.random() * 60, random.random() * 60, 0))
# камінь
for i, (x, z) in enumerate(stone):
    n = r.node('stone%d' % i, (x, 0, z))
    n.sph(1.0, (0, 0.5, 0), (0.56, 0.56, 0.58), sy=0.7, la=5, lo=8); n.sph(0.6, (0.85, 0.3, -0.3), (0.50, 0.50, 0.53), sy=0.7, la=5, lo=8)
# кругова стіна темного лісу
for k in range(110):
    a = 2 * math.pi * k / 110 + random.random() * 0.03; rad = 62 + random.random() * 4
    x = rad * math.cos(a); z = rad * math.sin(a); hh = 5 + random.random() * 3
    r.cyl(0.35, hh, (x, hh / 2, z), (0.16, 0.11, 0.07), n=6); r.sph(2.1, (x, hh + 0.6, z), (0.05, 0.15, 0.08), la=5, lo=8)
print('camp', write_glb(r, A + 'camp.glb'))

# ============ train.glb + trainpaint.glb (tools/train_build.py) ============
import train_build

# ============ minigun.glb (вигляд від першої особи, стволи вздовж +Z) ============
m = N('Minigun')
m.box((0.24, 0.26, 0.55), (0, 0, 0), STEEL); m.box((0.16, 0.34, 0.16), (0, -0.28, -0.1), (0.10, 0.10, 0.11))
m.box((0.34, 0.30, 0.22), (-0.22, -0.02, -0.12), (0.75, 0.6, 0.2)); m.box((0.10, 0.5, 0.10), (0, -0.55, 0.1), (0.12, 0.12, 0.13))
m.cyl(0.13, 0.16, (0, 0, 0.32), (0.22, 0.22, 0.25), rot=(90, 0, 0), n=12)
br = m.node('barrels')
for i in range(6):
    a = 2 * math.pi * i / 6
    br.cyl(0.02, 0.72, (0.075 * math.cos(a), 0.075 * math.sin(a), 0.68), (0.20, 0.21, 0.23), rot=(90, 0, 0), n=8)
br.cyl(0.115, 0.04, (0, 0, 0.45), (0.12, 0.12, 0.14), rot=(90, 0, 0), n=12); br.cyl(0.115, 0.04, (0, 0, 1.0), (0.12, 0.12, 0.14), rot=(90, 0, 0), n=12)
br.box((0.03, 0.03, 0.4), (0.0, 0.0, 0.7), (0.3, 0.3, 0.33))
fl = m.node('flash')
fl.box((0.3, 0.06, 0.06), (0, 0, 1.12), (1, 0.9, 0.4), emis=(1, 0.9, 0.4)); fl.box((0.06, 0.3, 0.06), (0, 0, 1.12), (1, 0.9, 0.4), emis=(1, 0.9, 0.4)); fl.box((0.12, 0.12, 0.4), (0, 0, 1.25), (1, 0.8, 0.3), emis=(1, 0.8, 0.3))
print('minigun', write_glb(m, A + 'minigun.glb'))

# ============ road.glb: дорога фінальної сцени (вздовж +Z) ============
rd = N('Road')
rd.box((120, 0.4, 320), (0, -0.2, 150), (0.30, 0.30, 0.28)); rd.box((8, 0.1, 320), (0, 0.05, 150), (0.12, 0.12, 0.13))
for sx in (-5.5, 5.5): rd.box((3.0, 0.2, 320), (sx, 0.1, 150), (0.55, 0.55, 0.52))
for z in range(0, 300, 6): rd.box((0.2, 0.02, 2.0), (0, 0.11, float(z)), (0.85, 0.85, 0.8))
for z in range(8, 300, 14):
    for sx in (-4.3, 4.3):
        rd.cyl(0.07, 4.0, (sx, 2.0, float(z)), STEEL, n=6); rd.box((0.4, 0.3, 0.4), (sx, 4.1, float(z)), (1, 0.9, 0.6), emis=(1, 0.85, 0.5))
for z in range(4, 300, 11):
    for sx in (-7.4, 7.4):
        rd.cyl(0.18, 2.4, (sx, 1.2, float(z)), BARK, n=6); rd.sph(1.3, (sx, 3.0, float(z)), (0.12, 0.32, 0.14), la=5, lo=8)
for z in range(6, 300, 20):
    for sx in (-1, 1):
        hh = 12 + random.random() * 14; wd = 10
        rd.box((wd, hh, 14), (sx * (13.5 + wd / 2), hh / 2, float(z)), (0.45 + random.random() * 0.2, 0.40 + random.random() * 0.15, 0.36))
        for yy in range(3, int(hh), 4):
            for k in range(3):
                lit = random.random() < 0.35
                rd.box((1.4, 1.6, 0.08), (sx * (13.5 - 0.1) - sx * 0.0, float(yy), z - 4 + k * 4.0), (0.85, 0.65, 0.3) if lit else (0.06, 0.08, 0.12), emis=(0.7, 0.5, 0.2) if lit else None)
rd.box((60, 40, 2), (0, 20, 308), (0.25, 0.25, 0.27))
print('road', write_glb(rd, A + 'road.glb'))

# ============ CampData.kt ============
def arr2(name, pts): return '    val %s = arrayOf(\n%s\n    )\n' % (name, ',\n'.join('        floatArrayOf(%.2ff, %.2ff)' % (x, z) for (x, z) in pts))
def arr4(name, bs): return '    val %s = arrayOf(\n%s\n    )\n' % (name, ',\n'.join('        floatArrayOf(%.2ff, %.2ff, %.2ff, %.2ff)' % b for b in bs))
kt = 'package com.bohdan.horror\n\n// Згенеровано tools/camp_build.py: розстановка табору (x, z)\nobject CampData {\n'
kt += arr2('trees', trees) + arr2('iron', iron) + arr2('stone', stone) + arr2('lamps', lamps) + arr4('boxes', boxes) + '}\n'
open(K + 'CampData.kt', 'w', encoding='utf-8').write(kt)
print('CampData.kt ok', len(trees), len(iron), len(stone))
```

### FILE: tools/car_build.py
```python
import sys; sys.path.insert(0, '/home/claude/proj/tools')
from glbkit import *
from car_spec import car_items
A = '/home/claude/proj/app/src/main/assets/'
COL = {'body': (0.22, 0.30, 0.18), 'dark': (0.07, 0.07, 0.08), 'chrome': (0.70, 0.70, 0.72), 'light': (1.0, 0.95, 0.7),
       'red': (0.9, 0.05, 0.05), 'seat': (0.34, 0.27, 0.21), 'dash': (0.12, 0.12, 0.13), 'tire': (0.05, 0.05, 0.06),
       'rim': (0.62, 0.62, 0.65), 'wheel': (0.08, 0.08, 0.09)}
EM = {'light': (1.0, 0.95, 0.7), 'red': (0.7, 0.03, 0.03)}
WC = (0.40, 1.02, 0.35)
r = N('Car'); wh = r.node('wheel', WC)
for (key, w, h, d, cx, cy, cz) in car_items():
    if key == 'wheel': wh.box((w, h, d), (cx - WC[0], cy - WC[1], cz - WC[2]), COL['wheel'])
    elif key in ('tire', 'rim'): r.cyl(h / 2, w, (cx, cy, cz), COL[key], rot=(0, 0, 90), n=16)
    else: r.box((w, h, d), (cx, cy, cz), COL[key], emis=EM.get(key))
print('car', write_glb(r, A + 'car.glb'))
```

### FILE: tools/car_spec.py
```python
# Машина мисливця (метри, Y угору, вперед +Z, ліворуч +X; водій зліва). Той самий код іде і в SketchUp.
# Кожен елемент: (ключ, ширина X, висота Y, глибина Z, центр X, центр Y, центр Z)
def car_items():
    it = []
    def B(key, w, h, d, cx, cy, cz):
        it.append((key, w, h, d, cx, cy, cz))
    B('body', 1.70, 0.55, 4.00, 0, 0.70, 0)            # нижня частина кузова
    B('body', 1.62, 0.10, 1.15, 0, 1.03, 1.45)         # капот
    B('body', 1.60, 0.08, 0.25, 0, 1.03, 0.82)         # основа лобового
    B('body', 1.60, 0.10, 2.30, 0, 1.70, -0.30)        # дах
    B('dark', 1.30, 0.05, 1.70, 0, 1.78, -0.30)        # багажник на даху
    B('body', 1.62, 0.12, 0.50, 0, 1.03, -1.75)        # задня палуба
    for s in (-1, 1):
        B('body', 0.07, 0.62, 0.10, s * 0.80, 1.34, 0.80)    # стійки A
        B('body', 0.07, 0.62, 0.10, s * 0.80, 1.34, -0.25)   # стійки B
        B('body', 0.07, 0.62, 0.14, s * 0.80, 1.34, -1.40)   # стійки C
        B('dark', 0.03, 0.05, 0.16, s * 0.87, 0.98, 0.15)    # ручки дверей
        B('dark', 0.03, 0.05, 0.16, s * 0.87, 0.98, -0.75)
        B('dark', 0.14, 0.12, 0.06, s * 0.98, 1.18, 0.72)    # дзеркала
        B('dark', 0.10, 0.04, 0.04, s * 0.90, 1.14, 0.72)
        B('light', 0.24, 0.18, 0.06, s * 0.58, 0.90, 2.02)   # фари
        B('red', 0.18, 0.20, 0.05, s * 0.74, 0.88, -2.03)    # задні ліхтарі
        for z in (1.28, -1.28):
            B('tire', 0.24, 0.72, 0.72, s * 0.80, 0.36, z)   # колеса
            B('rim', 0.26, 0.36, 0.36, s * 0.80, 0.36, z)
    B('dark', 0.70, 0.20, 0.04, 0, 0.86, 2.02)         # решітка
    B('chrome', 1.76, 0.20, 0.14, 0, 0.52, 2.06)       # бампери
    B('chrome', 1.76, 0.20, 0.14, 0, 0.52, -2.06)
    B('dark', 1.55, 0.05, 3.30, 0, 0.43, -0.05)        # підлога
    for sx in (0.40, -0.40):                           # передні сидіння
        B('seat', 0.50, 0.14, 0.50, sx, 0.62, -0.45)
        B('seat', 0.50, 0.55, 0.12, sx, 0.98, -0.74)
        B('seat', 0.20, 0.14, 0.10, sx, 1.32, -0.74)
    B('seat', 1.40, 0.14, 0.50, 0, 0.62, -1.15)        # задній диван
    B('seat', 1.40, 0.55, 0.12, 0, 0.98, -1.42)
    B('dash', 1.50, 0.22, 0.35, 0, 0.98, 0.65)         # панель приладів
    B('dash', 0.50, 0.10, 0.20, 0.40, 1.14, 0.60)
    B('dark', 0.06, 0.06, 0.30, 0.40, 0.98, 0.50)      # колонка керма
    # кермо (центр 0.40, 1.02, 0.35)
    B('wheel', 0.34, 0.035, 0.035, 0.40, 1.19, 0.35)
    B('wheel', 0.34, 0.035, 0.035, 0.40, 0.85, 0.35)
    B('wheel', 0.035, 0.34, 0.035, 0.57, 1.02, 0.35)
    B('wheel', 0.035, 0.34, 0.035, 0.23, 1.02, 0.35)
    B('wheel', 0.30, 0.03, 0.03, 0.40, 1.02, 0.35)
    B('wheel', 0.10, 0.10, 0.06, 0.40, 1.02, 0.35)
    return it

def sketchup_items():
    # у SketchUp колесо = хрест із двох коробок (осьові коробки без обертання)
    out = []
    for (k, w, h, d, cx, cy, cz) in car_items():
        if k in ('tire', 'rim'):
            out.append((k, w, h, d * 0.7, cx, cy, cz)); out.append((k, w, h * 0.7, d, cx, cy, cz))
        else:
            out.append((k, w, h, d, cx, cy, cz))
    return out
```

### FILE: tools/glbkit.py
```python
import numpy as np, json, struct, math
def rotm(e):
    ax,ay,az=[math.radians(v) for v in e]
    cx,sx,cy,sy,cz,sz=math.cos(ax),math.sin(ax),math.cos(ay),math.sin(ay),math.cos(az),math.sin(az)
    Rx=np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]]);Ry=np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]]);Rz=np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])
    return Ry@Rx@Rz
def quat(e):
    m=rotm(e); t=m[0,0]+m[1,1]+m[2,2]
    if t>0:
        s=math.sqrt(t+1)*2; return [(m[2,1]-m[1,2])/s,(m[0,2]-m[2,0])/s,(m[1,0]-m[0,1])/s,0.25*s]
    i=int(np.argmax([m[0,0],m[1,1],m[2,2]])); j,k=(i+1)%3,(i+2)%3
    s=math.sqrt(m[i,i]-m[j,j]-m[k,k]+1)*2; q=[0,0,0,0]; q[i]=0.25*s
    q[j]=(m[j,i]+m[i,j])/s; q[k]=(m[k,i]+m[i,k])/s; q[3]=(m[k,j]-m[j,k])/s; return q
class N:
    def __init__(s,name,t=(0,0,0),r=(0,0,0)): s.name=name;s.t=t;s.r=r;s.kids=[];s.geo=[]
    def add(s,n): s.kids.append(n); return n
    def node(s,name,t=(0,0,0),r=(0,0,0)): return s.add(N(name,t,r))
    def _g(s,V,F,color,emis,rot,pos):
        V=np.array(V,float)
        if rot!=(0,0,0): V=V@rotm(rot).T
        V=V+np.array(pos); s.geo.append((V,F,color,emis))
    def box(s,size,pos,color,emis=None,rot=(0,0,0)):
        w,h,d=[v/2 for v in size]; V=[];F=[]
        faces=[((1,0,0),[(w,-h,-d),(w,h,-d),(w,h,d),(w,-h,d)]),((-1,0,0),[(-w,-h,d),(-w,h,d),(-w,h,-d),(-w,-h,-d)]),
               ((0,1,0),[(-w,h,-d),(-w,h,d),(w,h,d),(w,h,-d)]),((0,-1,0),[(-w,-h,d),(-w,-h,-d),(w,-h,-d),(w,-h,d)]),
               ((0,0,1),[(w,-h,d),(w,h,d),(-w,h,d),(-w,-h,d)]),((0,0,-1),[(-w,-h,-d),(-w,h,-d),(w,h,-d),(w,-h,-d)])]
        Ns=[]
        for nrm,q in faces:
            b=len(V); V+=q; Ns+=[nrm]*4; F+=[(b,b+1,b+2),(b,b+2,b+3)]
        s._g2(V,Ns,F,color,emis,rot,pos)
    def _g2(s,V,Ns,F,color,emis,rot,pos):
        V=np.array(V,float);Ns=np.array(Ns,float)
        if rot!=(0,0,0): R=rotm(rot); V=V@R.T; Ns=Ns@R.T
        s.geo.append((V+np.array(pos),Ns,np.array(F),color,emis))
    def cyl(s,r,h,pos,color,emis=None,rot=(0,0,0),n=14):
        V=[];Ns=[];F=[]
        for i in range(n):
            a0=2*math.pi*i/n;a1=2*math.pi*(i+1)/n
            c0,s0,c1,s1=math.cos(a0),math.sin(a0),math.cos(a1),math.sin(a1); b=len(V)
            V+=[(r*c0,-h/2,r*s0),(r*c0,h/2,r*s0),(r*c1,h/2,r*s1),(r*c1,-h/2,r*s1)]
            Ns+=[(c0,0,s0),(c0,0,s0),(c1,0,s1),(c1,0,s1)]; F+=[(b,b+1,b+2),(b,b+2,b+3)]
            b=len(V); V+=[(0,h/2,0),(r*c0,h/2,r*s0),(r*c1,h/2,r*s1)]; Ns+=[(0,1,0)]*3; F+=[(b,b+2,b+1)]
            b=len(V); V+=[(0,-h/2,0),(r*c0,-h/2,r*s0),(r*c1,-h/2,r*s1)]; Ns+=[(0,-1,0)]*3; F+=[(b,b+1,b+2)]
        s._g2(V,Ns,F,color,emis,rot,pos)
    def sph(s,r,pos,color,emis=None,sy=1.0,la=8,lo=12):
        V=[];Ns=[];F=[]
        for i in range(la+1):
            th=math.pi*i/la
            for k in range(lo+1):
                ph=2*math.pi*k/lo; x,y,z=math.sin(th)*math.cos(ph),math.cos(th),math.sin(th)*math.sin(ph)
                V.append((r*x,r*y*sy,r*z)); Ns.append((x,y,z))
        for i in range(la):
            for k in range(lo):
                a=i*(lo+1)+k;b=a+lo+1; F+=[(a,b,a+1),(a+1,b,b+1)]
        s._g2(V,Ns,F,color,emis,(0,0,0),pos)
def write_glb(root,path):
    blob=bytearray();views=[];accs=[];mats=[];matidx={};nodes=[];meshes=[]
    def add(arr,target,ct,typ,mm=False):
        while len(blob)%4: blob.append(0)
        off=len(blob);b=arr.tobytes();blob.extend(b);views.append({"buffer":0,"byteOffset":off,"byteLength":len(b),"target":target})
        a={"bufferView":len(views)-1,"componentType":ct,"count":len(arr) if typ!="SCALAR" else arr.size,"type":typ}
        if mm: a["min"]=arr.min(0).tolist();a["max"]=arr.max(0).tolist()
        accs.append(a);return len(accs)-1
    def mat(color,emis):
        k=(tuple(color),tuple(emis) if emis else None)
        if k not in matidx:
            m={"pbrMetallicRoughness":{"baseColorFactor":list(color)+[1],"metallicFactor":0.0,"roughnessFactor":0.8}}
            if emis: m["emissiveFactor"]=list(emis)
            matidx[k]=len(mats);mats.append(m)
        return matidx[k]
    def emit(n):
        idx=len(nodes);d={"name":n.name};nodes.append(d)
        if n.t!=(0,0,0): d["translation"]=list(map(float,n.t))
        if n.r!=(0,0,0): d["rotation"]=quat(n.r)
        if n.geo:
            groups={}
            for V,Ns,F,c,e in n.geo: groups.setdefault(mat(c,e),[]).append((V,Ns,F))
            prims=[]
            for mi,lst in groups.items():
                P=[];Nn=[];I=[];base=0
                for V,Ns,F in lst: P.append(V);Nn.append(Ns);I.append(np.array(F)+base);base+=len(V)
                P=np.concatenate(P).astype(np.float32);Nn=np.concatenate(Nn).astype(np.float32);I=np.concatenate(I).astype(np.uint32).reshape(-1)
                prims.append({"attributes":{"POSITION":add(P,34962,5126,"VEC3",True),"NORMAL":add(Nn,34962,5126,"VEC3")},"indices":add(I,34963,5125,"SCALAR"),"material":mi})
            meshes.append({"primitives":prims});d["mesh"]=len(meshes)-1
        if n.kids: d["children"]=[emit(k) for k in n.kids]
        return idx
    emit(root)
    g={"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":nodes,"meshes":meshes,"materials":mats,"buffers":[{"byteLength":len(blob)}],"bufferViews":views,"accessors":accs}
    js=json.dumps(g,separators=(',',':')).encode()
    while len(js)%4: js+=b' '
    while len(blob)%4: blob.append(0)
    open(path,'wb').write(b'glTF'+struct.pack('<II',2,12+8+len(js)+8+len(blob))+struct.pack('<I',len(js))+b'JSON'+js+struct.pack('<I',len(blob))+b'BIN\0'+bytes(blob))
    return len(nodes),sum(len(m["primitives"]) for m in meshes)
```

### FILE: tools/gun.py
```python
import json,struct,io,math,numpy as np
from PIL import Image,ImageDraw
SRC='/mnt/user-data/uploads/walther_p88_gun.glb'
d=open(SRC,'rb').read(); l=struct.unpack('<I',d[12:16])[0]; j=json.loads(d[20:20+l]); B=d[20+l+8:]
def acc(i):
    a=j['accessors'][i]; bv=j['bufferViews'][a['bufferView']]
    ct={5126:np.float32,5125:np.uint32,5123:np.uint16}[a['componentType']]; nc={'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4}[a['type']]
    o=bv.get('byteOffset',0)+a.get('byteOffset',0); isz=np.dtype(ct).itemsize*nc; st=bv.get('byteStride',isz)
    raw=np.frombuffer(B,dtype=np.uint8); idx=o+np.arange(a['count'])[:,None]*st+np.arange(isz)[None,:]
    arr=raw[idx].copy().view(ct).reshape(a['count'],nc); return arr if nc>1 else arr[:,0]
p=j['meshes'][0]['primitives'][0]
P=acc(p['attributes']['POSITION']).astype(np.float64); N=acc(p['attributes']['NORMAL']).astype(np.float64); U=acc(p['attributes']['TEXCOORD_0']).astype(np.float64); I=acc(p['indices']).astype(np.uint32)
# file matrix: world=(x, z, -y)
def fm(a): return np.stack([a[:,0],a[:,2],-a[:,1]],1)
P=fm(P); N=fm(N)
# muzzle direction: grip (low y) sits toward the rear
ymin,ymax=P[:,1].min(),P[:,1].max(); low=P[:,1]<ymin+0.3*(ymax-ymin)
cx=(P[:,0].min()+P[:,0].max())/2
muz=+1 if P[low,0].mean()<cx else -1      # muzzle at +X if grip is at -X
print('muzzle sign',muz,'grip x',P[low,0].mean(),'center',cx,'size',P.max(0)-P.min(0))
# rotate so muzzle -> +Z : theta=-90 if muz=+1 else +90
th=math.radians(-90 if muz>0 else 90); c,s=math.cos(th),math.sin(th)
R=np.array([[c,0,s],[0,1,0],[-s,0,c]])
P=P@R.T; N=N@R.T
lenm=P[:,2].max()-P[:,2].min(); S=0.20/lenm
P=P*S
ox=(P[:,0].min()+P[:,0].max())/2; oz=(P[:,2].min()+P[:,2].max())/2; oy=P[:,1].min()+0.55*(P[:,1].max()-P[:,1].min())
P=P-np.array([ox,oy,oz]); print('final bbox',P.min(0),P.max(0))
# texture: diffuse
ext=j['materials'][0]['extensions']['KHR_materials_pbrSpecularGlossiness']; ti=ext['diffuseTexture']['index']; src=j['textures'][ti]['source']
bv=j['bufferViews'][j['images'][src]['bufferView']]
im=Image.open(io.BytesIO(B[bv['byteOffset']:bv['byteOffset']+bv['byteLength']])).convert('RGB'); print('tex',im.size)
if max(im.size)>1024: im=im.resize((1024,1024),Image.LANCZOS)
o=io.BytesIO(); im.save(o,'JPEG',quality=85); jpg=o.getvalue()
blob=bytearray(); views=[]; accs=[]
def add(arr,target=None):
    while len(blob)%4: blob.append(0)
    off=len(blob); b=arr if isinstance(arr,bytes) else arr.tobytes(); blob.extend(b)
    v={"buffer":0,"byteOffset":off,"byteLength":len(b)}
    if target: v["target"]=target
    views.append(v); return len(views)-1
def acc2(bvi,ct,cnt,typ,mn=None,mx=None):
    a={"bufferView":bvi,"componentType":ct,"count":cnt,"type":typ}
    if mn is not None: a["min"]=mn;a["max"]=mx
    accs.append(a); return len(accs)-1
n=len(P)
pa=acc2(add(P.astype(np.float32),34962),5126,n,'VEC3',P.min(0).tolist(),P.max(0).tolist())
na=acc2(add((N/np.maximum(np.linalg.norm(N,axis=1,keepdims=True),1e-9)).astype(np.float32),34962),5126,n,'VEC3')
ua=acc2(add(U.astype(np.float32),34962),5126,n,'VEC2')
ia=acc2(add(I.astype(np.uint32),34963),5125,I.size,'SCALAR')
img=add(jpg)
g={"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"name":"Gun","mesh":0}],
 "meshes":[{"primitives":[{"attributes":{"POSITION":pa,"NORMAL":na,"TEXCOORD_0":ua},"indices":ia,"material":0}]}],
 "materials":[{"name":"gun","pbrMetallicRoughness":{"baseColorTexture":{"index":0},"metallicFactor":0,"roughnessFactor":0.6}}],
 "textures":[{"source":0,"sampler":0}],"images":[{"bufferView":img,"mimeType":"image/jpeg"}],"samplers":[{}],
 "buffers":[{"byteLength":len(blob)}],"bufferViews":views,"accessors":accs}
js=json.dumps(g,separators=(',',':')).encode()
while len(js)%4: js+=b' '
while len(blob)%4: blob.append(0)
glb=b'glTF'+struct.pack('<II',2,12+8+len(js)+8+len(blob))+struct.pack('<I',len(js))+b'JSON'+js+struct.pack('<I',len(blob))+b'BIN\0'+bytes(blob)
open('/home/claude/proj/app/src/main/assets/gun.glb','wb').write(glb); print('glb KB',len(glb)//1024)
# preview: side view from the right (looking along -X), muzzle should point to the right of the image (+Z)
Wd,Hd=500,400; imgp=Image.new('RGB',(Wd,Hd),(30,30,36)); dr=ImageDraw.Draw(imgp)
tr=[]
for t in I.reshape(-1,3):
    a=P[t]; z=a[:,0].mean(); tr.append((z,[(Wd/2+q[2]*1800,Hd/2-q[1]*1800) for q in a]))
tr.sort(key=lambda x:x[0])
for z,pts in tr: dr.polygon(pts,fill=(150,150,160),outline=(60,60,70))
imgp.save('/home/claude/gun_prev.png')
```

### FILE: tools/human_build.py
```python
import sys; sys.path.insert(0,'/home/claude/proj/tools')
from glbkit import *
A='/home/claude/proj/app/src/main/assets/'
hu=N('Human')
SK=(0.80,0.60,0.50); CL=(0.25,0.32,0.48)
for s in (-1,1): hu.box((0.18,0.85,0.2),(s*0.12,0.43,0),(0.15,0.15,0.2)); hu.box((0.12,0.6,0.12),(s*0.33,1.2,0),CL)
hu.box((0.5,0.65,0.28),(0,1.2,0),CL); hu.sph(0.13,(0,1.72,0),SK,sy=1.15); hu.box((0.3,0.08,0.3),(0,1.82,0),(0.12,0.1,0.08))
sh=hu.node('shovel',(0.36,1.1,0.1)); sh.box((0.04,1.5,0.04),(0,0.2,0),(0.45,0.32,0.18)); sh.box((0.25,0.32,0.03),(0,-0.7,0),(0.6,0.6,0.62))
rf=hu.node('rifle',(0.30,1.25,0.15)); rf.box((0.05,0.06,0.95),(0,0,0.35),(0.12,0.12,0.13)); rf.box((0.07,0.13,0.34),(0,-0.04,-0.22),(0.38,0.24,0.12)); rf.box((0.04,0.05,0.25),(0,0.07,0.2),(0.1,0.1,0.11))
print('human',write_glb(hu,A+'human.glb'))
```

### FILE: tools/lab2_build.py
```python
import sys, math, random; sys.path.insert(0,'/home/claude/proj/tools')
from glbkit import *
from PIL import Image, ImageDraw
A='/home/claude/proj/app/src/main/assets/'
K='/home/claude/proj/app/src/main/java/com/bohdan/horror/'
CELL=3.0; H=3.2; GW=29; GH=24
floor=set()
def rect(c0,r0,c1,r1):
    for c in range(c0,c1+1):
        for r in range(r0,r1+1): floor.add((c,r))
def hl(r,c0,c1): rect(c0,r,c1,r)
def vl(c,r0,r1): rect(c,r0,c,r1)
rect(1,1,4,4)
for r in (2,5,8,11,14,17,20): hl(r,5,21)
vl(21,2,5); vl(5,5,8); vl(21,8,11); vl(5,11,14); vl(21,14,17); vl(5,17,20)
rect(22,18,26,22)
walls=set()
for (c,r) in floor:
    for dx in (-1,0,1):
        for dy in (-1,0,1):
            n=(c+dx,r+dy)
            if n not in floor and 0<=n[0]<GW and 0<=n[1]<GH: walls.add(n)
def runs(cells):
    out=[]
    for r in range(GH):
        c=0
        while c<GW:
            if (c,r) in cells:
                c0=c
                while c<GW and (c,r) in cells: c+=1
                out.append((c0,c,r))
            else: c+=1
    return out
lab=N('Lab2')
for c0,c1,r in runs(floor):
    lab.box(((c1-c0)*CELL,0.2,CELL),((c0+c1)/2*CELL,-0.1,(r+0.5)*CELL),(0.16,0.17,0.16))
    lab.box(((c1-c0)*CELL,0.2,CELL),((c0+c1)/2*CELL,H+0.1,(r+0.5)*CELL),(0.2,0.2,0.2))
SOL=[]
for c0,c1,r in runs(walls):
    lab.box(((c1-c0)*CELL,H+0.4,CELL),((c0+c1)/2*CELL,H/2+0.1,(r+0.5)*CELL),(0.27,0.31,0.27))
    SOL.append((c0*CELL,r*CELL,c1*CELL,(r+1)*CELL))
rc=[(2,2),(21,2),(21,5),(5,5),(5,8),(21,8),(21,11),(5,11),(5,14),(21,14),(21,17),(5,17),(5,20),(21,20),(24,20)]
route=[((a+0.5)*CELL,(b+0.5)*CELL) for a,b in rc]
lamps=[]
for i in range(1,len(route)):
    a=route[i-1]; b=route[i]; n=max(1,int(math.hypot(b[0]-a[0],b[1]-a[1])//6))
    lab.box((0.15,0.15,abs(b[1]-a[1])+0.3) if abs(b[0]-a[0])<0.1 else (abs(b[0]-a[0])+0.3,0.15,0.15),((a[0]+b[0])/2,3.0,(a[1]+b[1])/2),(0.4,0.4,0.42))
    for k in range(n):
        t=(k+0.5)/n; lamps.append((a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t))
for p in [(9,9),(70,61.5),(76,56),(76,67)]: lamps.append(p)
for lx,lz in lamps: lab.box((0.6,0.08,0.3),(lx,H-0.04,lz),(1.0,0.9,0.8),emis=(0.9,0.8,0.7))
# бочка з червоною кислотою
bar=lab.node('barrel',(9,0,6))
bar.cyl(0.9,1.3,(0,0.65,0),(0.28,0.28,0.30),n=20); bar.cyl(0.82,0.06,(0,1.28,0),(0.9,0.06,0.06),emis=(0.9,0.08,0.08),n=20)
for i in range(3): bar.cyl(0.92,0.08,(0,0.25+i*0.4,0),(0.85,0.7,0.1),n=20)
for (tx,tz) in [(4.5,4.5),(4.5,13.5),(13.5,13.5)]:
    lab.cyl(0.7,2.2,(tx,1.1,tz),(0.3,0.33,0.3),n=16); lab.cyl(0.72,0.1,(tx,1.5,tz),(0.8,0.1,0.1),emis=(0.4,0.0,0.0),n=16)
# двері з кодом
pd=lab.node('pdoor'); pd.box((0.4,2.8,3.0),(22.5,1.4,7.5),(0.35,0.38,0.40)); pd.box((0.45,0.2,3.0),(22.5,2.7,7.5),(0.8,0.1,0.1),emis=(0.5,0.0,0.0))
lab.box((0.1,0.5,0.35),(21.3,1.3,6.1),(0.08,0.08,0.09))
for i in range(4): lab.box((0.03,0.06,0.06),(21.24,1.2+i*0.07,6.1),(0.1,0.9,0.2),emis=(0.1,0.7,0.15))
cd=lab.node('cdoor'); cd.box((0.4,2.8,3.0),(64.5,1.4,61.5),(0.35,0.38,0.40)); cd.box((0.45,0.2,3.0),(64.5,2.7,61.5),(0.1,0.3,0.8),emis=(0.0,0.1,0.5))
# комп'ютер і динаміт
lab.box((1.2,0.8,2.0),(80.2,0.4,61.5),(0.2,0.2,0.22)); lab.box((0.1,0.7,1.0),(80.7,1.25,61.5),(0.1,0.9,0.2),emis=(0.1,0.9,0.2)); lab.box((0.5,0.05,0.9),(79.9,0.85,61.5),(0.15,0.15,0.16))
DY=[(69,55.5),(69,67.5),(79.5,56.0),(79.5,67.0)]
dn=lab.node('dyna')
for (dx_,dz_) in DY:
    for i in range(6):
        ang=i*math.pi/3; dn.cyl(0.06,0.5,(dx_+0.12*math.cos(ang),0.25,dz_+0.12*math.sin(ang)),(0.75,0.08,0.08))
    dn.box((0.4,0.06,0.4),(dx_,0.3,dz_),(0.05,0.05,0.05)); dn.box((0.12,0.04,0.1),(dx_,0.55,dz_),(0.1,0.9,0.2),emis=(0.1,0.7,0.15))
SOL.append((8.1,5.1,9.9,6.9)); SOL.append((79.6,60.5,80.8,62.5))
write_glb(lab,A+'lab2.glb')
kt='package com.bohdan.horror\n\nobject Lab2Data {\n    const val PDOOR_X = 22.5f\n    const val PDOOR_Z = 7.5f\n    const val CDOOR_X = 64.5f\n    const val CDOOR_Z = 61.5f\n    const val COMP_X = 80.0f\n    const val COMP_Z = 61.5f\n    val dyna = arrayOf(\n%s\n    )\n    val route = arrayOf(\n%s\n    )\n    val lamps = arrayOf(\n%s\n    )\n    val solids = arrayOf(\n%s\n    )\n}\n'%(',\n'.join('        floatArrayOf(%.1ff, %.1ff)'%p for p in DY),',\n'.join('        floatArrayOf(%.2ff, %.2ff)'%p for p in route),',\n'.join('        floatArrayOf(%.2ff, %.2ff)'%p for p in lamps),',\n'.join('        floatArrayOf(%.1ff, %.1ff, %.1ff, %.1ff)'%s for s in SOL))
open(K+'Lab2Data.kt','w').write(kt)
# ---- велосипед (вперед +Z)
bk=N('Bike')
for z in (0.55,-0.55):
    bk.cyl(0.33,0.05,(0,0.33,z),(0.05,0.05,0.05),rot=(0,0,90),n=18); bk.cyl(0.25,0.06,(0,0.33,z),(0.5,0.5,0.55),rot=(0,0,90),n=18)
bk.box((0.04,0.04,1.1),(0,0.68,0.0),(0.8,0.1,0.1)); bk.box((0.04,0.5,0.04),(0,0.5,-0.35),(0.8,0.1,0.1)); bk.box((0.04,0.04,0.7),(0,0.45,0.1),(0.8,0.1,0.1))
bk.box((0.04,0.6,0.04),(0,0.7,0.52),(0.15,0.15,0.16)); bk.box((0.62,0.035,0.035),(0,1.0,0.52),(0.1,0.1,0.1)); bk.box((0.12,0.05,0.28),(0,0.95,-0.4),(0.05,0.05,0.05))
bk.box((0.06,0.06,0.06),(0,0.25,0.0),(0.4,0.4,0.42)); bk.box((0.04,0.04,0.3),(0.12,0.1,0.0),(0.3,0.3,0.3))
write_glb(bk,A+'bike.glb')
# ---- портрет гравця
im=Image.new('RGB',(256,256),(12,12,18)); d=ImageDraw.Draw(im)
d.ellipse((78,50,178,170),fill=(60,60,70)); d.ellipse((20,150,236,330),fill=(45,45,55)); d.text((118,90),'?',fill=(200,200,210))
im.save(A+'portrait_player.png')
import os
print(len(floor),'клітин',len(SOL),'стін',len(lamps),'ламп', round(sum(math.hypot(route[i][0]-route[i-1][0],route[i][1]-route[i-1][1]) for i in range(1,len(route)))),'м маршрут',os.path.getsize(A+'lab2.glb')//1024,'KB')
```

### FILE: tools/menubg.py
```python
import numpy as np, math
from PIL import Image, ImageDraw, ImageFilter
from preview import load   # reuse the GLB reader
W,H=1920,1080
tris=load('monster.glb')
# silhouette mask (front view, orthographic)
S=0.78*H/2.3; cx=0.72*W; fy=0.93*H
mask=Image.new('L',(W,H),0); md=ImageDraw.Draw(mask)
for P,I,col,em in tris:
    xs=cx+P[:,0]*S; ys=fy-P[:,1]*S
    for t in I:
        md.polygon([(xs[t[0]],ys[t[0]]),(xs[t[1]],ys[t[1]]),(xs[t[2]],ys[t[2]])],fill=255)
mask=mask.filter(ImageFilter.GaussianBlur(1.2))
rng=np.random.default_rng(3)
# base wall + floor
y=np.linspace(0,1,H)[:,None]
base=np.zeros((H,W,3),np.float32)
base[:]=np.array([7,9,13])+np.array([10,10,14])*y[...,None]
# door light
door=Image.new('RGB',(W,H),(0,0,0)); dd=ImageDraw.Draw(door)
dw=0.40*S*1.1/ (2.3/ (0.78*H)) if False else int(1.25*S); dh=int(2.6*S)
x0,x1=int(cx-dw/2),int(cx+dw/2); y1=int(fy); y0=y1-dh
grad=np.zeros((dh,dw,3),np.float32)
t=np.linspace(0,1,dh)[:,None,None]
grad[:]=np.array([70,42,20])*(1-t)+np.array([225,160,80])*t
door.paste(Image.fromarray(grad.astype(np.uint8)),(x0,y0))
# floor spill
spill=Image.new('L',(W,H),0); ImageDraw.Draw(spill).polygon([(x0,y1),(x1,y1),(x1+420,H),(x0-420,H)],fill=150)
spill=spill.filter(ImageFilter.GaussianBlur(40))
glow=door.filter(ImageFilter.GaussianBlur(70))
img=base+np.array(glow,np.float32)*0.55+np.array(door,np.float32)
sp=np.array(spill,np.float32)[...,None]/255.0
img+=sp*np.array([120,80,40])*0.8
# door frame
fr=Image.fromarray(np.clip(img,0,255).astype(np.uint8)); fd=ImageDraw.Draw(fr)
fd.rectangle([x0-14,y0-14,x1+14,y0],fill=(10,8,8)); fd.rectangle([x0-14,y0,x0,y1],fill=(10,8,8)); fd.rectangle([x1,y0,x1+14,y1],fill=(10,8,8))
img=np.array(fr,np.float32)
# reflection of monster on the floor
refl=mask.transpose(Image.FLIP_TOP_BOTTOM)
refl=refl.crop((0,0,W,H)).transform((W,H),Image.AFFINE,(1,0,0,0,1,-(2*int(fy)-H) if False else 0))
# monster silhouette (dark, with faint rim from door light)
m=np.array(mask,np.float32)[...,None]/255.0
rim=np.array(mask.filter(ImageFilter.GaussianBlur(5)),np.float32)[...,None]/255.0
img=img*(1-m)+np.array([2,2,3])*m
img+=np.clip(rim-m,0,1)*np.array([90,60,30])*0.5
# fog
fog=rng.random((H//40,W//40)).astype(np.float32)
fog=np.array(Image.fromarray((fog*255).astype(np.uint8)).resize((W,H),Image.BICUBIC).filter(ImageFilter.GaussianBlur(30)),np.float32)/255.0
img+=fog[...,None]*np.array([24,26,32])*(0.4+0.6*y[...,None])
# darken left for menu text, vignette, grain
xx=np.linspace(0,1,W)[None,:,None]
img*=np.clip(0.45+xx*1.2,0,1)
yy,xg=np.mgrid[0:H,0:W]; d=np.sqrt(((xg-W*0.6)/(W*0.75))**2+((yy-H*0.5)/(H*0.8))**2)
img*=np.clip(1.15-d*0.9,0.15,1)[...,None]
img+=rng.normal(0,4,(H,W,1))
Image.fromarray(np.clip(img,0,255).astype(np.uint8)).save('/home/claude/proj/app/src/main/assets/menu_bg.jpg',quality=86)
Image.fromarray(np.clip(img,0,255).astype(np.uint8)).resize((960,540)).save('/home/claude/menu_prev.png')
import os;print(os.path.getsize('/home/claude/proj/app/src/main/assets/menu_bg.jpg')//1024,'KB')
```

### FILE: tools/models.py
```python
import random, math, os
from glbkit import *
OUT='/home/claude/proj/app/src/main/assets/'
random.seed(7)
solids=[]
def solid(x0,z0,x1,z1): solids.append((x0,z0,x1,z1))
WALL=(0.50,0.45,0.37);FLOOR=(0.26,0.17,0.10);CEIL=(0.62,0.60,0.55);WOOD=(0.33,0.20,0.11);CAB=(0.70,0.67,0.60)
root=N('World')
# ---------- street ----------
st=root.node('Street')
st.box((90,0.2,60),(0,-0.1,-14),(0.10,0.10,0.11))                 # asphalt base
st.box((90,0.22,5),(0,-0.09,-1.7),(0.45,0.45,0.47))              # sidewalk near house
st.box((90,0.22,4),(0,-0.09,-16),(0.42,0.42,0.44))                # far sidewalk
st.box((90,0.01,0.2),(0,0.02,-9),(0.8,0.75,0.2))                 # center line
for x in range(-40,41,6): st.box((2.5,0.01,0.15),(x,0.02,-9),(0.7,0.7,0.7))
for x in range(-36,37,12):  # trees
    st.cyl(0.18,3.0,(x+3,1.5,-3.8),(0.2,0.12,0.07)); st.sph(1.4,(x+3,3.6,-3.8),(0.08,0.2,0.09),sy=1.1)
for x in (-7,7):  # lamps
    st.cyl(0.07,3.6,(x,1.8,-2.4),(0.12,0.12,0.14)); st.box((0.9,0.07,0.07),(x,3.6,-2.2),(0.12,0.12,0.14))
    st.sph(0.18,(x,3.5,-1.9),(1,0.9,0.6),emis=(1.0,0.85,0.5))
# facade (building front wall, z -0.3..0)
fa=root.node('Facade'); BW=10
fa.box((BW-0.45,2.6,0.3),(-(BW+0.45)/2,1.3,-0.15),WALL); fa.box((BW-0.45,2.6,0.3),((BW+0.45)/2,1.3,-0.15),WALL)
fa.box((0.9,0.5,0.3),(0,2.35,-0.15),WALL)
fa.box((2*BW,12.4,0.3),(0,8.8,-0.15),(0.42,0.36,0.32))
fa.box((2*BW,0.25,0.5),(0,2.72,-0.25),(0.3,0.25,0.22))
fa.box((6,0.07,0.07),(0,3.0,-0.35),(0.2,0.2,0.2))
for f in range(5):
    y=1.55+3.0*f
    for x in (-9,-7,-5,-3,-1,1,3,5,7,9):
        if f==0 and abs(x)<2: continue
        lit=random.random()<0.35 and f>0
        fa.box((1.0,1.4,0.06),(x,y+0.15,-0.33),(0.04,0.06,0.1) if not lit else (0.9,0.65,0.3),emis=(0.8,0.55,0.25) if lit else None)
        fa.box((1.2,0.08,0.14),(x,y-0.6,-0.38),(0.25,0.22,0.2))
# building masses (hidden behind apartment walls)
bm=root.node('Mass')
bm.box((2*BW,12.3,12),(0,8.85,6),(0.4,0.34,0.3)); bm.box((BW-4.2,2.7,12),(-(BW+4.2)/2,1.35,6),(0.4,0.34,0.3)); bm.box((BW-4.2,2.7,12),((BW+4.2)/2,1.35,6),(0.4,0.34,0.3))
bm.box((8.4,2.7,6),(0,1.35,9.2),(0.4,0.34,0.3))
# far buildings
fb=root.node('Far')
for x0 in range(-40,40,16):
    h=random.choice([9,12,15,18]); fb.box((15,h,10),(x0+8,h/2,-26),(0.09,0.08,0.1))
    for fl in range(int(h//3)):
        for k in range(4):
            if random.random()<0.3: fb.box((1,1.3,0.05),(x0+2.5+k*3.4,1.6+3*fl,-20.95),(0.9,0.65,0.3),emis=(0.7,0.5,0.2))
# ---------- apartment ----------
ap=root.node('Apartment')
ap.box((8.4,0.15,6.4),(0,-0.08,3),FLOOR); ap.box((8.4,0.1,6.4),(0,2.65,3),CEIL)
ap.box((0.2,2.7,6.4),(-4.1,1.35,3),WALL); ap.box((0.2,2.7,6.4),(4.1,1.35,3),WALL); ap.box((8.4,2.7,0.2),(0,1.35,6.1),WALL)
ap.box((3.55,2.7,0.2),(-2.225,1.35,-0.1),WALL); ap.box((3.55,2.7,0.2),(2.225,1.35,-0.1),WALL); ap.box((0.9,0.6,0.2),(0,2.3,-0.1),WALL)
ap.box((8.4,0.12,0.04),(0,0.06,5.98),(0.2,0.15,0.1))
ap.box((0.04,1.1,1.4),(-3.98,1.6,4.3),(0.05,0.09,0.15),emis=(0.05,0.08,0.16)); ap.box((0.04,1.1,1.4),(3.98,1.6,4.6),(0.05,0.09,0.15),emis=(0.05,0.08,0.16))
ap.box((0.08,0.08,1.5),(-3.96,1.05,4.3),(0.3,0.25,0.2)); ap.box((0.08,0.08,1.5),(3.96,1.05,4.6),(0.3,0.25,0.2))
solid(-4.2,-0.3,-4.0,6.2); solid(4.0,-0.3,4.2,6.2); solid(-4.2,6.0,4.2,6.2)
solid(-10,-0.3,-0.45,0); solid(0.45,-0.3,10,0); solid(-38,0,-10,22); solid(10,0,38,22); solid(-10,0,-4.2,22); solid(4.2,0,10,22)
# door
dr=root.node('door',(-0.45,0,-0.12)); dr.box((0.9,2.1,0.08),(0.45,1.05,0),(0.28,0.16,0.08)); dr.box((0.7,0.8,0.02),(0.45,1.5,-0.05),(0.35,0.2,0.1)); dr.box((0.7,0.8,0.02),(0.45,0.55,-0.05),(0.35,0.2,0.1)); dr.sph(0.045,(0.8,1.0,0.07),(0.8,0.7,0.2))
ap.box((0.08,2.2,0.3),(-0.49,1.1,-0.1),(0.2,0.12,0.06)); ap.box((0.08,2.2,0.3),(0.49,1.1,-0.1),(0.2,0.12,0.06))
# kitchen counters
ap.box((2.7,0.8,0.65),(-2.25,0.45,5.675),CAB); ap.box((2.8,0.06,0.72),(-2.25,0.9,5.65),(0.15,0.15,0.17))
ap.box((2.7,0.8,0.02),(-2.25,1.55,5.98),(0.55,0.5,0.4)); ap.box((2.7,0.6,0.3),(-2.25,1.85,5.85),CAB)
ap.sph(0.0001,(0,0,0),(0,0,0))
ap.box((0.6,0.02,0.5),(-0.95-0.3,0.935,5.6),(0.6,0.62,0.65)); ap.cyl(0.02,0.25,(-1.55,1.05,5.85),(0.7,0.7,0.72))
solid(-3.6,5.35,-0.9,6.0)
for i in range(4):
    c=root.node('cab%d'%(i+1),(-3.6+i*0.675,0.1,5.33)); c.box((0.64,0.7,0.03),(0.325,0.35,0),(0.6,0.57,0.5)); c.sph(0.025,(0.55,0.35,-0.03),(0.2,0.2,0.2))
# fridge
ap.box((0.8,1.85,0.75),(0.8,0.925,5.575),(0.82,0.84,0.86)); ap.box((0.78,0.02,0.02),(0.8,1.15,5.19),(0.2,0.2,0.2))
for k in range(3): ap.box((0.72,0.03,0.6),(0.8,0.4+k*0.45,5.55),(0.9,0.92,0.95),emis=(0.25,0.28,0.3))
fd=root.node('fridgedoor',(1.2,0,5.2)); fd.box((-0.8,1.85,0.05),(-0.4,0.925,0),(0.85,0.87,0.9)); fd.box((0.04,0.6,0.04),(-0.7,1.0,-0.04),(0.3,0.3,0.3))
solid(0.4,5.2,1.2,5.95)
# table + chairs
ap.box((1.5,0.06,0.9),(1.6,0.78,2.4),WOOD)
for dx in (-0.65,0.65):
    for dz in (-0.35,0.35): ap.box((0.07,0.75,0.07),(1.6+dx,0.375,2.4+dz),(0.25,0.15,0.08))
solid(0.85,1.95,2.35,2.85)
for (cx,cz,fz) in ((1.25,3.2,1),(1.95,3.2,1),(1.25,1.6,-1),(1.95,1.6,-1)):
    ap.box((0.44,0.05,0.44),(cx,0.45,cz),WOOD); ap.box((0.44,0.5,0.04),(cx,0.72,cz+0.2*fz),WOOD)
    for dx in (-0.19,0.19):
        for dz in (-0.19,0.19): ap.box((0.05,0.45,0.05),(cx+dx,0.225,cz+dz),(0.25,0.15,0.08))
    solid(cx-0.23,cz-0.23,cx+0.23,cz+0.23)
# sofa, shelf, rug, lamp
ap.box((0.95,0.45,2.2),(-3.5,0.25,2.4),(0.22,0.27,0.36)); ap.box((0.25,0.55,2.2),(-3.9,0.65,2.4),(0.2,0.24,0.33)); ap.box((0.7,0.1,0.65),(-3.35,0.5,1.7),(0.28,0.33,0.43)); ap.box((0.7,0.1,0.65),(-3.35,0.5,3.1),(0.28,0.33,0.43))
solid(-4.0,1.3,-3.0,3.5)
ap.box((0.4,1.9,1.6),(3.78,0.95,1.8),WOOD)
for k in range(5): ap.box((0.3,0.03,1.5),(3.72,0.3+k*0.4,1.8),(0.2,0.12,0.07)); ap.box((0.25,0.28,0.2+0.1*(k%2)),(3.7,0.45+k*0.4,1.4+0.25*k%1.2),(0.5-0.07*k,0.2+0.05*k,0.15))
solid(3.55,1.0,4.0,2.6)
ap.box((2.6,0.02,1.8),(0,0.01,2.6),(0.35,0.1,0.1))
ap.cyl(0.01,0.5,(0,2.4,3),(0.2,0.2,0.2)); ap.sph(0.2,(0,2.15,3),(1,0.9,0.7),emis=(1.0,0.85,0.55),sy=0.7)
# key under door
k=root.node('keyobj',(0.15,0.015,0.55)); k.cyl(0.035,0.012,(0,0,0),(0.95,0.8,0.25),emis=(0.7,0.55,0.1),n=10); k.box((0.09,0.01,0.015),(0.07,0,0),(0.95,0.8,0.25),emis=(0.7,0.55,0.1)); k.box((0.015,0.01,0.03),(0.1,0,-0.02),(0.95,0.8,0.25),emis=(0.7,0.55,0.1))
n1=write_glb(root,OUT+'world.glb'); print('world',n1)
# ---------- melon ----------
m=N('Melon'); H,R=0.24,0.09
m.sph(0.5,(0,0,0),(0.04,0.14,0.05),sy=1.0)
for i in range(6):
    m.box((0.02,0.01,0.01),(0,0,0),(0.1,0.3,0.08)) if False else None
# stripes as thin box wedges around
for i in range(8):
    a=i*45; m.cyl(0.0,0.0,(0,0,0),(0,0,0)) if False else None
write_glb(m,'/tmp/x.glb')
mel=N('Melon'); import numpy as np
# elliptical melon with stripes (sector-coloured)
V=[];Ns=[];F=[];Lv=[];Dv=[]
ST,NS=12,24
for i in range(ST+1):
    th=math.pi*i/ST
    for kk in range(NS+1):
        ph=2*math.pi*kk/NS; x,y,z=math.sin(th)*math.cos(ph),math.cos(th),math.sin(th)*math.sin(ph)
        V.append((R*x,H/2*y,R*z)); nn=np.array([x/R,y/(H/2),z/R]); Ns.append(tuple(nn/np.linalg.norm(nn)))
def cell(i,kk,light):
    a=i*(NS+1)+kk;b=a+NS+1; return [(a,b,a+1),(a+1,b,b+1)]
Fd=[];Fl=[]
for i in range(ST):
    for kk in range(NS): (Fl if kk%4==0 else Fd).extend(cell(i,kk,0))
mel._g2(V,Ns,Fd,(0.04,0.14,0.05),None,(0,0,0),(0,0,0)); mel._g2(V,Ns,Fl,(0.12,0.34,0.09),None,(0,0,0),(0,0,0))
mel.cyl(0.012,0.04,(0,H/2+0.01,0),(0.3,0.25,0.1))
write_glb(mel,OUT+'melon.glb')
# ---------- police car (forward = +X) ----------
car=N('PoliceCar')
car.box((4.4,0.55,1.8),(0,0.62,0),(0.95,0.95,0.97)); car.box((4.42,0.28,1.82),(0,0.4,0),(0.07,0.07,0.1))
car.box((2.3,0.62,1.62),(0.2,1.2,0),(0.9,0.9,0.93)); car.box((2.0,0.45,1.66),(0.2,1.22,0),(0.05,0.08,0.12))
car.box((0.12,0.28,1.7),(2.2,0.72,0),(0.1,0.1,0.12)); car.box((0.12,0.28,1.7),(-2.2,0.72,0),(0.1,0.1,0.12))
car.box((4.2,0.12,1.82),(0,0.76,0),(0.1,0.25,0.75)); car.box((0.05,0.12,0.4),(2.2,0.72,0.65),(1,1,0.8),emis=(1,0.95,0.7)); car.box((0.05,0.12,0.4),(2.2,0.72,-0.65),(1,1,0.8),emis=(1,0.95,0.7))
car.box((0.05,0.12,0.4),(-2.2,0.72,0.65),(0.8,0.05,0.05),emis=(0.8,0.05,0.05)); car.box((0.05,0.12,0.4),(-2.2,0.72,-0.65),(0.8,0.05,0.05),emis=(0.8,0.05,0.05))
for sx in (1.4,-1.4):
    for sz in (0.85,-0.85): car.cyl(0.36,0.25,(sx,0.36,sz),(0.03,0.03,0.03),rot=(90,0,0)); car.cyl(0.18,0.27,(sx,0.36,sz),(0.6,0.6,0.62),rot=(90,0,0))
bar=car.node('bar',(0.2,1.58,0)); bar.box((0.3,0.14,1.2),(0,0.07,0),(0.1,0.1,0.1))
r=bar.node('barR',(0,0,0.32)); r.box((0.28,0.15,0.5),(0,0.08,0),(1,0.05,0.05),emis=(1,0.1,0.1))
b=bar.node('barB',(0,0,-0.32)); b.box((0.28,0.15,0.5),(0,0.08,0),(0.05,0.1,1),emis=(0.1,0.25,1))
tr=car.node('trunk',(-1.25,1.02,0)); tr.box((0.9,0.06,1.6),(-0.45,0,0),(0.92,0.92,0.95))
write_glb(car,OUT+'policecar.glb')
# ---------- officer (facing +Z) ----------
UNI=(0.10,0.14,0.28);SKIN=(0.8,0.6,0.48)
o=N('Officer'); hips=o.node('hips',(0,0,0))
hips.box((0.46,0.6,0.26),(0,1.2,0),UNI); hips.box((0.48,0.07,0.28),(0,0.92,0),(0.05,0.05,0.05)); hips.box((0.1,0.1,0.03),(0.1,1.35,0.14),(0.9,0.8,0.2))
hips.box((0.14,0.1,0.14),(0,1.56,0),SKIN); hips.sph(0.13,(0,1.72,0),SKIN,sy=1.15); hips.box((0.3,0.08,0.3),(0,1.82,0),UNI); hips.box((0.3,0.04,0.12),(0,1.77,0.17),(0.04,0.04,0.06))
hips.box((0.03,0.03,0.03),(0.05,1.74,0.12),(0.05,0.05,0.05)); hips.box((0.03,0.03,0.03),(-0.05,1.74,0.12),(0.05,0.05,0.05))
for s,nm in ((1,'armL'),(-1,'armR')):
    a=hips.node(nm,(0.29*s,1.46,0)); a.box((0.11,0.55,0.12),(0,-0.26,0),UNI); a.box((0.1,0.1,0.1),(0,-0.58,0),SKIN)
for s,nm in ((1,'legL'),(-1,'legR')):
    l=hips.node(nm,(0.11*s,0.92,0)); l.box((0.16,0.82,0.17),(0,-0.43,0),(0.07,0.1,0.2)); l.box((0.17,0.08,0.28),(0,-0.88,0.05),(0.04,0.04,0.04))
write_glb(o,OUT+'officer.glb')
# colliders + lights for Kotlin
kt='package com.bohdan.horror\n\nobject Colliders {\n    val boxes = arrayOf(\n'+',\n'.join('        floatArrayOf(%.2ff, %.2ff, %.2ff, %.2ff)'%b for b in solids)+'\n    )\n}\n'
open('/home/claude/proj/Colliders.kt.txt','w').write(kt)
print(len(solids),'colliders')
for f in os.listdir(OUT): print(f,os.path.getsize(OUT+f))
```

### FILE: tools/monster.py
```python
import json,struct,io,sys,numpy as np
from PIL import Image
SRC='/mnt/user-data/uploads/skinny_monster_2_1.glb'
d=open(SRC,'rb').read(); l=struct.unpack('<I',d[12:16])[0]
j=json.loads(d[20:20+l]); B=d[20+l+8:]
def acc(i):
    a=j['accessors'][i]; bv=j['bufferViews'][a['bufferView']]
    ct={5126:np.float32,5125:np.uint32,5123:np.uint16}[a['componentType']]
    nc={'SCALAR':1,'VEC2':2,'VEC3':3}[a['type']]
    o=bv.get('byteOffset',0)+a.get('byteOffset',0)
    isz=np.dtype(ct).itemsize*nc; st=bv.get('byteStride',isz)
    raw=np.frombuffer(B,dtype=np.uint8)
    idx=o+np.arange(a['count'])[:,None]*st+np.arange(isz)[None,:]
    arr=raw[idx].copy().view(ct).reshape(a['count'],nc)
    return arr if nc>1 else arr[:,0]
def mat(n):
    if 'matrix' in n: return np.array(n['matrix'],np.float64).reshape(4,4).T
    return np.eye(4)
# world matrices via tree
nodes=j['nodes']; world={}
def walk(i,P):
    W=P@mat(nodes[i]); world[i]=W
    for c in nodes[i].get('children',[]): walk(c,W)
for r in j['scenes'][0]['nodes']: walk(r,np.eye(4))
groups={0:[],1:[],2:[]}
for i,n in enumerate(nodes):
    if 'mesh' in n:
        p=j['meshes'][n['mesh']]['primitives'][0]
        P=acc(p['attributes']['POSITION']).astype(np.float64); N=acc(p['attributes']['NORMAL']).astype(np.float64); U=acc(p['attributes']['TEXCOORD_0']).astype(np.float64)
        I=acc(p['indices']).astype(np.int64)
        W=world[i]; P=P@W[:3,:3].T+W[:3,3]; N=N@np.linalg.inv(W[:3,:3]); 
        groups[p['material']].append((P,N,U,I))
allp=np.concatenate([g[0] for k in groups for g in groups[k]])
mn,mx=allp.min(0),allp.max(0); print('world bbox',mn,mx)
H=mx[1]-mn[1]; S=2.3/H; cx=(mn[0]+mx[0])/2; cz=(mn[2]+mx[2])/2
def decimate(P,N,U,I,cell):
    q=np.floor(P/cell).astype(np.int64)
    key=q[:,0]*73856093 ^ q[:,1]*19349663 ^ q[:,2]*83492791
    uk,inv=np.unique(key,return_inverse=True)
    cnt=np.bincount(inv).astype(np.float64)
    def avg(A): 
        out=np.zeros((len(uk),A.shape[1]))
        for c in range(A.shape[1]): out[:,c]=np.bincount(inv,weights=A[:,c])/cnt
        return out
    P2,N2,U2=avg(P),avg(N),avg(U)
    T=inv[I].reshape(-1,3)
    ok=(T[:,0]!=T[:,1])&(T[:,1]!=T[:,2])&(T[:,0]!=T[:,2]); T=T[ok]
    T=np.unique(np.sort(T,axis=1)*0+T,axis=0) if False else T
    return P2,N2,U2,T
def run(cell):
    out={}; tot=0
    for k,g in groups.items():
        Ps,Ns,Us,Ts=[],[],[],[]; base=0
        for (P,N,U,I) in g:
            a,b,c,t=decimate(P,N,U,I,cell); Ps.append(a);Ns.append(b);Us.append(c);Ts.append(t+base);base+=len(a)
        if Ps: out[k]=(np.concatenate(Ps),np.concatenate(Ns),np.concatenate(Us),np.concatenate(Ts)); tot+=len(out[k][3])
    return out,tot
lo,hi=0.002,0.08
for _ in range(14):
    mid=(lo+hi)/2; out,tot=run(mid*(mx-mn).max()/1.0*0+mid)
    print(round(mid,4),tot)
    if tot>110000: lo=mid
    else: hi=mid
out,tot=run(hi); print('final',hi,tot)
# normalize, build glb
def img(i):
    bv=j['bufferViews'][j['images'][i]['bufferView']]
    im=Image.open(io.BytesIO(B[bv['byteOffset']:bv['byteOffset']+bv['byteLength']])).convert('RGB')
    o=io.BytesIO(); im.save(o,'JPEG',quality=82); return o.getvalue()
blob=bytearray(); views=[]; accs=[]; prims=[]; imgs=[]
def addbuf(b,target=None):
    while len(blob)%4: blob.append(0)
    off=len(blob); blob.extend(b); v={"buffer":0,"byteOffset":off,"byteLength":len(b)}
    if target: v["target"]=target
    views.append(v); return len(views)-1
def addacc(bv,ct,cnt,typ,mn_=None,mx_=None):
    a={"bufferView":bv,"componentType":ct,"count":cnt,"type":typ}
    if mn_ is not None: a["min"]=mn_;a["max"]=mx_
    accs.append(a); return len(accs)-1
for k,(P,N,U,T) in out.items():
    P=P.copy(); P[:,0]=(P[:,0]-cx)*S; P[:,1]=(P[:,1]-mn[1])*S; P[:,2]=(P[:,2]-cz)*S
    Nn=N/np.maximum(np.linalg.norm(N,axis=1,keepdims=True),1e-9)
    U=U.copy()
    pa=addacc(addbuf(P.astype(np.float32).tobytes(),34962),5126,len(P),'VEC3',P.min(0).tolist(),P.max(0).tolist())
    na=addacc(addbuf(Nn.astype(np.float32).tobytes(),34962),5126,len(P),'VEC3')
    ua=addacc(addbuf(U.astype(np.float32).tobytes(),34962),5126,len(P),'VEC2')
    ia=addacc(addbuf(T.astype(np.uint32).reshape(-1).tobytes(),34963),5125,T.size,'SCALAR')
    prims.append({"attributes":{"POSITION":pa,"NORMAL":na,"TEXCOORD_0":ua},"indices":ia,"material":k})
    print('mat',k,'verts',len(P),'tris',len(T),'bbox',P.min(0),P.max(0))
tex=[];images=[]
for i in (0,1):
    images.append({"bufferView":addbuf(img(i)),"mimeType":"image/jpeg"}); tex.append({"source":i})
materials=[{"name":"m0","pbrMetallicRoughness":{"baseColorTexture":{"index":0},"metallicFactor":0,"roughnessFactor":0.8}},
 {"name":"m1","pbrMetallicRoughness":{"baseColorFactor":[0.04,0.04,0.045,1],"metallicFactor":0,"roughnessFactor":0.99}},
 {"name":"m2","pbrMetallicRoughness":{"baseColorTexture":{"index":1},"metallicFactor":0,"roughnessFactor":0.8}}]
g={"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],"nodes":[{"name":"Monster","mesh":0}],
 "meshes":[{"primitives":prims}],"materials":materials,"textures":tex,"images":images,"samplers":[{}],
 "buffers":[{"byteLength":len(blob)}],"bufferViews":views,"accessors":accs}
for t in tex: t["sampler"]=0
js=json.dumps(g,separators=(',',':')).encode()
while len(js)%4: js+=b' '
while len(blob)%4: blob.append(0)
glb=b'glTF'+struct.pack('<II',2,12+8+len(js)+8+len(blob))+struct.pack('<I',len(js))+b'JSON'+js+struct.pack('<I',len(blob))+b'BIN\0'+bytes(blob)
open('/home/claude/proj/app/src/main/assets/monster.glb','wb').write(glb); print('glb',len(glb)/1e6,'MB')
# preview front (looking along -z) 
from PIL import ImageDraw
im=Image.new('RGB',(500,800),(25,25,30)); dr=ImageDraw.Draw(im)
tris=[]
for k,(P,N,U,T) in out.items():
    P=P.copy(); P[:,0]=(P[:,0]-cx)*S; P[:,1]=(P[:,1]-mn[1])*S; P[:,2]=(P[:,2]-cz)*S
    for t in T[::1]:
        a=P[t]; z=a[:,2].mean(); n=np.cross(a[1]-a[0],a[2]-a[0]); 
        tris.append((z,[(250+q[0]*160,760-q[1]*300) for q in a],int(60+60*abs(n[2]/(np.linalg.norm(n)+1e-9)))))
tris.sort(key=lambda x:x[0])
for z,pts,c in tris: dr.polygon(pts,fill=(c,c-20,c-20))
im.save('/home/claude/proj/tools/monster_prev.png')
```

### FILE: tools/music_build.py
```python
import numpy as np, os, subprocess, wave
from scipy.signal import butter, lfilter, fftconvolve
# Музика для IDB: власний синтез (numpy) -> OGG у app/src/main/assets/music/. Запуск: python3 tools/music_build.py
SR = 32000
OUT = '/home/claude/proj/app/src/main/assets/music/'
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(7)

def mf(m): return 440.0 * 2 ** ((m - 69) / 12.0)
def T(n): return np.arange(n) / SR
def noise(n): return rng.uniform(-1, 1, n)
def lp(x, fc, o=2):
    b, a = butter(o, min(0.95, fc / (SR / 2)), 'low'); return lfilter(b, a, x)
def hp(x, fc):
    b, a = butter(2, min(0.95, fc / (SR / 2)), 'high'); return lfilter(b, a, x)
def bp(x, lo, hi):
    b, a = butter(2, [lo / (SR / 2), min(0.95, hi / (SR / 2))], 'band'); return lfilter(b, a, x)
def sine(f, n, ph=0.0): return np.sin(2 * np.pi * f * T(n) + ph)
def saw(f, n, ph=0.0): return 2 * ((f * T(n) + ph) % 1.0) - 1
def ar(n, a, r):
    e = np.ones(n); na = min(n, max(1, int(a * SR))); nr = min(n, max(1, int(r * SR)))
    e[:na] = np.linspace(0, 1, na); e[n - nr:] *= np.linspace(1, 0, nr) ** 1.5; return e
def dec(n, k): return np.exp(-T(n) * k)
def vph(f, n, depth=0.004, rate=5.2): return np.cumsum(f * (1 + depth * np.sin(2 * np.pi * rate * T(n)))) / SR   # фаза з вібрато (в циклах)

# ---------- інструменти ----------
def pad(notes, dur, bright=1400, a=0.6, r=0.9):
    n = int(dur * SR); x = np.zeros(n)
    for m in notes:
        for d in (-0.005, 0.0, 0.005): x += saw(mf(m) * (1 + d), n, rng.random())
    return lp(x / (3 * len(notes)), bright) * ar(n, a, r)
def strings(notes, dur, a=0.8, r=1.0):
    n = int(dur * SR); x = np.zeros(n)
    for m in notes:
        for d in (-0.006, 0.0, 0.006): x += (vph(mf(m) * (1 + d), n, 0.003, 5.0) % 1.0) * 2 - 1
    return lp(x / (3 * len(notes)), 2600) * ar(n, a, r)
def choir(notes, dur, a=0.9, r=1.2):
    n = int(dur * SR); x = np.zeros(n)
    for m in notes:
        for d in (-0.004, 0.0, 0.004): x += (vph(mf(m) * (1 + d), n, 0.005, 5.5) % 1.0) * 2 - 1
    x /= (3 * len(notes))
    y = bp(x, 600, 850) + 0.7 * bp(x, 1000, 1400) + 0.35 * bp(x, 2300, 2900) + 0.4 * lp(x, 300)
    return y * ar(n, a, r) * 1.8
def brass(m, dur, bright=2200):
    n = int(dur * SR); f = mf(m)
    return lp(saw(f, n) + 0.8 * saw(f * 1.006, n), bright) * ar(n, 0.07, min(0.25, dur * 0.4)) * 0.5
def pluck(m, dur, decay=0.996):
    f = mf(m); n = int(dur * SR); L = SR / f; Li = int(L); ng = n + 2 * Li
    cur = noise(Li)
    if Li > 24: cur = lp(cur, 5500)
    g = np.zeros(ng); pos = 0
    while pos < ng:
        k = min(Li, ng - pos); g[pos:pos + k] = cur[:k]
        cur = decay * 0.5 * (cur + np.roll(cur, -1)); pos += Li
    out = np.interp(np.arange(n) * (Li / L), np.arange(ng), g)
    return out * ar(n, 0.002, min(0.2, dur * 0.3)) * 1.6
def bass(m, dur, color=520, drive=0.0):
    n = int(dur * SR); f = mf(m)
    x = lp(saw(f, n) * 0.5 + sine(f, n) * 0.9 + sine(f * 0.5, n) * 0.3, color)
    x = x * (np.exp(-T(n) * 2.0) * 0.55 + 0.45) * ar(n, 0.006, 0.07)
    return np.tanh(x * (1 + 3 * drive)) if drive else x
def epiano(m, dur):
    n = int(dur * SR); f = mf(m)
    return (sine(f, n) + 0.4 * sine(2 * f, n) * dec(n, 6) + 0.15 * sine(4 * f, n) * dec(n, 10)) * dec(n, 2.6) * ar(n, 0.003, 0.08) * 0.8
def piano(m, dur):
    n = int(dur * SR); f = mf(m); t = T(n); x = np.zeros(n)
    for h in range(1, 7): x += (1 / h ** 1.15) * np.sin(2 * np.pi * f * h * t) * np.exp(-t * (1.3 + 0.7 * h))
    return x * ar(n, 0.002, 0.25) * 0.9
def flute(m, dur):
    n = int(dur * SR); ph = vph(mf(m), n, 0.006, 5.0) * 2 * np.pi
    x = np.sin(ph) + 0.22 * np.sin(2 * ph) + 0.06 * lp(noise(n), 3000)
    return x * ar(n, 0.07, min(0.2, dur * 0.4)) * 0.7
def synth(m, dur, bright=3200):
    n = int(dur * SR); f = mf(m)
    return lp(saw(f, n) + 0.7 * saw(f * 1.01, n) + 0.3 * saw(f * 0.5, n), bright) * ar(n, 0.01, min(0.15, dur * 0.3)) * 0.5
def harmo(m, dur):
    n = int(dur * SR); ph = vph(mf(m), n, 0.008, 5.5)
    x = ((ph % 1.0) * 2 - 1) * 0.6 + np.sign(np.sin(2 * np.pi * ph)) * 0.3
    return lp(x, 2400) * ar(n, 0.05, min(0.2, dur * 0.4)) * 0.6
def kick(f0=130, f1=42, dur=0.38):
    n = int(dur * SR); t = T(n); ph = 2 * np.pi * np.cumsum(f1 + (f0 - f1) * np.exp(-t * 28)) / SR
    return np.sin(ph) * np.exp(-t * 9) + 0.25 * noise(n) * np.exp(-t * 80)
def snare(dur=0.3, soft=False):
    n = int(dur * SR); t = T(n)
    return (bp(noise(n), 1200, 7000) * np.exp(-t * (11 if soft else 16)) * 0.9 + np.sin(2 * np.pi * 190 * t) * np.exp(-t * 28) * 0.5) * (0.55 if soft else 1)
def hat(op=False):
    n = int((0.25 if op else 0.07) * SR); return hp(noise(n), 6500) * np.exp(-T(n) * (14 if op else 70)) * 0.35
def shaker():
    n = int(0.1 * SR); return bp(noise(n), 4000, 9000) * np.exp(-T(n) * 35) * 0.3
def tom(f=90, dur=0.5):
    n = int(dur * SR); t = T(n); ph = 2 * np.pi * np.cumsum(f * (1 + 0.6 * np.exp(-t * 18))) / SR
    return np.sin(ph) * np.exp(-t * 7) + 0.2 * lp(noise(n), 800) * np.exp(-t * 30)
def timp(f=55, dur=1.4):
    n = int(dur * SR); t = T(n); return (np.sin(2 * np.pi * f * t * (1 + 0.15 * np.exp(-t * 12))) * np.exp(-t * 3.0) + 0.3 * lp(noise(n), 400) * np.exp(-t * 14)) * 1.1
def anvil(f=640, dur=0.9):
    n = int(dur * SR); t = T(n); x = np.zeros(n)
    for r, a, k in ((1, 1.0, 5), (2.41, 0.7, 8), (3.93, 0.5, 12), (6.2, 0.3, 18)): x += a * np.sin(2 * np.pi * f * r * t) * np.exp(-t * k)
    return (x * 0.5 + 0.4 * hp(noise(n), 3000) * np.exp(-t * 90)) * 0.8
def bell(m, dur=3.0):
    n = int(dur * SR); t = T(n); f = mf(m); x = np.zeros(n)
    for r, a, k in ((1, 1.0, 1.6), (2.0, 0.55, 2.4), (2.76, 0.5, 3.0), (5.4, 0.3, 4.5), (8.93, 0.2, 6.5)): x += a * np.sin(2 * np.pi * f * r * t) * np.exp(-t * k)
    return x * 0.35 * ar(n, 0.002, 0.3)
def riser(dur):
    n = int(dur * SR); return hp(noise(n), 1500) * np.linspace(0, 1, n) ** 2.2 * 0.5

def reverb(x, rt=2.2):
    n = int(rt * SR); ir = lp(noise(n) * np.exp(-T(n) * 6.9 / rt), 5000); ir[0] = 0; ir /= np.sqrt(np.sum(ir ** 2) + 1e-9)
    return fftconvolve(x, ir)[:len(x)]

class Track:
    def __init__(s, bpm, bars, beats=4):
        s.bpm = bpm; s.beat = 60.0 / bpm; s.bar = s.beat * beats; s.bars = bars
        s.N = int(round(s.bar * bars * SR)); s.tail = int(4.0 * SR)
        s.dry = np.zeros(s.N + s.tail); s.wet = np.zeros(s.N + s.tail); s.drm = np.zeros(s.N + s.tail)
    def put(s, layer, sig, t, g=1.0):
        buf = getattr(s, layer); i = int(t * SR)
        if i < 0 or i >= len(buf): return
        e = min(len(buf), i + len(sig)); buf[i:e] += sig[:e - i] * g
    def save(s, name, wet=0.42, rt=2.4):
        mix = s.dry + s.drm + s.wet * (1 - wet) + reverb(s.wet, rt) * wet * 1.4
        out = mix[:s.N].copy(); tl = mix[s.N:s.N + s.tail]; out[:len(tl)] += tl   # хвіст реверберації загортаємо на початок
        out = hp(out, 28); out = out / (np.max(np.abs(out)) + 1e-9) * 0.92
        out = np.tanh(out * 1.35) / np.tanh(1.35)
        pcm = (out * 32000).astype(np.int16); wav = OUT + name + '.wav'
        with wave.open(wav, 'wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav, '-c:a', 'libvorbis', '-q:a', '3', OUT + name + '.ogg'], check=True)
        os.remove(wav); print(name, round(s.N / SR, 1), 's', os.path.getsize(OUT + name + '.ogg') // 1024, 'KB')

SC = {'min': [0, 2, 3, 5, 7, 8, 10], 'pmin': [0, 3, 5, 7, 10], 'maj': [0, 2, 4, 5, 7, 9, 11], 'pmaj': [0, 2, 4, 7, 9], 'mix': [0, 2, 4, 5, 7, 9, 10], 'phr': [0, 1, 3, 5, 7, 8, 10]}
KIND = {'m': [0, 3, 7], 'M': [0, 4, 7], 'm7': [0, 3, 7, 10], 'M7': [0, 4, 7, 11], '7': [0, 4, 7, 10], '5': [0, 7, 12]}
INST = {'pluck': pluck, 'epiano': epiano, 'piano': piano, 'flute': flute, 'synth': synth, 'brass': brass, 'harmo': harmo}

def compose(name, bpm, prog, reps, st, seed=1):
    r = np.random.default_rng(seed); bars = len(prog) * reps; tr = Track(bpm, bars); bt = tr.beat
    scale = [st['key'] + 12 * o + iv for o in (-1, 0, 1) for iv in SC[st['scale']]]; cur = len(scale) // 2
    for b in range(bars):
        root, kind, bn = prog[b % len(prog)]; ch = [root + iv for iv in KIND[kind]]; t0 = b * tr.bar
        L = st['layers'][min(b // len(prog), len(st['layers']) - 1)]; last = (b % len(prog) == len(prog) - 1)
        if 'pad' in L: tr.put('wet', pad(ch, tr.bar * 1.08, st.get('padbr', 1300)), t0, st.get('padg', 0.16))
        if 'strings' in L: tr.put('wet', strings(ch + [ch[0] + 12], tr.bar * 1.1), t0, st.get('strg', 0.15))
        if 'choir' in L: tr.put('wet', choir(ch, tr.bar * 1.1), t0, st.get('choirg', 0.17))
        if 'arp' in L:
            for i, ix in enumerate(st['arp']):
                m = ch[ix % len(ch)] + 12 * (ix // len(ch)) + st.get('arpoct', 12)
                tr.put('wet', INST[st.get('arpi', 'pluck')](m, st.get('arpdur', 1.6) * bt), t0 + i * st.get('arpstep', 0.5) * bt, st.get('arpg', 0.2))
        if 'strum' in L:
            for beat in st['strum']:
                for k, m in enumerate(ch + [ch[0] + 12, ch[1] + 12]): tr.put('wet', pluck(m + 12, bt * 1.4), t0 + beat * bt + k * 0.014, st.get('strumg', 0.16))
        if 'bass' in L:
            for (beat, off, d) in st['bass']: tr.put('dry', bass(bn + off, d * bt, st.get('bassbr', 520), st.get('drive', 0.0)), t0 + beat * bt, st.get('bassg', 0.42))
        if 'kick' in L:
            for beat in st['kick']: tr.put('drm', kick(), t0 + beat * bt, st.get('kickg', 0.7))
        if 'snare' in L:
            for beat in st['snare']: tr.put('drm', snare(soft=st.get('soft', False)), t0 + beat * bt, st.get('snareg', 0.42))
        if 'hat' in L:
            for i, beat in enumerate(st['hat']): tr.put('drm', hat(op=(beat in st.get('ohat', []))), t0 + beat * bt, st.get('hatg', 0.28) * (1.0 if i % 2 == 0 else 0.7))
        if 'tom' in L:
            for beat in st['tom']: tr.put('drm', tom(st.get('tomf', 90)), t0 + beat * bt, st.get('tomg', 0.5))
        if 'shaker' in L:
            for beat in st['shaker']: tr.put('drm', shaker(), t0 + beat * bt, 0.5)
        if 'anvil' in L:
            for beat in st['anvil']: tr.put('wet', anvil(st.get('anvf', 640)), t0 + beat * bt, st.get('anvg', 0.3))
        if 'timp' in L:
            for beat in st['timp']: tr.put('drm', timp(), t0 + beat * bt, st.get('timpg', 0.6))
        if 'brass' in L:
            for beat, d in st['stab']:
                for m in ch: tr.put('wet', brass(m + 12, d * bt), t0 + beat * bt, st.get('brassg', 0.17))
        if 'riser' in L and last: tr.put('wet', riser(tr.bar), t0, 0.35)
        if 'lead' in L:
            for k, (beat, d) in enumerate(st['rhythm']):
                cur = int(np.clip(cur + r.choice([-2, -1, -1, 0, 1, 1, 2]), 3, len(scale) - 4))
                if k == 0:
                    pcs = [c % 12 for c in ch]; cands = [i for i in range(len(scale)) if scale[i] % 12 in pcs]
                    cur = min(cands, key=lambda i: abs(i - cur))
                if k > 0 and r.random() < st.get('rest', 0.15): continue
                tr.put('wet', INST[st.get('lead', 'flute')](scale[cur], d * bt), t0 + beat * bt, st.get('leadg', 0.2))
    return tr

E8 = [i * 0.5 for i in range(8)]
# 1. табір, день — тепле фолк-арпеджіо (ля мінор)
P = [(57, 'm', 45), (53, 'M', 41), (48, 'M', 48), (55, 'M', 43), (57, 'm', 45), (53, 'M', 41), (55, 'M', 43), (52, 'M', 40)]
compose('m_camp_day1', 84, P, 3, dict(key=69, scale='pmin', arp=[0, 1, 2, 3, 2, 1, 2, 1], arpg=0.22, bass=[(0, 0, 1.9), (2, 0, 1.9)], tom=[0, 2.5], shaker=E8,
        rhythm=[(0, 1.4), (1.5, 0.9), (2, 1.9), (3.5, 0.45)], lead='flute', leadg=0.17,
        layers=[{'pad', 'arp'}, {'pad', 'arp', 'lead', 'bass', 'shaker'}, {'pad', 'arp', 'lead', 'bass', 'shaker', 'tom'}]), 11).save('m_camp_day1')
# 2. табір, день — кузня: банджо, ковадло, оом-па бас (соль мажор)
P = [(55, 'M', 43), (50, 'M', 50), (52, 'm', 40), (48, 'M', 48), (55, 'M', 43), (50, 'M', 50), (48, 'M', 48), (50, 'M', 50)]
compose('m_camp_day2', 96, P, 3, dict(key=67, scale='pmaj', arp=[0, 2, 1, 2, 0, 2, 1, 2], arpg=0.2, arpdur=0.9, bass=[(0, 0, 0.9), (1, 7, 0.9), (2, 0, 0.9), (3, 7, 0.9)],
        kick=[0, 2], kickg=0.45, anvil=[1, 3], anvf=700, anvg=0.26, shaker=E8, rhythm=[(0, 1.8), (2, 1.8)], lead='brass', leadg=0.16, rest=0.1,
        layers=[{'arp', 'bass', 'kick'}, {'arp', 'bass', 'kick', 'anvil', 'shaker', 'pad'}, {'arp', 'bass', 'kick', 'anvil', 'shaker', 'pad', 'lead'}]), 21).save('m_camp_day2')

# 3. табір, ніч — темний ембієнт: дрон, повільні струнні, дзвони, серцебиття, вітер
tr = Track(60, 16); N = tr.N
tt = T(N + tr.tail)
tr.put('dry', lp(saw(mf(38), N + tr.tail) * 0.5 + sine(mf(38), N + tr.tail), 220) * (0.75 + 0.25 * np.sin(2 * np.pi * tt / 16)), 0, 0.30)
tr.put('dry', sine(mf(45), N + tr.tail) * (0.5 + 0.5 * np.sin(2 * np.pi * tt / 22 + 1)), 0, 0.10)
tr.put('wet', lp(noise(N + tr.tail), 600) * (0.5 + 0.5 * np.sin(2 * np.pi * tt / 20)), 0, 0.12)
for i, ch in enumerate([[50, 53, 57], [46, 50, 53], [43, 46, 50], [45, 49, 52]] * 2): tr.put('wet', strings(ch, 8.6, a=1.8, r=1.8), i * 8.0, 0.16)
for t0, m in zip([5.5, 13.0, 21.2, 29.0, 38.3, 45.6, 53.1, 60.2], [74, 77, 81, 69, 72, 74, 77, 65]): tr.put('wet', bell(m, 4.0), t0, 0.18)
for k in range(32): tr.put('drm', kick(90, 38, 0.4), k * 2.0, 0.45); tr.put('drm', kick(90, 38, 0.4), k * 2.0 + 0.3, 0.3)
for t0 in (24.0, 56.0): tr.put('drm', timp(45), t0, 0.5)
tr.save('m_camp_night', wet=0.5, rt=3.2)

# 4. бій — важкий, ре мінор
P = [(50, 'm', 38), (50, 'm', 38), (46, 'M', 46), (48, 'M', 48), (50, 'm', 38), (50, 'm', 38), (43, 'm', 43), (45, 'M', 45)]
compose('m_battle1', 132, P, 4, dict(key=62, scale='min', bass=[(i * 0.5, o, 0.45) for i, o in enumerate([0, 0, 12, 0, 0, 0, 7, 5])], drive=0.5, bassg=0.38,
        kick=[0, 1, 2, 2.75, 3], snare=[1, 3], hat=E8, ohat=[3.5], stab=[(0, 0.4), (1.5, 0.35)], rhythm=[(i * 0.5, 0.45) for i in range(8)], lead='synth', leadg=0.15, rest=0.3,
        arp=[0, 1, 2, 3, 2, 1, 2, 1], arpi='synth', arpg=0.1, arpdur=0.5, arpstep=0.5,
        layers=[{'kick', 'snare', 'hat', 'bass', 'strings'}, {'kick', 'snare', 'hat', 'bass', 'strings', 'brass'}, {'kick', 'snare', 'hat', 'bass', 'strings', 'brass', 'lead'},
                {'kick', 'snare', 'hat', 'bass', 'strings', 'brass', 'lead', 'arp', 'riser'}]), 31).save('m_battle1')
# 5. бій — агресивний, мі фрігійський
P = [(52, 'm', 40), (52, 'm', 40), (53, 'M', 41), (52, 'm', 40), (52, 'm', 40), (55, 'M', 43), (53, 'M', 41), (47, 'M', 47)]
compose('m_battle2', 148, P, 4, dict(key=64, scale='phr', bass=[(i * 0.5, o, 0.4) for i, o in enumerate([0, 0, 0, 12, 0, 0, 7, 0])], drive=1.0, bassg=0.36,
        kick=[0, 0.5, 1.5, 2, 2.5, 3.5], snare=[1, 3], hat=[i * 0.25 for i in range(16)], hatg=0.2, tom=[3, 3.25, 3.5, 3.75], tomf=80, tomg=0.4,
        stab=[(0, 0.3), (0.75, 0.3), (2, 0.3)], rhythm=[(i * 0.25, 0.22) for i in range(16)], lead='synth', leadg=0.12, rest=0.35,
        layers=[{'kick', 'snare', 'hat', 'bass', 'pad'}, {'kick', 'snare', 'hat', 'bass', 'pad', 'brass'}, {'kick', 'snare', 'hat', 'bass', 'pad', 'brass', 'lead', 'tom'},
                {'kick', 'snare', 'hat', 'bass', 'pad', 'brass', 'lead', 'tom', 'riser'}]), 41).save('m_battle2')
# 6. фінальна ніч — епічний, до мінор: хор, литаври, мідь
P = [(48, 'm', 36), (56, 'M', 44), (51, 'M', 39), (58, 'M', 46)]
compose('m_final', 104, P, 7, dict(key=60, scale='min', bass=[(0, 0, 3.8)], bassg=0.45, kick=[0, 2], snare=[1, 3], timp=[0], timpg=0.7, tom=[1.5, 3.5], tomf=70, tomg=0.4,
        stab=[(0, 1.2), (2, 1.2)], brassg=0.2, rhythm=[(0, 3.8)], lead='brass', leadg=0.2, rest=0.0,
        arp=[0, 1, 2, 3, 2, 1, 2, 1], arpi='pluck', arpg=0.13, arpdur=0.5, arpstep=0.5,
        layers=[{'choir', 'timp'}, {'choir', 'timp', 'strings'}, {'choir', 'timp', 'strings', 'kick', 'snare'}, {'choir', 'timp', 'strings', 'kick', 'snare', 'bass', 'brass'},
                {'choir', 'timp', 'strings', 'kick', 'snare', 'bass', 'brass', 'lead', 'tom'}, {'choir', 'timp', 'strings', 'kick', 'snare', 'bass', 'brass', 'lead', 'tom', 'arp'},
                {'choir', 'timp', 'strings', 'kick', 'snare', 'bass', 'brass', 'lead', 'tom', 'arp'}]), 51).save('m_final')

# 7-9. дорога: три «радіостанції»
P = [(50, 'm7', 38), (46, 'M7', 46), (53, 'M7', 41), (48, 'M', 48), (50, 'm7', 38), (46, 'M7', 46), (55, 'm7', 43), (45, '7', 45)]
compose('m_drive1', 88, P, 4, dict(key=62, scale='pmin', arp=E8 and [0, 2, 1, 3, 2, 1, 3, 2], arpi='epiano', arpg=0.2, arpdur=1.2, bass=[(0, 0, 1.4), (2.5, 0, 1.2)], bassg=0.36,
        kick=[0, 2], kickg=0.5, snare=[1, 3], soft=True, snareg=0.3, hat=E8, hatg=0.2, rhythm=[(0, 1.9), (2, 1.4), (3.5, 0.45)], lead='flute', leadg=0.17,
        layers=[{'pad', 'arp'}, {'pad', 'arp', 'bass', 'kick', 'hat'}, {'pad', 'arp', 'bass', 'kick', 'hat', 'lead'}, {'pad', 'arp', 'bass', 'kick', 'snare', 'hat', 'lead'}]), 61).save('m_drive1')
P = [(57, 'M', 45), (55, 'M', 43), (50, 'M', 50), (57, 'M', 45)]
compose('m_drive2', 100, P, 8, dict(key=69, scale='mix', strum=[0, 1.5, 2, 3.5], strumg=0.15, bass=[(0, 0, 0.9), (1, 7, 0.9), (2, 0, 0.9), (3, 7, 0.9)], bassg=0.36,
        kick=[0, 2], kickg=0.5, snare=[1, 3], soft=True, snareg=0.35, hat=E8, hatg=0.2, rhythm=[(0, 1.4), (1.5, 0.45), (2, 1.9)], lead='harmo', leadg=0.17, padbr=1100,
        layers=[{'strum', 'bass'}, {'strum', 'bass', 'kick', 'hat'}, {'strum', 'bass', 'kick', 'hat', 'snare'}, {'strum', 'bass', 'kick', 'hat', 'snare', 'lead'},
                {'strum', 'bass', 'kick', 'hat', 'snare', 'pad'}, {'strum', 'bass', 'kick', 'hat', 'snare', 'lead', 'pad'}, {'strum', 'bass', 'kick', 'hat', 'snare', 'lead', 'pad'}, {'strum', 'bass', 'pad'}]), 71).save('m_drive2')
P = [(52, 'm', 40), (48, 'M7', 48), (55, 'M', 43), (50, 'M', 50), (52, 'm', 40), (48, 'M7', 48), (47, 'M', 47), (52, 'm', 40)]
compose('m_drive3', 76, P, 3, dict(key=64, scale='pmin', arp=[0, 1, 2, 3, 2, 1, 2, 1], arpi='piano', arpg=0.22, arpdur=1.8, arpstep=0.5, bass=[(0, 0, 3.8)], bassg=0.3,
        kick=[0], kickg=0.35, rhythm=[(0, 1.9), (2, 1.9)], lead='piano', leadg=0.22, rest=0.1,
        layers=[{'strings', 'arp'}, {'strings', 'arp', 'bass', 'kick', 'lead'}, {'strings', 'arp', 'bass', 'kick', 'lead', 'pad'}]), 81).save('m_drive3')
```

### FILE: tools/mutant_build.py
```python
import sys, math; sys.path.insert(0,'/home/claude/proj/tools')
import numpy as np
from glbkit import *
A='/home/claude/proj/app/src/main/assets/'
SKIN=(0.24,0.12,0.11); MUSC=(0.40,0.06,0.07); BONE=(0.86,0.82,0.68); DARK=(0.07,0.06,0.06); TEETH=(0.92,0.9,0.8); MOUTH=(0.14,0.0,0.01)
RED=(1.0,0.08,0.04); VEIN=(0.8,0.04,0.04)
def tube(node,p0,p1,r0,r1,col,emis=None,n=10):
    p0=np.array(p0,float); p1=np.array(p1,float); a=p1-p0; L=np.linalg.norm(a)
    if L<1e-6: return
    a=a/L; t=np.array([1,0,0]) if abs(a[0])<0.9 else np.array([0,1,0])
    u=np.cross(a,t); u/=np.linalg.norm(u); v=np.cross(a,u)
    V=[];Ns=[];F=[]
    for i in range(n):
        for j in (i,i+1):
            th=2*math.pi*j/n; d=u*math.cos(th)+v*math.sin(th)
            V.append(p0+d*r0); Ns.append(d)
            V.append(p1+d*r1); Ns.append(d)
    for i in range(n):
        b=i*4; F+=[(b,b+1,b+3),(b,b+3,b+2)]
    b=len(V); V.append(p0); Ns.append(-a); V.append(p1); Ns.append(a)
    for i in range(n):
        th0=2*math.pi*i/n; th1=2*math.pi*(i+1)/n
        c0=u*math.cos(th0)+v*math.sin(th0); c1=u*math.cos(th1)+v*math.sin(th1)
        k=len(V); V+= [p0+c0*r0, p0+c1*r0, p1+c0*r1, p1+c1*r1]; Ns+=[-a,-a,a,a]
        F+=[(b,k,k+1),(b+1,k+2,k+3)]
    node._g2(V,Ns,F,col,emis,(0,0,0),(0,0,0))
def ell(node,c,r,col,sc=(1,1,1),emis=None,la=9,lo=14):
    V=[];Ns=[];F=[]
    for i in range(la+1):
        th=math.pi*i/la
        for k in range(lo+1):
            ph=2*math.pi*k/lo; x,y,z=math.sin(th)*math.cos(ph),math.cos(th),math.sin(th)*math.sin(ph)
            V.append((c[0]+r*sc[0]*x,c[1]+r*sc[1]*y,c[2]+r*sc[2]*z))
            nn=np.array([x/sc[0],y/sc[1],z/sc[2]]); Ns.append(nn/np.linalg.norm(nn))
    for i in range(la):
        for k in range(lo):
            a=i*(lo+1)+k; b=a+lo+1; F+=[(a,b,a+1),(a+1,b,b+1)]
    node._g2(V,Ns,F,col,emis,(0,0,0),(0,0,0))
root=N('Mutant'); body=root.node('body'); s1=root.node('spk1'); s2=root.node('spk2'); s3=root.node('spk3')
# --- торс, таз, шия
ell(body,(0,1.5,-0.05),0.5,SKIN,(1.1,0.8,0.9)); ell(body,(0,1.95,0.0),0.55,SKIN,(1.0,1.0,0.85))
ell(body,(0,1.9,0.36),0.3,MUSC,(0.8,1.0,0.35)); ell(body,(0,2.55,0.15),0.85,SKIN,(1.15,0.9,0.95)); ell(body,(0,2.5,0.62),0.45,MUSC,(0.9,1.0,0.4),emis=(0.15,0.0,0.0))
for i in range(5):
    y=2.2+i*0.14
    for s in (-1,1):
        tube(body,(s*0.12,y,0.6),(s*0.55,y+0.05,0.72),0.045,0.04,BONE); tube(body,(s*0.55,y+0.05,0.72),(s*0.85,y-0.1,0.45),0.04,0.025,BONE)
tube(body,(0,2.95,0.25),(0,3.05,0.6),0.3,0.22,SKIN)
# --- голова
ell(body,(0,3.1,0.78),0.38,(0.36,0.26,0.22),(0.95,1.1,1.1)); ell(body,(0,2.85,1.02),0.22,MOUTH,(0.8,0.6,0.9))
tube(body,(0,2.85,0.8),(0,2.6,1.32),0.22,0.12,SKIN)
for i in range(9):
    x=-0.2+i*0.05
    tube(body,(x,2.98,1.02),(x,2.76,1.08),0.018,0.0,TEETH,n=6); tube(body,(x,2.68,1.2),(x,2.9,1.18),0.018,0.0,TEETH,n=6)
for s in (-1,1): ell(body,(s*0.2,3.2,1.12),0.075,RED,emis=(1.0,0.1,0.05))
ell(body,(0,3.36,1.05),0.05,RED,emis=(1.0,0.1,0.05))
# --- руки
for s in (-1,1):
    ell(body,(s*1.0,2.65,0.1),0.45,SKIN); tube(body,(s*1.0,2.6,0.1),(s*1.35,1.85,0.4),0.3,0.22,SKIN); ell(body,(s*1.35,1.85,0.4),0.22,SKIN)
    tube(body,(s*1.35,1.85,0.4),(s*1.45,0.85,0.8),0.24,0.15,MUSC); ell(body,(s*1.45,0.8,0.85),0.17,SKIN,(1,1,1.2))
    for j in range(4):
        xo=(j-1.5)*0.07; tube(body,(s*1.45+xo,0.8,0.92),(s*1.5+xo*1.8,0.22,1.6),0.05,0.004,DARK,n=7)
    tube(body,(s*1.38,0.82,0.95),(s*1.2,0.35,1.5),0.045,0.004,DARK,n=7)
    tube(body,(s*0.55,2.2,0.6),(s*0.75,1.75,1.0),0.11,0.08,SKIN); tube(body,(s*0.75,1.75,1.0),(s*0.7,1.45,1.25),0.08,0.05,SKIN)
    for j in range(3): tube(body,(s*0.7+(j-1)*0.04,1.45,1.25),(s*0.72+(j-1)*0.08,1.15,1.5),0.03,0.003,DARK,n=6)
# --- ноги
for s in (-1,1):
    ell(body,(s*0.5,1.5,0),0.38,SKIN); tube(body,(s*0.5,1.5,0),(s*0.6,0.95,0.4),0.3,0.22,SKIN); ell(body,(s*0.6,0.95,0.4),0.2,SKIN)
    tube(body,(s*0.6,0.95,0.4),(s*0.6,0.28,-0.05),0.2,0.1,MUSC); tube(body,(s*0.6,0.28,-0.05),(s*0.62,0.06,0.45),0.12,0.07,SKIN)
    for j in range(3): tube(body,(s*0.62+(j-1)*0.07,0.06,0.45),(s*0.64+(j-1)*0.1,0.02,0.85),0.04,0.003,DARK,n=6)
# --- вени
for i in range(12):
    a=i*0.52; y=1.6+0.1*i
    tube(body,(0.5*math.sin(a),y,0.55*math.cos(a)+0.1),(0.5*math.sin(a+0.5),y+0.22,0.55*math.cos(a+0.5)+0.1),0.018,0.012,VEIN,emis=(0.8,0.04,0.04),n=5)
# --- шипи: група 1 (хребет), 2 (плечі, коліна, лікті), 3 (роги, леза, щелепа)
for i in range(9):
    y=1.7+i*0.16; z=-0.45-0.02*i; L=0.35+0.03*i
    tube(s1,(0,y,z),(0,y+0.12,z-L),0.07,0.0,BONE,n=8)
for s in (-1,1):
    for k in range(3):
        tube(s2,(s*1.0,2.85,0.1+(k-1)*0.12),(s*(1.15+0.28*k),3.45+0.12*(1-k),0.0+(k-1)*0.25),0.09,0.0,BONE,n=8)
    tube(s2,(s*0.6,0.95,0.55),(s*0.62,1.0,1.15),0.08,0.0,BONE,n=8); tube(s2,(s*1.35,1.85,0.05),(s*1.58,1.9,-0.55),0.09,0.0,BONE,n=8)
    tube(s2,(s*0.5,1.6,-0.35),(s*0.75,1.5,-0.8),0.08,0.0,BONE,n=8)
    tube(s3,(s*0.25,3.4,0.6),(s*0.55,4.05,0.15),0.07,0.0,BONE,n=8); tube(s3,(s*0.3,3.35,0.7),(s*0.8,3.75,0.85),0.06,0.0,BONE,n=8)
    tube(s3,(s*0.2,2.7,1.22),(s*0.42,2.4,1.55),0.05,0.0,BONE,n=8); tube(s3,(s*1.4,1.5,0.7),(s*1.78,0.9,0.4),0.07,0.0,BONE,n=8)
    tube(s3,(s*0.42,3.0,0.55),(s*0.9,3.2,0.1),0.05,0.0,BONE,n=8)
import os
print(write_glb(root,A+'mutant.glb'),os.path.getsize(A+'mutant.glb')//1024,'KB')
# превʼю: спереду і збоку
import preview
w=preview.load('mutant.glb')
preview.render([w],np.array([0,2.0,6.5]),math.pi,0.0,'/home/claude/mut_front.png',W=360,H=520,fov=60)
preview.render([w],np.array([6.5,2.0,0.5]),-math.pi/2,0.0,'/home/claude/mut_side.png',W=360,H=520,fov=60)
```

### FILE: tools/portraits.py
```python
import sys, math; sys.path.insert(0,'/home/claude/proj/tools')
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
import preview
A='/home/claude/proj/app/src/main/assets/'
def render(fn, cx, cy, half, tint, out, bright=1.0):
    tris=preview.load(fn); S=256; img=Image.new('RGB',(S,S),(10,10,16)); d=ImageDraw.Draw(img)
    scale=S/(2*half); polys=[]
    for P,I,col,em in tris:
        for t in I:
            a,b,c=P[t[0]],P[t[1]],P[t[2]]
            if max(a[1],b[1],c[1])<cy-half or min(a[1],b[1],c[1])>cy+half: continue
            n=np.cross(b-a,c-a); nn=np.linalg.norm(n)+1e-9; n=n/nn
            if n[2]<-0.1: continue
            sh=0.35+0.65*max(0,n@np.array([0.3,0.5,0.8])/np.linalg.norm([0.3,0.5,0.8]))
            if fn=='monster.glb': base=np.array([0.62,0.45,0.42])
            else: base=np.array(col)
            rgb=np.clip((base*sh*bright+np.array(em))*np.array(tint),0,1)
            z=(a[2]+b[2]+c[2])/3
            polys.append((z,[(S/2+p[0]*scale,S/2-(p[1]-cy)*scale) for p in (a,b,c)],tuple(int(v*255) for v in rgb)))
    polys.sort(key=lambda x:x[0])
    for z,pts,c in polys: d.polygon(pts,fill=c)
    img=img.filter(ImageFilter.GaussianBlur(0.6)); img.save(out)
render('monster.glb',0,2.12,0.26,(0.45,0.8,1.9),A+'portrait_blue.png',1.5)
render('mutant.glb',0,3.35,0.8,(1,1,1),A+'portrait_mutant.png',1.3)
import os; print(os.path.getsize(A+'portrait_blue.png')//1024,os.path.getsize(A+'portrait_mutant.png')//1024,'KB')
```

### FILE: tools/preview.py
```python
import json,struct,numpy as np,math,sys
from PIL import Image,ImageDraw
A='/home/claude/proj/app/src/main/assets/'
def load(fn):
    d=open(A+fn,'rb').read(); l=struct.unpack('<I',d[12:16])[0]; j=json.loads(d[20:20+l]); B=d[20+l+8:]
    def acc(i):
        a=j['accessors'][i]; bv=j['bufferViews'][a['bufferView']]
        nc={'SCALAR':1,'VEC2':2,'VEC3':3}[a['type']]; ct={5126:np.float32,5125:np.uint32}[a['componentType']]
        return np.frombuffer(B,dtype=ct,count=a['count']*nc,offset=bv['byteOffset']+a.get('byteOffset',0)).reshape(-1,nc) if nc>1 else np.frombuffer(B,dtype=ct,count=a['count'],offset=bv['byteOffset']+a.get('byteOffset',0))
    tris=[]
    def walk(i,T):
        n=j['nodes'][i]; t=np.array(n.get('translation',[0,0,0])); T=T+t
        if 'mesh' in n:
            for p in j['meshes'][n['mesh']]['primitives']:
                P=acc(p['attributes']['POSITION'])+T; I=acc(p['indices']).reshape(-1,3)
                m=j['materials'][p['material']]; col=np.array(m['pbrMetallicRoughness'].get('baseColorFactor',[.5,.5,.5,1])[:3]); em=np.array(m.get('emissiveFactor',[0,0,0]))
                tris.append((P,I,col,em))
        for c in n.get('children',[]): walk(c,T)
    walk(j['scenes'][0]['nodes'][0],np.zeros(3)); return tris
def render(models,eye,yaw,pitch,out,W=360,H=640,fov=72):
    img=Image.new('RGB',(W,H),(4,6,14)); d=ImageDraw.Draw(img)
    f=np.array([math.cos(pitch)*math.sin(yaw),math.sin(pitch),math.cos(pitch)*math.cos(yaw)]); r=np.array([-math.cos(yaw),0,math.sin(yaw)]); u=np.cross(r,f)*-1
    u=np.cross(f,r)
    # right = f x up -> use r given; up = r x f
    u=np.cross(r,f)
    focal=(H/2)/math.tan(math.radians(fov/2)); polys=[]
    for tris in models:
        for P,I,col,em in tris:
            Q=P-eye; cx=Q@r; cy=Q@u; cz=Q@f
            tri=I
            for t in tri:
                z=cz[t]
                if (z<0.1).any(): continue
                xs=W/2+cx[t]/z*focal; ys=H/2-cy[t]/z*focal
                if xs.max()<0 or xs.min()>W or ys.max()<0 or ys.min()>H: continue
                a,b,c=P[t]; n=np.cross(b-a,c-a); nn=np.linalg.norm(n)+1e-9; n=n/nn
                dist=np.linalg.norm(((a+b+c)/3)-eye)
                L=0.25+0.5*abs(n@(-f))*(1/(1+0.05*dist*dist))+0.0
                lamp=max(0,1.2/(1+0.12*np.sum((((a+b+c)/3)-np.array([0,2.1,3]))**2)))
                c3=np.clip(col**(0.7)*(0.25+lamp*0.9)*(0.5+0.5*abs(n@(-f)))+em,0,1)
                polys.append((z.mean(),list(zip(xs,ys)),tuple(int(v*255) for v in c3)))
    polys.sort(key=lambda x:-x[0])
    for z,pts,c in polys: d.polygon(pts,fill=c)
    img.save(out)
```

### FILE: tools/stage23_build.py
```python
import sys, math, random; sys.path.insert(0,'/home/claude/proj/tools')
from glbkit import *
A='/home/claude/proj/app/src/main/assets/'
K='/home/claude/proj/app/src/main/java/com/bohdan/horror/'
random.seed(21)
# ======================= CHASE (вулиця праворуч + лабораторія зовні) =======================
c=N('Chase')
asph=(0.10,0.10,0.11); side=(0.45,0.45,0.47)
c.box((222,0.2,60),(153,-0.1,-14),asph); c.box((222,0.22,5),(153,-0.09,-1.7),side); c.box((222,0.22,4),(153,-0.09,-16),side)
for x in range(48,262,6): c.box((2.5,0.01,0.15),(x,0.02,-9),(0.7,0.7,0.7))
for k in range(4,19):
    x=14*k
    c.cyl(0.07,3.6,(x,1.8,-2.4),(0.12,0.12,0.14)); c.box((0.9,0.07,0.07),(x,3.6,-2.2),(0.12,0.12,0.14)); c.sph(0.18,(x,3.5,-1.9),(1,0.9,0.6),emis=(1.0,0.85,0.5))
for x in range(44,232,16):                      # будинки зліва від дороги (z>0)
    h=random.choice([8,11,14]); c.box((15,h,9),(x+8,h/2,5),(0.30,0.26,0.23))
    for fl in range(int(h//3)):
        for kk in range(4):
            lit=random.random()<0.3
            c.box((1.0,1.3,0.06),(x+2.5+kk*3.4,1.6+3*fl,0.53),(0.9,0.65,0.3) if lit else (0.05,0.07,0.1),emis=(0.7,0.5,0.2) if lit else None)
for x0 in range(44,260,16):                     # далекі будинки
    h=random.choice([9,12,15]); c.box((15,h,10),(x0+8,h/2,-26),(0.09,0.08,0.1))
    for fl in range(int(h//3)):
        for kk in range(4):
            if random.random()<0.3: c.box((1,1.3,0.05),(x0+2.5+kk*3.4,1.6+3*fl,-20.95),(0.9,0.65,0.3),emis=(0.7,0.5,0.2))
ORANGE=(0.9,0.4,0.05); WHITE=(0.9,0.9,0.9)
def fence(root,x):
    root.box((0.15,0.5,16.6),(x,0.75,-8.7),ORANGE)
    for i in range(8): root.box((0.16,0.5,1.0),(x,0.75,-16.2+i*2.2),WHITE)
    for i in range(5): root.box((0.2,1.0,0.2),(x,0.5,-16.8+i*4.1),(0.2,0.2,0.2))
    root.sph(0.14,(x,1.15,-16.5),(1,0.5,0.1),emis=(1,0.4,0.05)); root.sph(0.14,(x,1.15,-0.7),(1,0.5,0.1),emis=(1,0.4,0.05))
FENCES=[70,115,170,215]
fence(c,-31)
for x in FENCES: fence(c,x)
SOL=[]
def crates(x0,x1,z0,z1,h=1.3):
    c.box((x1-x0,h,z1-z0),((x0+x1)/2,h/2,(z0+z1)/2),(0.35,0.22,0.1)); c.box(((x1-x0)*0.7,h*0.8,(z1-z0)*0.7),((x0+x1)/2,h+h*0.4,(z0+z1)/2),(0.40,0.26,0.12))
    SOL.append((x0,z0,x1,z1))
crates(84,88,-12.5,-5.5); crates(186,190,-13,-6)
c.box((4,1.4,4.1),(128,0.7,-2.45),(0.12,0.3,0.15)); c.box((4.2,0.2,4.3),(128,1.5,-2.45),(0.1,0.22,0.12)); SOL.append((126,-4.5,130,-0.4))
c.box((4,1.4,4.1),(202,0.7,-2.45),(0.12,0.3,0.15)); c.box((4.2,0.2,4.3),(202,1.5,-2.45),(0.1,0.22,0.12)); SOL.append((200,-4.5,204,-0.4))
c.box((4.5,0.8,2.2),(146.2,0.7,-9.4),(0.15,0.2,0.3)); c.box((2.4,0.7,2.0),(146.0,1.45,-9.4),(0.08,0.1,0.14))
for sx in (-1.4,1.4):
    for sz in (-0.95,0.95): c.cyl(0.35,0.25,(146.2+sx,0.35,-9.4+sz),(0.03,0.03,0.03),rot=(90,0,0))
SOL.append((144,-10.5,148.5,-8.3))
c.box((30,8,16),(247,4,-9),(0.22,0.22,0.24)); SOL.append((232,-17,262,-1))
c.box((0.3,3.0,3.2),(231.9,1.5,-8),(0.02,0.02,0.03)); c.box((0.25,0.3,5.0),(231.8,3.3,-8),(0.5,0.05,0.05),emis=(0.9,0.05,0.05))
c.box((0.3,3.2,0.3),(231.9,1.6,-9.8),(0.35,0.35,0.38)); c.box((0.3,3.2,0.3),(231.9,1.6,-6.2),(0.35,0.35,0.38))
write_glb(c,A+'chase.glb')
LANES=[(78,94,-3),(120,136,-9),(140,153,-4),(180,196,-3),(196,212,-9)]
kt='package com.bohdan.horror\n\nobject ChaseData {\n    const val LAB_DOOR_X = 232f\n    val fences = floatArrayOf(%s)\n    val solids = arrayOf(\n%s\n    )\n    val lanes = arrayOf(\n%s\n    )\n}\n'%(', '.join('%df'%f for f in FENCES),',\n'.join('        floatArrayOf(%.1ff, %.1ff, %.1ff, %.1ff)'%s for s in SOL),',\n'.join('        floatArrayOf(%.1ff, %.1ff, %.1ff)'%l for l in LANES))
open(K+'ChaseData.kt','w').write(kt)

# ======================= LAB =======================
CELL=3.0; H=3.2; GW=GH=15
floor=set()
def hl(r,c0,c1):
    for cc in range(min(c0,c1),max(c0,c1)+1): floor.add((cc,r))
def vl(cc,r0,r1):
    for r in range(min(r0,r1),max(r0,r1)+1): floor.add((cc,r))
vl(1,11,13); hl(11,1,12); vl(12,8,11); hl(8,2,12); vl(2,3,8); hl(3,2,7)
for cc in range(8,14):
    for r in range(1,6): floor.add((cc,r))
walls=set()
for (cc,r) in floor:
    for dx in (-1,0,1):
        for dy in (-1,0,1):
            n=(cc+dx,r+dy)
            if n not in floor and 0<=n[0]<GW and 0<=n[1]<GH: walls.add(n)
lab=N('Lab')
def runs(cells):
    out=[]
    for r in range(GH):
        cc=0
        while cc<GW:
            if (cc,r) in cells:
                c0=cc
                while cc<GW and (cc,r) in cells: cc+=1
                out.append((c0,cc,r))
            else: cc+=1
    return out
for c0,c1,r in runs(floor):
    lab.box(((c1-c0)*CELL,0.2,CELL),((c0+c1)/2*CELL,-0.1,(r+0.5)*CELL),(0.17,0.18,0.17))
    lab.box(((c1-c0)*CELL,0.2,CELL),((c0+c1)/2*CELL,H+0.1,(r+0.5)*CELL),(0.2,0.2,0.2))
LS=[]
for c0,c1,r in runs(walls):
    lab.box(((c1-c0)*CELL,H+0.4,CELL),((c0+c1)/2*CELL,H/2-0.1+0.2,(r+0.5)*CELL),(0.29,0.33,0.29))
    LS.append((c0*CELL,r*CELL,c1*CELL,(r+1)*CELL))
route_cells=[(1,13),(1,11),(12,11),(12,8),(2,8),(2,3),(8,3),(12,3)]
route=[((a+0.5)*CELL,(b+0.5)*CELL) for a,b in route_cells]
lamps=[]
for i in range(1,len(route)):
    a=route[i-1]; b=route[i]; n=max(1,int(math.hypot(b[0]-a[0],b[1]-a[1])//6))
    lab.box((0.15,0.15,abs(b[1]-a[1])+0.3) if abs(b[0]-a[0])<0.1 else (abs(b[0]-a[0])+0.3,0.15,0.15),((a[0]+b[0])/2,3.0,(a[1]+b[1])/2),(0.4,0.4,0.42))
    for k in range(n):
        t=(k+0.5)/n; lamps.append((a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t))
for (hx,hz) in [(28.5,7.5),(28.5,13.5),(34.5,7.5),(34.5,13.5),(40.5,7.5),(40.5,13.5),(31.5,10.5)]: lamps.append((hx,hz))
for lx,lz in lamps: lab.box((0.6,0.08,0.3),(lx,H-0.04,lz),(1.0,0.95,0.8),emis=(0.9,0.85,0.7))
CA=(31.5,7.5); CB=(31.5,13.5)
for nm,(cx_,cz_) in (('coilA',CA),('coilB',CB)):
    n_=lab.node(nm,(cx_,0,cz_))
    n_.box((1.3,0.4,1.3),(0,0.2,0),(0.15,0.15,0.17)); n_.cyl(0.32,2.2,(0,1.5,0),(0.5,0.5,0.55)); n_.cyl(0.44,1.5,(0,1.3,0),(0.55,0.32,0.15),n=18)
    n_.sph(0.6,(0,2.75,0),(0.5,0.7,1.0),emis=(0.3,0.5,1.0),sy=0.65)
BTN=(36.5,17.8)
lab.box((0.6,0.8,0.12),(BTN[0],1.3,17.93),(0.08,0.08,0.09)); lab.cyl(0.13,0.1,(BTN[0],1.3,17.82),(0.9,0.05,0.05),emis=(0.9,0.05,0.05),rot=(90,0,0))
lab.box((1.7,0.8,0.8),(27,0.4,4.0),(0.30,0.22,0.12)); lab.box((1.8,0.06,0.9),(27,0.83,4.0),(0.35,0.35,0.37))
for (bx_,bz_,w_) in [(40,4.5,1.2),(40,6,0.9),(25.6,16.5,1.2),(26,15.4,0.8),(33,16.8,1.4)]: lab.box((w_,w_,w_),(bx_,w_/2,bz_),(0.35,0.25,0.12))
cv=lab.node('cave')
import random as _r
_r.seed(5)
for i in range(16): cv.box((_r.uniform(0.8,1.6),_r.uniform(1.0,3.2),_r.uniform(0.8,1.6)),(_r.uniform(18.4,20.6),_r.uniform(0.5,2.6),_r.uniform(9.4,11.6)),(0.3,0.3,0.28))
cv.box((3.0,3.2,3.0),(19.5,1.6,10.5),(0.26,0.26,0.25))
write_glb(lab,A+'lab.glb')
spawn=route[0]
kt='package com.bohdan.horror\n\nobject LabData {\n    const val SPAWN_X = %.2ff\n    const val SPAWN_Z = %.2ff\n    const val COIL_AX = %.2ff\n    const val COIL_AZ = %.2ff\n    const val COIL_BX = %.2ff\n    const val COIL_BZ = %.2ff\n    const val STOP_X = 31.5f\n    const val BTN_X = %.2ff\n    const val BTN_Z = %.2ff\n    const val SYR_X = 27f\n    const val SYR_Z = 4.0f\n    val route = arrayOf(\n%s\n    )\n    val lamps = arrayOf(\n%s\n    )\n    val solids = arrayOf(\n%s\n    )\n}\n'%(spawn[0],spawn[1]+0.0,CA[0],CA[1],CB[0],CB[1],BTN[0],BTN[1],',\n'.join('        floatArrayOf(%.2ff, %.2ff)'%p for p in route),',\n'.join('        floatArrayOf(%.2ff, %.2ff)'%p for p in lamps),',\n'.join('        floatArrayOf(%.1ff, %.1ff, %.1ff, %.1ff)'%s for s in LS))
open(K+'LabData.kt','w').write(kt)

# ======================= дрібні моделі =======================
sy=N('Syringe')       # см -> м, вздовж +Z
def sb(w,h,d,x,y,z,col,em=None,rot=(0,0,0)): sy.box((w/100,h/100,d/100),(x/100,y/100,z/100),col,em)
sy.cyl(0.011,0.10,(0,0,0.0),(0.6,0.75,1.0),emis=(0.1,0.25,0.6),rot=(90,0,0))
sy.cyl(0.0085,0.075,(0,0,0.012),(0.1,0.45,1.0),emis=(0.1,0.4,1.0),rot=(90,0,0))
sy.cyl(0.004,0.07,(0,0,-0.07),(0.9,0.9,0.9),rot=(90,0,0)); sb(2.4,2.4,0.4,0,0,-10.6,(0.9,0.9,0.9)); sb(3.2,0.5,0.8,0,0,5.2,(0.9,0.9,0.9)); sb(0.5,3.2,0.8,0,0,5.2,(0.9,0.9,0.9))
sy.cyl(0.0035,0.012,(0,0,0.056),(0.7,0.7,0.75),rot=(90,0,0)); sy.cyl(0.0012,0.04,(0,0,0.082),(0.8,0.8,0.85),rot=(90,0,0))
write_glb(sy,A+'syringe.glb')
bo=N('Bolt'); bo.box((0.05,0.05,1.0),(0,0,0.5),(0.7,0.85,1.0),emis=(0.7,0.9,1.0)); write_glb(bo,A+'bolt.glb')
gi=N('Gib'); gi.box((0.3,0.2,0.25),(0,0,0),(1,1,1)); gi.box((0.12,0.12,0.3),(0.1,0.08,0.05),(0.85,0.85,0.85)); write_glb(gi,A+'gibs.glb')
import os
for f in ('chase','lab','syringe','bolt','gibs'): print(f, os.path.getsize(A+f+'.glb')//1024,'KB')
print(len(floor),'floor cells', len(LS),'wall runs', len(lamps),'lamps', len(SOL),'chase solids')
```

### FILE: tools/stage910_build.py
```python
import sys, math, random; sys.path.insert(0,'/home/claude/proj/tools')
from glbkit import *
from PIL import Image, ImageDraw
A='/home/claude/proj/app/src/main/assets/'
random.seed(9)
CONC=(0.42,0.42,0.40); WALL=(0.60,0.56,0.46); GREEN=(0.12,0.24,0.17); METAL=(0.08,0.08,0.09); DOOR=(0.30,0.17,0.09)
# ================= tower.glb: один поверх під'їзду (3 м), складається вежею =================
t=N('Tower')
rise=1.5/9; run=3.0/9
t.box((3.0,0.2,1.5),(0,-0.1,0.75),CONC); t.box((3.0,0.2,1.1),(0,1.4,5.05),CONC)
for i in range(9):
    t.box((1.4,0.2,run),(-0.8,(i+1)*rise-0.1,1.5+(i+0.5)*run),CONC)
    t.box((1.4,0.2,run),(0.8,1.5+(i+1)*rise-0.1,4.5-(i+0.5)*run),CONC)
for i in range(0,9,2):
    t.box((0.04,0.9,0.04),(-0.12,(i+1)*rise+0.45,1.5+(i+0.5)*run),METAL); t.box((0.05,0.05,run*2),(-0.12,(i+1)*rise+0.9,1.5+(i+0.5)*run),METAL)
    t.box((0.04,0.9,0.04),(0.12,1.5+(i+1)*rise+0.45,4.5-(i+0.5)*run),METAL); t.box((0.05,0.05,run*2),(0.12,1.5+(i+1)*rise+0.9,4.5-(i+0.5)*run),METAL)
t.box((0.2,3.0,5.9),(-1.7,1.5,2.75),WALL); t.box((0.2,3.0,5.9),(1.7,1.5,2.75),WALL); t.box((3.6,3.0,0.2),(0,1.5,5.7),WALL)
for (x0,x1) in ((-1.8,-1.6),(-0.8,-0.4),(0.4,0.8),(1.6,1.8)): t.box((x1-x0,2.1,0.3),((x0+x1)/2,1.05,-0.15),WALL)
t.box((3.6,0.9,0.3),(0,2.55,-0.15),WALL)
for i,x in enumerate((-1.2,0.0,1.2)):
    d=t.node('door%d'%i); d.box((0.8,2.1,0.07),(x,1.05,-0.12),DOOR); d.box((0.12,0.08,0.02),(x,1.75,-0.17),(0.75,0.65,0.2)); d.box((0.05,0.05,0.1),(x+0.28,1.0,-0.2),(0.75,0.65,0.2))
for k in range(2):
    y0=1.5*k
    t.box((0.02,1.2,5.6),(-1.59,y0+0.6,2.8),GREEN); t.box((0.02,1.2,5.6),(1.59,y0+0.6,2.8),GREEN); t.box((3.2,1.2,0.02),(0,y0+0.6,5.59),GREEN)
t.box((0.45,0.08,0.45),(0,2.74,0.8),(1,0.85,0.55),emis=(1.0,0.85,0.55))
t.box((0.1,0.25,0.15),(-1.55,2.2,3.0),(1,0.85,0.55),emis=(0.9,0.75,0.45)); t.box((0.1,0.25,0.15),(1.55,2.2,3.0),(1,0.85,0.55),emis=(0.9,0.75,0.45))
write_glb(t,A+'tower.glb')
# ================= buttons.glb: кімната з 10 кнопками =================
b=N('Buttons')
b.box((12,0.2,8),(6,-0.1,4),(0.18,0.18,0.20)); b.box((12,0.2,8),(6,4.1,4),(0.22,0.22,0.24)); b.box((12,4.4,0.3),(6,2,8.15),(0.30,0.30,0.34)); b.box((12,4.4,0.3),(6,2,-0.15),(0.30,0.30,0.34))
for nm,x in (('wallL',-0.25),('wallR',12.25)):
    w=b.node(nm); w.box((0.5,4.4,8),(x,2,4),(0.35,0.12,0.12))
    for i in range(6): w.box((0.52,0.4,0.9),(x,0.5+i*0.7,4),(0.9,0.75,0.1),emis=(0.3,0.25,0.0))
b.box((3.2,2.0,0.1),(6,1.6,7.95),(0.08,0.08,0.10))
for i in range(10):
    x=4.8+(i%5)*0.6; y=1.2+(i//5)*0.7
    b.box((0.36,0.36,0.08),(x,y,7.93),(0.14,0.14,0.16))
    n=b.node('b%d'%i); n.box((0.3,0.3,0.1),(x,y,7.9),(0.9,0.1,0.1),emis=(0.8,0.05,0.05))
write_glb(b,A+'buttons.glb')
# ================= roof.glb =================
r=N('Roof')
r.box((24,0.5,24),(12,-0.25,12),(0.36,0.36,0.37))
for (cx,w) in ((5,10),(19,10)): r.box((w,1.0,0.4),(cx,0.5,24.2),(0.45,0.45,0.46))
r.box((0.4,1.0,24),(-0.2,0.5,12),(0.45,0.45,0.46)); r.box((0.4,1.0,24),(24.2,0.5,12),(0.45,0.45,0.46))
r.box((4,3.2,3),(12,1.6,1.5),(0.32,0.30,0.28)); r.box((1.0,2.1,0.1),(12,1.05,3.05),(0.03,0.03,0.04))
for (ax,az) in ((4,8),(20,10),(6,16)): r.box((2.2,1.0,1.4),(ax,0.5,az),(0.5,0.5,0.52)); r.cyl(0.4,0.1,(ax,1.05,az),(0.2,0.2,0.22))
for (mx_,mz_) in ((3,3),(21,3)):
    r.cyl(0.08,8,(mx_,4,mz_),(0.2,0.2,0.22)); r.sph(0.16,(mx_,8.1,mz_),(1,0.1,0.1),emis=(1,0.1,0.1))
write_glb(r,A+'roof.glb')
# ================= highrise.glb: фасад 100-поверхівки =================
h=N('Highrise')
h.box((22,310,0.4),(0,155,-0.2),(0.30,0.27,0.25))
for yy in range(3,306,6):
    for xx in range(-9,10,3):
        lit=random.random()<0.25
        h.box((1.2,1.6,0.06),(xx,yy,-0.45),(0.85,0.62,0.3) if lit else (0.05,0.07,0.1),emis=(0.7,0.5,0.2) if lit else None)
write_glb(h,A+'highrise.glb')
# ================= human.glb і sofa.glb =================
hu=N('Human')
SK=(0.80,0.60,0.50); CL=(0.25,0.32,0.48)
for s in (-1,1): hu.box((0.18,0.85,0.2),(s*0.12,0.43,0),(0.15,0.15,0.2)); hu.box((0.12,0.6,0.12),(s*0.33,1.2,0),CL)
hu.box((0.5,0.65,0.28),(0,1.2,0),CL); hu.sph(0.13,(0,1.72,0),SK,sy=1.15); hu.box((0.3,0.08,0.3),(0,1.82,0),(0.12,0.1,0.08))
sh=hu.node('shovel',(0.36,1.1,0.1)); sh.box((0.04,1.5,0.04),(0,0.2,0),(0.45,0.32,0.18)); sh.box((0.25,0.32,0.03),(0,-0.7,0),(0.6,0.6,0.62))
rf=hu.node('rifle',(0.30,1.25,0.15)); rf.box((0.05,0.06,0.95),(0,0,0.35),(0.12,0.12,0.13)); rf.box((0.07,0.13,0.34),(0,-0.04,-0.22),(0.38,0.24,0.12)); rf.box((0.04,0.05,0.25),(0,0.07,0.2),(0.1,0.1,0.11))
write_glb(hu,A+'human.glb')
so=N('Sofa')
so.box((2.0,0.45,0.9),(0,0.225,0),(0.5,0.12,0.12)); so.box((2.0,0.6,0.22),(0,0.7,-0.34),(0.45,0.1,0.1))
for s in (-1,1): so.box((0.2,0.6,0.9),(s*0.9,0.45,0),(0.42,0.1,0.1)); so.box((0.85,0.15,0.65),(s*0.45,0.53,0.08),(0.62,0.2,0.2))
write_glb(so,A+'sofa.glb')
im=Image.new('RGB',(256,256),(30,40,60)); d=ImageDraw.Draw(im)
d.ellipse((20,170,236,340),fill=(60,80,120)); d.ellipse((80,50,176,170),fill=(205,155,125)); d.pieslice((70,30,186,120),180,360,fill=(40,30,25)); d.ellipse((105,95,115,105),fill=(30,30,30)); d.ellipse((140,95,150,105),fill=(30,30,30)); d.arc((105,120,150,150),20,160,fill=(120,60,60),width=4)
im.save(A+'portrait_person.png')
import os; print([(f,os.path.getsize(A+f)//1024) for f in ('tower.glb','buttons.glb','roof.glb','highrise.glb','human.glb','sofa.glb')])
```

### FILE: tools/stairs_build.py
```python
import sys; sys.path.insert(0,'/home/claude/proj/tools')
from glbkit import *
from stairs_spec import stairs_items
COL={'conc':(0.42,0.42,0.40),'wall':(0.60,0.56,0.46),'green':(0.12,0.24,0.17),'metal':(0.08,0.08,0.09),'door':(0.30,0.17,0.09),
     'plate':(0.75,0.65,0.2),'lamp':(1,0.85,0.55),'win':(0.10,0.18,0.32),'blood':(0.28,0.01,0.01)}
EM={'lamp':(1.0,0.85,0.55),'win':(0.08,0.14,0.26),'blood':(0.06,0.0,0.0)}
root=N('Stairs'); nodes={}
items=stairs_items()
for key,w,h,d,cx,cy,cz,node in items:
    tgt=root
    if node:
        if node not in nodes: nodes[node]=root.node(node)
        tgt=nodes[node]
    tgt.box((w,h,d),(cx,cy,cz),COL[key],EM.get(key))
print(len(items),'items',write_glb(root,'/home/claude/proj/app/src/main/assets/stairs.glb'))
import os;print(os.path.getsize('/home/claude/proj/app/src/main/assets/stairs.glb')//1024,'KB')
```

### FILE: tools/stairs_spec.py
```python
# Спільний опис під'їзду (метри, Y угору). Той самий код вставляється і в SketchUp.
def stairs_items():
    it = []
    def B(key, w, h, d, cx, cy, cz, node=None):
        it.append((key, w, h, d, cx, cy, cz, node))
    B('conc', 3.6, 0.2, 5.9, 0, -0.1, 2.75)
    for f in range(4):
        B('conc', 3.0, 0.2, 1.5, 0, 3 * f - 0.1, 0.75)
    for f in range(3):
        B('conc', 3.0, 0.2, 1.1, 0, 3 * f + 1.4, 5.05)
    rise = 1.5 / 9.0
    run = 3.0 / 9.0
    for f in range(3):
        for i in range(9):
            t1 = 3 * f + (i + 1) * rise
            t2 = 3 * f + 1.5 + (i + 1) * rise
            B('conc', 1.4, 0.2, run, -0.8, t1 - 0.1, 1.5 + (i + 0.5) * run)
            B('conc', 1.4, 0.2, run, 0.8, t2 - 0.1, 4.5 - (i + 0.5) * run)
        for i in range(0, 9, 2):
            t1 = 3 * f + (i + 1) * rise
            t2 = 3 * f + 1.5 + (i + 1) * rise
            B('metal', 0.04, 0.9, 0.04, -0.12, t1 + 0.45, 1.5 + (i + 0.5) * run)
            B('metal', 0.05, 0.05, run * 2, -0.12, t1 + 0.9, 1.5 + (i + 0.5) * run)
            B('metal', 0.04, 0.9, 0.04, 0.12, t2 + 0.45, 4.5 - (i + 0.5) * run)
            B('metal', 0.05, 0.05, run * 2, 0.12, t2 + 0.9, 4.5 - (i + 0.5) * run)
    B('wall', 0.2, 12.4, 5.9, -1.7, 5.9, 2.75)
    B('wall', 0.2, 12.4, 5.9, 1.7, 5.9, 2.75)
    B('wall', 3.6, 12.4, 0.2, 0, 5.9, 5.7)
    for f in range(4):
        if f == 0:
            gaps = [(-1.15, 0.6), (0.0, 1.1), (1.15, 0.6)]
        else:
            gaps = [(-0.95, 0.9), (0.95, 0.9)]
        start = -1.8
        for g in gaps:
            left = g[0] - g[1] / 2
            if left > start:
                B('wall', left - start, 2.1, 0.3, (start + left) / 2, 3 * f + 1.05, -0.15)
            start = g[0] + g[1] / 2
        B('wall', 1.8 - start, 2.1, 0.3, (start + 1.8) / 2, 3 * f + 1.05, -0.15)
        B('wall', 3.6, 0.9, 0.3, 0, 3 * f + 2.55, -0.15)
        if f == 0:
            B('door', 1.0, 2.1, 0.07, 0, 1.05, -0.12)
            B('plate', 0.05, 0.05, 0.1, 0.38, 1.0, -0.2)
            B('door', 0.6, 2.1, 0.07, -1.15, 1.05, -0.12, 'ndoorC')
            B('door', 0.07, 2.1, 0.6, -1.45, 1.05, 0.2, 'ndoorO')
            B('door', 0.6, 2.1, 0.07, 1.15, 1.05, -0.12)
            B('plate', 0.14, 0.09, 0.02, -1.15, 1.75, -0.17)
            B('plate', 0.14, 0.09, 0.02, 1.15, 1.75, -0.17)
        else:
            for g in gaps:
                B('door', 0.9, 2.1, 0.07, g[0], 3 * f + 1.05, -0.12)
                B('plate', 0.05, 0.05, 0.1, g[0] + 0.32, 3 * f + 1.0, -0.2)
                B('plate', 0.14, 0.09, 0.02, g[0], 3 * f + 1.75, -0.17)
    B('conc', 3.6, 0.2, 5.9, 0, 12.1, 2.75)
    for k in range(8):
        y0 = 1.5 * k
        B('green', 0.02, 1.2, 5.6, -1.59, y0 + 0.6, 2.8)
        B('green', 0.02, 1.2, 5.6, 1.59, y0 + 0.6, 2.8)
        B('green', 3.2, 1.2, 0.02, 0, y0 + 0.6, 5.59)
    for f in range(3):
        B('lamp', 0.45, 0.08, 0.45, 0, 3 * f + 2.74, 0.8)
    B('lamp', 0.45, 0.08, 0.45, 0, 11.96, 0.8)
    for f in range(2):
        B('lamp', 0.45, 0.08, 0.45, 0, 3 * f + 4.22, 5.0)
    for f in range(3):
        B('win', 1.0, 1.2, 0.05, 0, 3 * f + 3.0, 5.56)
        B('metal', 1.12, 0.06, 0.08, 0, 3 * f + 2.4, 5.55)
    for i in range(4):
        B('metal', 0.2, 0.25, 0.22, 1.5, 1.4, 0.45 + i * 0.28)
    puddles = [(0.4, 0.12, 0.2), (0.7, 0.3, 0.28), (1.0, 0.55, 0.4), (1.3, 0.85, 0.55)]
    for i in range(4):
        p = puddles[i]
        B('blood', p[0], 0.012, p[1], 0.95, 6.006, p[2], 'blood' + str(i + 1))
    return it
```

### FILE: tools/taser_spec.py
```python
# Електрошокер (сантиметри, Y угору, дулом уздовж +Z). Той самий код іде і в SketchUp.
def taser_items():
    it = []
    def B(key, w, h, d, cx, cy, cz):
        it.append((key, w, h, d, cx, cy, cz))
    B('body', 4.2, 4.6, 11.5, 0, 1.5, 0)
    B('body2', 3.4, 0.6, 9.5, 0, 4.1, 0.3)
    B('grip', 3.6, 9.5, 3.0, 0, -4.5, -3.2)
    for i in range(5):
        B('rubber', 3.8, 0.5, 3.2, 0, -2.0 - i * 1.5, -3.2)
    B('metal', 3.8, 0.8, 3.4, 0, -9.6, -3.2)
    B('body', 3.8, 3.8, 3.5, 0, 2.5, 7.4)
    B('metal', 0.9, 0.9, 2.5, 1.2, 2.8, 9.8)
    B('metal', 0.9, 0.9, 2.5, -1.2, 2.8, 9.8)
    B('metal', 0.5, 0.5, 1.5, 1.2, 2.8, 11.4)
    B('metal', 0.5, 0.5, 1.5, -1.2, 2.8, 11.4)
    B('spark', 2.4, 0.25, 0.25, 0, 2.8, 11.3)
    B('spark', 0.25, 1.2, 0.25, 0.4, 2.8, 11.3)
    B('spark', 0.25, 1.0, 0.25, -0.5, 2.8, 11.3)
    B('rubber', 1.0, 2.0, 0.8, 0, -0.8, 2.0)
    B('body', 0.6, 0.5, 3.0, 0, -2.2, 2.8)
    B('body', 0.6, 2.2, 0.5, 0, -1.2, 4.2)
    B('red', 1.2, 0.5, 2.0, 0, 4.6, -3.0)
    B('led', 0.2, 0.8, 6.0, 2.15, 2.0, 0.5)
    B('led', 0.2, 0.8, 6.0, -2.15, 2.0, 0.5)
    B('yellow', 4.3, 0.8, 2.0, 0, 3.2, 4.5)
    B('yellow', 4.3, 0.8, 2.0, 0, -0.1, 4.5)
    B('rubber', 0.5, 0.5, 5.0, 0, -9.6, -6.5)
    B('metal', 3.9, 0.3, 0.6, 0, 1.5, 5.9)
    return it
```

### FILE: tools/tiles_build.py
```python
import sys, math, random; sys.path.insert(0, '/home/claude/proj/tools')
from glbkit import *
A = '/home/claude/proj/app/src/main/assets/'
# Плитки дороги для поїздки (довжина 12.6 м, центр у (0,0,0), вперед +Z). Назви вузлів: A0-A2 ліс, B0-B1 поле,
# C0-C1 будинки, D міст, E тунель, F0-F1 ґрунтівка, yl жовта лінія, gate ворота табору.
LEN = 12.6
GRASS = (0.17, 0.27, 0.12); FIELD = (0.36, 0.40, 0.18); DIRT = (0.36, 0.28, 0.18); ASPH = (0.13, 0.13, 0.14)
BARK = (0.30, 0.20, 0.10); CONC = (0.42, 0.42, 0.40); GRAV = (0.45, 0.43, 0.38)
root = N('Tiles')

def ground(n, col): n.box((400, 0.4, LEN), (0, -0.2, 0), col)

def road(n):
    n.box((8.4, 0.1, LEN), (0, 0.05, 0), ASPH)
    for sx in (-1, 1):
        n.box((1.4, 0.12, LEN), (sx * 4.9, 0.06, 0), GRAV)
        n.box((0.12, 0.02, LEN), (sx * 3.9, 0.11, 0), (0.82, 0.82, 0.78))
    for z in (-4.5, 1.5): n.box((0.14, 0.02, 3.0), (0, 0.11, z), (0.85, 0.85, 0.8))

def tree(n, x, z, h=None):
    h = h or 3 + random.random() * 2.5
    g = (0.07 + random.random() * 0.08, 0.24 + random.random() * 0.12, 0.09 + random.random() * 0.06)
    n.cyl(0.22, h, (x, h / 2, z), BARK, n=6)
    n.sph(1.5 + random.random() * 0.6, (x, h + 0.6, z), g, la=5, lo=7)
    n.sph(1.05, (x + 0.2, h + 1.8, z), (g[0] + 0.02, g[1] + 0.05, g[2]), la=5, lo=7)

def forest(name, seed, count=14):
    random.seed(seed); n = root.node(name); ground(n, GRASS); road(n)
    for i in range(count):
        side = random.choice((-1, 1)); tree(n, side * (8 + random.random() * 34), (random.random() - 0.5) * LEN)
    for i in range(4):
        side = random.choice((-1, 1))
        n.sph(0.8, (side * (6 + random.random() * 3), 0.4, (random.random() - 0.5) * LEN), (0.10, 0.25, 0.10), sy=0.7, la=4, lo=6)

def field(name, seed):
    random.seed(seed); n = root.node(name); ground(n, FIELD); road(n)
    for sx in (-1, 1):
        for k in range(3):
            n.box((13, 0.05, 3.2), (sx * (16 + k * 14), 0.02, (random.random() - 0.5) * 8), (0.30 + random.random() * 0.15, 0.36 + random.random() * 0.1, 0.14))
    sx = random.choice((-1, 1))
    n.cyl(0.12, 7, (sx * 6.6, 3.5, 0), BARK, n=6); n.box((0.1, 0.1, 2.2), (sx * 6.6, 6.7, 0), BARK)
    for i in range(3): tree(n, random.choice((-1, 1)) * (14 + random.random() * 35), (random.random() - 0.5) * LEN)
    n.cyl(0.6, 1.2, (-sx * (10 + random.random() * 10), 0.6, random.uniform(-4, 4)), (0.75, 0.65, 0.25), rot=(90, 0, 0), n=10)

def houses(name, seed):
    random.seed(seed); n = root.node(name); ground(n, GRASS); road(n)
    for sx in (-1, 1):
        x = sx * (13 + random.random() * 8); w = 5 + random.random() * 3; z = random.uniform(-2.5, 2.5)
        wall = (0.55 + random.random() * 0.3, 0.5 + random.random() * 0.2, 0.4 + random.random() * 0.2)
        n.box((w, 2.8, 5), (x, 1.4, z), wall); n.box((w + 0.6, 0.35, 5.6), (x, 3.0, z), (0.35, 0.12, 0.08))
        n.box((w * 0.6, 0.5, 4.4), (x, 3.4, z), (0.33, 0.11, 0.07))
        for k in (-1, 1):
            lit = random.random() < 0.5
            n.box((0.9, 1.0, 0.06), (x + k * w * 0.25, 1.6, z - sx * 0 - 2.52), (0.9, 0.7, 0.35) if lit else (0.06, 0.08, 0.12), emis=(0.7, 0.5, 0.2) if lit else None)
        n.box((0.12, 1.0, LEN), (sx * 9.5, 0.5, 0), (0.45, 0.30, 0.15))
        n.cyl(0.07, 4.0, (sx * 6.0, 2.0, 5.0), (0.16, 0.17, 0.19), n=6); n.box((0.4, 0.3, 0.4), (sx * 6.0, 4.1, 5.0), (1, 0.85, 0.5), emis=(1, 0.8, 0.4))
    tree(n, random.choice((-1, 1)) * 28, random.uniform(-5, 5))

def bridge(name):
    n = root.node(name)
    for sx in (-1, 1): n.box((51, 3.4, LEN), (sx * 39.5, -1.7, 0), GRASS)
    n.box((400, 0.2, LEN), (0, -3.1, 0), (0.10, 0.22, 0.35), emis=(0.02, 0.05, 0.09))
    n.box((9.4, 0.5, LEN), (0, -0.25, 0), CONC); road(n)
    for sx in (-1, 1):
        n.box((0.2, 0.9, LEN), (sx * 4.6, 0.7, 0), (0.6, 0.6, 0.62))
        for z in (-6, 0, 6): n.box((0.25, 1.3, 0.25), (sx * 4.6, 0.65, z), CONC)
        n.box((1.2, 3.0, 1.4), (sx * 3.0, -1.6, 0), CONC)

def tunnel(name):
    n = root.node(name); ground(n, GRASS); road(n)
    for sx in (-1, 1):
        n.box((1.0, 6.6, LEN), (sx * 5.4, 3.3, 0), CONC)
        n.box((24, 10, LEN), (sx * 17.9, 5, 0), (0.20, 0.28, 0.14))
    n.box((11.8, 0.9, LEN), (0, 7.05, 0), CONC); n.box((60, 3.0, LEN), (0, 8.5, 0), (0.20, 0.28, 0.14))
    for z in (-3.2, 3.2): n.box((1.6, 0.1, 0.5), (0, 6.5, z), (1, 0.9, 0.6), emis=(1, 0.85, 0.5))
    for sx in (-1, 1): n.box((0.1, 0.5, 0.5), (sx * 4.85, 3.0, 0), (1, 0.4, 0.1), emis=(0.9, 0.3, 0.05))

def track(name, seed):
    random.seed(seed); n = root.node(name); ground(n, GRASS)
    n.box((5.2, 0.08, LEN), (0, 0.04, 0), DIRT)
    for sx in (-1, 1): n.box((0.5, 0.03, LEN), (sx * 1.0, 0.09, 0), (0.28, 0.21, 0.13))
    for i in range(18):
        side = random.choice((-1, 1)); tree(n, side * (4.2 + random.random() * 28), (random.random() - 0.5) * LEN, h=4.5 + random.random() * 3.5)

for i in range(3): forest('A%d' % i, 100 + i, 14)
for i in range(2): field('B%d' % i, 200 + i)
for i in range(2): houses('C%d' % i, 300 + i)
bridge('D'); tunnel('E')
for i in range(2): track('F%d' % i, 400 + i)
yl = root.node('yl')
yl.box((0.5, 0.03, LEN + 0.2), (0, 0.115, 0), (1.0, 0.85, 0.05), emis=(0.9, 0.7, 0.0)); yl.box((0.18, 0.035, LEN + 0.2), (0, 0.12, 0), (1, 1, 0.6), emis=(1, 1, 0.55))
for sx in (-1, 1): yl.box((0.14, 0.04, 1.4), (sx * 0.38, 0.125, 2.4), (1, 0.9, 0.2), emis=(1, 0.8, 0.1), rot=(0, -sx * 38, 0))
g = root.node('gate')
for sx in (-1, 1):
    g.box((0.5, 5.4, 0.5), (sx * 4.3, 2.7, 0), BARK); g.box((0.4, 0.3, 0.4), (sx * 4.3, 5.6, 0), (1, 0.85, 0.5), emis=(1, 0.8, 0.4))
g.box((9.2, 0.5, 0.45), (0, 5.2, 0), (0.34, 0.22, 0.10)); g.box((6.0, 0.7, 0.2), (0, 4.4, 0.05), (0.28, 0.18, 0.08))
print('roadtiles', write_glb(root, A + 'roadtiles.glb'))
```

### FILE: tools/train_build.py
```python
import sys, math; sys.path.insert(0, '/home/claude/proj/tools')
from glbkit import *
A = '/home/claude/proj/app/src/main/assets/'
# Потяг (локальні координати: +X вперед, вагон ззаду, локомотив спереду; підлога y=1.15).
# train.glb — все, що не фарбується; trainpaint.glb — фарбовані частини (світлі, множаться на колір банки).
STEEL = (0.16, 0.17, 0.19); DARK = (0.10, 0.10, 0.12); WD = (0.35, 0.25, 0.12); PT = (0.92, 0.92, 0.92)
S = (0.55, 0.40, 0.20)
t = N('Train'); p = N('TrainPaint')

# ---------- платформа: вагон, перехід, локомотив ----------
base = t.node('base')
base.box((11.0, 0.3, 3.0), (-3.5, 1.0, 0), (0.25, 0.22, 0.20))
for z in (-1.0, 1.0): base.box((11, 0.25, 0.3), (-3.5, 0.7, z), STEEL)
for x in (-7.5, -5.5, -1.5, 0.5):
    base.box((0.1, 0.1, 2.8), (x, 0.55, 0), STEEL)
    for z in (-1.35, 1.35): base.cyl(0.55, 0.2, (x, 0.55, z), (0.10, 0.10, 0.12), rot=(90, 0, 0), n=16)
base.box((0.5, 0.9, 0.5), (-4.4, 1.6, 0), (0.15, 0.15, 0.17))          # постамент кулемета
for z in (-0.8, 0.8): base.box((0.7, 0.5, 0.5), (-6.5, 1.4, z), (0.35, 0.30, 0.15))
base.box((1.7, 0.3, 3.0), (2.75, 1.0, 0), (0.25, 0.22, 0.20))          # перехід між вагоном і кабіною
base.box((9.0, 0.3, 3.0), (8.1, 1.0, 0), (0.14, 0.14, 0.16))           # рама локомотива
for z in (-1.0, 1.0): base.box((9.0, 0.25, 0.3), (8.1, 0.7, z), STEEL)
for x in (5.0, 7.2, 9.4, 11.6):
    base.box((0.1, 0.1, 2.8), (x, 0.55, 0), STEEL)
    for z in (-1.35, 1.35): base.cyl(0.55, 0.2, (x, 0.55, z), (0.10, 0.10, 0.12), rot=(90, 0, 0), n=16)
base.box((0.3, 0.45, 2.6), (12.75, 0.95, 0), STEEL)                     # буфер
base.cyl(1.12, 0.3, (12.55, 2.3, 0), DARK, rot=(0, 0, 90), n=18)       # передній обід котла
for z in (-1.4, 1.4): base.box((2.0, 0.08, 0.1), (2.75, 1.7, z), STEEL) # поручні переходу

# ---------- кабіна (внутрішня частина) ----------
cb = t.node('cabin')
cb.box((3.4, 0.04, 2.8), (5.4, 1.17, 0), (0.17, 0.15, 0.13))
cb.box((0.5, 1.0, 2.6), (6.8, 1.65, 0), STEEL)                          # пульт: верх y=2.15
cb.box((0.1, 0.5, 2.4), (6.52, 1.85, 0), DARK)
for z in (-0.6, 0.0, 0.6): cb.cyl(0.13, 0.05, (6.5, 1.95, z), (0.85, 0.85, 0.8), emis=(0.15, 0.15, 0.1), rot=(0, 0, 90), n=14)
cb.box((0.05, 0.05, 2.9), (3.55, 3.05, 0), DARK)

def lever(name, z, col, em):
    n = t.node(name, (6.6, 2.15, z))
    n.box((0.3, 0.06, 0.34), (0, 0.03, 0), STEEL)
    n.box((0.06, 0.8, 0.06), (0, 0.43, 0), (0.7, 0.7, 0.72))
    n.sph(0.11, (0, 0.88, 0), col, emis=em)
lever('lvG', 0.0, (0.1, 0.8, 0.2), (0.05, 0.5, 0.1))      # зелений — вперед (посередині)
lever('lvR', 0.9, (0.9, 0.1, 0.1), (0.5, 0.03, 0.03))     # червоний — стоп (праворуч)
lever('lvY', -0.9, (0.95, 0.8, 0.1), (0.5, 0.4, 0.03))    # жовтий — назад (ліворуч)

CANS = [(4.2, -1.1, (0.9, 0.1, 0.1)), (4.95, -1.1, (0.12, 0.3, 0.95)), (5.7, -1.1, (0.12, 0.6, 0.18)),
        (4.2, 1.1, (0.95, 0.8, 0.1)), (4.95, 1.1, (0.42, 0.48, 0.24)), (5.7, 1.1, (0.95, 0.95, 0.95))]
cn = t.node('cans')
for (x, z, c) in CANS:
    cn.cyl(0.27, 0.55, (x, 1.15 + 0.275, z), c, n=14)
    cn.cyl(0.285, 0.06, (x, 1.15 + 0.58, z), (0.7, 0.7, 0.72), n=14)
    cn.cyl(0.275, 0.12, (x, 1.15 + 0.28, z), (0.92, 0.92, 0.9), n=14)

# ---------- етап 1: вагон (борти фарбуються) ----------
t1 = t.node('tr1')
for x in (-8.8, -3.5, 1.8):
    for z in (-1.45, 1.45): t1.box((0.14, 1.1, 0.14), (x, 1.7, z), WD)
p1 = p.node('tr1')
for z in (-1.45, 1.45): p1.box((10.8, 0.9, 0.12), (-3.5, 1.6, z), PT)
p1.box((0.12, 0.9, 2.8), (-8.9, 1.6, 0), PT)
for sz in (-1, 1): p1.box((0.12, 0.9, 0.65), (1.9, 1.6, sz * 1.075), PT)   # передня стінка з проходом |z|<0.75

# ---------- етап 2: генератор і прожектори ----------
t2 = t.node('tr2')
t2.box((1.2, 1.0, 0.9), (0.6, 1.65, -0.9), STEEL); t2.box((0.9, 0.15, 0.6), (0.6, 2.2, -0.9), DARK)
t2.cyl(0.12, 0.8, (0.3, 2.7, -1.1), DARK, n=8)
t2.box((0.04, 0.5, 0.7), (0.0, 1.7, -0.9), (0.9, 0.7, 0.1), emis=(0.7, 0.5, 0.05))
t2.box((0.12, 0.7, 0.12), (6.9, 4.3, 0), STEEL); t2.box((0.7, 0.5, 0.7), (7.0, 4.8, 0), DARK)
t2.box((0.1, 0.4, 0.55), (7.4, 4.8, 0), (1, 0.95, 0.7), emis=(1, 0.9, 0.6))
t2.cyl(0.32, 0.25, (12.9, 2.3, 0), (1, 0.95, 0.7), emis=(1, 0.9, 0.6), rot=(0, 0, 90), n=14)
t2.box((0.15, 1.2, 0.15), (-8.7, 2.7, 1.3), STEEL); t2.box((0.5, 0.45, 0.5), (-8.55, 3.4, 1.3), (1, 0.95, 0.7), emis=(1, 0.95, 0.7))

# ---------- етап 3: броня ----------
t3 = t.node('tr3'); p3 = p.node('tr3')
for z in (-1.62, 1.62): p3.box((10.8, 1.25, 0.18), (-3.5, 1.8, z), PT)
p3.box((0.18, 1.25, 3.0), (-9.0, 1.8, 0), PT)
p3.box((4.0, 0.16, 3.4), (5.45, 4.05, 0), PT)
for x in range(-8, 2, 2):
    for z in (-1.72, 1.72): t3.box((0.12, 0.12, 0.05), (x - 0.5, 2.2, z), (0.5, 0.5, 0.52))

# ---------- риштування ----------
s1 = t.node('sc1')
for x in (-8.8, 1.8):
    for z in (-1.5, 1.5): s1.box((0.12, 2.0, 0.12), (x, 2.1, z), S)
s1.box((10.8, 0.1, 0.1), (-3.5, 3.0, -1.5), S); s1.box((10.8, 0.1, 0.1), (-3.5, 3.0, 1.5), S); s1.box((8.0, 0.1, 0.1), (-3.5, 2.3, -1.5), S, rot=(0, 0, 10))
s2 = t.node('sc2')
for x in (4.0, 12.0):
    for z in (-1.5, 1.5): s2.box((0.12, 3.4, 0.12), (x, 2.3, z), S)
s2.box((8.0, 0.1, 0.1), (8, 4.0, -1.5), S); s2.box((8.0, 0.1, 0.1), (8, 4.0, 1.5), S); s2.box((0.1, 0.1, 3.0), (8, 4.0, 0), S)
s3 = t.node('sc3')
for x in (-6.5, -1.5):
    for z in (-1.75, 1.75): s3.box((0.1, 2.4, 0.1), (x, 2.2, z), S)
s3.box((5.0, 0.1, 0.1), (-4.0, 3.4, -1.75), S); s3.box((5.0, 0.1, 0.1), (-4.0, 3.4, 1.75), S)

# ---------- фарбовані частини: кабіна і котел ----------
cab = p.node('cab')
for z in (-1.42, 1.42):
    cab.box((3.6, 1.1, 0.16), (5.4, 1.7, z), PT)
    cab.box((3.6, 0.7, 0.16), (5.4, 3.45, z), PT)
    for x in (3.7, 5.4, 7.1): cab.box((0.14, 0.85, 0.16), (x, 2.675, z), PT)
for sz in (-1, 1): cab.box((0.16, 2.65, 0.75), (3.65, 2.475, sz * 1.125), PT)   # задня стінка з проходом |z|<0.75
cab.box((0.16, 0.8, 1.5), (3.65, 3.4, 0), PT)
cab.box((0.16, 2.65, 3.0), (7.15, 2.475, 0), PT)
cab.box((3.9, 0.14, 3.3), (5.45, 3.87, 0), PT)
boil = p.node('boil')
boil.cyl(1.1, 5.4, (9.9, 2.3, 0), PT, rot=(0, 0, 90), n=18)
boil.cyl(0.32, 1.6, (11.6, 3.9, 0), PT, n=10)
boil.sph(0.5, (9.0, 3.3, 0), PT, sy=0.8)

print('train', write_glb(t, A + 'train.glb'), 'trainpaint', write_glb(p, A + 'trainpaint.glb'))
```

