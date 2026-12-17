package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.InstallmentPlanDao;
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
public final class InstallmentPlanRepositoryImpl_Factory implements Factory<InstallmentPlanRepositoryImpl> {
  private final Provider<InstallmentPlanDao> daoProvider;

  public InstallmentPlanRepositoryImpl_Factory(Provider<InstallmentPlanDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public InstallmentPlanRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static InstallmentPlanRepositoryImpl_Factory create(
      Provider<InstallmentPlanDao> daoProvider) {
    return new InstallmentPlanRepositoryImpl_Factory(daoProvider);
  }

  public static InstallmentPlanRepositoryImpl newInstance(InstallmentPlanDao dao) {
    return new InstallmentPlanRepositoryImpl(dao);
  }
}
