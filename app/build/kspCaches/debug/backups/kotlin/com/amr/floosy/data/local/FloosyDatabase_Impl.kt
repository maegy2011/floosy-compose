package com.amr.floosy.`data`.local

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.amr.floosy.`data`.local.dao.AdminFeeDao
import com.amr.floosy.`data`.local.dao.AdminFeeDao_Impl
import com.amr.floosy.`data`.local.dao.BankCardDao
import com.amr.floosy.`data`.local.dao.BankCardDao_Impl
import com.amr.floosy.`data`.local.dao.BankMovementDao
import com.amr.floosy.`data`.local.dao.BankMovementDao_Impl
import com.amr.floosy.`data`.local.dao.CentralCardDao
import com.amr.floosy.`data`.local.dao.CentralCardDao_Impl
import com.amr.floosy.`data`.local.dao.CentralManualDao
import com.amr.floosy.`data`.local.dao.CentralManualDao_Impl
import com.amr.floosy.`data`.local.dao.CentralRuleDao
import com.amr.floosy.`data`.local.dao.CentralRuleDao_Impl
import com.amr.floosy.`data`.local.dao.InstallmentPlanDao
import com.amr.floosy.`data`.local.dao.InstallmentPlanDao_Impl
import com.amr.floosy.`data`.local.dao.RequestMinDao
import com.amr.floosy.`data`.local.dao.RequestMinDao_Impl
import com.amr.floosy.`data`.local.dao.RequestTemplateDao
import com.amr.floosy.`data`.local.dao.RequestTemplateDao_Impl
import com.amr.floosy.`data`.local.dao.SalaryPostDao
import com.amr.floosy.`data`.local.dao.SalaryPostDao_Impl
import com.amr.floosy.`data`.local.dao.SchedItemDao
import com.amr.floosy.`data`.local.dao.SchedItemDao_Impl
import com.amr.floosy.`data`.local.dao.TransferFeeDao
import com.amr.floosy.`data`.local.dao.TransferFeeDao_Impl
import com.amr.floosy.`data`.local.dao.VisaCardDao
import com.amr.floosy.`data`.local.dao.VisaCardDao_Impl
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class FloosyDatabase_Impl : FloosyDatabase() {
  private val _bankCardDao: Lazy<BankCardDao> = lazy {
    BankCardDao_Impl(this)
  }

  private val _bankMovementDao: Lazy<BankMovementDao> = lazy {
    BankMovementDao_Impl(this)
  }

  private val _visaCardDao: Lazy<VisaCardDao> = lazy {
    VisaCardDao_Impl(this)
  }

  private val _installmentPlanDao: Lazy<InstallmentPlanDao> = lazy {
    InstallmentPlanDao_Impl(this)
  }

  private val _salaryPostDao: Lazy<SalaryPostDao> = lazy {
    SalaryPostDao_Impl(this)
  }

  private val _schedItemDao: Lazy<SchedItemDao> = lazy {
    SchedItemDao_Impl(this)
  }

  private val _requestTemplateDao: Lazy<RequestTemplateDao> = lazy {
    RequestTemplateDao_Impl(this)
  }

  private val _requestMinDao: Lazy<RequestMinDao> = lazy {
    RequestMinDao_Impl(this)
  }

  private val _transferFeeDao: Lazy<TransferFeeDao> = lazy {
    TransferFeeDao_Impl(this)
  }

  private val _adminFeeDao: Lazy<AdminFeeDao> = lazy {
    AdminFeeDao_Impl(this)
  }

  private val _centralCardDao: Lazy<CentralCardDao> = lazy {
    CentralCardDao_Impl(this)
  }

  private val _centralRuleDao: Lazy<CentralRuleDao> = lazy {
    CentralRuleDao_Impl(this)
  }

  private val _centralManualDao: Lazy<CentralManualDao> = lazy {
    CentralManualDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(1,
        "f7cea85f1778104f1c18e06c4fdb50df", "6c418e29edb92c56b999aa7016f3ecaf") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `bank_cards` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `accountNo` TEXT NOT NULL, `accountType` TEXT NOT NULL, `message` TEXT NOT NULL, `balance` REAL NOT NULL, `bankId` TEXT NOT NULL, `image` TEXT NOT NULL, `periodStart` INTEGER NOT NULL, `periodBalance` REAL NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `bank_movements` (`movementId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `cardId` TEXT NOT NULL, `amount` REAL NOT NULL, `account` TEXT NOT NULL, `type` TEXT NOT NULL, `dateTime` TEXT NOT NULL, `stamp` INTEGER NOT NULL, `purpose` TEXT NOT NULL, FOREIGN KEY(`cardId`) REFERENCES `bank_cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_bank_movements_cardId` ON `bank_movements` (`cardId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `visa_cards` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `accountNo` TEXT NOT NULL, `accountType` TEXT NOT NULL, `message` TEXT NOT NULL, `balance` REAL NOT NULL, `bankId` TEXT NOT NULL, `image` TEXT NOT NULL, `periodStart` INTEGER NOT NULL, `periodBalance` REAL NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `installment_plans` (`id` TEXT NOT NULL, `cardId` TEXT NOT NULL, `name` TEXT NOT NULL, `accountNo` TEXT NOT NULL, `amount` REAL NOT NULL, `count` INTEGER NOT NULL, `firstDate` TEXT NOT NULL, `dueDay` INTEGER NOT NULL, `kind` TEXT NOT NULL, `rate` REAL NOT NULL, `posted` INTEGER NOT NULL, `dueMode` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`cardId`) REFERENCES `bank_cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_installment_plans_cardId` ON `installment_plans` (`cardId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `salary_posts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` REAL NOT NULL, `dateTime` TEXT NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `sched_items` (`id` TEXT NOT NULL, `text` TEXT NOT NULL, `mode` INTEGER NOT NULL, `dt` TEXT NOT NULL, `repeat` INTEGER NOT NULL, `enabled` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `request_templates` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text` TEXT NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `request_min` (`id` INTEGER NOT NULL, `threshold` REAL NOT NULL, `dismissed` REAL NOT NULL, `hasDismissed` INTEGER NOT NULL, `snoozedUntil` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `transfer_fees` (`bankId` TEXT NOT NULL, `targetKey` TEXT NOT NULL, `mode` INTEGER NOT NULL, `value` REAL NOT NULL, PRIMARY KEY(`bankId`, `targetKey`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `admin_fees` (`cardId` TEXT NOT NULL, `amount` REAL NOT NULL, `mode` INTEGER NOT NULL, `history` TEXT NOT NULL, PRIMARY KEY(`cardId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `central_cards` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, PRIMARY KEY(`id`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `central_rules` (`id` TEXT NOT NULL, `centralCardId` TEXT NOT NULL, `text` TEXT NOT NULL, `kind` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`centralCardId`) REFERENCES `central_cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_central_rules_centralCardId` ON `central_rules` (`centralCardId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `central_manuals` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `centralCardId` TEXT NOT NULL, `amount` REAL NOT NULL, `dateTime` TEXT NOT NULL, `stamp` INTEGER NOT NULL, `purpose` TEXT NOT NULL, FOREIGN KEY(`centralCardId`) REFERENCES `central_cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_central_manuals_centralCardId` ON `central_manuals` (`centralCardId`)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'f7cea85f1778104f1c18e06c4fdb50df')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `bank_cards`")
        connection.execSQL("DROP TABLE IF EXISTS `bank_movements`")
        connection.execSQL("DROP TABLE IF EXISTS `visa_cards`")
        connection.execSQL("DROP TABLE IF EXISTS `installment_plans`")
        connection.execSQL("DROP TABLE IF EXISTS `salary_posts`")
        connection.execSQL("DROP TABLE IF EXISTS `sched_items`")
        connection.execSQL("DROP TABLE IF EXISTS `request_templates`")
        connection.execSQL("DROP TABLE IF EXISTS `request_min`")
        connection.execSQL("DROP TABLE IF EXISTS `transfer_fees`")
        connection.execSQL("DROP TABLE IF EXISTS `admin_fees`")
        connection.execSQL("DROP TABLE IF EXISTS `central_cards`")
        connection.execSQL("DROP TABLE IF EXISTS `central_rules`")
        connection.execSQL("DROP TABLE IF EXISTS `central_manuals`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        connection.execSQL("PRAGMA foreign_keys = ON")
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection):
          RoomOpenDelegate.ValidationResult {
        val _columnsBankCards: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsBankCards.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankCards.put("name", TableInfo.Column("name", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankCards.put("accountNo", TableInfo.Column("accountNo", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankCards.put("accountType", TableInfo.Column("accountType", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankCards.put("message", TableInfo.Column("message", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankCards.put("balance", TableInfo.Column("balance", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankCards.put("bankId", TableInfo.Column("bankId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankCards.put("image", TableInfo.Column("image", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankCards.put("periodStart", TableInfo.Column("periodStart", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBankCards.put("periodBalance", TableInfo.Column("periodBalance", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysBankCards: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesBankCards: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoBankCards: TableInfo = TableInfo("bank_cards", _columnsBankCards,
            _foreignKeysBankCards, _indicesBankCards)
        val _existingBankCards: TableInfo = read(connection, "bank_cards")
        if (!_infoBankCards.equals(_existingBankCards)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |bank_cards(com.amr.floosy.data.local.entity.BankCardEntity).
              | Expected:
              |""".trimMargin() + _infoBankCards + """
              |
              | Found:
              |""".trimMargin() + _existingBankCards)
        }
        val _columnsBankMovements: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsBankMovements.put("movementId", TableInfo.Column("movementId", "INTEGER", true, 1,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsBankMovements.put("cardId", TableInfo.Column("cardId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankMovements.put("amount", TableInfo.Column("amount", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankMovements.put("account", TableInfo.Column("account", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankMovements.put("type", TableInfo.Column("type", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankMovements.put("dateTime", TableInfo.Column("dateTime", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankMovements.put("stamp", TableInfo.Column("stamp", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsBankMovements.put("purpose", TableInfo.Column("purpose", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysBankMovements: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysBankMovements.add(TableInfo.ForeignKey("bank_cards", "CASCADE", "NO ACTION",
            listOf("cardId"), listOf("id")))
        val _indicesBankMovements: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesBankMovements.add(TableInfo.Index("index_bank_movements_cardId", false,
            listOf("cardId"), listOf("ASC")))
        val _infoBankMovements: TableInfo = TableInfo("bank_movements", _columnsBankMovements,
            _foreignKeysBankMovements, _indicesBankMovements)
        val _existingBankMovements: TableInfo = read(connection, "bank_movements")
        if (!_infoBankMovements.equals(_existingBankMovements)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |bank_movements(com.amr.floosy.data.local.entity.BankMovementEntity).
              | Expected:
              |""".trimMargin() + _infoBankMovements + """
              |
              | Found:
              |""".trimMargin() + _existingBankMovements)
        }
        val _columnsVisaCards: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsVisaCards.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVisaCards.put("name", TableInfo.Column("name", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVisaCards.put("accountNo", TableInfo.Column("accountNo", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVisaCards.put("accountType", TableInfo.Column("accountType", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVisaCards.put("message", TableInfo.Column("message", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVisaCards.put("balance", TableInfo.Column("balance", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVisaCards.put("bankId", TableInfo.Column("bankId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVisaCards.put("image", TableInfo.Column("image", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsVisaCards.put("periodStart", TableInfo.Column("periodStart", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsVisaCards.put("periodBalance", TableInfo.Column("periodBalance", "REAL", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysVisaCards: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesVisaCards: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoVisaCards: TableInfo = TableInfo("visa_cards", _columnsVisaCards,
            _foreignKeysVisaCards, _indicesVisaCards)
        val _existingVisaCards: TableInfo = read(connection, "visa_cards")
        if (!_infoVisaCards.equals(_existingVisaCards)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |visa_cards(com.amr.floosy.data.local.entity.VisaCardEntity).
              | Expected:
              |""".trimMargin() + _infoVisaCards + """
              |
              | Found:
              |""".trimMargin() + _existingVisaCards)
        }
        val _columnsInstallmentPlans: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsInstallmentPlans.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("cardId", TableInfo.Column("cardId", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("name", TableInfo.Column("name", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("accountNo", TableInfo.Column("accountNo", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("amount", TableInfo.Column("amount", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("count", TableInfo.Column("count", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("firstDate", TableInfo.Column("firstDate", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("dueDay", TableInfo.Column("dueDay", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("kind", TableInfo.Column("kind", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("rate", TableInfo.Column("rate", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("posted", TableInfo.Column("posted", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsInstallmentPlans.put("dueMode", TableInfo.Column("dueMode", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysInstallmentPlans: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysInstallmentPlans.add(TableInfo.ForeignKey("bank_cards", "CASCADE", "NO ACTION",
            listOf("cardId"), listOf("id")))
        val _indicesInstallmentPlans: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesInstallmentPlans.add(TableInfo.Index("index_installment_plans_cardId", false,
            listOf("cardId"), listOf("ASC")))
        val _infoInstallmentPlans: TableInfo = TableInfo("installment_plans",
            _columnsInstallmentPlans, _foreignKeysInstallmentPlans, _indicesInstallmentPlans)
        val _existingInstallmentPlans: TableInfo = read(connection, "installment_plans")
        if (!_infoInstallmentPlans.equals(_existingInstallmentPlans)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |installment_plans(com.amr.floosy.data.local.entity.InstallmentPlanEntity).
              | Expected:
              |""".trimMargin() + _infoInstallmentPlans + """
              |
              | Found:
              |""".trimMargin() + _existingInstallmentPlans)
        }
        val _columnsSalaryPosts: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSalaryPosts.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSalaryPosts.put("amount", TableInfo.Column("amount", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSalaryPosts.put("dateTime", TableInfo.Column("dateTime", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSalaryPosts: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSalaryPosts: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSalaryPosts: TableInfo = TableInfo("salary_posts", _columnsSalaryPosts,
            _foreignKeysSalaryPosts, _indicesSalaryPosts)
        val _existingSalaryPosts: TableInfo = read(connection, "salary_posts")
        if (!_infoSalaryPosts.equals(_existingSalaryPosts)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |salary_posts(com.amr.floosy.data.local.entity.SalaryPostEntity).
              | Expected:
              |""".trimMargin() + _infoSalaryPosts + """
              |
              | Found:
              |""".trimMargin() + _existingSalaryPosts)
        }
        val _columnsSchedItems: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSchedItems.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSchedItems.put("text", TableInfo.Column("text", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSchedItems.put("mode", TableInfo.Column("mode", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSchedItems.put("dt", TableInfo.Column("dt", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSchedItems.put("repeat", TableInfo.Column("repeat", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsSchedItems.put("enabled", TableInfo.Column("enabled", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSchedItems: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSchedItems: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSchedItems: TableInfo = TableInfo("sched_items", _columnsSchedItems,
            _foreignKeysSchedItems, _indicesSchedItems)
        val _existingSchedItems: TableInfo = read(connection, "sched_items")
        if (!_infoSchedItems.equals(_existingSchedItems)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |sched_items(com.amr.floosy.data.local.entity.SchedItemEntity).
              | Expected:
              |""".trimMargin() + _infoSchedItems + """
              |
              | Found:
              |""".trimMargin() + _existingSchedItems)
        }
        val _columnsRequestTemplates: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsRequestTemplates.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsRequestTemplates.put("text", TableInfo.Column("text", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysRequestTemplates: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesRequestTemplates: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoRequestTemplates: TableInfo = TableInfo("request_templates",
            _columnsRequestTemplates, _foreignKeysRequestTemplates, _indicesRequestTemplates)
        val _existingRequestTemplates: TableInfo = read(connection, "request_templates")
        if (!_infoRequestTemplates.equals(_existingRequestTemplates)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |request_templates(com.amr.floosy.data.local.entity.RequestTemplateEntity).
              | Expected:
              |""".trimMargin() + _infoRequestTemplates + """
              |
              | Found:
              |""".trimMargin() + _existingRequestTemplates)
        }
        val _columnsRequestMin: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsRequestMin.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsRequestMin.put("threshold", TableInfo.Column("threshold", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsRequestMin.put("dismissed", TableInfo.Column("dismissed", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsRequestMin.put("hasDismissed", TableInfo.Column("hasDismissed", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsRequestMin.put("snoozedUntil", TableInfo.Column("snoozedUntil", "INTEGER", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysRequestMin: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesRequestMin: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoRequestMin: TableInfo = TableInfo("request_min", _columnsRequestMin,
            _foreignKeysRequestMin, _indicesRequestMin)
        val _existingRequestMin: TableInfo = read(connection, "request_min")
        if (!_infoRequestMin.equals(_existingRequestMin)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |request_min(com.amr.floosy.data.local.entity.RequestMinEntity).
              | Expected:
              |""".trimMargin() + _infoRequestMin + """
              |
              | Found:
              |""".trimMargin() + _existingRequestMin)
        }
        val _columnsTransferFees: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsTransferFees.put("bankId", TableInfo.Column("bankId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTransferFees.put("targetKey", TableInfo.Column("targetKey", "TEXT", true, 2, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTransferFees.put("mode", TableInfo.Column("mode", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsTransferFees.put("value", TableInfo.Column("value", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysTransferFees: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesTransferFees: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoTransferFees: TableInfo = TableInfo("transfer_fees", _columnsTransferFees,
            _foreignKeysTransferFees, _indicesTransferFees)
        val _existingTransferFees: TableInfo = read(connection, "transfer_fees")
        if (!_infoTransferFees.equals(_existingTransferFees)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |transfer_fees(com.amr.floosy.data.local.entity.TransferFeeEntity).
              | Expected:
              |""".trimMargin() + _infoTransferFees + """
              |
              | Found:
              |""".trimMargin() + _existingTransferFees)
        }
        val _columnsAdminFees: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAdminFees.put("cardId", TableInfo.Column("cardId", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdminFees.put("amount", TableInfo.Column("amount", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdminFees.put("mode", TableInfo.Column("mode", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsAdminFees.put("history", TableInfo.Column("history", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAdminFees: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAdminFees: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAdminFees: TableInfo = TableInfo("admin_fees", _columnsAdminFees,
            _foreignKeysAdminFees, _indicesAdminFees)
        val _existingAdminFees: TableInfo = read(connection, "admin_fees")
        if (!_infoAdminFees.equals(_existingAdminFees)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |admin_fees(com.amr.floosy.data.local.entity.AdminFeeEntity).
              | Expected:
              |""".trimMargin() + _infoAdminFees + """
              |
              | Found:
              |""".trimMargin() + _existingAdminFees)
        }
        val _columnsCentralCards: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCentralCards.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCentralCards.put("name", TableInfo.Column("name", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCentralCards: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesCentralCards: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoCentralCards: TableInfo = TableInfo("central_cards", _columnsCentralCards,
            _foreignKeysCentralCards, _indicesCentralCards)
        val _existingCentralCards: TableInfo = read(connection, "central_cards")
        if (!_infoCentralCards.equals(_existingCentralCards)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |central_cards(com.amr.floosy.data.local.entity.CentralCardEntity).
              | Expected:
              |""".trimMargin() + _infoCentralCards + """
              |
              | Found:
              |""".trimMargin() + _existingCentralCards)
        }
        val _columnsCentralRules: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCentralRules.put("id", TableInfo.Column("id", "TEXT", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCentralRules.put("centralCardId", TableInfo.Column("centralCardId", "TEXT", true, 0,
            null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCentralRules.put("text", TableInfo.Column("text", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCentralRules.put("kind", TableInfo.Column("kind", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCentralRules: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysCentralRules.add(TableInfo.ForeignKey("central_cards", "CASCADE", "NO ACTION",
            listOf("centralCardId"), listOf("id")))
        val _indicesCentralRules: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesCentralRules.add(TableInfo.Index("index_central_rules_centralCardId", false,
            listOf("centralCardId"), listOf("ASC")))
        val _infoCentralRules: TableInfo = TableInfo("central_rules", _columnsCentralRules,
            _foreignKeysCentralRules, _indicesCentralRules)
        val _existingCentralRules: TableInfo = read(connection, "central_rules")
        if (!_infoCentralRules.equals(_existingCentralRules)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |central_rules(com.amr.floosy.data.local.entity.CentralRuleEntity).
              | Expected:
              |""".trimMargin() + _infoCentralRules + """
              |
              | Found:
              |""".trimMargin() + _existingCentralRules)
        }
        val _columnsCentralManuals: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsCentralManuals.put("id", TableInfo.Column("id", "INTEGER", true, 1, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCentralManuals.put("centralCardId", TableInfo.Column("centralCardId", "TEXT", true,
            0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsCentralManuals.put("amount", TableInfo.Column("amount", "REAL", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCentralManuals.put("dateTime", TableInfo.Column("dateTime", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCentralManuals.put("stamp", TableInfo.Column("stamp", "INTEGER", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        _columnsCentralManuals.put("purpose", TableInfo.Column("purpose", "TEXT", true, 0, null,
            TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysCentralManuals: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        _foreignKeysCentralManuals.add(TableInfo.ForeignKey("central_cards", "CASCADE", "NO ACTION",
            listOf("centralCardId"), listOf("id")))
        val _indicesCentralManuals: MutableSet<TableInfo.Index> = mutableSetOf()
        _indicesCentralManuals.add(TableInfo.Index("index_central_manuals_centralCardId", false,
            listOf("centralCardId"), listOf("ASC")))
        val _infoCentralManuals: TableInfo = TableInfo("central_manuals", _columnsCentralManuals,
            _foreignKeysCentralManuals, _indicesCentralManuals)
        val _existingCentralManuals: TableInfo = read(connection, "central_manuals")
        if (!_infoCentralManuals.equals(_existingCentralManuals)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |central_manuals(com.amr.floosy.data.local.entity.CentralManualEntity).
              | Expected:
              |""".trimMargin() + _infoCentralManuals + """
              |
              | Found:
              |""".trimMargin() + _existingCentralManuals)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "bank_cards", "bank_movements",
        "visa_cards", "installment_plans", "salary_posts", "sched_items", "request_templates",
        "request_min", "transfer_fees", "admin_fees", "central_cards", "central_rules",
        "central_manuals")
  }

  public override fun clearAllTables() {
    super.performClear(true, "bank_cards", "bank_movements", "visa_cards", "installment_plans",
        "salary_posts", "sched_items", "request_templates", "request_min", "transfer_fees",
        "admin_fees", "central_cards", "central_rules", "central_manuals")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(BankCardDao::class, BankCardDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(BankMovementDao::class, BankMovementDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(VisaCardDao::class, VisaCardDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(InstallmentPlanDao::class,
        InstallmentPlanDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(SalaryPostDao::class, SalaryPostDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(SchedItemDao::class, SchedItemDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(RequestTemplateDao::class,
        RequestTemplateDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(RequestMinDao::class, RequestMinDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(TransferFeeDao::class, TransferFeeDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(AdminFeeDao::class, AdminFeeDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(CentralCardDao::class, CentralCardDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(CentralRuleDao::class, CentralRuleDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(CentralManualDao::class, CentralManualDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override
      fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>):
      List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun bankCardDao(): BankCardDao = _bankCardDao.value

  public override fun bankMovementDao(): BankMovementDao = _bankMovementDao.value

  public override fun visaCardDao(): VisaCardDao = _visaCardDao.value

  public override fun installmentPlanDao(): InstallmentPlanDao = _installmentPlanDao.value

  public override fun salaryPostDao(): SalaryPostDao = _salaryPostDao.value

  public override fun schedItemDao(): SchedItemDao = _schedItemDao.value

  public override fun requestTemplateDao(): RequestTemplateDao = _requestTemplateDao.value

  public override fun requestMinDao(): RequestMinDao = _requestMinDao.value

  public override fun transferFeeDao(): TransferFeeDao = _transferFeeDao.value

  public override fun adminFeeDao(): AdminFeeDao = _adminFeeDao.value

  public override fun centralCardDao(): CentralCardDao = _centralCardDao.value

  public override fun centralRuleDao(): CentralRuleDao = _centralRuleDao.value

  public override fun centralManualDao(): CentralManualDao = _centralManualDao.value
}
