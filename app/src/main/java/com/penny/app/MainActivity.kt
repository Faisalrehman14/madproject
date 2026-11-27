package com.penny.app

import android.app.Activity
import android.app.AlertDialog
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class Entry(val id: Long, val title: String, val category: String, val amount: Double, val date: String)
private val green = Color.rgb(40, 107, 79)
private val ink = Color.rgb(28, 42, 33)
private val muted = Color.rgb(125, 139, 128)
private val canvas = Color.rgb(245, 247, 244)

class Ledger(context: Context) : SQLiteOpenHelper(context, "penny.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE entries(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, category TEXT NOT NULL, amount REAL NOT NULL, date TEXT NOT NULL)")
        val samples = listOf(
            arrayOf("Monthly salary", "Salary", "4200", "2026-11-25"), arrayOf("Whole Foods", "Groceries", "-84.25", "2026-11-26"),
            arrayOf("Metro card", "Transport", "-32", "2026-11-24"), arrayOf("Coffee & Co.", "Dining", "-8.5", "2026-11-23"),
            arrayOf("Electric bill", "Utilities", "-76.2", "2026-11-21"), arrayOf("Freelance project", "Freelance", "650", "2026-11-18"),
            arrayOf("Movie night", "Entertainment", "-28", "2026-11-17"), arrayOf("Rent", "Housing", "-1200", "2026-11-01")
        )
        samples.forEach { v -> db.execSQL("INSERT INTO entries(title,category,amount,date) VALUES(?,?,?,?)", v) }
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun all(): List<Entry> {
        val list = mutableListOf<Entry>()
        readableDatabase.rawQuery("SELECT id,title,category,amount,date FROM entries ORDER BY date DESC,id DESC", null).use { c ->
            while (c.moveToNext()) list.add(Entry(c.getLong(0), c.getString(1), c.getString(2), c.getDouble(3), c.getString(4)))
        }
        return list
    }
    fun add(title: String, category: String, amount: Double, date: String) {
        val values = ContentValues().apply { put("title", title); put("category", category); put("amount", amount); put("date", date) }
        writableDatabase.insert("entries", null, values)
    }
    fun delete(id: Long) { writableDatabase.delete("entries", "id=?", arrayOf(id.toString())) }
    fun clear() { writableDatabase.delete("entries", null, null) }
}

class MainActivity : Activity() {
    private lateinit var db: Ledger
    private lateinit var body: LinearLayout
    private lateinit var heading: TextView
    private var screen = "Overview"
    private val categories = listOf("Groceries", "Transport", "Dining", "Shopping", "Housing", "Health", "Entertainment", "Utilities", "Salary", "Freelance", "Other")
    private val icons = mapOf("Groceries" to "🛒", "Transport" to "🚗", "Dining" to "🍽", "Shopping" to "🛍", "Housing" to "⌂", "Health" to "✚", "Entertainment" to "♫", "Utilities" to "ϟ", "Salary" to "↙", "Freelance" to "✧", "Other" to "•")
    private val defaultBudgets = linkedMapOf("Groceries" to 400.0, "Dining" to 180.0, "Transport" to 150.0, "Shopping" to 250.0, "Entertainment" to 100.0, "Health" to 120.0)
    private val currency get() = getSharedPreferences("penny", MODE_PRIVATE).getString("currency", "USD") ?: "USD"
    private val prefs get() = getSharedPreferences("penny", MODE_PRIVATE)

    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); db = Ledger(this); render() }

    private fun money(n: Double): String {
        val symbol = when (currency) { "PKR" -> "Rs "; "EUR" -> "€"; "GBP" -> "£"; "INR" -> "₹"; else -> "$" }
        return symbol + NumberFormat.getNumberInstance(Locale.getDefault()).format(n)
    }
    private fun entries() = db.all()
    private fun expenses() = entries().filter { it.amount < 0 }
    private fun total(xs: List<Entry>) = xs.sumOf { it.amount }
    private fun monthEntries() = entries().filter { it.date.startsWith(SimpleDateFormat("yyyy-MM", Locale.US).format(Date())) }

    private fun render() {
        window.statusBarColor = canvas; window.navigationBarColor = Color.WHITE
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(canvas) }
        root.setOnApplyWindowInsetsListener { view, insets ->
            view.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        val scroll = ScrollView(this)
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(16), dp(20), dp(24)) }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM; setPadding(0, dp(4), 0, dp(18)) }
        val headerText = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        headerText.addView(label(SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date()), 12, muted))
        heading = label("$screen", 27, ink, true); heading.setPadding(0, dp(5), 0, 0); headerText.addView(heading)
        top.addView(headerText, LinearLayout.LayoutParams(0, -2, 1f))
        if (screen == "Overview" || screen == "Transactions") top.addView(actionButton("＋ Add", true) { addEntry() })
        page.addView(top)
        when (screen) { "Overview" -> overview(page); "Transactions" -> transactionList(page); "Budgets" -> budgetPage(page); "Reports" -> reports(page); else -> settings(page) }
        scroll.addView(page); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setBackgroundColor(Color.WHITE); elevation = dp(10).toFloat(); setPadding(dp(5), dp(8), dp(5), dp(8)) }
        listOf("Overview" to "⌂", "Transactions" to "↕", "Budgets" to "◉", "Reports" to "▥", "Settings" to "⚙").forEach { (name, icon) ->
            val item = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(0, dp(4), 0, dp(3)); isClickable = true; isFocusable = true }
            item.addView(label(icon, 19, if (screen == name) green else muted, true).apply { gravity = Gravity.CENTER })
            item.addView(label(name, 10, if (screen == name) green else muted, screen == name).apply { gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0) })
            item.setOnClickListener { screen = name; render() }; nav.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(nav); setContentView(root)
    }

    private fun overview(p: LinearLayout) {
        val month = monthEntries(); val inc = month.filter { it.amount > 0 }; val exp = month.filter { it.amount < 0 }
        val card = card().apply { background = shape(Color.rgb(35, 91, 67), 19); setPadding(dp(20), dp(19), dp(20), dp(19)); elevation = dp(3).toFloat() }
        val cardTop = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        cardTop.addView(label("AVAILABLE BALANCE", 11, Color.rgb(209, 230, 215), true), LinearLayout.LayoutParams(0, -2, 1f))
        cardTop.addView(label("●  PERSONAL", 10, Color.rgb(209, 230, 215), true))
        card.addView(cardTop)
        card.addView(label(money(total(entries())), 35, Color.WHITE, true).apply { setPadding(0, dp(9), 0, dp(4)) })
        val net = total(month)
        card.addView(label("${if (net >= 0) "↗" else "↘"}  ${money(abs(net))} net cash flow this month", 12, Color.rgb(224, 239, 227)).apply { setPadding(0, dp(2), 0, 0) })
        p.addView(card)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(13), 0, dp(13)) }
        row.addView(statCard("Income this month", money(total(inc)), "↙", green), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(Space(this), LinearLayout.LayoutParams(dp(10), 1))
        row.addView(statCard("Spent this month", money(abs(total(exp))), "↗", ink), LinearLayout.LayoutParams(0, -2, 1f)); p.addView(row)
        p.addView(section("Recent transactions", "See all →") { screen = "Transactions"; render() })
        val recent = entries().take(5); if (recent.isEmpty()) p.addView(emptyCard("No transactions yet", "Add an income or expense to get started.")) else recent.forEach { p.addView(entryRow(it, true)) }
        p.addView(section("Budget snapshot", "View all →") { screen = "Budgets"; render() })
        val budgets = budgets(); budgets.entries.take(3).forEach { (cat, limit) -> budgetLine(p, cat, limit) }
    }

    private fun transactionList(p: LinearLayout) {
        p.addView(label("Track income and expenses in one place.", 14, muted).apply { setPadding(0, 0, 0, dp(16)) })
        val filter = Spinner(this); val types = listOf("All transactions", "Expenses", "Income")
        filter.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, types); p.addView(filter)
        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(8), 0, 0) }; p.addView(holder)
        fun fill(which: Int) { holder.removeAllViews(); val list = entries().filter { which == 0 || (which == 1 && it.amount < 0) || (which == 2 && it.amount > 0) }; if (list.isEmpty()) holder.addView(emptyCard("Nothing here yet", "Tap Add to record your first transaction.")) else list.forEach { holder.addView(entryRow(it, true)) } }
        fill(0); filter.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener { override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}; override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) { fill(position) } }
    }

    private fun budgetPage(p: LinearLayout) {
        p.addView(label("Monthly limits help you stay on track.", 14, muted).apply { setPadding(0, 0, 0, dp(14)) })
        p.addView(actionButton("＋ Create budget", true) { addBudget() }.apply { setPadding(dp(15), dp(12), dp(15), dp(12)) })
        p.addView(Space(this), LinearLayout.LayoutParams(1, dp(8)))
        budgets().forEach { (cat, limit) -> budgetLine(p, cat, limit, true) }
    }

    private fun reports(p: LinearLayout) {
        val month = monthEntries(); val inc = month.filter { it.amount > 0 }; val exp = month.filter { it.amount < 0 }
        p.addView(label("This month at a glance", 14, muted).apply { setPadding(0, 0, 0, dp(14)) })
        p.addView(statCard("Income", money(total(inc)), "↙", green)); p.addView(Space(this), LinearLayout.LayoutParams(1, dp(10)))
        p.addView(statCard("Expenses", money(abs(total(exp))), "↗", ink)); p.addView(Space(this), LinearLayout.LayoutParams(1, dp(10)))
        p.addView(statCard("Net savings", money(total(month)), "◈", if (total(month) >= 0) green else Color.rgb(190, 91, 72)))
        p.addView(section("Spending by category", null, null))
        val grouped = exp.groupBy { it.category }.mapValues { abs(it.value.sumOf { e -> e.amount }) }.toList().sortedByDescending { it.second }
        if (grouped.isEmpty()) p.addView(emptyCard("No spending yet", "Expenses will appear here.")) else grouped.forEach { (cat, amount) ->
            val line = card(); line.addView(LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; addView(label("${icons[cat] ?: "•"}  $cat", 14, ink, true), LinearLayout.LayoutParams(0, -2, 1f)); addView(label(money(amount), 14, ink, true)) });
            val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); bar.max = 100; bar.progress = (amount / grouped.first().second * 100).toInt().coerceIn(2, 100); bar.progressTintList = android.content.res.ColorStateList.valueOf(green); line.addView(bar); p.addView(line)
        }
    }

    private fun settings(p: LinearLayout) {
        p.addView(label("Make Penny feel like yours.", 14, muted).apply { setPadding(0, 0, 0, dp(14)) })
        val c = card(); c.addView(label("Preferences", 17, ink, true)); c.addView(label("Currency", 13, muted).apply { setPadding(0, dp(14), 0, dp(6)) })
        val spinner = Spinner(this); spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("USD — US Dollar", "PKR — Pakistani Rupee", "EUR — Euro", "GBP — Pound Sterling", "INR — Indian Rupee")); val curIndex = listOf("USD", "PKR", "EUR", "GBP", "INR").indexOf(currency).coerceAtLeast(0); spinner.setSelection(curIndex)
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener { override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}; override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) { val value = listOf("USD", "PKR", "EUR", "GBP", "INR")[position]; if (value != currency) { prefs.edit().putString("currency", value).apply(); render() } } }; c.addView(spinner); p.addView(c)
        p.addView(actionButton("Export transactions as CSV", false) { exportCsv() }); p.addView(Space(this), LinearLayout.LayoutParams(1, dp(8)))
        p.addView(actionButton("Restore sample data", false) { AlertDialog.Builder(this).setTitle("Restore sample data?").setMessage("This adds the starter transactions back to your account.").setNegativeButton("Cancel", null).setPositiveButton("Restore") { _, _ -> db.close(); deleteDatabase("penny.db"); db = Ledger(this); render() }.show() }); p.addView(Space(this), LinearLayout.LayoutParams(1, dp(8)))
        p.addView(actionButton("Clear all transactions", false) { AlertDialog.Builder(this).setTitle("Clear all transactions?").setMessage("This will permanently remove your locally saved entries.").setNegativeButton("Cancel", null).setPositiveButton("Clear") { _, _ -> db.clear(); render() }.show() })
        p.addView(emptyCard("About Penny", "A simple, private place to understand your money. Your information stays on this device."))
    }

    private fun budgets(): LinkedHashMap<String, Double> {
        val saved = prefs.getString("budgets", null) ?: return LinkedHashMap(defaultBudgets)
        val out = linkedMapOf<String, Double>(); saved.split("|").forEach { part -> val bits = part.split(":"); if (bits.size == 2) bits[1].toDoubleOrNull()?.let { out[bits[0]] = it } }; return out
    }
    private fun saveBudgets(items: Map<String, Double>) { prefs.edit().putString("budgets", items.entries.joinToString("|") { "${it.key}:${it.value}" }).apply() }
    private fun budgetLine(parent: LinearLayout, cat: String, limit: Double, deletable: Boolean = false) {
        val spent = abs(expenses().filter { it.category == cat && it.date.startsWith(SimpleDateFormat("yyyy-MM", Locale.US).format(Date())) }.sumOf { it.amount })
        val c = card(); val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        top.addView(label("${icons[cat] ?: "•"}  $cat", 15, ink, true), LinearLayout.LayoutParams(0, -2, 1f)); top.addView(label("${money(spent)} / ${money(limit)}", 12, muted))
        if (deletable) top.addView(label("  ×", 19, Color.rgb(190, 91, 72)).apply { setOnClickListener { val map = budgets(); map.remove(cat); saveBudgets(map); render() } }); c.addView(top)
        val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); bar.max = 100; bar.progress = (spent / limit * 100).toInt().coerceIn(0, 100); bar.progressTintList = android.content.res.ColorStateList.valueOf(if (spent > limit * .9) Color.rgb(210, 116, 91) else green); c.addView(bar)
        c.addView(label("${money((limit - spent).coerceAtLeast(0.0))} left · ${(spent / limit * 100).toInt()}% used", 11, muted)); parent.addView(c)
    }

    private fun entryRow(e: Entry, canDelete: Boolean): View {
        val c = card(); val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val badge = TextView(this).apply { text = icons[e.category] ?: "•"; textSize = 18f; gravity = Gravity.CENTER; background = shape(Color.rgb(241, 245, 240), 14); setPadding(dp(8), dp(8), dp(8), dp(8)) }
        row.addView(badge); val mid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, dp(5), 0) }
        mid.addView(label(e.title, 14, ink, true)); mid.addView(label("${e.category} · ${e.date}", 11, muted)); row.addView(mid, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(label((if (e.amount < 0) "−" else "+") + money(abs(e.amount)), 14, if (e.amount < 0) ink else green, true))
        if (canDelete) { val del = TextView(this).apply { text = "  ×"; textSize = 19f; setTextColor(muted); setPadding(dp(7), 0, 0, 0); setOnClickListener { AlertDialog.Builder(this@MainActivity).setMessage("Delete this transaction?").setNegativeButton("Cancel", null).setPositiveButton("Delete") { _, _ -> db.delete(e.id); render() }.show() } }; row.addView(del) }
        c.addView(row); return c
    }

    private fun addEntry() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), dp(5), dp(22), 0) }
        fun field(hint: String): EditText = EditText(this).apply { this.hint = hint; textSize = 15f; setSingleLine(true); setPadding(dp(12), dp(8), dp(12), dp(8)); background = shape(Color.rgb(246, 248, 245), 12) }
        val title = field("Description (e.g. Weekly groceries)"); box.addView(title)
        val amount = field("Amount"); amount.inputType = 8194; val amountParams = LinearLayout.LayoutParams(-1, -2); amountParams.topMargin = dp(9); box.addView(amount, amountParams)
        val type = Spinner(this); type.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Expense", "Income")); val typeParams = LinearLayout.LayoutParams(-1, -2); typeParams.topMargin = dp(6); box.addView(type, typeParams)
        val category = Spinner(this); category.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories); val catParams = LinearLayout.LayoutParams(-1, -2); catParams.topMargin = dp(4); box.addView(category, catParams)
        val date = field(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())); val dateParams = LinearLayout.LayoutParams(-1, -2); dateParams.topMargin = dp(5); box.addView(date, dateParams)
        AlertDialog.Builder(this).setTitle("Add transaction").setView(box).setNegativeButton("Cancel", null).setPositiveButton("Save", null).create().also { dialog ->
            dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val n = amount.text.toString().toDoubleOrNull(); val name = title.text.toString().trim(); val dt = date.text.toString().trim()
                if (name.isEmpty() || n == null || n <= 0) { Toast.makeText(this, "Enter a description and a valid amount", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                val cleanDate = if (dt.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) dt else SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                db.add(name, category.selectedItem.toString(), if (type.selectedItemPosition == 0) -n else n, cleanDate); dialog.dismiss(); render()
            } }; dialog.show()
        }
    }

    private fun addBudget() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(22), 0, dp(22), 0) }
        val cat = Spinner(this); cat.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categories.filter { it !in listOf("Salary", "Freelance") }); box.addView(cat)
        val amount = EditText(this).apply { hint = "Monthly limit"; inputType = 8194; setSingleLine(true); background = shape(Color.rgb(246, 248, 245), 12); setPadding(dp(12), dp(8), dp(12), dp(8)) }; val lp = LinearLayout.LayoutParams(-1, -2); lp.topMargin = dp(8); box.addView(amount, lp)
        AlertDialog.Builder(this).setTitle("Create a budget").setView(box).setNegativeButton("Cancel", null).setPositiveButton("Save") { _, _ -> val n = amount.text.toString().toDoubleOrNull(); if (n != null && n > 0) { val map = budgets(); map[cat.selectedItem.toString()] = n; saveBudgets(map); render() } else Toast.makeText(this, "Enter a valid limit", Toast.LENGTH_SHORT).show() }.show()
    }

    private fun exportCsv() {
        val csv = "Date,Description,Category,Amount\n" + entries().joinToString("\n") { "${it.date},\"${it.title.replace("\"", "\"\"")}\",${it.category},${it.amount}" }
        val send = Intent(Intent.ACTION_SEND).apply { type = "text/csv"; putExtra(Intent.EXTRA_SUBJECT, "Penny transactions"); putExtra(Intent.EXTRA_TEXT, csv) }
        startActivity(Intent.createChooser(send, "Share transactions CSV"))
    }

    private fun card(): LinearLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = shape(Color.WHITE, 18); setPadding(dp(17), dp(15), dp(17), dp(15)); elevation = dp(1).toFloat(); val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = dp(10); layoutParams = lp }
    private fun statCard(title: String, value: String, icon: String, color: Int): View = card().apply { val r = LinearLayout(this@MainActivity).apply { gravity = Gravity.CENTER_VERTICAL }; r.addView(label(title, 12, muted), LinearLayout.LayoutParams(0, -2, 1f)); r.addView(label(icon, 16, color, true)); addView(r); addView(label(value, 22, ink, true).apply { setPadding(0, dp(9), 0, 0) }) }
    private fun emptyCard(title: String, detail: String) = card().apply { addView(label(title, 14, ink, true)); addView(label(detail, 12, muted).apply { setPadding(0, dp(5), 0, 0) }) }
    private fun section(title: String, action: String?, click: (() -> Unit)?): View = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(12), 0, dp(10)); addView(label(title, 17, ink, true), LinearLayout.LayoutParams(0, -2, 1f)); if (action != null) addView(label(action, 12, green, true).apply { setOnClickListener { click?.invoke() } }) }
    private fun actionButton(text: String, filled: Boolean, action: () -> Unit): TextView = TextView(this).apply { this.text = text; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setTextColor(if (filled) Color.WHITE else green); background = shape(if (filled) green else Color.WHITE, 12); setPadding(dp(13), dp(10), dp(13), dp(10)); setOnClickListener { action() } }
    private fun label(text: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply { this.text = text; textSize = size.toFloat(); setTextColor(color); if (bold) typeface = Typeface.DEFAULT_BOLD }
    private fun shape(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
}
