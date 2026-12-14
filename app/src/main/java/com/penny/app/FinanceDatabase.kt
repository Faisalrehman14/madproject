package com.penny.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class FinanceDatabase(context: Context) : SQLiteOpenHelper(context, "penny.db", null, 1) {

    override fun onCreate(database: SQLiteDatabase) {
        database.execSQL(
            """CREATE TABLE entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                amount REAL NOT NULL,
                date TEXT NOT NULL
            )"""
        )
        addSampleTransactions(database)
    }

    override fun onUpgrade(database: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Keep this method when the database schema needs a future upgrade.
    }

    fun getTransactions(): List<Transaction> {
        val transactions = mutableListOf<Transaction>()
        val query = "SELECT id, title, category, amount, date FROM entries ORDER BY date DESC, id DESC"

        readableDatabase.rawQuery(query, null).use { cursor ->
            while (cursor.moveToNext()) {
                transactions.add(
                    Transaction(
                        id = cursor.getLong(0),
                        name = cursor.getString(1),
                        category = cursor.getString(2),
                        amount = cursor.getDouble(3),
                        date = cursor.getString(4)
                    )
                )
            }
        }
        return transactions
    }

    fun addTransaction(name: String, category: String, amount: Double, date: String) {
        val values = ContentValues().apply {
            put("title", name)
            put("category", category)
            put("amount", amount)
            put("date", date)
        }
        writableDatabase.insert("entries", null, values)
    }

    fun deleteTransaction(id: Long) {
        writableDatabase.delete("entries", "id = ?", arrayOf(id.toString()))
    }

    fun clearTransactions() {
        writableDatabase.delete("entries", null, null)
    }

    fun restoreSampleTransactions() {
        writableDatabase.delete("entries", null, null)
        addSampleTransactions(writableDatabase)
    }

    private fun addSampleTransactions(database: SQLiteDatabase) {
        val samples = listOf(
            SampleTransaction("Monthly salary", "Salary", 4200.0, 2),
            SampleTransaction("Whole Foods", "Groceries", -84.25, 1),
            SampleTransaction("Metro card", "Transport", -32.0, 3),
            SampleTransaction("Coffee & Co.", "Dining", -8.5, 4),
            SampleTransaction("Electric bill", "Utilities", -76.2, 6),
            SampleTransaction("Freelance project", "Freelance", 650.0, 9),
            SampleTransaction("Movie night", "Entertainment", -28.0, 10),
            SampleTransaction("Rent", "Housing", -1200.0, 20)
        )

        samples.forEach { sample ->
            val values = ContentValues().apply {
                put("title", sample.name)
                put("category", sample.category)
                put("amount", sample.amount)
                put("date", dateDaysAgo(sample.daysAgo))
            }
            database.insert("entries", null, values)
        }
    }

    private fun dateDaysAgo(daysAgo: Int): String {
        val dateInMillis = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysAgo.toLong())
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(dateInMillis))
    }

    private data class SampleTransaction(
        val name: String,
        val category: String,
        val amount: Double,
        val daysAgo: Int
    )
}
