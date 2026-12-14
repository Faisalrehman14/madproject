package com.penny.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// Yeh class phone ke SQLite database mein income aur kharch save karti hai.
class MoneyDatabase(context: Context) : SQLiteOpenHelper(context, "penny.db", null, 1) {

    // Pehli dafa app khulay to table banta hai aur demo records add hote hain.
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
        // Database ka structure badlay to purane data ko yahan update karenge.
    }

    // Database ke tamam records date ke mutabiq list mein deta hai.
    fun getEntries(): List<MoneyEntry> {
        val transactions = mutableListOf<MoneyEntry>()
        val query = "SELECT id, title, category, amount, date FROM entries ORDER BY date DESC, id DESC"

        readableDatabase.rawQuery(query, null).use { cursor ->
            while (cursor.moveToNext()) {
                transactions.add(
                    MoneyEntry(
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

    // Naya income ya kharch database mein save karta hai.
    fun addEntry(name: String, category: String, amount: Double, date: String) {
        val values = ContentValues().apply {
            put("title", name)
            put("category", category)
            put("amount", amount)
            put("date", date)
        }
        writableDatabase.insert("entries", null, values)
    }

    // Di hui ID wala record delete karta hai.
    fun deleteEntry(id: Long) {
        writableDatabase.delete("entries", "id = ?", arrayOf(id.toString()))
    }

    // Settings se user ke tamam records clear hote hain.
    fun clearEntries() {
        writableDatabase.delete("entries", null, null)
    }

    // Demo records wapas dalne se pehle purane records hata deta hai.
    fun restoreSampleEntries() {
        writableDatabase.delete("entries", null, null)
        addSampleTransactions(writableDatabase)
    }

    // Demo data se nayi installation par app khaali nahi dikhti.
    private fun addSampleTransactions(database: SQLiteDatabase) {
        val samples = listOf(
            SampleEntry("Monthly salary", "Salary", 4200.0, 2),
            SampleEntry("Whole Foods", "Groceries", -84.25, 1),
            SampleEntry("Metro card", "Transport", -32.0, 3),
            SampleEntry("Coffee & Co.", "Dining", -8.5, 4),
            SampleEntry("Electric bill", "Utilities", -76.2, 6),
            SampleEntry("Freelance project", "Freelance", 650.0, 9),
            SampleEntry("Movie night", "Entertainment", -28.0, 10),
            SampleEntry("Rent", "Housing", -1200.0, 20)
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

    // Demo dates aaj se gin kar banata hai, is liye month summary current rehti hai.
    private fun dateDaysAgo(daysAgo: Int): String {
        val dateInMillis = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(daysAgo.toLong())
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(dateInMillis))
    }

    private data class SampleEntry(
        val name: String,
        val category: String,
        val amount: Double,
        val daysAgo: Int
    )
}
