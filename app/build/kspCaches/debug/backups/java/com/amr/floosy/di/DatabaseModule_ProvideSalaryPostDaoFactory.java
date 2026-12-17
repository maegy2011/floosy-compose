package com.amr.floosy.di;

import com.amr.floosy.data.local.FloosyDatabase;
import com.amr.floosy.data.local.dao.SalaryPostDao;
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
public final class DatabaseModule_ProvideSalaryPostDaoFactory implements Factory<SalaryPostDao> {
  private final Provider<FloosyDatabase> dbProvider;

  public DatabaseModule_ProvideSalaryPostDaoFactory(Provider<FloosyDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public SalaryPostDao get() {
    return provideSalaryPostDao(dbProvider.get());
  }

  public static DatabaseModule_ProvideSalaryPostDaoFactory create(
      Provider<FloosyDatabase> dbProvider) {
    return new DatabaseModule_ProvideSalaryPostDaoFactory(dbProvider);
  }

  public static SalaryPostDao provideSalaryPostDao(FloosyDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideSalaryPostDao(db));
  }
}
