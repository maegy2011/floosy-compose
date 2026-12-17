package com.amr.floosy.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.BankCardEntity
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
public class BankCardDao_Impl(
  __db: RoomDatabase,
) : BankCardDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfBankCardEntity: EntityInsertAdapter<BankCardEntity>

  private val __deleteAdapterOfBankCardEntity: EntityDeleteOrUpdateAdapter<BankCardEntity>

  private val __updateAdapterOfBankCardEntity: EntityDeleteOrUpdateAdapter<BankCardEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfBankCardEntity = object : EntityInsertAdapter<BankCardEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `bank_cards` (`id`,`name`,`accountNo`,`accountType`,`message`,`balance`,`bankId`,`image`,`periodStart`,`periodBalance`) VALUES (?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: BankCardEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.accountNo)
        statement.bindText(4, entity.accountType)
        statement.bindText(5, entity.message)
        statement.bindDouble(6, entity.balance)
        statement.bindText(7, entity.bankId)
        statement.bindText(8, entity.image)
        statement.bindLong(9, entity.periodStart)
        statement.bindDouble(10, entity.periodBalance)
      }
    }
    this.__deleteAdapterOfBankCardEntity = object : EntityDeleteOrUpdateAdapter<BankCardEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `bank_cards` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: BankCardEntity) {
        statement.bindText(1, entity.id)
      }
    }
    this.__updateAdapterOfBankCardEntity = object : EntityDeleteOrUpdateAdapter<BankCardEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `bank_cards` SET `id` = ?,`name` = ?,`accountNo` = ?,`accountType` = ?,`message` = ?,`balance` = ?,`bankId` = ?,`image` = ?,`periodStart` = ?,`periodBalance` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: BankCardEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.accountNo)
        statement.bindText(4, entity.accountType)
        statement.bindText(5, entity.message)
        statement.bindDouble(6, entity.balance)
        statement.bindText(7, entity.bankId)
        statement.bindText(8, entity.image)
        statement.bindLong(9, entity.periodStart)
        statement.bindDouble(10, entity.periodBalance)
        statement.bindText(11, entity.id)
      }
    }
  }

  public override suspend fun insert(card: BankCardEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __insertAdapterOfBankCardEntity.insert(_connection, card)
  }

  public override suspend fun delete(card: BankCardEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __deleteAdapterOfBankCardEntity.handle(_connection, card)
  }

  public override suspend fun update(card: BankCardEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __updateAdapterOfBankCardEntity.handle(_connection, card)
  }

  public override fun getAll(): Flow<List<BankCardEntity>> {
    val _sql: String = "SELECT * FROM bank_cards"
    return createFlow(__db, false, arrayOf("bank_cards")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAccountNo: Int = getColumnIndexOrThrow(_stmt, "accountNo")
        val _columnIndexOfAccountType: Int = getColumnIndexOrThrow(_stmt, "accountType")
        val _columnIndexOfMessage: Int = getColumnIndexOrThrow(_stmt, "message")
        val _columnIndexOfBalance: Int = getColumnIndexOrThrow(_stmt, "balance")
        val _columnIndexOfBankId: Int = getColumnIndexOrThrow(_stmt, "bankId")
        val _columnIndexOfImage: Int = getColumnIndexOrThrow(_stmt, "image")
        val _columnIndexOfPeriodStart: Int = getColumnIndexOrThrow(_stmt, "periodStart")
        val _columnIndexOfPeriodBalance: Int = getColumnIndexOrThrow(_stmt, "periodBalance")
        val _result: MutableList<BankCardEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: BankCardEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAccountNo: String
          _tmpAccountNo = _stmt.getText(_columnIndexOfAccountNo)
          val _tmpAccountType: String
          _tmpAccountType = _stmt.getText(_columnIndexOfAccountType)
          val _tmpMessage: String
          _tmpMessage = _stmt.getText(_columnIndexOfMessage)
          val _tmpBalance: Double
          _tmpBalance = _stmt.getDouble(_columnIndexOfBalance)
          val _tmpBankId: String
          _tmpBankId = _stmt.getText(_columnIndexOfBankId)
          val _tmpImage: String
          _tmpImage = _stmt.getText(_columnIndexOfImage)
          val _tmpPeriodStart: Long
          _tmpPeriodStart = _stmt.getLong(_columnIndexOfPeriodStart)
          val _tmpPeriodBalance: Double
          _tmpPeriodBalance = _stmt.getDouble(_columnIndexOfPeriodBalance)
          _item =
              BankCardEntity(_tmpId,_tmpName,_tmpAccountNo,_tmpAccountType,_tmpMessage,_tmpBalance,_tmpBankId,_tmpImage,_tmpPeriodStart,_tmpPeriodBalance)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getById(id: String): BankCardEntity? {
    val _sql: String = "SELECT * FROM bank_cards WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAccountNo: Int = getColumnIndexOrThrow(_stmt, "accountNo")
        val _columnIndexOfAccountType: Int = getColumnIndexOrThrow(_stmt, "accountType")
        val _columnIndexOfMessage: Int = getColumnIndexOrThrow(_stmt, "message")
        val _columnIndexOfBalance: Int = getColumnIndexOrThrow(_stmt, "balance")
        val _columnIndexOfBankId: Int = getColumnIndexOrThrow(_stmt, "bankId")
        val _columnIndexOfImage: Int = getColumnIndexOrThrow(_stmt, "image")
        val _columnIndexOfPeriodStart: Int = getColumnIndexOrThrow(_stmt, "periodStart")
        val _columnIndexOfPeriodBalance: Int = getColumnIndexOrThrow(_stmt, "periodBalance")
        val _result: BankCardEntity?
        if (_stmt.step()) {
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAccountNo: String
          _tmpAccountNo = _stmt.getText(_columnIndexOfAccountNo)
          val _tmpAccountType: String
          _tmpAccountType = _stmt.getText(_columnIndexOfAccountType)
          val _tmpMessage: String
          _tmpMessage = _stmt.getText(_columnIndexOfMessage)
          val _tmpBalance: Double
          _tmpBalance = _stmt.getDouble(_columnIndexOfBalance)
          val _tmpBankId: String
          _tmpBankId = _stmt.getText(_columnIndexOfBankId)
          val _tmpImage: String
          _tmpImage = _stmt.getText(_columnIndexOfImage)
          val _tmpPeriodStart: Long
          _tmpPeriodStart = _stmt.getLong(_columnIndexOfPeriodStart)
          val _tmpPeriodBalance: Double
          _tmpPeriodBalance = _stmt.getDouble(_columnIndexOfPeriodBalance)
          _result =
              BankCardEntity(_tmpId,_tmpName,_tmpAccountNo,_tmpAccountType,_tmpMessage,_tmpBalance,_tmpBankId,_tmpImage,_tmpPeriodStart,_tmpPeriodBalance)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getByBank(bankId: String): Flow<List<BankCardEntity>> {
    val _sql: String = "SELECT * FROM bank_cards WHERE bankId = ?"
    return createFlow(__db, false, arrayOf("bank_cards")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, bankId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAccountNo: Int = getColumnIndexOrThrow(_stmt, "accountNo")
        val _columnIndexOfAccountType: Int = getColumnIndexOrThrow(_stmt, "accountType")
        val _columnIndexOfMessage: Int = getColumnIndexOrThrow(_stmt, "message")
        val _columnIndexOfBalance: Int = getColumnIndexOrThrow(_stmt, "balance")
        val _columnIndexOfBankId: Int = getColumnIndexOrThrow(_stmt, "bankId")
        val _columnIndexOfImage: Int = getColumnIndexOrThrow(_stmt, "image")
        val _columnIndexOfPeriodStart: Int = getColumnIndexOrThrow(_stmt, "periodStart")
        val _columnIndexOfPeriodBalance: Int = getColumnIndexOrThrow(_stmt, "periodBalance")
        val _result: MutableList<BankCardEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: BankCardEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAccountNo: String
          _tmpAccountNo = _stmt.getText(_columnIndexOfAccountNo)
          val _tmpAccountType: String
          _tmpAccountType = _stmt.getText(_columnIndexOfAccountType)
          val _tmpMessage: String
          _tmpMessage = _stmt.getText(_columnIndexOfMessage)
          val _tmpBalance: Double
          _tmpBalance = _stmt.getDouble(_columnIndexOfBalance)
          val _tmpBankId: String
          _tmpBankId = _stmt.getText(_columnIndexOfBankId)
          val _tmpImage: String
          _tmpImage = _stmt.getText(_columnIndexOfImage)
          val _tmpPeriodStart: Long
          _tmpPeriodStart = _stmt.getLong(_columnIndexOfPeriodStart)
          val _tmpPeriodBalance: Double
          _tmpPeriodBalance = _stmt.getDouble(_columnIndexOfPeriodBalance)
          _item =
              BankCardEntity(_tmpId,_tmpName,_tmpAccountNo,_tmpAccountType,_tmpMessage,_tmpBalance,_tmpBankId,_tmpImage,_tmpPeriodStart,_tmpPeriodBalance)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: String) {
    val _sql: String = "DELETE FROM bank_cards WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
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
