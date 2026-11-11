package com.phonerental.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.phonerental.app.data.local.entity.ContractEntity
import com.phonerental.app.data.local.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContractDao {
    @Query("SELECT * FROM cached_contracts ORDER BY lockInEndDate ASC")
    fun observeAll(): Flow<List<ContractEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ContractEntity>)

    @Query("DELETE FROM cached_contracts")
    suspend fun clear()
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM cached_payments ORDER BY dueDate DESC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PaymentEntity>)

    @Query("DELETE FROM cached_payments")
    suspend fun clear()
}
