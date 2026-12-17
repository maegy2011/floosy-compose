package com.amr.floosy.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.InstallmentPlanEntity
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
public class InstallmentPlanDao_Impl(
  __db: RoomDatabase,
) : InstallmentPlanDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfInstallmentPlanEntity: EntityInsertAdapter<InstallmentPlanEntity>

  private val __updateAdapterOfInstallmentPlanEntity:
      EntityDeleteOrUpdateAdapter<InstallmentPlanEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfInstallmentPlanEntity = object :
        EntityInsertAdapter<InstallmentPlanEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `installment_plans` (`id`,`cardId`,`name`,`accountNo`,`amount`,`count`,`firstDate`,`dueDay`,`kind`,`rate`,`posted`,`dueMode`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: InstallmentPlanEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.cardId)
        statement.bindText(3, entity.name)
        statement.bindText(4, entity.accountNo)
        statement.bindDouble(5, entity.amount)
        statement.bindLong(6, entity.count.toLong())
        statement.bindText(7, entity.firstDate)
        statement.bindLong(8, entity.dueDay.toLong())
        statement.bindText(9, entity.kind)
        statement.bindDouble(10, entity.rate)
        statement.bindLong(11, entity.posted.toLong())
        statement.bindText(12, entity.dueMode)
      }
    }
    this.__updateAdapterOfInstallmentPlanEntity = object :
        EntityDeleteOrUpdateAdapter<InstallmentPlanEntity>() {
      protected override fun createQuery(): String =
          "UPDATE OR ABORT `installment_plans` SET `id` = ?,`cardId` = ?,`name` = ?,`accountNo` = ?,`amount` = ?,`count` = ?,`firstDate` = ?,`dueDay` = ?,`kind` = ?,`rate` = ?,`posted` = ?,`dueMode` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: InstallmentPlanEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.cardId)
        statement.bindText(3, entity.name)
        statement.bindText(4, entity.accountNo)
        statement.bindDouble(5, entity.amount)
        statement.bindLong(6, entity.count.toLong())
        statement.bindText(7, entity.firstDate)
        statement.bindLong(8, entity.dueDay.toLong())
        statement.bindText(9, entity.kind)
        statement.bindDouble(10, entity.rate)
        statement.bindLong(11, entity.posted.toLong())
        statement.bindText(12, entity.dueMode)
        statement.bindText(13, entity.id)
      }
    }
  }

  public override suspend fun insert(plan: InstallmentPlanEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfInstallmentPlanEntity.insert(_connection, plan)
  }

  public override suspend fun update(plan: InstallmentPlanEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __updateAdapterOfInstallmentPlanEntity.handle(_connection, plan)
  }

  public override fun getByCard(cardId: String): Flow<List<InstallmentPlanEntity>> {
    val _sql: String = "SELECT * FROM installment_plans WHERE cardId = ?"
    return createFlow(__db, false, arrayOf("installment_plans")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, cardId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCardId: Int = getColumnIndexOrThrow(_stmt, "cardId")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAccountNo: Int = getColumnIndexOrThrow(_stmt, "accountNo")
        val _columnIndexOfAmount: Int = getColumnIndexOrThrow(_stmt, "amount")
        val _columnIndexOfCount: Int = getColumnIndexOrThrow(_stmt, "count")
        val _columnIndexOfFirstDate: Int = getColumnIndexOrThrow(_stmt, "firstDate")
        val _columnIndexOfDueDay: Int = getColumnIndexOrThrow(_stmt, "dueDay")
        val _columnIndexOfKind: Int = getColumnIndexOrThrow(_stmt, "kind")
        val _columnIndexOfRate: Int = getColumnIndexOrThrow(_stmt, "rate")
        val _columnIndexOfPosted: Int = getColumnIndexOrThrow(_stmt, "posted")
        val _columnIndexOfDueMode: Int = getColumnIndexOrThrow(_stmt, "dueMode")
        val _result: MutableList<InstallmentPlanEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: InstallmentPlanEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpCardId: String
          _tmpCardId = _stmt.getText(_columnIndexOfCardId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAccountNo: String
          _tmpAccountNo = _stmt.getText(_columnIndexOfAccountNo)
          val _tmpAmount: Double
          _tmpAmount = _stmt.getDouble(_columnIndexOfAmount)
          val _tmpCount: Int
          _tmpCount = _stmt.getLong(_columnIndexOfCount).toInt()
          val _tmpFirstDate: String
          _tmpFirstDate = _stmt.getText(_columnIndexOfFirstDate)
          val _tmpDueDay: Int
          _tmpDueDay = _stmt.getLong(_columnIndexOfDueDay).toInt()
          val _tmpKind: String
          _tmpKind = _stmt.getText(_columnIndexOfKind)
          val _tmpRate: Double
          _tmpRate = _stmt.getDouble(_columnIndexOfRate)
          val _tmpPosted: Int
          _tmpPosted = _stmt.getLong(_columnIndexOfPosted).toInt()
          val _tmpDueMode: String
          _tmpDueMode = _stmt.getText(_columnIndexOfDueMode)
          _item =
              InstallmentPlanEntity(_tmpId,_tmpCardId,_tmpName,_tmpAccountNo,_tmpAmount,_tmpCount,_tmpFirstDate,_tmpDueDay,_tmpKind,_tmpRate,_tmpPosted,_tmpDueMode)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getById(id: String): InstallmentPlanEntity? {
    val _sql: String = "SELECT * FROM installment_plans WHERE id = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, id)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCardId: Int = getColumnIndexOrThrow(_stmt, "cardId")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfAccountNo: Int = getColumnIndexOrThrow(_stmt, "accountNo")
        val _columnIndexOfAmount: Int = getColumnIndexOrThrow(_stmt, "amount")
        val _columnIndexOfCount: Int = getColumnIndexOrThrow(_stmt, "count")
        val _columnIndexOfFirstDate: Int = getColumnIndexOrThrow(_stmt, "firstDate")
        val _columnIndexOfDueDay: Int = getColumnIndexOrThrow(_stmt, "dueDay")
        val _columnIndexOfKind: Int = getColumnIndexOrThrow(_stmt, "kind")
        val _columnIndexOfRate: Int = getColumnIndexOrThrow(_stmt, "rate")
        val _columnIndexOfPosted: Int = getColumnIndexOrThrow(_stmt, "posted")
        val _columnIndexOfDueMode: Int = getColumnIndexOrThrow(_stmt, "dueMode")
        val _result: InstallmentPlanEntity?
        if (_stmt.step()) {
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpCardId: String
          _tmpCardId = _stmt.getText(_columnIndexOfCardId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpAccountNo: String
          _tmpAccountNo = _stmt.getText(_columnIndexOfAccountNo)
          val _tmpAmount: Double
          _tmpAmount = _stmt.getDouble(_columnIndexOfAmount)
          val _tmpCount: Int
          _tmpCount = _stmt.getLong(_columnIndexOfCount).toInt()
          val _tmpFirstDate: String
          _tmpFirstDate = _stmt.getText(_columnIndexOfFirstDate)
          val _tmpDueDay: Int
          _tmpDueDay = _stmt.getLong(_columnIndexOfDueDay).toInt()
          val _tmpKind: String
          _tmpKind = _stmt.getText(_columnIndexOfKind)
          val _tmpRate: Double
          _tmpRate = _stmt.getDouble(_columnIndexOfRate)
          val _tmpPosted: Int
          _tmpPosted = _stmt.getLong(_columnIndexOfPosted).toInt()
          val _tmpDueMode: String
          _tmpDueMode = _stmt.getText(_columnIndexOfDueMode)
          _result =
              InstallmentPlanEntity(_tmpId,_tmpCardId,_tmpName,_tmpAccountNo,_tmpAmount,_tmpCount,_tmpFirstDate,_tmpDueDay,_tmpKind,_tmpRate,_tmpPosted,_tmpDueMode)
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
    val _sql: String = "DELETE FROM installment_plans WHERE id = ?"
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
