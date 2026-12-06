package com.smartpillbox.app

import android.app.Application
import android.content.Context
import com.google.firebase.database.FirebaseDatabase
import com.smartpillbox.app.data.AuthRepository
import com.smartpillbox.app.data.FirebaseAuthRepository
import com.smartpillbox.app.data.FirebasePillboxRepository
import com.smartpillbox.app.data.PillboxRepository
import com.smartpillbox.app.data.SessionStore
import com.smartpillbox.app.notification.NotificationHelper

class AppContainer(context: Context) {

    val sessionStore = SessionStore(context)

    val auth: AuthRepository = FirebaseAuthRepository()

    val repository: PillboxRepository =
        FirebasePillboxRepository()

    init {
        runCatching {
            FirebaseDatabase.getInstance()
                .setPersistenceEnabled(true)
        }
    }
}

class PillboxApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        container = AppContainer(this)

        NotificationHelper.createChannel(this)
    }
}