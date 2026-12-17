package com.amr.floosy.di

import android.content.Context
import androidx.room.Room
import com.amr.floosy.data.local.FloosyDatabase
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
        Room.databaseBuilder(context, FloosyDatabase::class.java, "floosy.db").build()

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
}