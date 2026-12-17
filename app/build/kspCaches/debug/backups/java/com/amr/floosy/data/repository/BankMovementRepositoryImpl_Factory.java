package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.BankMovementDao;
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
public final class BankMovementRepositoryImpl_Factory implements Factory<BankMovementRepositoryImpl> {
  private final Provider<BankMovementDao> daoProvider;

  public BankMovementRepositoryImpl_Factory(Provider<BankMovementDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public BankMovementRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static BankMovementRepositoryImpl_Factory create(Provider<BankMovementDao> daoProvider) {
    return new BankMovementRepositoryImpl_Factory(daoProvider);
  }

  public static BankMovementRepositoryImpl newInstance(BankMovementDao dao) {
    return new BankMovementRepositoryImpl(dao);
  }
}
