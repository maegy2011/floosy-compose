package com.amr.floosy.di;

import com.amr.floosy.data.local.FloosyDatabase;
import com.amr.floosy.data.local.dao.InstallmentPlanDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class DatabaseModule_ProvideInstallmentPlanDaoFactory implements Factory<InstallmentPlanDao> {
  private final Provider<FloosyDatabase> dbProvider;

  public DatabaseModule_ProvideInstallmentPlanDaoFactory(Provider<FloosyDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public InstallmentPlanDao get() {
    return provideInstallmentPlanDao(dbProvider.get());
  }

  public static DatabaseModule_ProvideInstallmentPlanDaoFactory create(
      Provider<FloosyDatabase> dbProvider) {
    return new DatabaseModule_ProvideInstallmentPlanDaoFactory(dbProvider);
  }

  public static InstallmentPlanDao provideInstallmentPlanDao(FloosyDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideInstallmentPlanDao(db));
  }
}
