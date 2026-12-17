package com.amr.floosy.presentation.viewmodel;

import com.amr.floosy.domain.repository.SalaryPostRepository;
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
public final class SalaryViewModel_Factory implements Factory<SalaryViewModel> {
  private final Provider<SalaryPostRepository> repositoryProvider;

  public SalaryViewModel_Factory(Provider<SalaryPostRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public SalaryViewModel get() {
    return newInstance(repositoryProvider.get());
  }

  public static SalaryViewModel_Factory create(Provider<SalaryPostRepository> repositoryProvider) {
    return new SalaryViewModel_Factory(repositoryProvider);
  }

  public static SalaryViewModel newInstance(SalaryPostRepository repository) {
    return new SalaryViewModel(repository);
  }
}
