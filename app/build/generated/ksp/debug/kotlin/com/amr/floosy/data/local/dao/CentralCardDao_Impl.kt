package com.amr.floosy.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.CentralCardEntity
import javax.`annotation`.processing.Generated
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
public class CentralCardDao_Impl(
  __db: RoomDatabase,
) : CentralCardDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfCentralCardEntity: EntityInsertAdapter<CentralCardEntity>

  private val __updateAdapterOfCentralCardEntity: EntityDeleteOrUpdateAdapter<CentralCardEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfCentralCardEntity = object : EntityInsertAdapter<CentralCardEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `central_cards` (`id`,`name`) VALUES (?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CentralCardEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.name)
      }
    }
    this.__updateAdapterOfCentralCardEntity = object :
        EntityDeleteOrUpdateAdapter<CentralCardEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `central_cards` SET `id` = ?,`name` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: CentralCardEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindText(3, entity.id)
      }
    }
  }

  public override suspend fun insert(card: CentralCardEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __insertAdapterOfCentralCardEntity.insert(_connection, card)
  }

  public override suspend fun update(card: CentralCardEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __updateAdapterOfCentralCardEntity.handle(_connection, card)
  }

  public override fun getAll(): Flow<List<CentralCardEntity>> {
    val _sql: String = "SELECT * FROM central_cards"
    return createFlow(__db, false, arrayOf("central_cards")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _result: MutableList<CentralCardEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CentralCardEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          _item = CentralCardEntity(_tmpId,_tmpName)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getById(id: String): CentralCardEntity? {
    val _sql: String = "SELECT * FROM central_cards WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _result: CentralCardEntity?
        if (_stmt.step()) {
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          _result = CentralCardEntity(_tmpId,_tmpName)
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
    val _sql: String = "DELETE FROM central_cards WHERE id = ?"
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
