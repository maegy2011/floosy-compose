package com.amr.floosy.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.amr.floosy.data.local.dao.AdminFeeDao
import com.amr.floosy.data.local.dao.BalanceAlertDao
import com.amr.floosy.data.local.dao.BankCardDao
import com.amr.floosy.data.local.dao.BankMovementDao
import com.amr.floosy.data.local.dao.BankTileDao
import com.amr.floosy.data.local.dao.CentralCardDao
import com.amr.floosy.data.local.dao.CentralManualDao
import com.amr.floosy.data.local.dao.CentralRuleDao
import com.amr.floosy.data.local.dao.HomeTileDao
import com.amr.floosy.data.local.dao.InstallmentPlanDao
import com.amr.floosy.data.local.dao.NearMissDao
import com.amr.floosy.data.local.dao.OpModeDao
import com.amr.floosy.data.local.dao.OpMonthDao
import com.amr.floosy.data.local.dao.SalaryNoteDao
import com.amr.floosy.data.local.dao.InstallmentPostedDao
import com.amr.floosy.data.local.dao.CardTextDao
import com.amr.floosy.data.local.dao.DebtTemplateDao
import com.amr.floosy.data.local.dao.VisaMonthOpDao
import com.amr.floosy.data.local.dao.OpeningDao
import com.amr.floosy.data.local.dao.RequestMinDao
import com.amr.floosy.data.local.dao.RequestTemplateDao
import com.amr.floosy.data.local.dao.SalaryPostDao
import com.amr.floosy.data.local.dao.SchedItemDao
import com.amr.floosy.data.local.dao.SmsIgnoreDao
import com.amr.floosy.data.local.dao.SmsRuleDao
import com.amr.floosy.data.local.dao.TransferFeeDao
import com.amr.floosy.data.local.dao.VisaCardDao
import com.amr.floosy.data.local.entity.AdminFeeEntity
import com.amr.floosy.data.local.entity.BalanceAlertEntity
import com.amr.floosy.data.local.entity.BankCardEntity
import com.amr.floosy.data.local.entity.BankMovementEntity
import com.amr.floosy.data.local.entity.BankTileEntity
import com.amr.floosy.data.local.entity.CentralCardEntity
import com.amr.floosy.data.local.entity.CentralManualEntity
import com.amr.floosy.data.local.entity.CentralRuleEntity
import com.amr.floosy.data.local.entity.HomeTileEntity
import com.amr.floosy.data.local.entity.InstallmentPlanEntity
import com.amr.floosy.data.local.entity.NearMissEntity
import com.amr.floosy.data.local.entity.OpModeEntity
import com.amr.floosy.data.local.entity.OpMonthEntity
import com.amr.floosy.data.local.entity.SalaryNoteEntity
import com.amr.floosy.data.local.entity.InstallmentPostedEntity
import com.amr.floosy.data.local.entity.CardTextEntity
import com.amr.floosy.data.local.entity.DebtTemplateEntity
import com.amr.floosy.data.local.entity.VisaMonthOpEntity
import com.amr.floosy.data.local.entity.OpeningEntity
import com.amr.floosy.data.local.entity.RequestMinEntity
import com.amr.floosy.data.local.entity.RequestTemplateEntity
import com.amr.floosy.data.local.entity.SalaryPostEntity
import com.amr.floosy.data.local.entity.SchedItemEntity
import com.amr.floosy.data.local.entity.SmsIgnoreEntity
import com.amr.floosy.data.local.entity.SmsRuleEntity
import com.amr.floosy.data.local.entity.TransferFeeEntity
import com.amr.floosy.data.local.entity.VisaCardEntity

@Database(
    entities = [
        BankCardEntity::class,
        BankMovementEntity::class,
        VisaCardEntity::class,
        InstallmentPlanEntity::class,
        SalaryPostEntity::class,
        SchedItemEntity::class,
        RequestTemplateEntity::class,
        RequestMinEntity::class,
        TransferFeeEntity::class,
        AdminFeeEntity::class,
        CentralCardEntity::class,
        CentralRuleEntity::class,
        CentralManualEntity::class,
        SmsRuleEntity::class,
        NearMissEntity::class,
        BalanceAlertEntity::class,
        HomeTileEntity::class,
        OpeningEntity::class,
        SmsIgnoreEntity::class,
        OpModeEntity::class,
        OpMonthEntity::class,
        SalaryNoteEntity::class,
        InstallmentPostedEntity::class,
        CardTextEntity::class,
        DebtTemplateEntity::class,
        VisaMonthOpEntity::class,
        BankTileEntity::class
    ],
    version = 6,
    exportSchema = false
)
abstract class FloosyDatabase : RoomDatabase() {
    abstract fun bankCardDao(): BankCardDao
    abstract fun bankMovementDao(): BankMovementDao
    abstract fun visaCardDao(): VisaCardDao
    abstract fun installmentPlanDao(): InstallmentPlanDao
    abstract fun salaryPostDao(): SalaryPostDao
    abstract fun schedItemDao(): SchedItemDao
    abstract fun requestTemplateDao(): RequestTemplateDao
    abstract fun requestMinDao(): RequestMinDao
    abstract fun transferFeeDao(): TransferFeeDao
    abstract fun adminFeeDao(): AdminFeeDao
    abstract fun centralCardDao(): CentralCardDao
    abstract fun centralRuleDao(): CentralRuleDao
    abstract fun centralManualDao(): CentralManualDao
    abstract fun smsRuleDao(): SmsRuleDao
    abstract fun nearMissDao(): NearMissDao
    abstract fun balanceAlertDao(): BalanceAlertDao
    abstract fun homeTileDao(): HomeTileDao
    abstract fun openingDao(): OpeningDao
    abstract fun smsIgnoreDao(): SmsIgnoreDao
    abstract fun opModeDao(): OpModeDao
    abstract fun opMonthDao(): OpMonthDao
    abstract fun salaryNoteDao(): SalaryNoteDao
    abstract fun installmentPostedDao(): InstallmentPostedDao
    abstract fun cardTextDao(): CardTextDao
    abstract fun debtTemplateDao(): DebtTemplateDao
    abstract fun visaMonthOpDao(): VisaMonthOpDao
    abstract fun bankTileDao(): BankTileDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `sms_rules` (`id` TEXT NOT NULL, `cardId` TEXT NOT NULL, `text` TEXT NOT NULL, `kind` TEXT NOT NULL, `created` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sms_rules_cardId` ON `sms_rules` (`cardId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `near_miss` (`id` TEXT NOT NULL, `scope` TEXT NOT NULL, `ruleId` TEXT NOT NULL, `body` TEXT NOT NULL, `stamp` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_near_miss_scope` ON `near_miss` (`scope`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `balance_alerts` (`id` TEXT NOT NULL, `bank` TEXT NOT NULL, `account` TEXT NOT NULL, `amount` REAL NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `home_tiles` (`id` TEXT NOT NULL, `type` INTEGER NOT NULL, `title` TEXT NOT NULL, `refId` TEXT NOT NULL, `iconPath` TEXT NOT NULL, `iconRes` INTEGER NOT NULL, `position` INTEGER NOT NULL, `locked` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `openings` (`scope` TEXT NOT NULL, `start` INTEGER NOT NULL, `balance` REAL NOT NULL, PRIMARY KEY(`scope`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `sms_ignores` (`key` TEXT NOT NULL, `stamp` INTEGER NOT NULL, PRIMARY KEY(`key`))")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `op_modes` (`id` TEXT NOT NULL, `bank` TEXT NOT NULL, `opKey` TEXT NOT NULL, `mode` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `op_months` (`id` TEXT NOT NULL, `cardId` TEXT NOT NULL, `opKey` TEXT NOT NULL, `month` TEXT NOT NULL, PRIMARY KEY(`id`))")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `salary_notes` (`key` TEXT NOT NULL, `year` INTEGER NOT NULL, `month` INTEGER NOT NULL, `note` TEXT NOT NULL, PRIMARY KEY(`key`))")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `installment_posted` (`id` TEXT NOT NULL, `planId` TEXT NOT NULL, `cardId` TEXT NOT NULL, `seq` INTEGER NOT NULL, `amount` REAL NOT NULL, `dateTime` TEXT NOT NULL, `stamp` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_installment_posted_planId` ON `installment_posted` (`planId`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `card_texts` (`id` TEXT NOT NULL, `bank` TEXT NOT NULL, `account4` TEXT NOT NULL, `balance` REAL NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `debt_templates` (`cardId` TEXT NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`cardId`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `visa_month_ops` (`id` TEXT NOT NULL, `cardId` TEXT NOT NULL, `monthKey` TEXT NOT NULL, `amount` REAL NOT NULL, `account` TEXT NOT NULL, `type` TEXT NOT NULL, `dateTime` TEXT NOT NULL, `stamp` INTEGER NOT NULL, `body` TEXT NOT NULL, `ruleId` TEXT NOT NULL, `sender` TEXT NOT NULL, PRIMARY KEY(`id`))")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_visa_month_ops_cardId` ON `visa_month_ops` (`cardId`)")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `bank_tiles` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `iconPath` TEXT NOT NULL, `account4` TEXT NOT NULL, `cardPath` TEXT NOT NULL, `cards` TEXT NOT NULL, `accounts` TEXT NOT NULL, PRIMARY KEY(`id`))")
    }
}
