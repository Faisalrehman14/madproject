package com.penny.app

// Har income ya kharch ka ek record is class mein rakha jata hai.
data class MoneyEntry(
    // Database har record ko alag pehchan dene ke liye ID deta hai.
    val id: Long,
    // User ne income ya kharch ka jo naam likha hota hai.
    val name: String,
    // Record kis qisam ke kharch ya income se related hai.
    val category: String,
    // Kharch negative aur income positive amount hoti hai.
    val amount: Double,
    // Record ki tareekh yyyy-MM-dd format mein hoti hai.
    val date: String
)
