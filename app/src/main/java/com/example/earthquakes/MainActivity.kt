package com.example.earthquakes

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment

/**
 * Single-activity host for navigation.
 * All screens are Fragments managed by Navigation Component.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val navHostFragment = NavHostFragment.create(R.navigation.nav_graph)
        supportFragmentManager.beginTransaction()
            .replace(android.R.id.content, navHostFragment)
            .setPrimaryNavigationFragment(navHostFragment)
            .commit()
    }
}