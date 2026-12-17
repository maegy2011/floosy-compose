package com.amr.floosy.di

import android.content.Context
import androidx.room.Room
import com.amr.floosy.data.local.FloosyDatabase
import com.amr.floosy.data.local.MIGRATION_1_2
import com.amr.floosy.data.local.MIGRATION_2_3
import com.amr.floosy.data.local.MIGRATION_3_4
import com.amr.floosy.data.local.MIGRATION_4_5
import com.amr.floosy.data.local.MIGRATION_5_6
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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FloosyDatabase =
        Room.databaseBuilder(context, FloosyDatabase::class.java, "floosy.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
            .build()

    @Provides fun provideBankCardDao(db: FloosyDatabase): BankCardDao = db.bankCardDao()
    @Provides fun provideBankMovementDao(db: FloosyDatabase): BankMovementDao = db.bankMovementDao()
    @Provides fun provideVisaCardDao(db: FloosyDatabase): VisaCardDao = db.visaCardDao()
    @Provides fun provideInstallmentPlanDao(db: FloosyDatabase): InstallmentPlanDao = db.installmentPlanDao()
    @Provides fun provideSalaryPostDao(db: FloosyDatabase): SalaryPostDao = db.salaryPostDao()
    @Provides fun provideSchedItemDao(db: FloosyDatabase): SchedItemDao = db.schedItemDao()
    @Provides fun provideRequestTemplateDao(db: FloosyDatabase): RequestTemplateDao = db.requestTemplateDao()
    @Provides fun provideRequestMinDao(db: FloosyDatabase): RequestMinDao = db.requestMinDao()
    @Provides fun provideTransferFeeDao(db: FloosyDatabase): TransferFeeDao = db.transferFeeDao()
    @Provides fun provideAdminFeeDao(db: FloosyDatabase): AdminFeeDao = db.adminFeeDao()
    @Provides fun provideCentralCardDao(db: FloosyDatabase): CentralCardDao = db.centralCardDao()
    @Provides fun provideCentralRuleDao(db: FloosyDatabase): CentralRuleDao = db.centralRuleDao()
    @Provides fun provideCentralManualDao(db: FloosyDatabase): CentralManualDao = db.centralManualDao()
    @Provides fun provideSmsRuleDao(db: FloosyDatabase): SmsRuleDao = db.smsRuleDao()
    @Provides fun provideNearMissDao(db: FloosyDatabase): NearMissDao = db.nearMissDao()
    @Provides fun provideBalanceAlertDao(db: FloosyDatabase): BalanceAlertDao = db.balanceAlertDao()
    @Provides fun provideHomeTileDao(db: FloosyDatabase): HomeTileDao = db.homeTileDao()
    @Provides fun provideOpeningDao(db: FloosyDatabase): OpeningDao = db.openingDao()
    @Provides fun provideSmsIgnoreDao(db: FloosyDatabase): SmsIgnoreDao = db.smsIgnoreDao()
    @Provides fun provideOpModeDao(db: FloosyDatabase): OpModeDao = db.opModeDao()
    @Provides fun provideOpMonthDao(db: FloosyDatabase): OpMonthDao = db.opMonthDao()
    @Provides fun provideSalaryNoteDao(db: FloosyDatabase): SalaryNoteDao = db.salaryNoteDao()
    @Provides fun provideInstallmentPostedDao(db: FloosyDatabase): InstallmentPostedDao = db.installmentPostedDao()
    @Provides fun provideCardTextDao(db: FloosyDatabase): CardTextDao = db.cardTextDao()
    @Provides fun provideDebtTemplateDao(db: FloosyDatabase): DebtTemplateDao = db.debtTemplateDao()
    @Provides fun provideVisaMonthOpDao(db: FloosyDatabase): VisaMonthOpDao = db.visaMonthOpDao()
    @Provides fun provideBankTileDao(db: FloosyDatabase): BankTileDao = db.bankTileDao()
}
