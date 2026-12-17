package com.amr.floosy.presentation.viewmodel;

import com.amr.floosy.domain.repository.VisaCardRepository;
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
public final class VisaCardViewModel_Factory implements Factory<VisaCardViewModel> {
  private final Provider<VisaCardRepository> repositoryProvider;

  public VisaCardViewModel_Factory(Provider<VisaCardRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public VisaCardViewModel get() {
    return newInstance(repositoryProvider.get());
  }

  public static VisaCardViewModel_Factory create(Provider<VisaCardRepository> repositoryProvider) {
    return new VisaCardViewModel_Factory(repositoryProvider);
  }

  public static VisaCardViewModel newInstance(VisaCardRepository repository) {
    return new VisaCardViewModel(repository);
  }
}
