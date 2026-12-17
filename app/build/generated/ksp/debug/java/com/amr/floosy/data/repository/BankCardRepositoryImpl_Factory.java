package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.BankCardDao;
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
public final class BankCardRepositoryImpl_Factory implements Factory<BankCardRepositoryImpl> {
  private final Provider<BankCardDao> daoProvider;

  public BankCardRepositoryImpl_Factory(Provider<BankCardDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public BankCardRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static BankCardRepositoryImpl_Factory create(Provider<BankCardDao> daoProvider) {
    return new BankCardRepositoryImpl_Factory(daoProvider);
  }

  public static BankCardRepositoryImpl newInstance(BankCardDao dao) {
    return new BankCardRepositoryImpl(dao);
  }
}
