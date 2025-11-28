package com.example.airqualitymonitor

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.airqualitymonitor.databinding.ActivityLoginBinding
import com.google.firebase.database.FirebaseDatabase

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    // Conexión a la carpeta "usuarios" de Firebase
    private val database = FirebaseDatabase.getInstance()
    private val usuariosRef = database.getReference("usuarios")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupLogin()
    }

    private fun setupLogin() {
        binding.btnLogin.setOnClickListener {
            val username = binding.etUsername.text?.toString()?.trim() ?: ""
            val password = binding.etPassword.text?.toString() ?: ""

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Por favor escribe usuario y contraseña", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }


            // Buscamos si existe un "hijo" con ese nombre de usuario
            usuariosRef.child(username).get().addOnSuccessListener { snapshot ->
                if (snapshot.exists()) {
                    // Si el usuario existe, revisamos si la contraseña coincide
                    val passwordReal = snapshot.value.toString()

                    if (password == passwordReal) {

                        Toast.makeText(this, "Bienvenido, $username", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this, DashboardActivity::class.java)
                        startActivity(intent)
                        finish() // Cierra el login para no volver atrás
                    } else {
                        Toast.makeText(this, "Contraseña incorrecta", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    Toast.makeText(this, "El usuario no existe", Toast.LENGTH_SHORT).show()
                }
            }.addOnFailureListener {
                Toast.makeText(this, "Error de conexión", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnClear.setOnClickListener {
            binding.etUsername.text?.clear()
            binding.etPassword.text?.clear()
        }
    }
}