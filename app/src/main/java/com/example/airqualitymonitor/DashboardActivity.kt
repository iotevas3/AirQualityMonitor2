package com.example.airqualitymonitor

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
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

    // Variables globales para mantener el último dato recibido en memoria
    private var ultimoValor: Int = 0
    private var ultimoEstado: String = "ESPERANDO..."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
        showGaugeView() // Mostramos el medidor al iniciar la app

        // Iniciamos la conexión con Firebase para recibir datos en tiempo real
        iniciarLecturaFirebase()
    }

    private fun setupNavigation() {
        binding.bottomNavigation.setOnNavigationItemSelectedListener { item ->
            when (item.itemId) {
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

    // --- VISTA 1: MEDIDOR (PRINCIPAL) ---
    private fun showGaugeView() {
        binding.container.removeAllViews()
        val view = layoutInflater.inflate(R.layout.view_gauge, binding.container, false)
        binding.container.addView(view)
        binding.tvTitle.text = "Medidor de Contaminación"

        // Referencias a los elementos visuales del medidor
        val tvValue = view.findViewById<TextView>(R.id.tvGaugeValue)
        val tvStatus = view.findViewById<TextView>(R.id.tvGaugeStatus)
        val circleBg = view.findViewById<LinearLayout>(R.id.circleBackground) // El círculo de fondo
        val btnBuzzer = view.findViewById<Button>(R.id.btnBuzzer)

        // Actualizamos los textos con los datos guardados
        if (tvValue != null) tvValue.text = ultimoValor.toString()
        if (tvStatus != null) tvStatus.text = ultimoEstado

        // --- LÓGICA DE COLORES DEL CÍRCULO ---
        if (circleBg != null) {
            val colorHex = when {
                ultimoValor > 2500 -> "#F44336" // Rojo (Peligroso)
                ultimoValor > 1500 -> "#FF9800" // Naranja (Mala)
                ultimoValor > 1000 -> "#FFEB3B" // Amarillo (Moderada)
                else -> "#4CAF50"               // Verde (Buena)
            }
            // Cambiamos el color de fondo del círculo
            circleBg.backgroundTintList = ColorStateList.valueOf(Color.parseColor(colorHex))
        }

        // --- LÓGICA DEL BOTÓN DE ALARMA ---
        btnBuzzer?.setOnClickListener {
            activarAlarma()
        }
    }

    // --- VISTA 2: HISTORIAL (CON LISTA) ---
    private fun showHistoryView() {
        binding.container.removeAllViews()
        val view = layoutInflater.inflate(R.layout.view_history, binding.container, false)
        binding.container.addView(view)
        binding.tvTitle.text = "Historial Automático"

        val container = view.findViewById<LinearLayout>(R.id.historyContainer)
        val btnRefresh = view.findViewById<Button>(R.id.btnRefresh)

        // Cargar datos automáticamente al abrir la vista
        cargarHistorial(container)

        // Botón manual para refrescar la lista
        btnRefresh?.setOnClickListener {
            cargarHistorial(container)
        }
    }

    // Función para descargar y mostrar la lista de historial
    private fun cargarHistorial(container: LinearLayout) {
        val database = FirebaseDatabase.getInstance("https://calidadaireiot-4c335-default-rtdb.firebaseio.com/")
        // Pedimos solo los últimos 20 registros para no saturar la pantalla
        val refHistorial = database.getReference("historial").limitToLast(20)

        // Limpiar lista anterior y mostrar cargando
        container.removeAllViews()
        val progressBar = ProgressBar(this)
        container.addView(progressBar)

        // Leemos una sola vez (addListenerForSingleValueEvent)
        refHistorial.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                container.removeAllViews() // Quitar el loader

                if (!snapshot.exists()) {
                    val tvEmpty = TextView(this@DashboardActivity)
                    tvEmpty.text = "No hay datos en el historial aún."
                    tvEmpty.setPadding(30, 30, 30, 30)
                    container.addView(tvEmpty)
                    return
                }

                // Invertimos la lista para que el dato más nuevo salga arriba
                val listaDatos = snapshot.children.toList().reversed()

                for (dato in listaDatos) {
                    val valor = dato.child("valor").getValue(Int::class.java) ?: 0
                    val estado = dato.child("estado_texto").getValue(String::class.java) ?: "--"
                    val fecha = dato.child("fecha").getValue(String::class.java) ?: "--"

                    // Inflamos la fila usando el diseño 'item_history_row'
                    val rowView = LayoutInflater.from(this@DashboardActivity).inflate(R.layout.item_history_row, container, false)

                    val tvDate = rowView.findViewById<TextView>(R.id.tvRowDate)
                    val tvVal = rowView.findViewById<TextView>(R.id.tvRowValue)
                    val tvStat = rowView.findViewById<TextView>(R.id.tvRowStatus)

                    tvDate.text = fecha.replace(" ", "\n") // Ponemos la hora debajo de la fecha
                    tvVal.text = "$valor PPM"
                    tvStat.text = estado

                    // Colorear el texto del estado según la gravedad
                    val color = when(estado) {
                        "PELIGROSO" -> "#F44336"
                        "MALA" -> "#FF9800"
                        "MODERADA" -> "#FFC107" // Amarillo oscuro para leerse bien
                        else -> "#4CAF50"
                    }
                    tvStat.setTextColor(Color.parseColor(color))

                    // Añadir la fila a la pantalla
                    container.addView(rowView)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@DashboardActivity, "Error cargando historial", Toast.LENGTH_SHORT).show()
                container.removeAllViews()
            }
        })
    }

    // Función que envía la señal a Firebase para activar el buzzer
    private fun activarAlarma() {
        val database = FirebaseDatabase.getInstance("https://calidadaireiot-4c335-default-rtdb.firebaseio.com/")
        val refBuzzer = database.getReference("sensores/buzzer")

        // Escribimos 'true' en la base de datos
        refBuzzer.setValue(true)
            .addOnSuccessListener {
                Toast.makeText(this, "🔊 Enviando señal de alarma...", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error de conexión", Toast.LENGTH_SHORT).show()
            }
    }

    // --- LECTURA DE DATOS EN TIEMPO REAL DESDE FIREBASE ---
    private fun iniciarLecturaFirebase() {
        val database = FirebaseDatabase.getInstance("https://calidadaireiot-4c335-default-rtdb.firebaseio.com/")
        val myRef = database.getReference("sensores")

        // Escuchamos cambios continuamente
        myRef.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    // Extraemos los datos
                    val valor = snapshot.child("calidad_aire").getValue(Int::class.java) ?: 0
                    val estado = snapshot.child("estado_texto").getValue(String::class.java) ?: "--"

                    // Actualizamos las variables globales
                    ultimoValor = valor
                    ultimoEstado = estado

                    // Si el usuario está viendo el medidor, refrescamos la pantalla inmediatamente
                    if (binding.bottomNavigation.selectedItemId == R.id.nav_gauge) {
                        showGaugeView()
                    }

                    Log.d("Firebase", "Dato recibido: $valor ($estado)")
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.w("Firebase", "Error al leer.", error.toException())
            }
        })
    }
}