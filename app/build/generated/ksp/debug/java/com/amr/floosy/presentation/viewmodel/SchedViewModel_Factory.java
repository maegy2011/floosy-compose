package com.amr.floosy.presentation.viewmodel;

import com.amr.floosy.domain.repository.SchedItemRepository;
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
public final class SchedViewModel_Factory implements Factory<SchedViewModel> {
  private final Provider<SchedItemRepository> repositoryProvider;

  public SchedViewModel_Factory(Provider<SchedItemRepository> repositoryProvider) {
    this.repositoryProvider = repositoryProvider;
  }

  @Override
  public SchedViewModel get() {
    return newInstance(repositoryProvider.get());
  }

  public static SchedViewModel_Factory create(Provider<SchedItemRepository> repositoryProvider) {
    return new SchedViewModel_Factory(repositoryProvider);
  }

  public static SchedViewModel newInstance(SchedItemRepository repository) {
    return new SchedViewModel(repository);
  }
}
