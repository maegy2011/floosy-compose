package com.amr.floosy.presentation.viewmodel;

import com.amr.floosy.domain.repository.InstallmentPlanRepository;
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
public final class InstallmentViewModel_Factory implements Factory<InstallmentViewModel> {
  private final Provider<InstallmentPlanRepository> repositoryProvider;

  public InstallmentViewModel_Factory(Provider<InstallmentPlanRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public InstallmentViewModel get() {
    return newInstance(repositoryProvider.get());
  }

  public static InstallmentViewModel_Factory create(
      Provider<InstallmentPlanRepository> repositoryProvider) {
    return new InstallmentViewModel_Factory(repositoryProvider);
  }

  public static InstallmentViewModel newInstance(InstallmentPlanRepository repository) {
    return new InstallmentViewModel(repository);
  }
}
