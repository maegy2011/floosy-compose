package com.amr.floosy.data.repository;

import com.amr.floosy.data.local.dao.VisaCardDao;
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
public final class VisaCardRepositoryImpl_Factory implements Factory<VisaCardRepositoryImpl> {
  private final Provider<VisaCardDao> daoProvider;

  public VisaCardRepositoryImpl_Factory(Provider<VisaCardDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public VisaCardRepositoryImpl get() {
    return newInstance(daoProvider.get());
  }

  public static VisaCardRepositoryImpl_Factory create(Provider<VisaCardDao> daoProvider) {
    return new VisaCardRepositoryImpl_Factory(daoProvider);
  }

  public static VisaCardRepositoryImpl newInstance(VisaCardDao dao) {
    return new VisaCardRepositoryImpl(dao);
  }
}
