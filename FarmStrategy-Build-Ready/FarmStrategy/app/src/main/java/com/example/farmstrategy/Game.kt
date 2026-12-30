package com.example.farmstrategy

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

const val COLS = 5
const val ROWS = 4
const val PEN_COUNT = 6
const val DAY_MS = 60_000L
const val WATER_OK = 20_000L
const val THIRST_LIMIT = 45_000L
const val PEST_LIMIT = 25_000L
const val PEST_CHANCE = 0.000002

enum class Tool(val title: String, val icon: String) {
    PLOW("گاوآهن", "🚜"),
    SEED("بذرکاری", "🌱"),
    WATER("آبیاری", "💧"),
    SPRAY("سم‌پاش", "🧪"),
    HARVEST("برداشت", "🌾"),
    SHOVEL("بیل", "⛏️"),
    FEED("علوفه", "🌿"),
    COLLECT("جمع‌آوری", "🧺")
}

enum class Crop(
    val title: String,
    val icon: String,
    val growMs: Long,
    val seedCost: Int,
    val price: Int,
    val yield: Int
) {
    WHEAT("گندم", "🌾", 20_000L, 5, 12, 3),
    CORN("ذرت", "🌽", 30_000L, 8, 20, 3),
    CARROT("هویج", "🥕", 15_000L, 4, 10, 2),
    TOMATO("گوجه", "🍅", 40_000L, 12, 30, 4)
}

enum class AnimalType(
    val title: String,
    val icon: String,
    val price: Int,
    val product: String,
    val productIcon: String,
    val productPrice: Int,
    val cycleMs: Long
) {
    COW("گاو", "🐄", 150, "شیر", "🥛", 25, 15_000L),
    CHICKEN("مرغ", "🐔", 60, "تخم‌مرغ", "🥚", 10, 10_000L),
    SHEEP("گوسفند", "🐑", 120, "پشم", "🧶", 18, 18_000L),
    PIG("خوک", "🐖", 100, "گوشت", "🥩", 30, 22_000L)
}

enum class Weather(val title: String, val icon: String) {
    SUNNY("آفتابی", "☀️"),
    RAIN("بارانی", "🌧️"),
    DROUGHT("خشکسالی", "🔥")
}

class Tile {
    var plowed = false
    var crop: Crop? = null
    var growth = 0L
    var thirst = 0L
    var pest = false
    var pestTime = 0L

    fun isReady(): Boolean {
        val c = crop ?: return false
        return growth >= c.growMs
    }

    fun clear() {
        crop = null
        growth = 0
        thirst = 0
        pest = false
        pestTime = 0
    }
}

class Livestock(val type: AnimalType) {
    var food = 100f
    var progress = 0L
    var stock = 0
}

class Game {
    val tiles = Array(COLS * ROWS) { Tile() }
    val pens = arrayOfNulls<Livestock>(PEN_COUNT)

    val seeds = mutableMapOf<Crop, Int>(Crop.WHEAT to 5, Crop.CARROT to 2)
    val harvest = mutableMapOf<Crop, Int>()
    val goods = mutableMapOf<AnimalType, Int>()

    var money = 300
    var hay = 3
    var hasTractor = false
    var hasHarvester = false
    var day = 1
    var weather = Weather.SUNNY
    var lastMessage = "به مزرعه خوش آمدید!"

    private var dayTimer = 0L

    fun say(msg: String) {
        lastMessage = msg
    }

    fun update(dt: Long) {
        dayTimer += dt
        if (dayTimer >= DAY_MS) {
            dayTimer = 0
            nextDay()
        }
        for (t in tiles) updateTile(t, dt)
        for (p in pens) if (p != null) updateAnimal(p, dt)
    }

    private fun nextDay() {
        day++
        weather = Weather.values().random()
        when (weather) {
            Weather.RAIN -> {
                tiles.forEach { it.thirst = 0 }
                say("☔ باران آمد! همه مزرعه آبیاری شد")
            }
            Weather.DROUGHT -> say("🔥 خشکسالی! گیاهان سریع‌تر تشنه می‌شوند")
            Weather.SUNNY -> say("☀️ روز جدید و آفتابی")
        }
    }

    private fun updateTile(t: Tile, dt: Long) {
        val crop = t.crop ?: return
        t.thirst += if (weather == Weather.DROUGHT) dt * 2 else dt

        if (t.thirst > THIRST_LIMIT) {
            say("${crop.icon} ${crop.title} از تشنگی خشکید!")
            t.clear()
            return
        }

        if (!t.pest && Random.nextDouble() < PEST_CHANCE * dt) {
            t.pest = true
            say("🐛 آفت به ${crop.title} حمله کرد! با سم‌پاش از بین ببرید")
        }

        if (t.pest) {
            t.pestTime += dt
            if (t.pestTime > PEST_LIMIT) {
                say("${crop.title} بر اثر آفت نابود شد")
                t.clear()
            }
        } else if (t.thirst < WATER_OK) {
            t.growth += dt
        }
    }

    private fun updateAnimal(a: Livestock, dt: Long) {
        a.food = max(0f, a.food - dt * 0.0012f)
        if (a.food > 0f && a.stock < 5) {
            a.progress += dt
            if (a.progress >= a.type.cycleMs) {
                a.progress = 0
                a.stock++
            }
        }
    }

    fun actOnTile(tool: Tool, i: Int, seed: Crop): String {
        val t = tiles[i]
        return when (tool) {
            Tool.PLOW -> when {
                !hasTractor -> "ابتدا تراکتور بخرید (🛒 فروشگاه)"
                t.plowed -> "این زمین قبلاً شخم خورده"
                t.crop != null -> "روی این خانه گیاه کاشته شده"
                money < 2 -> "پول کافی برای سوخت نیست"
                else -> {
                    money -= 2
                    t.plowed = true
                    "🚜 زمین شخم خورد (سوخت: ۲ سکه)"
                }
            }

            Tool.SEED -> when {
                !t.plowed -> "ابتدا زمین را با گاوآهن شخم بزنید"
                t.crop != null -> "اینجا قبلاً کاشته شده"
                (seeds[seed] ?: 0) <= 0 -> "بذر ${seed.title} ندارید (از فروشگاه بخرید)"
                else -> {
                    seeds[seed] = (seeds[seed] ?: 0) - 1
                    t.crop = seed
                    t.growth = 0
                    t.thirst = 0
                    "${seed.icon} ${seed.title} کاشته شد"
                }
            }

            Tool.WATER -> when {
                t.crop == null -> "اینجا گیاهی نیست"
                else -> {
                    t.thirst = 0
                    "💧 آبیاری انجام شد"
                }
            }

            Tool.SPRAY -> when {
                t.crop == null -> "اینجا گیاهی نیست"
                !t.pest -> "آفتی وجود ندارد"
                else -> {
                    t.pest = false
                    t.pestTime = 0
                    "🧪 آفت سم‌پاشی شد"
                }
            }

            Tool.HARVEST -> when {
                hasHarvester -> harvestRow(i / COLS)
                t.isReady() -> {
                    val c = t.crop!!
                    harvestTile(i)
                    "${c.icon} ${c.title} برداشت شد (+${c.yield})"
                }
                else -> "هنوز آماده برداشت نیست"
            }

            Tool.SHOVEL -> when {
                t.crop == null && !t.plowed -> "این خانه خالی است"
                else -> {
                    t.clear()
                    t.plowed = false
                    "⛏️ خاک این خانه صاف شد"
                }
            }

            else -> "این ابزار مخصوص حیوانات است (علوفه یا جمع‌آوری)"
        }
    }

    private fun harvestTile(i: Int): Boolean {
        val t = tiles[i]
        val c = t.crop ?: return false
        if (!t.isReady()) return false
        harvest[c] = (harvest[c] ?: 0) + c.yield
        hay++
        t.clear()
        return true
    }

    private fun harvestRow(row: Int): String {
        var n = 0
        for (c in 0 until COLS) {
            if (harvestTile(row * COLS + c)) n++
        }
        return if (n == 0) "هیچ محصول آماده‌ای در این ردیف نیست"
        else "🚜 کمباین $n محصول برداشت کرد"
    }

    fun actOnPen(tool: Tool, p: Int): String {
        val a = pens[p] ?: return "این طویله خالی است (🛒 حیوان بخرید)"
        return when (tool) {
            Tool.FEED -> when {
                hay <= 0 -> "علوفه ندارید! با برداشت محصول علوفه بدست می‌آید"
                a.food >= 100f -> "${a.type.title} سیر است"
                else -> {
                    hay--
                    a.food = min(100f, a.food + 60f)
                    "${a.type.icon} ${a.type.title} غذا خورد"
                }
            }
            Tool.COLLECT -> when {
                a.stock <= 0 -> "محصولی برای جمع‌آوری نیست"
                else -> {
                    val n = a.stock
                    goods[a.type] = (goods[a.type] ?: 0) + n
                    a.stock = 0
                    "🧺 $n ${a.type.product} جمع‌آوری شد"
                }
            }
            else -> "این ابزار برای حیوانات نیست"
        }
    }

    private fun spend(amount: Int): Boolean {
        if (money < amount) return false
        money -= amount
        return true
    }

    fun buySeed(c: Crop): String {
        if (!spend(c.seedCost)) return "پول کافی نیست"
        seeds[c] = (seeds[c] ?: 0) + 1
        return "بذر ${c.title} خریداری شد"
    }

    fun buyAnimal(type: AnimalType): String {
        val idx = pens.indexOfFirst { it == null }
        if (idx < 0) return "طویله‌ها پر است"
        if (!spend(type.price)) return "پول کافی نیست"
        pens[idx] = Livestock(type)
        return "${type.icon} ${type.title} خریداری شد"
    }

    fun buyTractor(): String {
        if (hasTractor) return "تراکتور را قبلاً خریده‌اید"
        if (!spend(500)) return "پول کافی نیست (500 سکه)"
        hasTractor = true
        return "🚜 تراکتور خریداری شد! حالا می‌توانید شخم بزنید"
    }

    fun buyHarvester(): String {
        if (!hasTractor) return "ابتدا تراکتور بخرید"
        if (hasHarvester) return "کمباین را قبلاً خریده‌اید"
        if (!spend(1500)) return "پول کافی نیست (1500 سکه)"
        hasHarvester = true
        return "🌾 کمباین خریداری شد! برداشت کل ردیف فعال شد"
    }

    fun buyHay(): String {
        if (!spend(15)) return "پول کافی نیست"
        hay += 5
        return "🌿 ۵ واحد علوفه خریداری شد"
    }

    fun sellAll(): String {
        var earned = 0
        for ((c, n) in harvest) earned += c.price * n
        for ((t, n) in goods) earned += t.productPrice * n
        if (earned == 0) return "چیزی برای فروش ندارید"
        harvest.clear()
        goods.clear()
        money += earned
        return "💰 $earned سکه از فروش محصولات بدست آمد"
    }
}