package com.amr.floosy.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.amr.floosy.data.local.dao.AdminFeeDao
import com.amr.floosy.data.local.dao.BankCardDao
import com.amr.floosy.data.local.dao.BankMovementDao
import com.amr.floosy.data.local.dao.CentralCardDao
import com.amr.floosy.data.local.dao.CentralManualDao
import com.amr.floosy.data.local.dao.CentralRuleDao
import com.amr.floosy.data.local.dao.InstallmentPlanDao
import com.amr.floosy.data.local.dao.RequestMinDao
import com.amr.floosy.data.local.dao.RequestTemplateDao
import com.amr.floosy.data.local.dao.SalaryPostDao
import com.amr.floosy.data.local.dao.SchedItemDao
import com.amr.floosy.data.local.dao.TransferFeeDao
import com.amr.floosy.data.local.dao.VisaCardDao
import com.amr.floosy.data.local.entity.AdminFeeEntity
import com.amr.floosy.data.local.entity.BankCardEntity
import com.amr.floosy.data.local.entity.BankMovementEntity
import com.amr.floosy.data.local.entity.CentralCardEntity
import com.amr.floosy.data.local.entity.CentralManualEntity
import com.amr.floosy.data.local.entity.CentralRuleEntity
import com.amr.floosy.data.local.entity.InstallmentPlanEntity
import com.amr.floosy.data.local.entity.RequestMinEntity
import com.amr.floosy.data.local.entity.RequestTemplateEntity
import com.amr.floosy.data.local.entity.SalaryPostEntity
import com.amr.floosy.data.local.entity.SchedItemEntity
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
        CentralManualEntity::class
    ],
    version = 1,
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
}