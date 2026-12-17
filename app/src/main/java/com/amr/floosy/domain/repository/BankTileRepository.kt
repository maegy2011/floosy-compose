package com.amr.floosy.domain.repository

import kotlinx.coroutines.flow.Flow

/** حساب داخل بلاطة بنك (نظير BankTileStore.Acct: رقم الحساب ومسار صورته). */
data class BankTileAccount(
    val accountNo: String = "",
    val imagePath: String = ""
)

/** بلاطة بنك محفوظة (نظير BankTileStore.Bank). */
data class BankTile(
    val id: String,
    val name: String = "",
    val iconPath: String = "",
    val account4: String = "",
    val cardPath: String = "",
    val cards: List<String> = emptyList(),
    val accounts: List<BankTileAccount> = emptyList()
)

interface BankTileRepository {
    fun getAll(): Flow<List<BankTile>>
    fun observe(id: String): Flow<BankTile?>
    suspend fun getOnce(id: String): BankTile?
    suspend fun upsert(tile: BankTile)
    suspend fun delete(id: String)
}
