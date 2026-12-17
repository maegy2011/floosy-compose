package com.amr.floosy.di

import com.amr.floosy.data.repository.AdminFeeRepositoryImpl
import com.amr.floosy.data.repository.BalanceAlertRepositoryImpl
import com.amr.floosy.data.repository.BankCardRepositoryImpl
import com.amr.floosy.data.repository.BankMovementRepositoryImpl
import com.amr.floosy.data.repository.BankTileRepositoryImpl
import com.amr.floosy.data.repository.CentralCardRepositoryImpl
import com.amr.floosy.data.repository.CentralManualRepositoryImpl
import com.amr.floosy.data.repository.CentralRuleRepositoryImpl
import com.amr.floosy.data.repository.HomeTileRepositoryImpl
import com.amr.floosy.data.repository.InstallmentPlanRepositoryImpl
import com.amr.floosy.data.repository.NearMissRepositoryImpl
import com.amr.floosy.data.repository.OpModeRepositoryImpl
import com.amr.floosy.data.repository.OpMonthRepositoryImpl
import com.amr.floosy.data.repository.SalaryNoteRepositoryImpl
import com.amr.floosy.data.repository.InstallmentPostedRepositoryImpl
import com.amr.floosy.data.repository.CardTextRepositoryImpl
import com.amr.floosy.data.repository.DebtTemplateRepositoryImpl
import com.amr.floosy.data.repository.VisaMonthOpRepositoryImpl
import com.amr.floosy.data.repository.OpeningRepositoryImpl
import com.amr.floosy.data.repository.RequestMinRepositoryImpl
import com.amr.floosy.data.repository.RequestTemplateRepositoryImpl
import com.amr.floosy.data.repository.SalaryPostRepositoryImpl
import com.amr.floosy.data.repository.SchedItemRepositoryImpl
import com.amr.floosy.data.repository.SmsIgnoreRepositoryImpl
import com.amr.floosy.data.repository.SmsRuleRepositoryImpl
import com.amr.floosy.data.repository.TransferFeeRepositoryImpl
import com.amr.floosy.data.repository.VisaCardRepositoryImpl
import com.amr.floosy.domain.repository.AdminFeeRepository
import com.amr.floosy.domain.repository.BalanceAlertRepository
import com.amr.floosy.domain.repository.BankCardRepository
import com.amr.floosy.domain.repository.BankMovementRepository
import com.amr.floosy.domain.repository.BankTileRepository
import com.amr.floosy.domain.repository.CentralCardRepository
import com.amr.floosy.domain.repository.CentralManualRepository
import com.amr.floosy.domain.repository.CentralRuleRepository
import com.amr.floosy.domain.repository.HomeTileRepository
import com.amr.floosy.domain.repository.InstallmentPlanRepository
import com.amr.floosy.domain.repository.NearMissRepository
import com.amr.floosy.domain.repository.OpModeRepository
import com.amr.floosy.domain.repository.OpMonthRepository
import com.amr.floosy.domain.repository.SalaryNoteRepository
import com.amr.floosy.domain.repository.InstallmentPostedRepository
import com.amr.floosy.domain.repository.CardTextRepository
import com.amr.floosy.domain.repository.DebtTemplateRepository
import com.amr.floosy.domain.repository.VisaMonthOpRepository
import com.amr.floosy.domain.repository.OpeningRepository
import com.amr.floosy.domain.repository.RequestMinRepository
import com.amr.floosy.domain.repository.RequestTemplateRepository
import com.amr.floosy.domain.repository.SalaryPostRepository
import com.amr.floosy.domain.repository.SchedItemRepository
import com.amr.floosy.domain.repository.SmsIgnoreRepository
import com.amr.floosy.domain.repository.SmsRuleRepository
import com.amr.floosy.domain.repository.TransferFeeRepository
import com.amr.floosy.domain.repository.VisaCardRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindBankCard(impl: BankCardRepositoryImpl): BankCardRepository
    @Binds @Singleton abstract fun bindBankMovement(impl: BankMovementRepositoryImpl): BankMovementRepository
    @Binds @Singleton abstract fun bindVisaCard(impl: VisaCardRepositoryImpl): VisaCardRepository
    @Binds @Singleton abstract fun bindInstallmentPlan(impl: InstallmentPlanRepositoryImpl): InstallmentPlanRepository
    @Binds @Singleton abstract fun bindSalaryPost(impl: SalaryPostRepositoryImpl): SalaryPostRepository
    @Binds @Singleton abstract fun bindSchedItem(impl: SchedItemRepositoryImpl): SchedItemRepository
    @Binds @Singleton abstract fun bindRequestTemplate(impl: RequestTemplateRepositoryImpl): RequestTemplateRepository
    @Binds @Singleton abstract fun bindRequestMin(impl: RequestMinRepositoryImpl): RequestMinRepository
    @Binds @Singleton abstract fun bindTransferFee(impl: TransferFeeRepositoryImpl): TransferFeeRepository
    @Binds @Singleton abstract fun bindAdminFee(impl: AdminFeeRepositoryImpl): AdminFeeRepository
    @Binds @Singleton abstract fun bindCentralCard(impl: CentralCardRepositoryImpl): CentralCardRepository
    @Binds @Singleton abstract fun bindCentralRule(impl: CentralRuleRepositoryImpl): CentralRuleRepository
    @Binds @Singleton abstract fun bindCentralManual(impl: CentralManualRepositoryImpl): CentralManualRepository
    @Binds @Singleton abstract fun bindSmsRule(impl: SmsRuleRepositoryImpl): SmsRuleRepository
    @Binds @Singleton abstract fun bindNearMiss(impl: NearMissRepositoryImpl): NearMissRepository
    @Binds @Singleton abstract fun bindBalanceAlert(impl: BalanceAlertRepositoryImpl): BalanceAlertRepository
    @Binds @Singleton abstract fun bindHomeTile(impl: HomeTileRepositoryImpl): HomeTileRepository
    @Binds @Singleton abstract fun bindOpening(impl: OpeningRepositoryImpl): OpeningRepository
    @Binds @Singleton abstract fun bindSmsIgnore(impl: SmsIgnoreRepositoryImpl): SmsIgnoreRepository
    @Binds @Singleton abstract fun bindOpMode(impl: OpModeRepositoryImpl): OpModeRepository
    @Binds @Singleton abstract fun bindOpMonth(impl: OpMonthRepositoryImpl): OpMonthRepository
    @Binds @Singleton abstract fun bindSalaryNote(impl: SalaryNoteRepositoryImpl): SalaryNoteRepository
    @Binds @Singleton abstract fun bindInstallmentPosted(impl: InstallmentPostedRepositoryImpl): InstallmentPostedRepository
    @Binds @Singleton abstract fun bindCardText(impl: CardTextRepositoryImpl): CardTextRepository
    @Binds @Singleton abstract fun bindDebtTemplate(impl: DebtTemplateRepositoryImpl): DebtTemplateRepository
    @Binds @Singleton abstract fun bindVisaMonthOp(impl: VisaMonthOpRepositoryImpl): VisaMonthOpRepository
    @Binds @Singleton abstract fun bindBankTile(impl: BankTileRepositoryImpl): BankTileRepository
}
