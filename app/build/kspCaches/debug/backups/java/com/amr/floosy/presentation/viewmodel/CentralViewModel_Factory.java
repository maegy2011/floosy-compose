package com.amr.floosy.presentation.viewmodel;

import com.amr.floosy.domain.repository.CentralCardRepository;
import com.amr.floosy.domain.repository.CentralManualRepository;
import com.amr.floosy.domain.repository.CentralRuleRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Provider;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;

@ScopeMetadata
@QualifierMetadata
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
public final class CentralViewModel_Factory implements Factory<CentralViewModel> {
  private final Provider<CentralCardRepository> cardRepositoryProvider;

  private final Provider<CentralRuleRepository> ruleRepositoryProvider;

  private final Provider<CentralManualRepository> manualRepositoryProvider;

  public CentralViewModel_Factory(Provider<CentralCardRepository> cardRepositoryProvider,
      Provider<CentralRuleRepository> ruleRepositoryProvider,
      Provider<CentralManualRepository> manualRepositoryProvider) {
    this.cardRepositoryProvider = cardRepositoryProvider;
    this.ruleRepositoryProvider = ruleRepositoryProvider;
    this.manualRepositoryProvider = manualRepositoryProvider;
  }

  @Override
  public CentralViewModel get() {
    return newInstance(cardRepositoryProvider.get(), ruleRepositoryProvider.get(), manualRepositoryProvider.get());
  }

  public static CentralViewModel_Factory create(
      Provider<CentralCardRepository> cardRepositoryProvider,
      Provider<CentralRuleRepository> ruleRepositoryProvider,
      Provider<CentralManualRepository> manualRepositoryProvider) {
    return new CentralViewModel_Factory(cardRepositoryProvider, ruleRepositoryProvider, manualRepositoryProvider);
  }

  public static CentralViewModel newInstance(CentralCardRepository cardRepository,
      CentralRuleRepository ruleRepository, CentralManualRepository manualRepository) {
    return new CentralViewModel(cardRepository, ruleRepository, manualRepository);
  }
}
