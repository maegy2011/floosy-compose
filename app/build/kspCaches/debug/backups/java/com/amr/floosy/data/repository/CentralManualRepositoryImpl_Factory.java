package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.CentralManualDao;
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
public final class CentralManualRepositoryImpl_Factory implements Factory<CentralManualRepositoryImpl> {
  private final Provider<CentralManualDao> daoProvider;

  public CentralManualRepositoryImpl_Factory(Provider<CentralManualDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public CentralManualRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static CentralManualRepositoryImpl_Factory create(Provider<CentralManualDao> daoProvider) {
    return new CentralManualRepositoryImpl_Factory(daoProvider);
  }

  public static CentralManualRepositoryImpl newInstance(CentralManualDao dao) {
    return new CentralManualRepositoryImpl(dao);
  }
}
