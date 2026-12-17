package com.amr.floosy.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.RequestTemplateEntity
import javax.`annotation`.processing.Generated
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
public class RequestTemplateDao_Impl(
  __db: RoomDatabase,
) : RequestTemplateDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfRequestTemplateEntity: EntityInsertAdapter<RequestTemplateEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfRequestTemplateEntity = object :
        EntityInsertAdapter<RequestTemplateEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `request_templates` (`id`,`text`) VALUES (nullif(?, 0),?)"

      protected override fun bind(statement: SQLiteStatement, entity: RequestTemplateEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.text)
      }
    }
  }

  public override suspend fun insert(template: RequestTemplateEntity): Long =
      performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfRequestTemplateEntity.insertAndReturnId(_connection,
        template)
    _result
  }

  public override fun getAll(): Flow<List<RequestTemplateEntity>> {
    val _sql: String = "SELECT * FROM request_templates"
    return createFlow(__db, false, arrayOf("request_templates")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfText: Int = getColumnIndexOrThrow(_stmt, "text")
        val _result: MutableList<RequestTemplateEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: RequestTemplateEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpText: String
          _tmpText = _stmt.getText(_columnIndexOfText)
          _item = RequestTemplateEntity(_tmpId,_tmpText)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Long) {
    val _sql: String = "DELETE FROM request_templates WHERE id = ?"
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
