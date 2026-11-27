package com.example.locationlogger

import android.app.Application
import com.example.locationlogger.model.LocationEntry
import com.example.locationlogger.model.User
import com.example.locationlogger.utils.Session
import io.realm.kotlin.Realm
import io.realm.kotlin.RealmConfiguration

class LocationLoggerApp : Application() {
    lateinit var realm: Realm
        private set
    override fun onCreate() {
        super.onCreate()
        Session.init(this)
        val config = RealmConfiguration.Builder(
            schema = setOf(LocationEntry::class, User::class)
        )
            .name("logger.realm")
            .schemaVersion(1)
            .deleteRealmIfMigrationNeeded()
            .build()

        realm = Realm.open(config)
    }
    override fun onTerminate() {
        if (::realm.isInitialized && !realm.isClosed()) {
            realm.close()
        }
        super.onTerminate()
    }
}