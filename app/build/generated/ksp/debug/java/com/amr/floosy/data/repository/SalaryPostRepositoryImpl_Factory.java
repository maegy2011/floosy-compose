package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.SalaryPostDao;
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
public final class SalaryPostRepositoryImpl_Factory implements Factory<SalaryPostRepositoryImpl> {
  private final Provider<SalaryPostDao> daoProvider;

  public SalaryPostRepositoryImpl_Factory(Provider<SalaryPostDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public SalaryPostRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static SalaryPostRepositoryImpl_Factory create(Provider<SalaryPostDao> daoProvider) {
    return new SalaryPostRepositoryImpl_Factory(daoProvider);
  }

  public static SalaryPostRepositoryImpl newInstance(SalaryPostDao dao) {
    return new SalaryPostRepositoryImpl(dao);
  }
}
