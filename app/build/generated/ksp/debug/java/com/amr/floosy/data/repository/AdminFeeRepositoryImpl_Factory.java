package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.AdminFeeDao;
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
public final class AdminFeeRepositoryImpl_Factory implements Factory<AdminFeeRepositoryImpl> {
  private final Provider<AdminFeeDao> daoProvider;

  public AdminFeeRepositoryImpl_Factory(Provider<AdminFeeDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public AdminFeeRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static AdminFeeRepositoryImpl_Factory create(Provider<AdminFeeDao> daoProvider) {
    return new AdminFeeRepositoryImpl_Factory(daoProvider);
  }

  public static AdminFeeRepositoryImpl newInstance(AdminFeeDao dao) {
    return new AdminFeeRepositoryImpl(dao);
  }
}
