package com.amr.floosy.presentation.viewmodel;

import com.amr.floosy.domain.repository.BankCardRepository;
import com.amr.floosy.domain.repository.BankMovementRepository;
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
public final class BankCardViewModel_Factory implements Factory<BankCardViewModel> {
  private final Provider<BankCardRepository> repositoryProvider;

  private final Provider<BankMovementRepository> movementRepositoryProvider;

  public BankCardViewModel_Factory(Provider<BankCardRepository> repositoryProvider,
      Provider<BankMovementRepository> movementRepositoryProvider) {
    this.repositoryProvider = repositoryProvider;
    this.movementRepositoryProvider = movementRepositoryProvider;
  }

  @Override
  public BankCardViewModel get() {
    return newInstance(repositoryProvider.get(), movementRepositoryProvider.get());
  }

  public static BankCardViewModel_Factory create(Provider<BankCardRepository> repositoryProvider,
      Provider<BankMovementRepository> movementRepositoryProvider) {
    return new BankCardViewModel_Factory(repositoryProvider, movementRepositoryProvider);
  }

  public static BankCardViewModel newInstance(BankCardRepository repository,
      BankMovementRepository movementRepository) {
    return new BankCardViewModel(repository, movementRepository);
  }
}
