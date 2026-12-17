package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.RequestTemplateDao;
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
public final class RequestTemplateRepositoryImpl_Factory implements Factory<RequestTemplateRepositoryImpl> {
  private final Provider<RequestTemplateDao> daoProvider;

  public RequestTemplateRepositoryImpl_Factory(Provider<RequestTemplateDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public RequestTemplateRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static RequestTemplateRepositoryImpl_Factory create(
      Provider<RequestTemplateDao> daoProvider) {
    return new RequestTemplateRepositoryImpl_Factory(daoProvider);
  }

  public static RequestTemplateRepositoryImpl newInstance(RequestTemplateDao dao) {
    return new RequestTemplateRepositoryImpl(dao);
  }
}
