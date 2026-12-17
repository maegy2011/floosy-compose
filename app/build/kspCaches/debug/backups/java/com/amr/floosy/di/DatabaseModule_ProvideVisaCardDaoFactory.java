package com.amr.floosy.di;

import com.amr.floosy.data.local.FloosyDatabase;
import com.amr.floosy.data.local.dao.VisaCardDao;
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
public final class DatabaseModule_ProvideVisaCardDaoFactory implements Factory<VisaCardDao> {
  private final Provider<FloosyDatabase> dbProvider;

  public DatabaseModule_ProvideVisaCardDaoFactory(Provider<FloosyDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public VisaCardDao get() {
    return provideVisaCardDao(dbProvider.get());
  }

  public static DatabaseModule_ProvideVisaCardDaoFactory create(
      Provider<FloosyDatabase> dbProvider) {
    return new DatabaseModule_ProvideVisaCardDaoFactory(dbProvider);
  }

  public static VisaCardDao provideVisaCardDao(FloosyDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideVisaCardDao(db));
  }
}
