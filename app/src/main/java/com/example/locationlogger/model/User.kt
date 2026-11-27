package com.example.locationlogger.model

import io.realm.kotlin.types.RealmObject
import io.realm.kotlin.types.annotations.PrimaryKey

class User : RealmObject {
    @PrimaryKey
    var email: String = ""
    var name: String = ""
    var passwordHash: String = ""
    var salt: String = ""
}