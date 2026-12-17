package com.amr.floosy.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.RequestMinEntity
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Double
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class RequestMinDao_Impl(
  __db: RoomDatabase,
) : RequestMinDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfRequestMinEntity: EntityInsertAdapter<RequestMinEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfRequestMinEntity = object : EntityInsertAdapter<RequestMinEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `request_min` (`id`,`threshold`,`dismissed`,`hasDismissed`,`snoozedUntil`) VALUES (?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: RequestMinEntity) {
        statement.bindLong(1, entity.id.toLong())
        statement.bindDouble(2, entity.threshold)
        statement.bindDouble(3, entity.dismissed)
        val _tmp: Int = if (entity.hasDismissed) 1 else 0
        statement.bindLong(4, _tmp.toLong())
        statement.bindLong(5, entity.snoozedUntil)
      }
    }
  }

  public override suspend fun upsert(entity: RequestMinEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfRequestMinEntity.insert(_connection, entity)
  }

  public override fun `get`(): Flow<RequestMinEntity?> {
    val _sql: String = "SELECT * FROM request_min WHERE id = 1"
    return createFlow(__db, false, arrayOf("request_min")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfThreshold: Int = getColumnIndexOrThrow(_stmt, "threshold")
        val _columnIndexOfDismissed: Int = getColumnIndexOrThrow(_stmt, "dismissed")
        val _columnIndexOfHasDismissed: Int = getColumnIndexOrThrow(_stmt, "hasDismissed")
        val _columnIndexOfSnoozedUntil: Int = getColumnIndexOrThrow(_stmt, "snoozedUntil")
        val _result: RequestMinEntity?
        if (_stmt.step()) {
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpThreshold: Double
          _tmpThreshold = _stmt.getDouble(_columnIndexOfThreshold)
          val _tmpDismissed: Double
          _tmpDismissed = _stmt.getDouble(_columnIndexOfDismissed)
          val _tmpHasDismissed: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfHasDismissed).toInt()
          _tmpHasDismissed = _tmp != 0
          val _tmpSnoozedUntil: Long
          _tmpSnoozedUntil = _stmt.getLong(_columnIndexOfSnoozedUntil)
          _result =
              RequestMinEntity(_tmpId,_tmpThreshold,_tmpDismissed,_tmpHasDismissed,_tmpSnoozedUntil)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getOnce(): RequestMinEntity? {
    val _sql: String = "SELECT * FROM request_min WHERE id = 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfThreshold: Int = getColumnIndexOrThrow(_stmt, "threshold")
        val _columnIndexOfDismissed: Int = getColumnIndexOrThrow(_stmt, "dismissed")
        val _columnIndexOfHasDismissed: Int = getColumnIndexOrThrow(_stmt, "hasDismissed")
        val _columnIndexOfSnoozedUntil: Int = getColumnIndexOrThrow(_stmt, "snoozedUntil")
        val _result: RequestMinEntity?
        if (_stmt.step()) {
          val _tmpId: Int
          _tmpId = _stmt.getLong(_columnIndexOfId).toInt()
          val _tmpThreshold: Double
          _tmpThreshold = _stmt.getDouble(_columnIndexOfThreshold)
          val _tmpDismissed: Double
          _tmpDismissed = _stmt.getDouble(_columnIndexOfDismissed)
          val _tmpHasDismissed: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfHasDismissed).toInt()
          _tmpHasDismissed = _tmp != 0
          val _tmpSnoozedUntil: Long
          _tmpSnoozedUntil = _stmt.getLong(_columnIndexOfSnoozedUntil)
          _result =
              RequestMinEntity(_tmpId,_tmpThreshold,_tmpDismissed,_tmpHasDismissed,_tmpSnoozedUntil)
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
