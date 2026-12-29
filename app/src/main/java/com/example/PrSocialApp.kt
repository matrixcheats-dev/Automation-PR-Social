package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.remote.PartnerApiDiagnosticClient
import com.example.data.repository.WorkspaceRepository

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val repository: WorkspaceRepository by lazy {
        WorkspaceRepository(
            dao = database.prSocialDao(),
            appContext = application.applicationContext
        )
    }
    val apiDiagnosticClient: PartnerApiDiagnosticClient by lazy {
        PartnerApiDiagnosticClient(context = application.applicationContext)
    }
}

class PrSocialApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
