package com.amr.floosy.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.CentralManualEntity
import javax.`annotation`.processing.Generated
import kotlin.Double
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class CentralManualDao_Impl(
  __db: RoomDatabase,
) : CentralManualDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfCentralManualEntity: EntityInsertAdapter<CentralManualEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfCentralManualEntity = object : EntityInsertAdapter<CentralManualEntity>()
        {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `central_manuals` (`id`,`centralCardId`,`amount`,`dateTime`,`stamp`,`purpose`) VALUES (nullif(?, 0),?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CentralManualEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.centralCardId)
        statement.bindDouble(3, entity.amount)
        statement.bindText(4, entity.dateTime)
        statement.bindLong(5, entity.stamp)
        statement.bindText(6, entity.purpose)
      }
    }
  }

  public override suspend fun insert(manual: CentralManualEntity): Long = performSuspending(__db,
      false, true) { _connection ->
    val _result: Long = __insertAdapterOfCentralManualEntity.insertAndReturnId(_connection, manual)
    _result
  }

  public override fun getByCard(centralCardId: String): Flow<List<CentralManualEntity>> {
    val _sql: String = "SELECT * FROM central_manuals WHERE centralCardId = ?"
    return createFlow(__db, false, arrayOf("central_manuals")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, centralCardId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCentralCardId: Int = getColumnIndexOrThrow(_stmt, "centralCardId")
        val _columnIndexOfAmount: Int = getColumnIndexOrThrow(_stmt, "amount")
        val _columnIndexOfDateTime: Int = getColumnIndexOrThrow(_stmt, "dateTime")
        val _columnIndexOfStamp: Int = getColumnIndexOrThrow(_stmt, "stamp")
        val _columnIndexOfPurpose: Int = getColumnIndexOrThrow(_stmt, "purpose")
        val _result: MutableList<CentralManualEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CentralManualEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpCentralCardId: String
          _tmpCentralCardId = _stmt.getText(_columnIndexOfCentralCardId)
          val _tmpAmount: Double
          _tmpAmount = _stmt.getDouble(_columnIndexOfAmount)
          val _tmpDateTime: String
          _tmpDateTime = _stmt.getText(_columnIndexOfDateTime)
          val _tmpStamp: Long
          _tmpStamp = _stmt.getLong(_columnIndexOfStamp)
          val _tmpPurpose: String
          _tmpPurpose = _stmt.getText(_columnIndexOfPurpose)
          _item =
              CentralManualEntity(_tmpId,_tmpCentralCardId,_tmpAmount,_tmpDateTime,_tmpStamp,_tmpPurpose)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Long) {
    val _sql: String = "DELETE FROM central_manuals WHERE id = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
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
