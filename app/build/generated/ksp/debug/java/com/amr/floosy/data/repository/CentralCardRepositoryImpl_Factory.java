package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.CentralCardDao;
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
public final class CentralCardRepositoryImpl_Factory implements Factory<CentralCardRepositoryImpl> {
  private final Provider<CentralCardDao> daoProvider;

  public CentralCardRepositoryImpl_Factory(Provider<CentralCardDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public CentralCardRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static CentralCardRepositoryImpl_Factory create(Provider<CentralCardDao> daoProvider) {
    return new CentralCardRepositoryImpl_Factory(daoProvider);
  }

  public static CentralCardRepositoryImpl newInstance(CentralCardDao dao) {
    return new CentralCardRepositoryImpl(dao);
  }
}
