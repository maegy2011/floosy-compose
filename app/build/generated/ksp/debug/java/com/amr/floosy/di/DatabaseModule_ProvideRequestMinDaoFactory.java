package com.amr.floosy.di;

import com.amr.floosy.data.local.FloosyDatabase;
import com.amr.floosy.data.local.dao.RequestMinDao;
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
public final class DatabaseModule_ProvideRequestMinDaoFactory implements Factory<RequestMinDao> {
  private final Provider<FloosyDatabase> dbProvider;

  public DatabaseModule_ProvideRequestMinDaoFactory(Provider<FloosyDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public RequestMinDao get() {
    return provideRequestMinDao(dbProvider.get());
  }

  public static DatabaseModule_ProvideRequestMinDaoFactory create(
      Provider<FloosyDatabase> dbProvider) {
    return new DatabaseModule_ProvideRequestMinDaoFactory(dbProvider);
  }

  public static RequestMinDao provideRequestMinDao(FloosyDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideRequestMinDao(db));
  }
}
