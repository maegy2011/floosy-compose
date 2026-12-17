package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.RequestMinDao;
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
public final class RequestMinRepositoryImpl_Factory implements Factory<RequestMinRepositoryImpl> {
  private final Provider<RequestMinDao> daoProvider;

  public RequestMinRepositoryImpl_Factory(Provider<RequestMinDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public RequestMinRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static RequestMinRepositoryImpl_Factory create(Provider<RequestMinDao> daoProvider) {
    return new RequestMinRepositoryImpl_Factory(daoProvider);
  }

  public static RequestMinRepositoryImpl newInstance(RequestMinDao dao) {
    return new RequestMinRepositoryImpl(dao);
  }
}
