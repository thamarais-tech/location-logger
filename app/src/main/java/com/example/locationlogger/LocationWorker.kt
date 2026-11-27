package com.example.locationlogger

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.Instant
import java.util.Locale
import com.example.locationlogger.model.LocationEntry
import com.example.locationlogger.utils.Session

class LocationWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    @RequiresApi(Build.VERSION_CODES.O)
    override suspend fun doWork(): Result {
        val email = Session.activeEmail ?: return Result.success()
        if (!hasLocationPermission()) return Result.success()

        val client = LocationServices.getFusedLocationProviderClient(applicationContext)
        val location = try {
            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token).await()
                ?: client.lastLocation.await()
        } catch (e: SecurityException) {
            return Result.success()
        } catch (e: Exception) {
            null
        } ?: return Result.retry()

        val address = withContext(Dispatchers.IO) { resolveAddress(location.latitude, location.longitude) }
        val savedAt = Instant.now().toEpochMilli()

        // Realm is thread-confined: open, write and close inside one non-suspending block.
        val realm = (applicationContext as LocationLoggerApp).realm
        realm.write {
            copyToRealm(LocationEntry().apply {
                userEmail = email
                latitude = location.latitude
                longitude = location.longitude
                timestamp = savedAt
                this.address = address
            })
        }
        return Result.success()
    }

    @Suppress("DEPRECATION")
    private fun resolveAddress(lat: Double, lng: Double): String = try {
        Geocoder(applicationContext, Locale.getDefault())
            .getFromLocation(lat, lng, 1)
            ?.firstOrNull()
            ?.getAddressLine(0)
            .orEmpty()
    } catch (e: Exception) {
        ""
    }

    private fun hasLocationPermission() = ContextCompat.checkSelfPermission(
        applicationContext, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
}
