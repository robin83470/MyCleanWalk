package com.example.mycleanwalk

import android.app.Application
import com.example.mycleanwalk.data.remote.CleanWalkSyncScheduler
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.data.repository.PostRepository

class MyCleanWalkApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        PostRepository.initialize(this)
        AuthRepository.initialize(this)
        CleanWalkSyncScheduler.schedule(this)
    }
}
