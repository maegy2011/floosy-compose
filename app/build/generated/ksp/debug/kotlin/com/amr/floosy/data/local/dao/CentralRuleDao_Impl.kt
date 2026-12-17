package com.amr.floosy.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.amr.floosy.`data`.local.entity.CentralRuleEntity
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
public class CentralRuleDao_Impl(
  __db: RoomDatabase,
) : CentralRuleDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfCentralRuleEntity: EntityInsertAdapter<CentralRuleEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfCentralRuleEntity = object : EntityInsertAdapter<CentralRuleEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `central_rules` (`id`,`centralCardId`,`text`,`kind`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: CentralRuleEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.centralCardId)
        statement.bindText(3, entity.text)
        statement.bindText(4, entity.kind)
      }
    }
  }

  public override suspend fun insert(rule: CentralRuleEntity): Unit = performSuspending(__db, false,
      true) { _connection ->
    __insertAdapterOfCentralRuleEntity.insert(_connection, rule)
  }

  public override fun getByCard(centralCardId: String): Flow<List<CentralRuleEntity>> {
    val _sql: String = "SELECT * FROM central_rules WHERE centralCardId = ?"
    return createFlow(__db, false, arrayOf("central_rules")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, centralCardId)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfCentralCardId: Int = getColumnIndexOrThrow(_stmt, "centralCardId")
        val _columnIndexOfText: Int = getColumnIndexOrThrow(_stmt, "text")
        val _columnIndexOfKind: Int = getColumnIndexOrThrow(_stmt, "kind")
        val _result: MutableList<CentralRuleEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: CentralRuleEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpCentralCardId: String
          _tmpCentralCardId = _stmt.getText(_columnIndexOfCentralCardId)
          val _tmpText: String
          _tmpText = _stmt.getText(_columnIndexOfText)
          val _tmpKind: String
          _tmpKind = _stmt.getText(_columnIndexOfKind)
          _item = CentralRuleEntity(_tmpId,_tmpCentralCardId,_tmpText,_tmpKind)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteById(id: String) {
    val _sql: String = "DELETE FROM central_rules WHERE id = ?"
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
