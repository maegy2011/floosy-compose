package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * بلاطة بنك محفوظة (نظير BankTileStore.Bank + BankTilePrefs).
 * الحسابات تُخزَّن JSON بنفس صيغة prefs القديمة: [{"n":"رقم","p":"مسار الصورة"}].
 */
@Entity(tableName = "bank_tiles")
data class BankTileEntity(
    @PrimaryKey val id: String,
    val name: String = "",
    val iconPath: String = "",
    val account4: String = "",
    val cardPath: String = "",
    val cards: String = "",
    val accounts: String = ""
)
