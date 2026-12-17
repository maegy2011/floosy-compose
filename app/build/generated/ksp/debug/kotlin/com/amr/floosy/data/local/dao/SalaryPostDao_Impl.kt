package com.amr.floosy.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.SalaryPostEntity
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
public class SalaryPostDao_Impl(
  __db: RoomDatabase,
) : SalaryPostDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfSalaryPostEntity: EntityInsertAdapter<SalaryPostEntity>

  private val __updateAdapterOfSalaryPostEntity: EntityDeleteOrUpdateAdapter<SalaryPostEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfSalaryPostEntity = object : EntityInsertAdapter<SalaryPostEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `salary_posts` (`id`,`amount`,`dateTime`) VALUES (nullif(?, 0),?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SalaryPostEntity) {
        statement.bindLong(1, entity.id)
        statement.bindDouble(2, entity.amount)
        statement.bindText(3, entity.dateTime)
      }
    }
    this.__updateAdapterOfSalaryPostEntity = object :
        EntityDeleteOrUpdateAdapter<SalaryPostEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `salary_posts` SET `id` = ?,`amount` = ?,`dateTime` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: SalaryPostEntity) {
        statement.bindLong(1, entity.id)
        statement.bindDouble(2, entity.amount)
        statement.bindText(3, entity.dateTime)
        statement.bindLong(4, entity.id)
      }
    }
  }

  public override suspend fun insert(post: SalaryPostEntity): Long = performSuspending(__db, false,
      true) { _connection ->
    val _result: Long = __insertAdapterOfSalaryPostEntity.insertAndReturnId(_connection, post)
    _result
  }

  public override suspend fun update(post: SalaryPostEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __updateAdapterOfSalaryPostEntity.handle(_connection, post)
  }

  public override fun getAll(): Flow<List<SalaryPostEntity>> {
    val _sql: String = "SELECT * FROM salary_posts"
    return createFlow(__db, false, arrayOf("salary_posts")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfAmount: Int = getColumnIndexOrThrow(_stmt, "amount")
        val _columnIndexOfDateTime: Int = getColumnIndexOrThrow(_stmt, "dateTime")
        val _result: MutableList<SalaryPostEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SalaryPostEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpAmount: Double
          _tmpAmount = _stmt.getDouble(_columnIndexOfAmount)
          val _tmpDateTime: String
          _tmpDateTime = _stmt.getText(_columnIndexOfDateTime)
          _item = SalaryPostEntity(_tmpId,_tmpAmount,_tmpDateTime)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: Long) {
    val _sql: String = "DELETE FROM salary_posts WHERE id = ?"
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
