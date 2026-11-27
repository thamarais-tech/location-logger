package com.example.locationlogger.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.locationlogger.model.LocationEntry
import com.example.locationlogger.LocationLoggerApp
import com.example.locationlogger.R
import com.example.locationlogger.utils.Session
import com.example.locationlogger.TrackingScheduler
import com.example.locationlogger.model.User
import com.example.locationlogger.databinding.ActivityMainBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import io.realm.kotlin.ext.query
import io.realm.kotlin.query.Sort
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    lateinit var binding: ActivityMainBinding

    private var resultsJob: Job? = null

    private val realm get() = (applicationContext as LocationLoggerApp).realm

    private val adapter = LocationItemAdapter { entry ->
        Session.selectedEntryId = entry.id
        startActivity(Intent(this, MapActivity::class.java))
    }

    private val foregroundPermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (result[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
                requestBackgroundPermission()
            } else {
                toast("Location permission is required to record your location")
            }
        }

    private val backgroundPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted) toast("Choose \"Allow all the time\" so tracking works in the background")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)

        if (Session.activeEmail == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        setSupportActionBar(binding.toolbar)


        binding.rvLocation.layoutManager = LinearLayoutManager(this)
        binding.rvLocation.adapter = adapter
        binding.fabSaveNow.setOnClickListener {
            if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
                TrackingScheduler.saveNow(this)
                toast("Saving current location…")
            } else {
                ensurePermissions()
            }
        }

        loadResults()
        ensurePermissions()
        TrackingScheduler.start(this)

    }
    private fun loadResults() {
        val email = Session.activeEmail ?: return
        resultsJob?.cancel()                       // replaces removeAllChangeListeners()

        supportActionBar?.title = displayName(email)
        supportActionBar?.subtitle = email

        resultsJob = lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                realm.query<LocationEntry>("userEmail == \$0", email)
                    .sort("timestamp", Sort.DESCENDING)
                    .asFlow()                      // emits on every insert/update/delete
                    .collect { change ->
                        val list = change.list     // frozen snapshot, safe to hand to the adapter
                        adapter.submit(list)
                        binding.tvEmpty.visibility =
                            if (list.isEmpty()) View.VISIBLE else View.GONE
                    }
            }
        }
    }

    private fun displayName(email: String): String =
        realm.query<User>("email == $0", email).first().find()?.name ?: email


    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.home_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_accounts) {
            showAccountSwitcher()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun showAccountSwitcher() {
        val emails = Session.knownEmails
        val active = Session.activeEmail
        val labels = emails.map { email ->
            val mark = if (email == active) "  ✓" else ""
            "${displayName(email)} ($email)$mark"
        } + "Add another account" + "Sign out current account"

        MaterialAlertDialogBuilder(this)
            .setTitle("Switch account")
            .setItems(labels.toTypedArray()) { _, which ->
                when {
                    which < emails.size -> {
                        Session.switchTo(emails[which])
                        loadResults()
                    }
                    which == emails.size -> startActivity(
                        Intent(this, LoginActivity::class.java)
                            .putExtra(LoginActivity.EXTRA_ADD_ACCOUNT, true)
                    )
                    else -> signOutCurrent()
                }
            }
            .show()
    }

    private fun signOutCurrent() {
        val current = Session.activeEmail ?: return
        val next = Session.signOut(current)
        if (next == null) {
            startActivity(
                Intent(this, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
        } else {
            loadResults()
        }
    }
    private fun hasPermission(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun ensurePermissions() {
        if (!hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) {
            foregroundPermissions.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        } else {
            requestBackgroundPermission()
        }
    }

    private fun requestBackgroundPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        if (hasPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) return

        MaterialAlertDialogBuilder(this)
            .setTitle("Background location")
            .setMessage(
                "To save your location every 15 minutes while the app is closed, " +
                        "allow location access \"all the time\"."
            )
            .setPositiveButton("Continue") { _, _ ->
                backgroundPermission.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }
            .setNegativeButton("Not now", null)
            .show()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_LONG).show()

}