package com.phonerental.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_contracts")
data class ContractEntity(
    @PrimaryKey val id: String,
    val listingId: String,
    val brand: String,
    val model: String,
    val monthlyRent: Double,
    val lockInEndDate: String,
    val status: String
)

@Entity(tableName = "cached_payments")
data class PaymentEntity(
    @PrimaryKey val id: String,
    val contractId: String,
    val amount: Double,
    val lateFee: Double,
    val dueDate: String,
    val status: String
)
