package com.example.quizz_app.remote

import android.content.Context
import com.example.quizz_app.utils.Constants
import com.example.quizz_app.utils.SessionManager
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Single [ApiService] per process. Building [OkHttpClient] + [Retrofit] + Gson on every call
 * was noticeably slowing cold start (especially with [AuthFlow.fetchMeWithRetry]).
 */
object RetrofitClient {

    @Volatile
    private var api: ApiService? = null
    private val lock = Any()

    fun create(context: Context): ApiService {
        api?.let { return it }
        synchronized(lock) {
            api?.let { return it }
            val app = context.applicationContext
            val sessionManager = SessionManager(app)
            val client = OkHttpClient.Builder()
                .dns(QuizFallbackDns.instance)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(AuthInterceptor(sessionManager))
                .build()
            val service = Retrofit.Builder()
                .baseUrl(Constants.BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService::class.java)
            api = service
            return service
        }
    }
}
