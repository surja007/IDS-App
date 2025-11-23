package com.ids.android

import android.app.Application
import android.content.Intent
import com.ids.android.data.AppDatabase
import com.ids.android.network.IDSApiClient
import com.ids.android.service.IDSBackendService

class IDSApplication : Application() {
    
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val apiClient: IDSApiClient by lazy { IDSApiClient() }
    val preferencesManager: com.ids.android.data.PreferencesManager by lazy { 
        com.ids.android.data.PreferencesManager(this) 
    }
    
    override fun onCreate() {
        super.onCreate()
        instance = this
        
        // Start the embedded backend service
        startBackendService()
    }
    
    private fun startBackendService() {
        val serviceIntent = Intent(this, IDSBackendService::class.java)
        startService(serviceIntent)
    }
    
    companion object {
        lateinit var instance: IDSApplication
            private set
    }
}
