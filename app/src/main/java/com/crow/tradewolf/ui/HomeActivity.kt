package com.crow.tradewolf.ui

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.crow.tradewolf.R
import com.crow.tradewolf.data.repository.AuthRepository
import com.google.android.material.button.MaterialButton

class HomeActivity : AppCompatActivity() {

    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        val tvWelcome = findViewById<TextView>(R.id.tvWelcome)
        val btnEditProfile = findViewById<MaterialButton>(R.id.btnEditProfile)
        val btnCreatePost = findViewById<MaterialButton>(R.id.btnCreatePost)
        val btnListPosts = findViewById<MaterialButton>(R.id.btnListPosts)
        val btnChats = findViewById<MaterialButton>(R.id.btnChats)
        val btnLogout = findViewById<MaterialButton>(R.id.btnLogout)

        tvWelcome.text = "Bienvenido a TradeWolf"

        btnEditProfile.setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            startActivity(intent)
        }

        btnCreatePost.setOnClickListener {
            val intent = Intent(this, CreatePostActivity::class.java)
            startActivity(intent)
        }

        btnListPosts.setOnClickListener {
            val intent = Intent(this, MyPostsActivity::class.java)
            startActivity(intent)
        }

        btnChats.setOnClickListener {
            val intent = Intent(this, ChatsListActivity::class.java)
            startActivity(intent)
        }

        btnLogout.setOnClickListener {
            authRepository.logout()

            Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }
    }
}