package com.example.saferoute

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var locationManager: LocationManager
    private lateinit var db: ContactDbHelper

    private val LOCATION_PERMISSION = 101

    private val handler = Handler(Looper.getMainLooper())

    private var locationListener: LocationListener? = null
    private var bestLocation: Location? = null

    // Determines whether location is needed for SOS or sharing
    private var sosMode = false

    private val timeout = Runnable {

        locationListener?.let {
            locationManager.removeUpdates(it)
        }

        locationListener = null

        if (bestLocation != null) {
            handleLocation(bestLocation!!)
        } else {
            Toast.makeText(
                this,
                "Location not found. Please check GPS.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        locationManager =
            getSystemService(LOCATION_SERVICE) as LocationManager

        db = ContactDbHelper(this)

        val btnSOS = findViewById<Button>(R.id.btnSOS)
        val btnContacts = findViewById<Button>(R.id.btnContacts)
        val btnLocation = findViewById<Button>(R.id.btnLocation)
        val btnTips = findViewById<Button>(R.id.btnTips)

        // SOS Button
        btnSOS.setOnClickListener {
            showSOSConfirmation()
        }

        // Emergency Contacts
        btnContacts.setOnClickListener {
            startActivity(
                Intent(this, ContactsActivity::class.java)
            )
        }

        // Share Location
        btnLocation.setOnClickListener {

            sosMode = false
            checkLocationPermission()
        }

        // Safety Tips
        btnTips.setOnClickListener {

            val intent = Intent(
                this,
                SafetyTipsActivity::class.java
            )

            startActivity(intent)
        }
    }

    // SOS Confirmation
    private fun showSOSConfirmation() {

        AlertDialog.Builder(this)
            .setTitle("Emergency SOS")
            .setMessage(
                "Do you want to prepare an emergency alert for your saved contacts?"
            )
            .setPositiveButton("YES") { _, _ ->

                sosMode = true
                checkLocationPermission()
            }
            .setNegativeButton("CANCEL", null)
            .show()
    }

    // Check Location Permission
    private fun checkLocationPermission() {

        if (
            checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
            == PackageManager.PERMISSION_GRANTED
        ) {
            getLocation()
        } else {

            requestPermissions(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                LOCATION_PERMISSION
            )
        }
    }

    // Get Current Location
    private fun getLocation() {

        bestLocation = null

        try {

            val providers = locationManager.getProviders(true)
                .filter { it != LocationManager.PASSIVE_PROVIDER }

            if (providers.isEmpty()) {

                Toast.makeText(
                    this,
                    "Please enable GPS/Location",
                    Toast.LENGTH_LONG
                ).show()

                startActivity(
                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                )

                return
            }

            // Check Previous Location
            for (provider in providers) {

                val oldLocation =
                    locationManager.getLastKnownLocation(provider)

                if (oldLocation != null) {

                    val age =
                        System.currentTimeMillis() - oldLocation.time

                    if (
                        age < 120000 &&
                        (bestLocation == null ||
                                oldLocation.accuracy < bestLocation!!.accuracy)
                    ) {
                        bestLocation = oldLocation
                    }
                }
            }

            // Use Recent Location
            if (bestLocation != null) {

                handleLocation(bestLocation!!)
                return
            }

            // Request New Location
            val listener = object : LocationListener {

                override fun onLocationChanged(location: Location) {

                    if (
                        bestLocation == null ||
                        location.accuracy < bestLocation!!.accuracy
                    ) {
                        bestLocation = location
                    }

                    if (location.accuracy <= 50) {

                        handler.removeCallbacks(timeout)

                        locationManager.removeUpdates(this)

                        locationListener = null

                        handleLocation(location)
                    }
                }
            }

            locationListener = listener

            for (provider in providers) {

                locationManager.requestLocationUpdates(
                    provider,
                    1000L,
                    0f,
                    listener
                )
            }

            Toast.makeText(
                this,
                "Getting your location...",
                Toast.LENGTH_SHORT
            ).show()

            handler.postDelayed(timeout, 30000)

        } catch (e: SecurityException) {

            Toast.makeText(
                this,
                "Location permission denied",
                Toast.LENGTH_LONG
            ).show()

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "Unable to get location",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Decide What To Do With Location
    private fun handleLocation(location: Location) {

        handler.removeCallbacks(timeout)

        if (sosMode) {
            sendSOS(location)
        } else {
            shareLocation(location)
        }
    }

    // Share Location
    private fun shareLocation(location: Location) {

        val latitude = location.latitude
        val longitude = location.longitude

        val mapLink =
            "https://www.google.com/maps?q=$latitude,$longitude"

        val message =
            "I need help! Here is my current location:\n$mapLink"

        val intent = Intent(Intent.ACTION_SEND)

        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, message)

        startActivity(
            Intent.createChooser(intent, "Share My Location")
        )
    }

    // SOS Emergency SMS
    private fun sendSOS(location: Location) {

        val contacts = db.getContacts()

        if (contacts.isEmpty()) {

            Toast.makeText(
                this,
                "Please add emergency contacts first!",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        val latitude = location.latitude
        val longitude = location.longitude

        val mapLink =
            "https://www.google.com/maps?q=$latitude,$longitude"

        val message = """
            EMERGENCY ALERT!

            I need immediate help.

            My current location:
            $mapLink

            Please contact me immediately.
        """.trimIndent()

        val numbers = contacts.joinToString(";") {
            it.third
        }

        try {

            val intent = Intent(
                Intent.ACTION_SENDTO,
                Uri.parse("smsto:$numbers")
            )

            intent.putExtra("sms_body", message)

            startActivity(intent)

        } catch (e: Exception) {

            Toast.makeText(
                this,
                "Unable to open SMS application",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Permission Result
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {

        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == LOCATION_PERMISSION) {

            if (
                grantResults.any {
                    it == PackageManager.PERMISSION_GRANTED
                }
            ) {
                getLocation()
            } else {

                Toast.makeText(
                    this,
                    "Location permission is required",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onDestroy() {

        handler.removeCallbacks(timeout)

        locationListener?.let {
            locationManager.removeUpdates(it)
        }

        locationListener = null

        super.onDestroy()
    }
}