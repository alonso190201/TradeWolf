package com.crow.tradewolf.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.crow.tradewolf.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class MyPostsActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseDatabase.getInstance().reference

    private lateinit var etBuscar: EditText
    private lateinit var spFiltroCategoria: Spinner
    private lateinit var spFiltroTipo: Spinner
    private lateinit var btnAplicarFiltro: Button
    private lateinit var contenedorPosts: LinearLayout

    private val listaPosts = mutableListOf<MutableMap<String, String>>()

    private val categorias = listOf("Todas las categorías", "Ropa", "Comida", "Bebidas", "Accesorios", "Tecnología", "Maquillaje", "Juguetes", "Libros", "Apuntes", "Asesorías", "Tutorías", "Servicios", "Eventos", "Otros")
    private val tipos = listOf("Todos los tipos", "Producto nuevo", "Producto usado", "Servicio", "Comida por pedido", "Emprendimiento estable", "Emprendimiento itinerante", "Producto único", "Solicitud / ayuda", "A coordinar")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_posts)

        etBuscar = findViewById(R.id.etBuscar)
        spFiltroCategoria = findViewById(R.id.spFiltroCategoria)
        spFiltroTipo = findViewById(R.id.spFiltroTipo)
        btnAplicarFiltro = findViewById(R.id.btnAplicarFiltro)
        contenedorPosts = findViewById(R.id.contenedorPosts)

        spFiltroCategoria.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, categorias)
        spFiltroTipo.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, tipos)

        btnAplicarFiltro.setOnClickListener {
            mostrarPostsFiltrados()
        }

        cargarTodasPublicaciones()
    }

    private fun cargarTodasPublicaciones() {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            Toast.makeText(this, "No hay usuario activo", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        db.child("publicaciones")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    listaPosts.clear()

                    for (postSnapshot in snapshot.children) {
                        val postUserId = postSnapshot.child("userId").getValue(String::class.java) ?: ""
                        val post = mutableMapOf<String, String>()

                        post["id"] = postSnapshot.child("id").getValue(String::class.java) ?: postSnapshot.key.orEmpty()
                        post["userId"] = postUserId
                        post["titulo"] = postSnapshot.child("titulo").getValue(String::class.java) ?: ""
                        post["descripcion"] = postSnapshot.child("descripcion").getValue(String::class.java) ?: ""
                        post["categoria"] = postSnapshot.child("categoria").getValue(String::class.java) ?: ""
                        post["tipo"] = postSnapshot.child("tipo").getValue(String::class.java) ?: ""
                        post["precio"] = postSnapshot.child("precio").getValue(String::class.java) ?: ""
                        post["whatsapp"] = postSnapshot.child("whatsapp").getValue(String::class.java) ?: ""
                        post["imagenUrl"] = postSnapshot.child("imagenUrl").getValue(String::class.java) ?: ""

                        listaPosts.add(post)
                    }

                    mostrarPostsFiltrados()
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@MyPostsActivity, "Error: ${error.message}", Toast.LENGTH_LONG).show()
                }
            })
    }

    private fun mostrarPostsFiltrados() {
        contenedorPosts.removeAllViews()

        val textoBuscar = etBuscar.text.toString().trim().lowercase()
        val filtroCategoria = spFiltroCategoria.selectedItem.toString()
        val filtroTipo = spFiltroTipo.selectedItem.toString()

        val filtrados = listaPosts.filter { post ->
            val titulo = post["titulo"].orEmpty()
            val descripcion = post["descripcion"].orEmpty()
            val categoria = post["categoria"].orEmpty()
            val tipo = post["tipo"].orEmpty()

            val cumpleBusqueda = titulo.lowercase().contains(textoBuscar) || descripcion.lowercase().contains(textoBuscar)
            val cumpleCategoria = filtroCategoria == "Todas las categorías" || categoria == filtroCategoria
            val cumpleTipo = filtroTipo == "Todos los tipos" || tipo == filtroTipo

            cumpleBusqueda && cumpleCategoria && cumpleTipo
        }

        if (filtrados.isEmpty()) {
            val tv = TextView(this)
            tv.text = "No hay publicaciones disponibles."
            tv.setTextColor(android.graphics.Color.WHITE)
            tv.textSize = 16f
            contenedorPosts.addView(tv)
            return
        }

        for (post in filtrados) {
            agregarCardPost(post)
        }
    }

    private fun agregarCardPost(post: MutableMap<String, String>) {
        val id = post["id"].orEmpty()
        val postUserId = post["userId"].orEmpty()
        val currentUserId = auth.currentUser?.uid ?: ""

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(18, 18, 18, 18)
        card.setBackgroundColor(android.graphics.Color.rgb(22, 28, 48))

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 0, 0, 18)
        card.layoutParams = params

        val tv = TextView(this)
        tv.setTextColor(android.graphics.Color.WHITE)
        tv.textSize = 15f
        tv.text = """
            ${post["titulo"]}
            
            ${post["descripcion"]}
            
            Categoría: ${post["categoria"]}
            Tipo: ${post["tipo"]}
            Precio: S/ ${post["precio"]}
            WhatsApp: ${post["whatsapp"]}
        """.trimIndent()

        val btnContainer = LinearLayout(this)
        btnContainer.orientation = LinearLayout.HORIZONTAL

        if (postUserId == currentUserId) {
            // Es nuestra publicación, mostramos botones de editar y eliminar
            val btnEditar = Button(this)
            btnEditar.text = "Editar"
            btnEditar.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

            val btnEliminar = Button(this)
            btnEliminar.text = "Eliminar"
            btnEliminar.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)

            btnEditar.setOnClickListener {
                mostrarDialogEditar(post)
            }

            btnEliminar.setOnClickListener {
                eliminarPost(id)
            }

            btnContainer.addView(btnEditar)
            btnContainer.addView(btnEliminar)
        } else {
            // Es publicación de otro usuario, mostramos botón de contactar
            val btnContactar = Button(this)
            btnContactar.text = "Contactar"
            btnContactar.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            btnContactar.setOnClickListener {
                abrirChatConUsuario(postUserId)
            }

            btnContainer.addView(btnContactar)
        }

        card.addView(tv)
        card.addView(btnContainer)

        contenedorPosts.addView(card)
    }

    private fun abrirChatConUsuario(userId: String) {
        // Obtener datos del usuario para pasar a la pantalla de chat
        db.child("usuarios").child(userId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val nombres = snapshot.child("nombres").getValue(String::class.java) ?: "Usuario"
                    val apellidos = snapshot.child("apellidos").getValue(String::class.java) ?: ""
                    val nombreCompleto = "$nombres $apellidos"

                    val intent = Intent(this@MyPostsActivity, ChatActivity::class.java)
                    intent.putExtra("RECEIVER_ID", userId)
                    intent.putExtra("RECEIVER_NAME", nombreCompleto)
                    startActivity(intent)
                }

                override fun onCancelled(error: DatabaseError) {
                    Toast.makeText(this@MyPostsActivity, "Error al cargar datos del usuario", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun mostrarDialogEditar(post: MutableMap<String, String>) {
        val id = post["id"].orEmpty()

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(30, 20, 30, 10)

        val etTitulo = EditText(this)
        etTitulo.hint = "Título"
        etTitulo.setText(post["titulo"])

        val etDescripcion = EditText(this)
        etDescripcion.hint = "Descripción"
        etDescripcion.setText(post["descripcion"])

        val etPrecio = EditText(this)
        etPrecio.hint = "Precio"
        etPrecio.setText(post["precio"])

        val etWhatsapp = EditText(this)
        etWhatsapp.hint = "WhatsApp"
        etWhatsapp.setText(post["whatsapp"])

        layout.addView(etTitulo)
        layout.addView(etDescripcion)
        layout.addView(etPrecio)
        layout.addView(etWhatsapp)

        AlertDialog.Builder(this)
            .setTitle("Editar publicación")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val cambios = mapOf(
                    "titulo" to etTitulo.text.toString().trim(),
                    "descripcion" to etDescripcion.text.toString().trim(),
                    "precio" to etPrecio.text.toString().trim(),
                    "whatsapp" to etWhatsapp.text.toString().trim()
                )

                db.child("publicaciones")
                    .child(id)
                    .updateChildren(cambios)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Actualizado", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminarPost(id: String) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar publicación")
            .setMessage("¿Seguro?")
            .setPositiveButton("Eliminar") { _, _ ->
                db.child("publicaciones")
                    .child(id)
                    .removeValue()
                    .addOnSuccessListener {
                        Toast.makeText(this, "Eliminado", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
