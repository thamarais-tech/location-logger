package com.example.locationlogger.ui

import android.animation.ValueAnimator
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.animation.doOnEnd
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.locationlogger.model.LocationEntry
import com.example.locationlogger.LocationLoggerApp
import com.example.locationlogger.utils.Session
import com.example.locationlogger.databinding.ActivityMapBinding
import com.example.locationlogger.databinding.LocationInfoBinding
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import io.realm.kotlin.ext.query
import io.realm.kotlin.query.Sort
import kotlin.collections.get
import kotlin.math.min

class MapActivity : AppCompatActivity(), OnMapReadyCallback {


    private lateinit var binding : ActivityMapBinding
    val realm get() = (applicationContext as LocationLoggerApp).realm
    private data class Point(
        val id: String,
        val lat: Double,
        val lng: Double,
        val time: Long,
        val address: String
    ) {
        val latLng get() = LatLng(lat, lng)
    }


    private var map: GoogleMap? = null
    private var points: List<Point> = emptyList()
    private val markers = mutableMapOf<String, Marker>()

    private var animator: ValueAnimator? = null
    private var playbackMarker: Marker? = null
    private var playbackLine: Polyline? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMapBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Location on map"

        loadPoints()
        binding.btnPlayback.setOnClickListener { togglePlayback() }

        (supportFragmentManager.findFragmentById(binding.mapContainer.id) as SupportMapFragment)
            .getMapAsync(this)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = super.onOptionsItemSelected(item)

    override fun onDestroy() {
        animator?.cancel()
        super.onDestroy()
    }

    private fun loadPoints() {
        val email = Session.activeEmail.orEmpty()

        points = realm.query<LocationEntry>("userEmail == \$0", email)
            .sort("timestamp", Sort.ASCENDING)
            .find()
            .map { Point(it.id, it.latitude, it.longitude, it.timestamp, it.address) }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        googleMap.uiSettings.isZoomControlsEnabled = true
        googleMap.setInfoWindowAdapter(infoAdapter)

        if (points.isEmpty()) {
            Toast.makeText(this, "No saved locations yet", Toast.LENGTH_SHORT).show()
            return
        }

        points.forEach { p ->
            googleMap.addMarker(MarkerOptions().position(p.latLng))?.let { m ->
                m.tag = p.id
                markers[p.id] = m
            }
        }

        val target = markers[Session.selectedEntryId] ?: markers[points.last().id]
        target?.let {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(it.position, 16f))
            it.showInfoWindow()
        }
    }

    private val infoAdapter = object : GoogleMap.InfoWindowAdapter {
        override fun getInfoWindow(marker: Marker): View? = null

        @RequiresApi(Build.VERSION_CODES.O)
        override fun getInfoContents(marker: Marker): View? {
            val p = points.firstOrNull { it.id == marker.tag } ?: return null
            val v = LocationInfoBinding.inflate(layoutInflater)
            v.tvTime.text = LocationItemAdapter.formatTime(p.time)
            v.tvCoords.text = "Lat %.5f\nLng %.5f".format(p.lat, p.lng)
            v.tvAddress.text = p.address.ifEmpty { "Address unavailable" }
            return v.root
        }
    }



    private fun togglePlayback() {
        if (animator?.isRunning == true) animator?.cancel() else startPlayback()
    }

    private fun startPlayback() {
        val m = map ?: return
        if (points.size < 2) {
            Toast.makeText(this, "Need at least two saved locations to play back", Toast.LENGTH_SHORT).show()
            return
        }
        clearPlayback()
        markers.values.forEach { it.hideInfoWindow() }

        val path = points.map { it.latLng }
        val segments = path.size - 1

        playbackLine = m.addPolyline(PolylineOptions().color(Color.BLUE).width(10f).add(path.first()))
        playbackMarker = m.addMarker(
            MarkerOptions()
                .position(path.first())
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
                .zIndex(2f)
        )
        m.moveCamera(CameraUpdateFactory.newLatLngZoom(path.first(), 16f))
        binding.btnPlayback.text = "Stop"

        var lastSegment = -1
        animator = ValueAnimator.ofFloat(0f, segments.toFloat()).apply {
            duration = segments * SEGMENT_MS
            interpolator = LinearInterpolator()
            addUpdateListener { va ->
                val value = va.animatedValue as Float
                val i = min(value.toInt(), segments - 1)
                val fraction = value - i
                val from = path[i]
                val to = path[i + 1]
                val pos = LatLng(
                    from.latitude + (to.latitude - from.latitude) * fraction,
                    from.longitude + (to.longitude - from.longitude) * fraction
                )
                playbackMarker?.position = pos
                playbackLine?.points = path.subList(0, i + 1) + pos

                if (i != lastSegment) {
                    lastSegment = i
                    m.animateCamera(CameraUpdateFactory.newLatLng(to), SEGMENT_MS.toInt(), null)
                }
            }
            doOnEnd { binding.btnPlayback.text = "Playback" }
            start()
        }
    }

    private fun clearPlayback() {
        playbackMarker?.remove()
        playbackLine?.remove()
        playbackMarker = null
        playbackLine = null
    }

    companion object {
        private const val SEGMENT_MS = 1500L
    }
}