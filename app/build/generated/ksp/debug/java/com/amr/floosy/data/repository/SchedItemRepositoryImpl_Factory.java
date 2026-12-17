package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.SchedItemDao;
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
public final class SchedItemRepositoryImpl_Factory implements Factory<SchedItemRepositoryImpl> {
  private final Provider<SchedItemDao> daoProvider;

  public SchedItemRepositoryImpl_Factory(Provider<SchedItemDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public SchedItemRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static SchedItemRepositoryImpl_Factory create(Provider<SchedItemDao> daoProvider) {
    return new SchedItemRepositoryImpl_Factory(daoProvider);
  }

  public static SchedItemRepositoryImpl newInstance(SchedItemDao dao) {
    return new SchedItemRepositoryImpl(dao);
  }
}
