package com.phonerental.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.phonerental.app.data.local.dao.ContractDao
import com.phonerental.app.data.local.dao.PaymentDao
import com.phonerental.app.data.local.entity.ContractEntity
import com.phonerental.app.data.local.entity.PaymentEntity

@Database(
    entities = [ContractEntity::class, PaymentEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun contractDao(): ContractDao
    abstract fun paymentDao(): PaymentDao
}
