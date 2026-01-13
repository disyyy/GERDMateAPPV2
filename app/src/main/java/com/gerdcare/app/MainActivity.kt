package com.gerdcare.app

import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash screen
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Edge-to-edge
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT

        setContentView(R.layout.activity_main)

        // ===== NAVIGATION =====
        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment)
                    as NavHostFragment
        val navController = navHostFragment.navController

        val bottomNav =
            findViewById<BottomNavigationView>(R.id.bottom_navigation)

        // Bottom nav hanya untuk FRAGMENT (5 item, aman)
        bottomNav.setupWithNavController(navController)

        // ===== POPUP DISCLAIMER =====
        showDisclaimerIfNeeded()
    }

    // ================= DISCLAIMER POPUP =================
    private fun showDisclaimerIfNeeded() {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val isAccepted = prefs.getBoolean("disclaimer_accepted", false)

        if (!isAccepted) {
            val dialogView = layoutInflater.inflate(R.layout.dialog_disclaimer, null)

            val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create()

            dialogView.findViewById<android.widget.Button>(R.id.btnAgree)
                .setOnClickListener {
                    prefs.edit()
                        .putBoolean("disclaimer_accepted", true)
                        .apply()
                    dialog.dismiss()
                }

            dialog.show()
        }
    }

    /* ================= PERMISSIONS (PUNYA LU, AMAN) ================= */

    override fun onResume() {
        super.onResume()
        checkExactAlarmPermission()
        checkBatteryOptimization()
    }

    private fun checkExactAlarmPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(android.app.AlarmManager::class.java)
            if (!alarmManager.canScheduleExactAlarms()) {
                android.app.AlertDialog.Builder(this)
                    .setTitle("Izin Diperlukan")
                    .setMessage(
                        "Aplikasi memerlukan izin 'Alarms & Reminders' agar pengingat berbunyi tepat waktu."
                    )
                    .setPositiveButton("Buka Pengaturan") { _, _ ->
                        startActivity(
                            android.content.Intent(
                                android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
                            )
                        )
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }
    }

    private fun checkBatteryOptimization() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            val powerManager = getSystemService(android.os.PowerManager::class.java)
            if (!powerManager.isIgnoringBatteryOptimizations(packageName)) {
                android.app.AlertDialog.Builder(this)
                    .setTitle("Optimasi Baterai")
                    .setMessage(
                        "Agar alarm berbunyi tepat waktu, harap matikan optimasi baterai untuk aplikasi ini."
                    )
                    .setPositiveButton("Buka Pengaturan") { _, _ ->
                        val intent = android.content.Intent(
                            android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                        )
                        intent.data = android.net.Uri.parse("package:$packageName")
                        startActivity(intent)
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }
    }
}
