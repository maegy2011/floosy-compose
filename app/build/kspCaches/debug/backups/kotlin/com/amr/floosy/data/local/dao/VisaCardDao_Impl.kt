package com.amr.floosy.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.VisaCardEntity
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
public class VisaCardDao_Impl(
  __db: RoomDatabase,
) : VisaCardDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfVisaCardEntity: EntityInsertAdapter<VisaCardEntity>

  private val __deleteAdapterOfVisaCardEntity: EntityDeleteOrUpdateAdapter<VisaCardEntity>

  private val __updateAdapterOfVisaCardEntity: EntityDeleteOrUpdateAdapter<VisaCardEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfVisaCardEntity = object : EntityInsertAdapter<VisaCardEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `visa_cards` (`id`,`name`,`accountNo`,`accountType`,`message`,`balance`,`bankId`,`image`,`periodStart`,`periodBalance`) VALUES (?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: VisaCardEntity) {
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
    this.__deleteAdapterOfVisaCardEntity = object : EntityDeleteOrUpdateAdapter<VisaCardEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `visa_cards` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: VisaCardEntity) {
        statement.bindText(1, entity.id)
      }
    }
    this.__updateAdapterOfVisaCardEntity = object : EntityDeleteOrUpdateAdapter<VisaCardEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `visa_cards` SET `id` = ?,`name` = ?,`accountNo` = ?,`accountType` = ?,`message` = ?,`balance` = ?,`bankId` = ?,`image` = ?,`periodStart` = ?,`periodBalance` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: VisaCardEntity) {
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

  public override suspend fun insert(card: VisaCardEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __insertAdapterOfVisaCardEntity.insert(_connection, card)
  }

  public override suspend fun delete(card: VisaCardEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __deleteAdapterOfVisaCardEntity.handle(_connection, card)
  }

  public override suspend fun update(card: VisaCardEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __updateAdapterOfVisaCardEntity.handle(_connection, card)
  }

  public override fun getAll(): Flow<List<VisaCardEntity>> {
    val _sql: String = "SELECT * FROM visa_cards"
    return createFlow(__db, false, arrayOf("visa_cards")) { _connection ->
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
        val _result: MutableList<VisaCardEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: VisaCardEntity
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
              VisaCardEntity(_tmpId,_tmpName,_tmpAccountNo,_tmpAccountType,_tmpMessage,_tmpBalance,_tmpBankId,_tmpImage,_tmpPeriodStart,_tmpPeriodBalance)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getById(id: String): VisaCardEntity? {
    val _sql: String = "SELECT * FROM visa_cards WHERE id = ?"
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
        val _result: VisaCardEntity?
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
              VisaCardEntity(_tmpId,_tmpName,_tmpAccountNo,_tmpAccountType,_tmpMessage,_tmpBalance,_tmpBankId,_tmpImage,_tmpPeriodStart,_tmpPeriodBalance)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: String) {
    val _sql: String = "DELETE FROM visa_cards WHERE id = ?"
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
