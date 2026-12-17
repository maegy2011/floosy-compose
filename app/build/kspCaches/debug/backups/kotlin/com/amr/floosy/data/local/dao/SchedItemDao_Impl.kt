package com.amr.floosy.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.SchedItemEntity
import javax.`annotation`.processing.Generated
import kotlin.Boolean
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
public class SchedItemDao_Impl(
  __db: RoomDatabase,
) : SchedItemDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfSchedItemEntity: EntityInsertAdapter<SchedItemEntity>

  private val __updateAdapterOfSchedItemEntity: EntityDeleteOrUpdateAdapter<SchedItemEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfSchedItemEntity = object : EntityInsertAdapter<SchedItemEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `sched_items` (`id`,`text`,`mode`,`dt`,`repeat`,`enabled`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SchedItemEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.text)
        statement.bindLong(3, entity.mode.toLong())
        statement.bindText(4, entity.dt)
        val _tmp: Int = if (entity.repeat) 1 else 0
        statement.bindLong(5, _tmp.toLong())
        val _tmp_1: Int = if (entity.enabled) 1 else 0
        statement.bindLong(6, _tmp_1.toLong())
      }
    }
    this.__updateAdapterOfSchedItemEntity = object : EntityDeleteOrUpdateAdapter<SchedItemEntity>()
        {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `sched_items` SET `id` = ?,`text` = ?,`mode` = ?,`dt` = ?,`repeat` = ?,`enabled` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: SchedItemEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.text)
        statement.bindLong(3, entity.mode.toLong())
        statement.bindText(4, entity.dt)
        val _tmp: Int = if (entity.repeat) 1 else 0
        statement.bindLong(5, _tmp.toLong())
        val _tmp_1: Int = if (entity.enabled) 1 else 0
        statement.bindLong(6, _tmp_1.toLong())
        statement.bindText(7, entity.id)
      }
    }
  }

  public override suspend fun insert(item: SchedItemEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __insertAdapterOfSchedItemEntity.insert(_connection, item)
  }

  public override suspend fun update(item: SchedItemEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __updateAdapterOfSchedItemEntity.handle(_connection, item)
  }

  public override fun getAll(): Flow<List<SchedItemEntity>> {
    val _sql: String = "SELECT * FROM sched_items"
    return createFlow(__db, false, arrayOf("sched_items")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfText: Int = getColumnIndexOrThrow(_stmt, "text")
        val _columnIndexOfMode: Int = getColumnIndexOrThrow(_stmt, "mode")
        val _columnIndexOfDt: Int = getColumnIndexOrThrow(_stmt, "dt")
        val _columnIndexOfRepeat: Int = getColumnIndexOrThrow(_stmt, "repeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _result: MutableList<SchedItemEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SchedItemEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpText: String
          _tmpText = _stmt.getText(_columnIndexOfText)
          val _tmpMode: Int
          _tmpMode = _stmt.getLong(_columnIndexOfMode).toInt()
          val _tmpDt: String
          _tmpDt = _stmt.getText(_columnIndexOfDt)
          val _tmpRepeat: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfRepeat).toInt()
          _tmpRepeat = _tmp != 0
          val _tmpEnabled: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp_1 != 0
          _item = SchedItemEntity(_tmpId,_tmpText,_tmpMode,_tmpDt,_tmpRepeat,_tmpEnabled)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getById(id: String): SchedItemEntity? {
    val _sql: String = "SELECT * FROM sched_items WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfText: Int = getColumnIndexOrThrow(_stmt, "text")
        val _columnIndexOfMode: Int = getColumnIndexOrThrow(_stmt, "mode")
        val _columnIndexOfDt: Int = getColumnIndexOrThrow(_stmt, "dt")
        val _columnIndexOfRepeat: Int = getColumnIndexOrThrow(_stmt, "repeat")
        val _columnIndexOfEnabled: Int = getColumnIndexOrThrow(_stmt, "enabled")
        val _result: SchedItemEntity?
        if (_stmt.step()) {
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpText: String
          _tmpText = _stmt.getText(_columnIndexOfText)
          val _tmpMode: Int
          _tmpMode = _stmt.getLong(_columnIndexOfMode).toInt()
          val _tmpDt: String
          _tmpDt = _stmt.getText(_columnIndexOfDt)
          val _tmpRepeat: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfRepeat).toInt()
          _tmpRepeat = _tmp != 0
          val _tmpEnabled: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfEnabled).toInt()
          _tmpEnabled = _tmp_1 != 0
          _result = SchedItemEntity(_tmpId,_tmpText,_tmpMode,_tmpDt,_tmpRepeat,_tmpEnabled)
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
    val _sql: String = "DELETE FROM sched_items WHERE id = ?"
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
