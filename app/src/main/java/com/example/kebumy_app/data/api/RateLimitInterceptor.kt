package com.example.kebumy_app.data.api

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit

/**
 * Interceptor para manejar rate limiting de manera global
 */
class RateLimitInterceptor : Interceptor {
    
    companion object {
        private const val TAG = "RateLimitInterceptor"
        private var lastRequestTime: Long = 0
        private const val MIN_REQUEST_INTERVAL = 200L // 200ms entre requests
        private const val RATE_LIMIT_CODE = 429
        private const val MAX_RETRIES = 3
    }
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        
        // Aplicar throttling
        synchronized(this) {
            val currentTime = System.currentTimeMillis()
            val timeSinceLastRequest = currentTime - lastRequestTime
            
            if (timeSinceLastRequest < MIN_REQUEST_INTERVAL) {
                val sleepTime = MIN_REQUEST_INTERVAL - timeSinceLastRequest
                Log.d(TAG, "⏳ Throttling request - sleeping ${sleepTime}ms")
                Thread.sleep(sleepTime)
            }
            
            lastRequestTime = System.currentTimeMillis()
        }
        
        // Intentar la petición con reintentos
        var response = chain.proceed(request)
        var retryCount = 0
        
        while (response.code == RATE_LIMIT_CODE && retryCount < MAX_RETRIES) {
            retryCount++
            
            // Obtener tiempo de retry del header
            val retryAfter = response.header("retry-after")?.toLongOrNull() ?: 20L
            val waitTime = TimeUnit.SECONDS.toMillis(retryAfter)
            
            Log.w(TAG, "⚠️ Rate limit hit (${response.code}). Retry $retryCount/$MAX_RETRIES after ${waitTime}ms")
            
            response.close()
            
            try {
                Thread.sleep(waitTime)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
                break
            }
            
            // Reintentar la petición
            response = chain.proceed(request)
            
            if (response.code != RATE_LIMIT_CODE) {
                Log.d(TAG, "✅ Rate limit retry successful")
            }
        }
        
        if (response.code == RATE_LIMIT_CODE) {
            Log.e(TAG, "❌ Rate limit exceeded after $MAX_RETRIES retries")
        }
        
        return response
    }
}