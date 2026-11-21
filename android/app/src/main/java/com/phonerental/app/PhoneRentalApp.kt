package com.phonerental.app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PhoneRentalApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.phonerental.app.data.local.DemoCatalog.loadCatalogInBackground()
    }
}
