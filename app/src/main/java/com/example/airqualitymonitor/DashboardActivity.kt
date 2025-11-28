package com.example.airqualitymonitor

import android.os.Bundle
import android.util.Log
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.airqualitymonitor.databinding.ActivityDashboardBinding
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding

    // CONEXIÓN A FIREBASE: "sensores" es la carpeta que buscaremos en la nube
    private val database = FirebaseDatabase.getInstance()
    private val myRef = database.getReference("sensores")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // PERSISTENCIA (Para cumplir con la guía: guardar datos sin internet)
        try {
            database.setPersistenceEnabled(true)
        } catch (e: Exception) {
            Log.w("Firebase", "La persistencia ya estaba activa")
        }

        setupNavigation()
        showGaugeView() // Empezamos mostrando el medidor

        // ACTIVAR LA ESCUCHA DE DATOS
        escucharDatosEnTiempoReal()
    }

    private fun escucharDatosEnTiempoReal() {
        myRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                // Leemos los datos de la nube. Si están vacíos, usamos 0.
                val valorPM25 = snapshot.child("calidad_aire").getValue(Integer::class.java) ?: 0
                val estadoAire = snapshot.child("estado_texto").getValue(String::class.java) ?: "Esperando..."

                // Actualizamos la pantalla
                val tvValor = findViewById<TextView>(R.id.tvGaugeValue)
                val tvEstado = findViewById<TextView>(R.id.tvGaugeStatus)

                if (tvValor != null) tvValor.text = valorPM25.toString()
                if (tvEstado != null) tvEstado.text = estadoAire
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(applicationContext, "Error leyendo datos", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // --- NAVEGACIÓN ENTRE PANTALLAS ---
    private fun setupNavigation() {
        binding.bottomNavigation.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_graph -> { showGraphView(); true }
                R.id.nav_gauge -> { showGaugeView(); escucharDatosEnTiempoReal(); true }
                R.id.nav_history -> { showHistoryView(); true }
                else -> false
            }
        }
    }

    private fun showGraphView() {
        binding.container.removeAllViews()
        layoutInflater.inflate(R.layout.view_graph, binding.container, true)
        binding.tvTitle.text = "Gráfico en Tiempo Real"
    }

    private fun showGaugeView() {
        binding.container.removeAllViews()
        layoutInflater.inflate(R.layout.view_gauge, binding.container, true)
        binding.tvTitle.text = "Medidor de Contaminación"
    }

    private fun showHistoryView() {
        binding.container.removeAllViews()
        layoutInflater.inflate(R.layout.view_history, binding.container, true)
        binding.tvTitle.text = "Historial de Datos"
    }
}