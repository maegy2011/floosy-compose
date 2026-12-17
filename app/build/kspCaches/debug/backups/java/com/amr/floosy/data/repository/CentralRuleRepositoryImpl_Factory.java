package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.CentralRuleDao;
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
public final class CentralRuleRepositoryImpl_Factory implements Factory<CentralRuleRepositoryImpl> {
  private final Provider<CentralRuleDao> daoProvider;

  public CentralRuleRepositoryImpl_Factory(Provider<CentralRuleDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public CentralRuleRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static CentralRuleRepositoryImpl_Factory create(Provider<CentralRuleDao> daoProvider) {
    return new CentralRuleRepositoryImpl_Factory(daoProvider);
  }

  public static CentralRuleRepositoryImpl newInstance(CentralRuleDao dao) {
    return new CentralRuleRepositoryImpl(dao);
  }
}
