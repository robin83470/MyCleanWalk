package com.example.mycleanwalk

import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import com.example.mycleanwalk.data.repository.AuthRepository
import com.example.mycleanwalk.databinding.ActivityMainBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.osmdroid.config.Configuration

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize osmdroid configuration globally before layout inflation
        val prefs = getSharedPreferences("osmdroid_prefs", MODE_PRIVATE)
        Configuration.getInstance().load(applicationContext, prefs)
        Configuration.getInstance().userAgentValue = "Mozilla/5.0 (Linux; Android 13; Mobile) MyCleanWalkApp/1.0"

        AuthRepository.init(this)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.createPostFragment -> {
                    showCreateChoiceDialog(navController)
                    false
                }
                else -> {
                    navController.navigate(item.itemId)
                    true
                }
            }
        }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.loginFragment, R.id.registerFragment -> {
                    binding.bottomNavigation.visibility = View.GONE
                }
                else -> {
                    binding.bottomNavigation.visibility = View.VISIBLE
                    // Highlight current tab if matched
                    val menu = binding.bottomNavigation.menu
                    for (i in 0 until menu.size()) {
                        val menuItem = menu.getItem(i)
                        if (menuItem.itemId == destination.id) {
                            menuItem.isChecked = true
                            break
                        }
                    }
                }
            }
        }
    }

    private fun showCreateChoiceDialog(navController: androidx.navigation.NavController) {
        val options = arrayOf("🌿 Organizar Clean Walk", "🚨 Reportar Zona Contaminada")
        MaterialAlertDialogBuilder(this)
            .setTitle("¿Qué deseas crear en EcoStep?")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> navController.navigate(R.id.createPostFragment)
                    1 -> navController.navigate(R.id.createReportFragment)
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
