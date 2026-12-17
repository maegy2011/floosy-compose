package com.amr.floosy.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "home_tiles")
data class HomeTileEntity(
    @PrimaryKey val id: String,
    val type: Int = 0,
    val title: String = "",
    val refId: String = "",
    val iconPath: String = "",
    val iconRes: Int = 0,
    val position: Int = 0,
    val locked: Boolean = false
)
