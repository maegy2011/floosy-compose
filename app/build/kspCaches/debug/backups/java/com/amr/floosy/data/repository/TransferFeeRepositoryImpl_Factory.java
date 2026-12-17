package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.TransferFeeDao;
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
public final class TransferFeeRepositoryImpl_Factory implements Factory<TransferFeeRepositoryImpl> {
  private final Provider<TransferFeeDao> daoProvider;

  public TransferFeeRepositoryImpl_Factory(Provider<TransferFeeDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public TransferFeeRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static TransferFeeRepositoryImpl_Factory create(Provider<TransferFeeDao> daoProvider) {
    return new TransferFeeRepositoryImpl_Factory(daoProvider);
  }

  public static TransferFeeRepositoryImpl newInstance(TransferFeeDao dao) {
    return new TransferFeeRepositoryImpl(dao);
  }
}
