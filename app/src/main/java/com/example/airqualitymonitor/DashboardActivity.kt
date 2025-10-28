package com.example.airqualitymonitor

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.airqualitymonitor.databinding.ActivityDashboardBinding

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
        showGraphView() // Vista inicial
    }

    private fun setupNavigation() {
        binding.bottomNavigation.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_graph -> {
                    showGraphView()
                    true
                }
                R.id.nav_gauge -> {
                    showGaugeView()
                    true
                }
                R.id.nav_history -> {
                    showHistoryView()
                    true
                }
                else -> false
            }
        }
    }

    private fun showGraphView() {
        binding.container.removeAllViews()
        val graphView = layoutInflater.inflate(R.layout.view_graph, binding.container, false)
        binding.container.addView(graphView)
        binding.tvTitle.text = "Gráfico en Tiempo Real"
    }

    private fun showGaugeView() {
        binding.container.removeAllViews()
        val gaugeView = layoutInflater.inflate(R.layout.view_gauge, binding.container, false)
        binding.container.addView(gaugeView)
        binding.tvTitle.text = "Medidor de Contaminación"
    }

    private fun showHistoryView() {
        binding.container.removeAllViews()
        val historyView = layoutInflater.inflate(R.layout.view_history, binding.container, false)
        binding.container.addView(historyView)
        binding.tvTitle.text = "Historial de Datos"
    }
}