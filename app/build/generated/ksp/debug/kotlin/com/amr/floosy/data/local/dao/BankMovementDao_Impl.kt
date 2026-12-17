package com.amr.floosy.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.BankMovementEntity
import javax.`annotation`.processing.Generated
import kotlin.Double
import kotlin.Int
import kotlin.Long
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
public class BankMovementDao_Impl(
  __db: RoomDatabase,
) : BankMovementDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfBankMovementEntity: EntityInsertAdapter<BankMovementEntity>

  private val __deleteAdapterOfBankMovementEntity: EntityDeleteOrUpdateAdapter<BankMovementEntity>

  private val __updateAdapterOfBankMovementEntity: EntityDeleteOrUpdateAdapter<BankMovementEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfBankMovementEntity = object : EntityInsertAdapter<BankMovementEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR ABORT INTO `bank_movements` (`movementId`,`cardId`,`amount`,`account`,`type`,`dateTime`,`stamp`,`purpose`) VALUES (nullif(?, 0),?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: BankMovementEntity) {
        statement.bindLong(1, entity.movementId)
        statement.bindText(2, entity.cardId)
        statement.bindDouble(3, entity.amount)
        statement.bindText(4, entity.account)
        statement.bindText(5, entity.type)
        statement.bindText(6, entity.dateTime)
        statement.bindLong(7, entity.stamp)
        statement.bindText(8, entity.purpose)
      }
    }
    this.__deleteAdapterOfBankMovementEntity = object :
        EntityDeleteOrUpdateAdapter<BankMovementEntity>() {
      protected override fun createQuery(): String =
          "DELETE FROM `bank_movements` WHERE `movementId` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: BankMovementEntity) {
        statement.bindLong(1, entity.movementId)
      }
    }
    this.__updateAdapterOfBankMovementEntity = object :
        EntityDeleteOrUpdateAdapter<BankMovementEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `bank_movements` SET `movementId` = ?,`cardId` = ?,`amount` = ?,`account` = ?,`type` = ?,`dateTime` = ?,`stamp` = ?,`purpose` = ? WHERE `movementId` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: BankMovementEntity) {
        statement.bindLong(1, entity.movementId)
        statement.bindText(2, entity.cardId)
        statement.bindDouble(3, entity.amount)
        statement.bindText(4, entity.account)
        statement.bindText(5, entity.type)
        statement.bindText(6, entity.dateTime)
        statement.bindLong(7, entity.stamp)
        statement.bindText(8, entity.purpose)
        statement.bindLong(9, entity.movementId)
      }
    }
  }

  public override suspend fun insert(movement: BankMovementEntity): Long = performSuspending(__db,
      false, true) { _connection ->
    val _result: Long = __insertAdapterOfBankMovementEntity.insertAndReturnId(_connection, movement)
    _result
  }

  public override suspend fun delete(movement: BankMovementEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __deleteAdapterOfBankMovementEntity.handle(_connection, movement)
  }

  public override suspend fun update(movement: BankMovementEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __updateAdapterOfBankMovementEntity.handle(_connection, movement)
  }

  public override fun getByCard(cardId: String): Flow<List<BankMovementEntity>> {
    val _sql: String = "SELECT * FROM bank_movements WHERE cardId = ? ORDER BY stamp"
    return createFlow(__db, false, arrayOf("bank_movements")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, cardId)
        val _columnIndexOfMovementId: Int = getColumnIndexOrThrow(_stmt, "movementId")
        val _columnIndexOfCardId: Int = getColumnIndexOrThrow(_stmt, "cardId")
        val _columnIndexOfAmount: Int = getColumnIndexOrThrow(_stmt, "amount")
        val _columnIndexOfAccount: Int = getColumnIndexOrThrow(_stmt, "account")
        val _columnIndexOfType: Int = getColumnIndexOrThrow(_stmt, "type")
        val _columnIndexOfDateTime: Int = getColumnIndexOrThrow(_stmt, "dateTime")
        val _columnIndexOfStamp: Int = getColumnIndexOrThrow(_stmt, "stamp")
        val _columnIndexOfPurpose: Int = getColumnIndexOrThrow(_stmt, "purpose")
        val _result: MutableList<BankMovementEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: BankMovementEntity
          val _tmpMovementId: Long
          _tmpMovementId = _stmt.getLong(_columnIndexOfMovementId)
          val _tmpCardId: String
          _tmpCardId = _stmt.getText(_columnIndexOfCardId)
          val _tmpAmount: Double
          _tmpAmount = _stmt.getDouble(_columnIndexOfAmount)
          val _tmpAccount: String
          _tmpAccount = _stmt.getText(_columnIndexOfAccount)
          val _tmpType: String
          _tmpType = _stmt.getText(_columnIndexOfType)
          val _tmpDateTime: String
          _tmpDateTime = _stmt.getText(_columnIndexOfDateTime)
          val _tmpStamp: Long
          _tmpStamp = _stmt.getLong(_columnIndexOfStamp)
          val _tmpPurpose: String
          _tmpPurpose = _stmt.getText(_columnIndexOfPurpose)
          _item =
              BankMovementEntity(_tmpMovementId,_tmpCardId,_tmpAmount,_tmpAccount,_tmpType,_tmpDateTime,_tmpStamp,_tmpPurpose)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteByCard(cardId: String) {
    val _sql: String = "DELETE FROM bank_movements WHERE cardId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, cardId)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
