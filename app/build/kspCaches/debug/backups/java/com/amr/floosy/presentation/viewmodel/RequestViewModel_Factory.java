package com.amr.floosy.presentation.viewmodel;

import com.amr.floosy.domain.repository.RequestMinRepository;
import com.amr.floosy.domain.repository.RequestTemplateRepository;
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
public final class RequestViewModel_Factory implements Factory<RequestViewModel> {
  private final Provider<RequestTemplateRepository> templateRepositoryProvider;

  private final Provider<RequestMinRepository> minRepositoryProvider;

  public RequestViewModel_Factory(Provider<RequestTemplateRepository> templateRepositoryProvider,
      Provider<RequestMinRepository> minRepositoryProvider) {
    this.templateRepositoryProvider = templateRepositoryProvider;
    this.minRepositoryProvider = minRepositoryProvider;
  }

  @Override
  public RequestViewModel get() {
    return newInstance(templateRepositoryProvider.get(), minRepositoryProvider.get());
  }

  public static RequestViewModel_Factory create(
      Provider<RequestTemplateRepository> templateRepositoryProvider,
      Provider<RequestMinRepository> minRepositoryProvider) {
    return new RequestViewModel_Factory(templateRepositoryProvider, minRepositoryProvider);
  }

  public static RequestViewModel newInstance(RequestTemplateRepository templateRepository,
      RequestMinRepository minRepository) {
    return new RequestViewModel(templateRepository, minRepository);
  }
}
