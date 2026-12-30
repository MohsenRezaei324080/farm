package com.example.farmstrategy

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ViewGroup
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var game: Game
    private lateinit var farm: FarmView
    private lateinit var statusText: TextView
    private lateinit var seedButton: Button
    private val toolButtons = LinkedHashMap<Tool, Button>()

    private var tool = Tool.PLOW
    private var seed = Crop.WHEAT

    private val handler = Handler(Looper.getMainLooper())
    private var lastTick = 0L

    private val ticker = object : Runnable {
        override fun run() {
            val now = SystemClock.uptimeMillis()
            val dt = (now - lastTick).coerceIn(0L, 200L)
            lastTick = now
            game.update(dt)
            farm.invalidate()
            refreshStatus()
            handler.postDelayed(this, 100L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        game = Game()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(40, 30, 20))
        }

        statusText = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(16, 12, 16, 8)
        }

        farm = FarmView(this, game)
        farm.onTapTile = { i -> say(game.actOnTile(tool, i, seed)) }
        farm.onTapPen = { p -> say(game.actOnPen(tool, p)) }

        val toolRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (t in Tool.values()) {
            val b = Button(this).apply {
                text = "${t.icon}\n${t.title}"
                textSize = 11f
                setOnClickListener { selectTool(t) }
            }
            toolButtons[t] = b
            toolRow.addView(b)
        }
        val toolScroll = HorizontalScrollView(this).apply { addView(toolRow) }

        seedButton = Button(this).apply {
            textSize = 11f
            setOnClickListener { cycleSeed() }
        }
        val shopButton = Button(this).apply {
            text = "🛒\nفروشگاه"
            textSize = 11f
            setOnClickListener { showShop() }
        }
        val sellButton = Button(this).apply {
            text = "💰\nفروش"
            textSize = 11f
            setOnClickListener { say(game.sellAll()) }
        }

        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(seedButton, weightLp())
            addView(shopButton, weightLp())
            addView(sellButton, weightLp())
        }

        root.addView(statusText, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.addView(farm, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(toolScroll)
        root.addView(actionRow)
        setContentView(root)

        selectTool(tool)
        updateSeedButton()
        say("🌾 یک ابزار انتخاب کنید و روی مزرعه بزنید")
    }

    override fun onResume() {
        super.onResume()
        lastTick = SystemClock.uptimeMillis()
        handler.post(ticker)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun weightLp() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)

    private fun say(msg: String) {
        game.say(msg)
    }

    private fun selectTool(t: Tool) {
        tool = t
        toolButtons.forEach { (k, b) -> b.alpha = if (k == t) 1f else 0.55f }
        say("${t.icon} ابزار انتخاب شد: ${t.title}")
    }

    private fun cycleSeed() {
        val all = Crop.values()
        seed = all[(seed.ordinal + 1) % all.size]
        updateSeedButton()
        say("🌱 نوع بذر: ${seed.title}")
    }

    private fun updateSeedButton() {
        seedButton.text = "${seed.icon}\nبذر: ${seed.title}"
    }

    private fun refreshStatus() {
        statusText.text = buildString {
            append("💰 ${game.money} سکه   📅 روز ${game.day}   ${game.weather.icon} ${game.weather.title}\n")
            append("🛠 ${tool.icon} ${tool.title}   🌿 علوفه: ${game.hay}   ")
            append("🚜 تراکتور: ${if (game.hasTractor) "دارد" else "ندارد"}   ")
            append("🌾 کمباین: ${if (game.hasHarvester) "دارد" else "ندارد"}\n")
            append("🌱 بذر ${seed.title}: ${game.seeds[seed] ?: 0}\n")
            append("📢 ${game.lastMessage}")
        }
    }

    private fun showShop() {
        val items = ArrayList<Pair<String, () -> String>>()
        for (c in Crop.values()) {
            items.add("${c.icon} بذر ${c.title} (${c.seedCost} سکه)" to { game.buySeed(c) })
        }
        for (t in AnimalType.values()) {
            items.add("${t.icon} ${t.title} (${t.price} سکه)" to { game.buyAnimal(t) })
        }
        items.add("🚜 تراکتور (500 سکه)" to { game.buyTractor() })
        items.add("🌾 کمباین (1500 سکه)" to { game.buyHarvester() })
        items.add("🌿 علوفه ×5 (15 سکه)" to { game.buyHay() })

        val labels = items.map { it.first as CharSequence }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("🛒 فروشگاه — سکه: ${game.money}")
            .setItems(labels) { _, which -> say(items[which].second()) }
            .setNegativeButton("بستن", null)
            .show()
    }
}