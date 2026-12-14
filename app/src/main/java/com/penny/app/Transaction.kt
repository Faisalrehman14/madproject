package com.penny.app

data class Transaction(
    val id: Long,
    val name: String,
    val category: String,
    val amount: Double,
    val date: String
)
