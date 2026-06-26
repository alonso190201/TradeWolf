package com.crow.tradewolf.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.crow.tradewolf.R
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class CreatePostActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance().reference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_post)

        val etTitulo = findViewById<EditText>(R.id.etTitulo)
        val etDescripcion = findViewById<EditText>(R.id.etDescripcion)
        val spCategoria = findViewById<Spinner>(R.id.spCategoria)
        val spTipo = findViewById<Spinner>(R.id.spTipo)
        val etPrecio = findViewById<EditText>(R.id.etPrecio)
        val etWhatsapp = findViewById<EditText>(R.id.etWhatsapp)
        val etImagenUrl = findViewById<EditText>(R.id.etImagenUrl)
        val btnPublicar = findViewById<MaterialButton>(R.id.btnPublicar)

        val categorias = listOf(
            "Selecciona categoría",
            "Ropa",
            "Comida",
            "Bebidas",
            "Accesorios",
            "Tecnología",
            "Maquillaje",
            "Juguetes",
            "Libros",
            "Apuntes",
            "Asesorías",
            "Tutorías",
            "Servicios",
            "Eventos",
            "Otros"
        )

        val tipos = listOf(
            "Selecciona tipo",
            "Producto nuevo",
            "Producto usado",
            "Servicio",
            "Comida por pedido",
            "Emprendimiento estable",
            "Emprendimiento itinerante",
            "Producto único",
            "Solicitud / ayuda",
            "A coordinar"
        )

        spCategoria.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            categorias
        )

        spTipo.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            tipos
        )

        btnPublicar.setOnClickListener {

            val user = auth.currentUser

            if (user == null) {
                Toast.makeText(this, "No hay usuario activo. Inicia sesión otra vez.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            val titulo = etTitulo.text.toString().trim()
            val descripcion = etDescripcion.text.toString().trim()
            val categoria = spCategoria.selectedItem.toString()
            val tipo = spTipo.selectedItem.toString()
            val precio = etPrecio.text.toString().trim()
            val whatsapp = etWhatsapp.text.toString().trim()
            val imagenUrl = etImagenUrl.text.toString().trim()

            if (titulo.isEmpty() || descripcion.isEmpty() || precio.isEmpty() || whatsapp.isEmpty()) {
                Toast.makeText(this, "Completa título, descripción, precio y WhatsApp", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (categoria == "Selecciona categoría") {
                Toast.makeText(this, "Selecciona categoría", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (tipo == "Selecciona tipo") {
                Toast.makeText(this, "Selecciona tipo", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val id = db.child("publicaciones").push().key ?: System.currentTimeMillis().toString()

            val data = hashMapOf(
                "id" to id,
                "userId" to user.uid,
                "userEmail" to (user.email ?: ""),
                "titulo" to titulo,
                "descripcion" to descripcion,
                "categoria" to categoria,
                "tipo" to tipo,
                "precio" to precio,
                "whatsapp" to whatsapp,
                "imagenUrl" to imagenUrl,
                "createdAt" to System.currentTimeMillis()
            )

            btnPublicar.isEnabled = false
            btnPublicar.text = "Publicando..."

            db.child("publicaciones")
                .child(id)
                .setValue(data)
                .addOnSuccessListener {
                    Toast.makeText(this, "Publicación guardada", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "ERROR: ${e.message}", Toast.LENGTH_LONG).show()
                    btnPublicar.isEnabled = true
                    btnPublicar.text = "Publicar"
                }
        }
    }
}