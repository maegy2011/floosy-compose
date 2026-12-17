package com.amr.floosy.di;

import com.amr.floosy.data.local.FloosyDatabase;
import com.amr.floosy.data.local.dao.RequestTemplateDao;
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
public final class DatabaseModule_ProvideRequestTemplateDaoFactory implements Factory<RequestTemplateDao> {
  private final Provider<FloosyDatabase> dbProvider;

  public DatabaseModule_ProvideRequestTemplateDaoFactory(Provider<FloosyDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public RequestTemplateDao get() {
    return provideRequestTemplateDao(dbProvider.get());
  }

  public static DatabaseModule_ProvideRequestTemplateDaoFactory create(
      Provider<FloosyDatabase> dbProvider) {
    return new DatabaseModule_ProvideRequestTemplateDaoFactory(dbProvider);
  }

  public static RequestTemplateDao provideRequestTemplateDao(FloosyDatabase db) {
    return Preconditions.checkNotNullFromProvides(DatabaseModule.INSTANCE.provideRequestTemplateDao(db));
  }
}
