package com.amr.floosy.data.migration;

import android.content.Context;
import com.amr.floosy.domain.repository.AdminFeeRepository;
import com.amr.floosy.domain.repository.BankCardRepository;
import com.amr.floosy.domain.repository.BankMovementRepository;
import com.amr.floosy.domain.repository.CentralCardRepository;
import com.amr.floosy.domain.repository.CentralManualRepository;
import com.amr.floosy.domain.repository.CentralRuleRepository;
import com.amr.floosy.domain.repository.InstallmentPlanRepository;
import com.amr.floosy.domain.repository.RequestMinRepository;
import com.amr.floosy.domain.repository.RequestTemplateRepository;
import com.amr.floosy.domain.repository.SalaryPostRepository;
import com.amr.floosy.domain.repository.SchedItemRepository;
import com.amr.floosy.domain.repository.TransferFeeRepository;
import com.amr.floosy.domain.repository.VisaCardRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation",
    "nullness:initialization.field.uninitialized"
})
public final class MigrationManager_Factory implements Factory<MigrationManager> {
  private final Provider<Context> contextProvider;

  private final Provider<BankCardRepository> bankCardRepositoryProvider;

  private final Provider<BankMovementRepository> bankMovementRepositoryProvider;

  private final Provider<VisaCardRepository> visaCardRepositoryProvider;

  private final Provider<InstallmentPlanRepository> installmentPlanRepositoryProvider;

  private final Provider<SalaryPostRepository> salaryPostRepositoryProvider;

  private final Provider<SchedItemRepository> schedItemRepositoryProvider;

  private final Provider<RequestTemplateRepository> requestTemplateRepositoryProvider;

  private final Provider<RequestMinRepository> requestMinRepositoryProvider;

  private final Provider<TransferFeeRepository> transferFeeRepositoryProvider;

  private final Provider<AdminFeeRepository> adminFeeRepositoryProvider;

  private final Provider<CentralCardRepository> centralCardRepositoryProvider;

  private final Provider<CentralRuleRepository> centralRuleRepositoryProvider;

  private final Provider<CentralManualRepository> centralManualRepositoryProvider;

  public MigrationManager_Factory(Provider<Context> contextProvider,
      Provider<BankCardRepository> bankCardRepositoryProvider,
      Provider<BankMovementRepository> bankMovementRepositoryProvider,
      Provider<VisaCardRepository> visaCardRepositoryProvider,
      Provider<InstallmentPlanRepository> installmentPlanRepositoryProvider,
      Provider<SalaryPostRepository> salaryPostRepositoryProvider,
      Provider<SchedItemRepository> schedItemRepositoryProvider,
      Provider<RequestTemplateRepository> requestTemplateRepositoryProvider,
      Provider<RequestMinRepository> requestMinRepositoryProvider,
      Provider<TransferFeeRepository> transferFeeRepositoryProvider,
      Provider<AdminFeeRepository> adminFeeRepositoryProvider,
      Provider<CentralCardRepository> centralCardRepositoryProvider,
      Provider<CentralRuleRepository> centralRuleRepositoryProvider,
      Provider<CentralManualRepository> centralManualRepositoryProvider) {
    this.contextProvider = contextProvider;
    this.bankCardRepositoryProvider = bankCardRepositoryProvider;
    this.bankMovementRepositoryProvider = bankMovementRepositoryProvider;
    this.visaCardRepositoryProvider = visaCardRepositoryProvider;
    this.installmentPlanRepositoryProvider = installmentPlanRepositoryProvider;
    this.salaryPostRepositoryProvider = salaryPostRepositoryProvider;
    this.schedItemRepositoryProvider = schedItemRepositoryProvider;
    this.requestTemplateRepositoryProvider = requestTemplateRepositoryProvider;
    this.requestMinRepositoryProvider = requestMinRepositoryProvider;
    this.transferFeeRepositoryProvider = transferFeeRepositoryProvider;
    this.adminFeeRepositoryProvider = adminFeeRepositoryProvider;
    this.centralCardRepositoryProvider = centralCardRepositoryProvider;
    this.centralRuleRepositoryProvider = centralRuleRepositoryProvider;
    this.centralManualRepositoryProvider = centralManualRepositoryProvider;
  }

  @Override
  public MigrationManager get() {
    return newInstance(contextProvider.get(), bankCardRepositoryProvider.get(), bankMovementRepositoryProvider.get(), visaCardRepositoryProvider.get(), installmentPlanRepositoryProvider.get(), salaryPostRepositoryProvider.get(), schedItemRepositoryProvider.get(), requestTemplateRepositoryProvider.get(), requestMinRepositoryProvider.get(), transferFeeRepositoryProvider.get(), adminFeeRepositoryProvider.get(), centralCardRepositoryProvider.get(), centralRuleRepositoryProvider.get(), centralManualRepositoryProvider.get());
  }

  public static MigrationManager_Factory create(Provider<Context> contextProvider,
      Provider<BankCardRepository> bankCardRepositoryProvider,
      Provider<BankMovementRepository> bankMovementRepositoryProvider,
      Provider<VisaCardRepository> visaCardRepositoryProvider,
      Provider<InstallmentPlanRepository> installmentPlanRepositoryProvider,
      Provider<SalaryPostRepository> salaryPostRepositoryProvider,
      Provider<SchedItemRepository> schedItemRepositoryProvider,
      Provider<RequestTemplateRepository> requestTemplateRepositoryProvider,
      Provider<RequestMinRepository> requestMinRepositoryProvider,
      Provider<TransferFeeRepository> transferFeeRepositoryProvider,
      Provider<AdminFeeRepository> adminFeeRepositoryProvider,
      Provider<CentralCardRepository> centralCardRepositoryProvider,
      Provider<CentralRuleRepository> centralRuleRepositoryProvider,
      Provider<CentralManualRepository> centralManualRepositoryProvider) {
    return new MigrationManager_Factory(contextProvider, bankCardRepositoryProvider, bankMovementRepositoryProvider, visaCardRepositoryProvider, installmentPlanRepositoryProvider, salaryPostRepositoryProvider, schedItemRepositoryProvider, requestTemplateRepositoryProvider, requestMinRepositoryProvider, transferFeeRepositoryProvider, adminFeeRepositoryProvider, centralCardRepositoryProvider, centralRuleRepositoryProvider, centralManualRepositoryProvider);
  }

  public static MigrationManager newInstance(Context context, BankCardRepository bankCardRepository,
      BankMovementRepository bankMovementRepository, VisaCardRepository visaCardRepository,
      InstallmentPlanRepository installmentPlanRepository,
      SalaryPostRepository salaryPostRepository, SchedItemRepository schedItemRepository,
      RequestTemplateRepository requestTemplateRepository,
      RequestMinRepository requestMinRepository, TransferFeeRepository transferFeeRepository,
      AdminFeeRepository adminFeeRepository, CentralCardRepository centralCardRepository,
      CentralRuleRepository centralRuleRepository,
      CentralManualRepository centralManualRepository) {
    return new MigrationManager(context, bankCardRepository, bankMovementRepository, visaCardRepository, installmentPlanRepository, salaryPostRepository, schedItemRepository, requestTemplateRepository, requestMinRepository, transferFeeRepository, adminFeeRepository, centralCardRepository, centralRuleRepository, centralManualRepository);
  }
}
