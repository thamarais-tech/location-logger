package com.example.locationlogger.model

import io.realm.kotlin.types.RealmObject
import io.realm.kotlin.types.annotations.Index
import io.realm.kotlin.types.annotations.PrimaryKey
import java.util.UUID

class LocationEntry : RealmObject {
    @PrimaryKey
    var id: String = UUID.randomUUID().toString()

    @Index
    var userEmail: String = ""

    var latitude: Double = 0.0
    var longitude: Double = 0.0
    var timestamp: Long = 0L
    var address: String = ""
}