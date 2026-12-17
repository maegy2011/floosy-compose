package com.amr.floosy.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.AdminFeeEntity
import javax.`annotation`.processing.Generated
import kotlin.Double
import kotlin.Int
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AdminFeeDao_Impl(
  __db: RoomDatabase,
) : AdminFeeDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfAdminFeeEntity: EntityInsertAdapter<AdminFeeEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfAdminFeeEntity = object : EntityInsertAdapter<AdminFeeEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `admin_fees` (`cardId`,`amount`,`mode`,`history`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AdminFeeEntity) {
        statement.bindText(1, entity.cardId)
        statement.bindDouble(2, entity.amount)
        statement.bindLong(3, entity.mode.toLong())
        statement.bindText(4, entity.history)
      }
    }
  }

  public override suspend fun upsert(entity: AdminFeeEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __insertAdapterOfAdminFeeEntity.insert(_connection, entity)
  }

  public override suspend fun `get`(cardId: String): AdminFeeEntity? {
    val _sql: String = "SELECT * FROM admin_fees WHERE cardId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, cardId)
        val _columnIndexOfCardId: Int = getColumnIndexOrThrow(_stmt, "cardId")
        val _columnIndexOfAmount: Int = getColumnIndexOrThrow(_stmt, "amount")
        val _columnIndexOfMode: Int = getColumnIndexOrThrow(_stmt, "mode")
        val _columnIndexOfHistory: Int = getColumnIndexOrThrow(_stmt, "history")
        val _result: AdminFeeEntity?
        if (_stmt.step()) {
          val _tmpCardId: String
          _tmpCardId = _stmt.getText(_columnIndexOfCardId)
          val _tmpAmount: Double
          _tmpAmount = _stmt.getDouble(_columnIndexOfAmount)
          val _tmpMode: Int
          _tmpMode = _stmt.getLong(_columnIndexOfMode).toInt()
          val _tmpHistory: String
          _tmpHistory = _stmt.getText(_columnIndexOfHistory)
          _result = AdminFeeEntity(_tmpCardId,_tmpAmount,_tmpMode,_tmpHistory)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
