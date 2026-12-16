package id.polbeng.ecostream.api

import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import id.polbeng.ecostream.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // Default emulator (10.0.2.2). Untuk HP fisik, build dengan:
    // gradlew assembleDebug -PecoApiUrl=http://<IP-laptop>:3000/api/
    private val BASE_URL = BuildConfig.API_BASE_URL

    private val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
    private val client = OkHttpClient.Builder().addInterceptor(logging).build()
    private val gson = GsonBuilder().setLenient().create()

    val service: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)
    }
}
