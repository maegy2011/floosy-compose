package com.amr.floosy.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.TransferFeeEntity
import javax.`annotation`.processing.Generated
import kotlin.Double
import kotlin.Int
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class TransferFeeDao_Impl(
  __db: RoomDatabase,
) : TransferFeeDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfTransferFeeEntity: EntityInsertAdapter<TransferFeeEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfTransferFeeEntity = object : EntityInsertAdapter<TransferFeeEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `transfer_fees` (`bankId`,`targetKey`,`mode`,`value`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: TransferFeeEntity) {
        statement.bindText(1, entity.bankId)
        statement.bindText(2, entity.targetKey)
        statement.bindLong(3, entity.mode.toLong())
        statement.bindDouble(4, entity.value)
      }
    }
  }

  public override suspend fun upsert(entity: TransferFeeEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfTransferFeeEntity.insert(_connection, entity)
  }

  public override fun getByBank(bankId: String): Flow<List<TransferFeeEntity>> {
    val _sql: String = "SELECT * FROM transfer_fees WHERE bankId = ?"
    return createFlow(__db, false, arrayOf("transfer_fees")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bankId)
        val _columnIndexOfBankId: Int = getColumnIndexOrThrow(_stmt, "bankId")
        val _columnIndexOfTargetKey: Int = getColumnIndexOrThrow(_stmt, "targetKey")
        val _columnIndexOfMode: Int = getColumnIndexOrThrow(_stmt, "mode")
        val _columnIndexOfValue: Int = getColumnIndexOrThrow(_stmt, "value")
        val _result: MutableList<TransferFeeEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TransferFeeEntity
          val _tmpBankId: String
          _tmpBankId = _stmt.getText(_columnIndexOfBankId)
          val _tmpTargetKey: String
          _tmpTargetKey = _stmt.getText(_columnIndexOfTargetKey)
          val _tmpMode: Int
          _tmpMode = _stmt.getLong(_columnIndexOfMode).toInt()
          val _tmpValue: Double
          _tmpValue = _stmt.getDouble(_columnIndexOfValue)
          _item = TransferFeeEntity(_tmpBankId,_tmpTargetKey,_tmpMode,_tmpValue)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun `get`(bankId: String, targetKey: String): TransferFeeEntity? {
    val _sql: String = "SELECT * FROM transfer_fees WHERE bankId = ? AND targetKey = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bankId)
        _argIndex = 2
        _stmt.bindText(_argIndex, targetKey)
        val _columnIndexOfBankId: Int = getColumnIndexOrThrow(_stmt, "bankId")
        val _columnIndexOfTargetKey: Int = getColumnIndexOrThrow(_stmt, "targetKey")
        val _columnIndexOfMode: Int = getColumnIndexOrThrow(_stmt, "mode")
        val _columnIndexOfValue: Int = getColumnIndexOrThrow(_stmt, "value")
        val _result: TransferFeeEntity?
        if (_stmt.step()) {
          val _tmpBankId: String
          _tmpBankId = _stmt.getText(_columnIndexOfBankId)
          val _tmpTargetKey: String
          _tmpTargetKey = _stmt.getText(_columnIndexOfTargetKey)
          val _tmpMode: Int
          _tmpMode = _stmt.getLong(_columnIndexOfMode).toInt()
          val _tmpValue: Double
          _tmpValue = _stmt.getDouble(_columnIndexOfValue)
          _result = TransferFeeEntity(_tmpBankId,_tmpTargetKey,_tmpMode,_tmpValue)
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
