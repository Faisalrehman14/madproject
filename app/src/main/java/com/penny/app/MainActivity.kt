package com.penny.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Space
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

// App mein bar bar istemal hone wale rang ek jagah rakhe hain.
private object AppColors {
    val green = Color.rgb(40, 107, 79)
    val darkGreen = Color.rgb(35, 91, 67)
    val text = Color.rgb(28, 42, 33)
    val muted = Color.rgb(125, 139, 128)
    val background = Color.rgb(245, 247, 244)
    val white = Color.WHITE
    val red = Color.rgb(190, 91, 72)
}

// Android app yahan se start hoti hai aur yahin se screens khulti hain.
class MainActivity : Activity() {

    private lateinit var database: MoneyDatabase
    private var currentScreen = Screen.OVERVIEW

    private val preferences by lazy { getSharedPreferences("penny", MODE_PRIVATE) }
    private val currencyCode: String
        get() = preferences.getString("currency", "USD") ?: "USD"

    private val categories = listOf(
        "Groceries", "Transport", "Dining", "Shopping", "Housing",
        "Health", "Entertainment", "Utilities", "Salary", "Freelance", "Other"
    )

    private val categoryIcons = mapOf(
        "Groceries" to "🛒",
        "Transport" to "🚗",
        "Dining" to "🍽",
        "Shopping" to "🛍",
        "Housing" to "⌂",
        "Health" to "✚",
        "Entertainment" to "♫",
        "Utilities" to "ϟ",
        "Salary" to "↙",
        "Freelance" to "✧",
        "Other" to "•"
    )

    private val defaultBudgets = linkedMapOf(
        "Groceries" to 400.0,
        "Dining" to 180.0,
        "Transport" to 150.0,
        "Shopping" to 250.0,
        "Entertainment" to 100.0,
        "Health" to 120.0
    )

    // App start par database tayyar karke Overview screen dikhate hain.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = MoneyDatabase(this)
        showCurrentScreen()
    }

    // Current screen, upar ka header aur neeche ka navigation tayyar karta hai.
    private fun showCurrentScreen() {
        window.statusBarColor = AppColors.background
        window.navigationBarColor = AppColors.white

        val root = createRootLayout()
        val content = createPageContent()
        content.addView(createHeader())
        addScreenContent(content)

        val scrollView = ScrollView(this).apply {
            addView(content)
        }

        root.addView(scrollView, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        root.addView(createBottomNavigation())
        setContentView(root)
    }

    // Status bar ke neeche jagah rakhta hai taa-ke content us ke peeche na chhupay.
    private fun createRootLayout(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(AppColors.background)

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                setOnApplyWindowInsetsListener { view, insets ->
                    val topInset = insets.getInsets(WindowInsets.Type.statusBars()).top
                    val bottomInset = insets.getInsets(WindowInsets.Type.navigationBars()).bottom
                    view.setPadding(0, topInset, 0, bottomInset)
                    insets
                }
            } else {
                @Suppress("DEPRECATION")
                setOnApplyWindowInsetsListener { view, insets ->
                    view.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
                    insets
                }
            }
        }
    }

    private fun createPageContent(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(24))
        }
    }

    // Screen ka naam, aaj ki date aur Add button dikhata hai.
    private fun createHeader(): View {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            setPadding(0, dp(4), 0, dp(18))
        }

        val titleBlock = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        titleBlock.addView(makeLabel(todayLabel(), 12, AppColors.muted))
        titleBlock.addView(makeLabel(currentScreen.title, 27, AppColors.text, bold = true).apply {
            setPadding(0, dp(5), 0, 0)
        })

        header.addView(titleBlock, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))

        if (currentScreen == Screen.OVERVIEW || currentScreen == Screen.TRANSACTIONS) {
            header.addView(makeActionButton("＋ Add", filled = true) { showAddTransactionDialog() })
        }

        return header
    }

    private fun todayLabel(): String {
        return SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
    }

    private fun addScreenContent(parent: LinearLayout) {
        when (currentScreen) {
            Screen.OVERVIEW -> showOverview(parent)
            Screen.TRANSACTIONS -> showTransactions(parent)
            Screen.BUDGETS -> showBudgets(parent)
            Screen.REPORTS -> showReports(parent)
            Screen.SETTINGS -> showSettings(parent)
        }
    }

    // Neeche ke paanch buttons se user doosri screen par ja sakta hai.
    private fun createBottomNavigation(): LinearLayout {
        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(AppColors.white)
            elevation = dp(10).toFloat()
            setPadding(dp(5), dp(8), dp(5), dp(8))
        }

        Screen.values().forEach { screen ->
            navigation.addView(createNavigationItem(screen), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
        return navigation
    }

    private fun createNavigationItem(screen: Screen): View {
        val isSelected = screen == currentScreen
        val color = if (isSelected) AppColors.green else AppColors.muted

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(3))
            isClickable = true
            isFocusable = true

            addView(makeLabel(screen.icon, 19, color, bold = true).apply {
                gravity = Gravity.CENTER
            })
            addView(makeLabel(screen.title, 10, color, bold = isSelected).apply {
                gravity = Gravity.CENTER
                setPadding(0, dp(3), 0, 0)
            })
            setOnClickListener {
                currentScreen = screen
                showCurrentScreen()
            }
        }
    }

    // Overview mein balance, is mahine ka hisaab aur recent records dikhte hain.
    private fun showOverview(parent: LinearLayout) {
        val monthTransactions = getCurrentMonthTransactions()
        val income = monthTransactions.filter { it.amount > 0 }
        val expenses = monthTransactions.filter { it.amount < 0 }
        val balance = database.getEntries().sumOf { it.amount }
        val monthlyNet = monthTransactions.sumOf { it.amount }

        parent.addView(createBalanceCard(balance, monthlyNet))

        val monthlyTotals = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(13), 0, dp(13))
        }
        monthlyTotals.addView(
            createStatCard("Income this month", formatMoney(income.sumOf { it.amount }), "↙", AppColors.green),
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )
        monthlyTotals.addView(Space(this), LinearLayout.LayoutParams(dp(10), 1))
        monthlyTotals.addView(
            createStatCard("Spent this month", formatMoney(abs(expenses.sumOf { it.amount })), "↗", AppColors.text),
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
        )
        parent.addView(monthlyTotals)

        parent.addView(createSectionHeading("Recent transactions", "See all →") {
            openScreen(Screen.TRANSACTIONS)
        })

        val recentTransactions = database.getEntries().take(5)
        if (recentTransactions.isEmpty()) {
            parent.addView(createEmptyCard("No transactions yet", "Add an income or expense to get started."))
        } else {
            recentTransactions.forEach { transaction ->
                parent.addView(createTransactionRow(transaction, showDeleteButton = true))
            }
        }

        parent.addView(createSectionHeading("Budget snapshot", "View all →") {
            openScreen(Screen.BUDGETS)
        })
        getBudgets().entries.take(3).forEach { (category, limit) ->
            parent.addView(createBudgetRow(category, limit))
        }
    }

    private fun createBalanceCard(balance: Double, monthlyNet: Double): View {
        val card = createCard().apply {
            background = roundedBackground(AppColors.darkGreen, 19)
            setPadding(dp(20), dp(19), dp(20), dp(19))
            elevation = dp(3).toFloat()
        }

        val cardHeading = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        cardHeading.addView(makeLabel("AVAILABLE BALANCE", 11, Color.rgb(209, 230, 215), bold = true),
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        cardHeading.addView(makeLabel("●  PERSONAL", 10, Color.rgb(209, 230, 215), bold = true))

        card.addView(cardHeading)
        card.addView(makeLabel(formatMoney(balance), 35, AppColors.white, bold = true).apply {
            setPadding(0, dp(9), 0, dp(4))
        })

        val direction = if (monthlyNet >= 0) "↗" else "↘"
        card.addView(makeLabel("$direction  ${formatMoney(abs(monthlyNet))} net cash flow this month", 12,
            Color.rgb(224, 239, 227)).apply {
            setPadding(0, dp(2), 0, 0)
        })

        return card
    }

    // Is screen par tamam records dekh aur income/expense se filter kar sakte hain.
    private fun showTransactions(parent: LinearLayout) {
        parent.addView(makeLabel("Track income and expenses in one place.", 14, AppColors.muted).apply {
            setPadding(0, 0, 0, dp(16))
        })

        val filter = Spinner(this)
        val filterOptions = listOf("All transactions", "Expenses", "Income")
        filter.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, filterOptions)
        parent.addView(filter)

        val transactionList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, 0)
        }
        parent.addView(transactionList)

        fun updateList(filterPosition: Int) {
            transactionList.removeAllViews()
            val filteredTransactions = database.getEntries().filter { transaction ->
                when (filterPosition) {
                    1 -> transaction.amount < 0
                    2 -> transaction.amount > 0
                    else -> true
                }
            }

            if (filteredTransactions.isEmpty()) {
                transactionList.addView(createEmptyCard("Nothing here yet", "Tap Add to record your first transaction."))
            } else {
                filteredTransactions.forEach { transaction ->
                    transactionList.addView(createTransactionRow(transaction, showDeleteButton = true))
                }
            }
        }

        updateList(0)
        filter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit

            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateList(position)
            }
        }
    }

    // Budget screen har category ka limit aur ab tak ka kharch dikhati hai.
    private fun showBudgets(parent: LinearLayout) {
        parent.addView(makeLabel("Monthly limits help you stay on track.", 14, AppColors.muted).apply {
            setPadding(0, 0, 0, dp(14))
        })
        parent.addView(makeActionButton("＋ Create budget", filled = true) {
            showAddBudgetDialog()
        })
        parent.addView(Space(this), LinearLayout.LayoutParams(1, dp(8)))

        getBudgets().forEach { (category, limit) ->
            parent.addView(createBudgetRow(category, limit, canDelete = true))
        }
    }

    // Report screen monthly income, expenses aur category-wise spending dikhati hai.
    private fun showReports(parent: LinearLayout) {
        val monthTransactions = getCurrentMonthTransactions()
        val income = monthTransactions.filter { it.amount > 0 }.sumOf { it.amount }
        val expenses = abs(monthTransactions.filter { it.amount < 0 }.sumOf { it.amount })
        val savings = income - expenses

        parent.addView(makeLabel("This month at a glance", 14, AppColors.muted).apply {
            setPadding(0, 0, 0, dp(14))
        })
        parent.addView(createStatCard("Income", formatMoney(income), "↙", AppColors.green))
        parent.addView(Space(this), LinearLayout.LayoutParams(1, dp(10)))
        parent.addView(createStatCard("Expenses", formatMoney(expenses), "↗", AppColors.text))
        parent.addView(Space(this), LinearLayout.LayoutParams(1, dp(10)))
        parent.addView(createStatCard("Net savings", formatMoney(savings), "◈", if (savings >= 0) AppColors.green else AppColors.red))
        parent.addView(createSectionHeading("Spending by category"))

        val spendingByCategory = monthTransactions
            .filter { it.amount < 0 }
            .groupBy { it.category }
            .mapValues { (_, transactions) -> abs(transactions.sumOf { it.amount }) }
            .toList()
            .sortedByDescending { it.second }

        if (spendingByCategory.isEmpty()) {
            parent.addView(createEmptyCard("No spending yet", "Expenses will appear here."))
            return
        }

        val highestSpend = spendingByCategory.first().second
        spendingByCategory.forEach { (category, amount) ->
            val card = createCard()
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(makeLabel("${categoryIcons[category] ?: "•"}  $category", 14, AppColors.text, bold = true),
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            row.addView(makeLabel(formatMoney(amount), 14, AppColors.text, bold = true))
            card.addView(row)

            val progress = createProgressBar(amount, highestSpend)
            card.addView(progress)
            parent.addView(card)
        }
    }

    // Settings mein currency badal, CSV share, ya local records manage kar sakte hain.
    private fun showSettings(parent: LinearLayout) {
        parent.addView(makeLabel("Make Penny feel like yours.", 14, AppColors.muted).apply {
            setPadding(0, 0, 0, dp(14))
        })

        val preferencesCard = createCard()
        preferencesCard.addView(makeLabel("Preferences", 17, AppColors.text, bold = true))
        preferencesCard.addView(makeLabel("Currency", 13, AppColors.muted).apply {
            setPadding(0, dp(14), 0, dp(6))
        })

        val currencyCodes = listOf("USD", "PKR", "EUR", "GBP", "INR")
        val currencyNames = listOf(
            "USD — US Dollar", "PKR — Pakistani Rupee", "EUR — Euro",
            "GBP — Pound Sterling", "INR — Indian Rupee"
        )
        val currencyPicker = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, currencyNames)
            setSelection(currencyCodes.indexOf(currencyCode).coerceAtLeast(0))
        }
        currencyPicker.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit

            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedCurrency = currencyCodes[position]
                if (selectedCurrency != currencyCode) {
                    preferences.edit().putString("currency", selectedCurrency).apply()
                    showCurrentScreen()
                }
            }
        }
        preferencesCard.addView(currencyPicker)
        parent.addView(preferencesCard)

        parent.addView(makeActionButton("Export transactions as CSV", filled = false) {
            shareTransactionsCsv()
        })
        parent.addView(Space(this), LinearLayout.LayoutParams(1, dp(8)))
        parent.addView(makeActionButton("Restore sample data", filled = false) {
            confirmRestoreSamples()
        })
        parent.addView(Space(this), LinearLayout.LayoutParams(1, dp(8)))
        parent.addView(makeActionButton("Clear all transactions", filled = false) {
            confirmClearTransactions()
        })
        parent.addView(createEmptyCard("About Penny", "Your information stays on this device."))
    }

    // Aaj ke month ke records nikalta hai taa-ke monthly totals sahi rahen.
    private fun getCurrentMonthTransactions(): List<MoneyEntry> {
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        return database.getEntries().filter { it.date.startsWith(currentMonth) }
    }

    // Saved budgets parhta hai; pehli dafa default limits deta hai.
    private fun getBudgets(): LinkedHashMap<String, Double> {
        val savedBudgets = preferences.getString("budgets", null) ?: return LinkedHashMap(defaultBudgets)
        val budgets = linkedMapOf<String, Double>()

        savedBudgets.split("|").forEach { savedBudget ->
            val parts = savedBudget.split(":")
            if (parts.size == 2) {
                val limit = parts[1].toDoubleOrNull()
                if (limit != null) budgets[parts[0]] = limit
            }
        }
        return budgets
    }

    // Budget limits ko phone ki preferences mein save karta hai.
    private fun saveBudgets(budgets: Map<String, Double>) {
        val savedBudgets = budgets.entries.joinToString("|") { (category, limit) ->
            "$category:$limit"
        }
        preferences.edit().putString("budgets", savedBudgets).apply()
    }

    private fun createBudgetRow(category: String, limit: Double, canDelete: Boolean = false): View {
        val monthTransactions = getCurrentMonthTransactions()
        val spent = abs(monthTransactions
            .filter { it.category == category && it.amount < 0 }
            .sumOf { it.amount })

        val card = createCard()
        val heading = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        heading.addView(makeLabel("${categoryIcons[category] ?: "•"}  $category", 15, AppColors.text, bold = true),
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        heading.addView(makeLabel("${formatMoney(spent)} / ${formatMoney(limit)}", 12, AppColors.muted))

        if (canDelete) {
            heading.addView(makeLabel("  ×", 19, AppColors.red).apply {
                setOnClickListener { removeBudget(category) }
            })
        }
        card.addView(heading)
        card.addView(createProgressBar(spent, limit))

        val remaining = (limit - spent).coerceAtLeast(0.0)
        val percentUsed = ((spent / limit) * 100).toInt()
        card.addView(makeLabel("${formatMoney(remaining)} left · $percentUsed% used", 11, AppColors.muted))
        return card
    }

    private fun createProgressBar(value: Double, maximum: Double): ProgressBar {
        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        progress.max = 100
        progress.progress = ((value / maximum) * 100).toInt().coerceIn(0, 100)
        val progressColor = if (value > maximum * 0.9) AppColors.red else AppColors.green
        progress.progressTintList = android.content.res.ColorStateList.valueOf(progressColor)
        return progress
    }

    private fun removeBudget(category: String) {
        val budgets = getBudgets()
        budgets.remove(category)
        saveBudgets(budgets)
        showCurrentScreen()
    }

    private fun createTransactionRow(transaction: MoneyEntry, showDeleteButton: Boolean): View {
        val card = createCard()
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val icon = makeLabel(categoryIcons[transaction.category] ?: "•", 18, AppColors.text).apply {
            gravity = Gravity.CENTER
            background = roundedBackground(Color.rgb(241, 245, 240), 14)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        row.addView(icon)

        val transactionDetails = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, dp(5), 0)
        }
        transactionDetails.addView(makeLabel(transaction.name, 14, AppColors.text, bold = true))
        transactionDetails.addView(makeLabel("${transaction.category} · ${transaction.date}", 11, AppColors.muted))
        row.addView(transactionDetails, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))

        val amountPrefix = if (transaction.amount < 0) "−" else "+"
        val amountColor = if (transaction.amount < 0) AppColors.text else AppColors.green
        row.addView(makeLabel("$amountPrefix${formatMoney(abs(transaction.amount))}", 14, amountColor, bold = true))

        if (showDeleteButton) {
            row.addView(makeLabel("  ×", 19, AppColors.muted).apply {
                setPadding(dp(7), 0, 0, 0)
                setOnClickListener { confirmDeleteTransaction(transaction) }
            })
        }

        card.addView(row)
        return card
    }

    private fun confirmDeleteTransaction(transaction: MoneyEntry) {
        AlertDialog.Builder(this)
            .setMessage("Delete this transaction?")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->
                database.deleteEntry(transaction.id)
                showCurrentScreen()
            }
            .show()
    }

    // Add form kholta hai; Save dabane par fields validate karke record save hota hai.
    private fun showAddTransactionDialog() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(5), dp(22), 0)
        }

        val nameInput = createFormField("Description (e.g. Weekly groceries)")
        val amountInput = createFormField("Amount").apply { inputType = 8194 }
        val transactionType = createSpinner(listOf("Expense", "Income"))
        val categoryPicker = createSpinner(categories)
        val dateInput = createFormField(todayIsoDate())

        form.addView(nameInput)
        form.addView(amountInput, topMargin(9))
        form.addView(transactionType, topMargin(6))
        form.addView(categoryPicker, topMargin(4))
        form.addView(dateInput, topMargin(5))

        val dialog = AlertDialog.Builder(this)
            .setTitle("Add transaction")
            .setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                saveTransaction(dialog, nameInput, amountInput, transactionType, categoryPicker, dateInput)
            }
        }
        dialog.show()
    }

    private fun saveTransaction(
        dialog: AlertDialog,
        nameInput: EditText,
        amountInput: EditText,
        transactionType: Spinner,
        categoryPicker: Spinner,
        dateInput: EditText
    ) {
        val name = nameInput.text.toString().trim()
        val amount = amountInput.text.toString().toDoubleOrNull()

        if (name.isEmpty() || amount == null || amount <= 0) {
            Toast.makeText(this, "Enter a description and a valid amount", Toast.LENGTH_SHORT).show()
            return
        }

        val date = dateInput.text.toString().trim().takeIf { isValidDate(it) } ?: todayIsoDate()
        // Hisaab asaan rakhne ke liye kharch minus aur income plus hoti hai.
        val signedAmount = if (transactionType.selectedItemPosition == 0) -amount else amount
        database.addEntry(name, categoryPicker.selectedItem.toString(), signedAmount, date)
        dialog.dismiss()
        showCurrentScreen()
    }

    // Nayi category aur us ki monthly limit lene wala form kholta hai.
    private fun showAddBudgetDialog() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), 0, dp(22), 0)
        }
        val budgetCategories = categories.filter { it != "Salary" && it != "Freelance" }
        val categoryPicker = createSpinner(budgetCategories)
        val limitInput = createFormField("Monthly limit").apply { inputType = 8194 }
        form.addView(categoryPicker)
        form.addView(limitInput, topMargin(8))

        AlertDialog.Builder(this)
            .setTitle("Create a budget")
            .setView(form)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val limit = limitInput.text.toString().toDoubleOrNull()
                if (limit == null || limit <= 0) {
                    Toast.makeText(this, "Enter a valid limit", Toast.LENGTH_SHORT).show()
                } else {
                    val budgets = getBudgets()
                    budgets[categoryPicker.selectedItem.toString()] = limit
                    saveBudgets(budgets)
                    showCurrentScreen()
                }
            }
            .show()
    }

    private fun createFormField(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            textSize = 15f
            setSingleLine(true)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = roundedBackground(Color.rgb(246, 248, 245), 12)
        }
    }

    private fun createSpinner(options: List<String>): Spinner {
        return Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, options)
        }
    }

    private fun topMargin(margin: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            topMargin = dp(margin)
        }
    }

    private fun isValidDate(value: String): Boolean {
        return value.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))
    }

    private fun todayIsoDate(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    private fun confirmRestoreSamples() {
        AlertDialog.Builder(this)
            .setTitle("Restore sample data?")
            .setMessage("This replaces your transactions with the starter examples.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Restore") { _, _ ->
                database.restoreSampleEntries()
                showCurrentScreen()
            }
            .show()
    }

    private fun confirmClearTransactions() {
        AlertDialog.Builder(this)
            .setTitle("Clear all transactions?")
            .setMessage("This will remove all transactions saved on this device.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Clear") { _, _ ->
                database.clearEntries()
                showCurrentScreen()
            }
            .show()
    }

    // Records ko CSV text bana kar phone ke share menu mein bhejta hai.
    private fun shareTransactionsCsv() {
        val csv = buildString {
            appendLine("Date,Description,Category,Amount")
            database.getEntries().forEach { transaction ->
                val safeName = transaction.name.replace("\"", "\"\"")
                appendLine("${transaction.date},\"$safeName\",${transaction.category},${transaction.amount}")
            }
        }

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "Penny transactions")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        startActivity(Intent.createChooser(shareIntent, "Share transactions CSV"))
    }

    private fun openScreen(screen: Screen) {
        currentScreen = screen
        showCurrentScreen()
    }

    // Chuni hui currency ke symbol ke saath amount dikhata hai.
    private fun formatMoney(amount: Double): String {
        val currencySymbol = when (currencyCode) {
            "PKR" -> "Rs "
            "EUR" -> "€"
            "GBP" -> "£"
            "INR" -> "₹"
            else -> "$"
        }
        val formattedAmount = NumberFormat.getNumberInstance(Locale.getDefault()).format(amount)
        return currencySymbol + formattedAmount
    }

    // Baqi screens par istemal hone wala safed rounded card banata hai.
    private fun createCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBackground(AppColors.white, 18)
            setPadding(dp(17), dp(15), dp(17), dp(15))
            elevation = dp(1).toFloat()
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        }
    }

    private fun createStatCard(title: String, amount: String, icon: String, iconColor: Int): View {
        val card = createCard()
        val heading = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        heading.addView(makeLabel(title, 12, AppColors.muted), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        heading.addView(makeLabel(icon, 16, iconColor, bold = true))
        card.addView(heading)
        card.addView(makeLabel(amount, 22, AppColors.text, bold = true).apply {
            setPadding(0, dp(9), 0, 0)
        })
        return card
    }

    private fun createEmptyCard(title: String, description: String): View {
        val card = createCard()
        card.addView(makeLabel(title, 14, AppColors.text, bold = true))
        card.addView(makeLabel(description, 12, AppColors.muted).apply {
            setPadding(0, dp(5), 0, 0)
        })
        return card
    }

    private fun createSectionHeading(
        title: String,
        actionText: String? = null,
        action: (() -> Unit)? = null
    ): View {
        val heading = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(10))
        }
        heading.addView(makeLabel(title, 17, AppColors.text, bold = true),
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))

        if (actionText != null) {
            heading.addView(makeLabel(actionText, 12, AppColors.green, bold = true).apply {
                setOnClickListener { action?.invoke() }
            })
        }
        return heading
    }

    private fun makeActionButton(text: String, filled: Boolean, action: () -> Unit): TextView {
        val buttonColor = if (filled) AppColors.green else AppColors.white
        val textColor = if (filled) AppColors.white else AppColors.green

        return TextView(this).apply {
            this.text = text
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(textColor)
            background = roundedBackground(buttonColor, 12)
            setPadding(dp(13), dp(10), dp(13), dp(10))
            setOnClickListener { action() }
        }
    }

    private fun makeLabel(text: String, size: Int, color: Int, bold: Boolean = false): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
    }

    private fun roundedBackground(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    // In paanch options se neeche wala navigation aur screen title banta hai.
    private enum class Screen(val title: String, val icon: String) {
        OVERVIEW("Overview", "⌂"),
        TRANSACTIONS("Transactions", "↕"),
        BUDGETS("Budgets", "◉"),
        REPORTS("Reports", "▥"),
        SETTINGS("Settings", "⚙")
    }

    private companion object {
        const val MATCH_PARENT = LinearLayout.LayoutParams.MATCH_PARENT
        const val WRAP_CONTENT = LinearLayout.LayoutParams.WRAP_CONTENT
    }
}
