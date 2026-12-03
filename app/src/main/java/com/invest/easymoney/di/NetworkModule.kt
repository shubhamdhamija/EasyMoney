package com.invest.easymoney.di

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.invest.easymoney.data.api.BackendApiService
import com.invest.easymoney.data.api.IexApiService
import com.invest.easymoney.data.api.YahooFinanceApiService
import com.invest.easymoney.util.Constants
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class YahooRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IexRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BackendRetrofit

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideGson(): Gson = GsonBuilder().create()

    @Provides
    @Singleton
    fun provideOkHttpClient(
        agentAuthInterceptor: AgentAuthInterceptor,
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .addInterceptor(agentAuthInterceptor)
            // Research runs several model calls; give only that endpoint a longer read window.
            .addInterceptor { chain ->
                val path = chain.request().url.encodedPath
                if (path.endsWith("/agent/portfolio-research")) {
                    chain.withReadTimeout(100, TimeUnit.SECONDS).proceed(chain.request())
                } else {
                    chain.proceed(chain.request())
                }
            }
            .addInterceptor(logging)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @YahooRetrofit
    fun provideYahooRetrofit(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    @IexRetrofit
    fun provideIexRetrofit(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.IEX_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    @BackendRetrofit
    fun provideBackendRetrofit(
        okHttpClient: OkHttpClient,
        gson: Gson
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.BACKEND_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    @Provides
    @Singleton
    fun provideYahooFinanceApiService(
        @YahooRetrofit retrofit: Retrofit
    ): YahooFinanceApiService {
        return retrofit.create(YahooFinanceApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideIexApiService(
        @IexRetrofit retrofit: Retrofit
    ): IexApiService {
        return retrofit.create(IexApiService::class.java)
    }

    @Provides
    @Singleton
    fun provideBackendApiService(
        @BackendRetrofit retrofit: Retrofit
    ): BackendApiService {
        return retrofit.create(BackendApiService::class.java)
    }
}

