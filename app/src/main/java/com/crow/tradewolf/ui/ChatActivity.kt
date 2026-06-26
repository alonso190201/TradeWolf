package com.crow.tradewolf.ui

import android.Manifest
import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.crow.tradewolf.R
import com.crow.tradewolf.data.repository.ChatRepository
import com.crow.tradewolf.model.Message
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatActivity : AppCompatActivity() {

    companion object {
        private const val VIEW_TYPE_SENT = 1
        private const val VIEW_TYPE_RECEIVED = 2
    }

    private lateinit var chatRepository: ChatRepository
    private lateinit var messagesAdapter: MessagesAdapter
    private lateinit var rvMessages: RecyclerView
    private lateinit var etMessage: TextInputEditText
    private lateinit var btnSend: MaterialButton
    private lateinit var btnBack: MaterialButton
    private lateinit var btnGallery: MaterialButton
    private lateinit var btnCamera: MaterialButton
    private lateinit var tvChatUser: TextView

    private var receiverId: String = ""
    private var receiverName: String = ""
    private var selectedImageUri: Uri? = null
    private var messageListener: ValueEventListener? = null

    private val messages = mutableListOf<Message>()

    // Launchers
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            selectedImageUri = it
            sendImageMessage()
        }
    }

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicture()) { success: Boolean ->
        if (success && selectedImageUri != null) {
            sendImageMessage()
        }
    }

    // Permission launchers
    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        if (permissions[Manifest.permission.READ_EXTERNAL_STORAGE] == true ||
            permissions[Manifest.permission.READ_MEDIA_IMAGES] == true) {
            openGallery()
        }
        if (permissions[Manifest.permission.CAMERA] == true) {
            openCamera()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        chatRepository = ChatRepository()
        receiverId = intent.getStringExtra("RECEIVER_ID") ?: ""
        receiverName = intent.getStringExtra("RECEIVER_NAME") ?: "Usuario"

        initViews()
        setupRecyclerView()
        loadReceiverInfo()
        listenToMessages()
    }

    private fun initViews() {
        rvMessages = findViewById(R.id.rvMessages)
        etMessage = findViewById(R.id.etMessage)
        btnSend = findViewById(R.id.btnSend)
        btnBack = findViewById(R.id.btnBack)
        btnGallery = findViewById(R.id.btnGallery)
        btnCamera = findViewById(R.id.btnCamera)
        tvChatUser = findViewById(R.id.tvChatUser)

        tvChatUser.text = receiverName

        btnBack.setOnClickListener { finish() }

        btnSend.setOnClickListener {
            val text = etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                sendTextMessage(text)
            }
        }

        btnGallery.setOnClickListener { checkGalleryPermissions() }
        btnCamera.setOnClickListener { checkCameraPermissions() }
    }

    private fun setupRecyclerView() {
        messagesAdapter = MessagesAdapter(messages, chatRepository.getCurrentUserId() ?: "")
        val layoutManager = LinearLayoutManager(this)
        layoutManager.stackFromEnd = true  // Los mensajes nuevos aparecen al final (abajo)
        rvMessages.layoutManager = layoutManager
        rvMessages.adapter = messagesAdapter
    }

    private fun loadReceiverInfo() {
        chatRepository.getUserInfo(
            receiverId,
            onSuccess = { userData ->
                val nombres = userData["nombres"] as? String ?: ""
                val apellidos = userData["apellidos"] as? String ?: ""
                tvChatUser.text = "$nombres $apellidos"
            },
            onError = { /* Manejar error */ }
        )
    }

    private fun listenToMessages() {
        messageListener = chatRepository.listenToMessages(
            receiverId,
            onNewMessage = { newMessages ->
                messages.clear()
                // Firebase ya envía los mensajes ordenados por timestamp, así que solo los agregamos
                messages.addAll(newMessages)
                messagesAdapter.notifyDataSetChanged()
                // Ir directamente al último mensaje
                if (messages.isNotEmpty()) {
                    rvMessages.scrollToPosition(messages.size - 1)
                }
            },
            onError = { error ->
                Toast.makeText(this, "Error: $error", Toast.LENGTH_SHORT).show()
            }
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        // Limpiar el listener para evitar fugas de memoria
        messageListener?.let {
            val currentUserId = chatRepository.getCurrentUserId()
            if (currentUserId != null) {
                val chatId = chatRepository.getChatId(currentUserId, receiverId)
                val db = FirebaseDatabase.getInstance().reference
                db.child("chats").child(chatId).child("messages").removeEventListener(it)
            }
        }
    }

    private fun sendTextMessage(text: String) {
        chatRepository.sendMessage(
            receiverId,
            text,
            onSuccess = { etMessage.text?.clear() },
            onError = { error ->
                Toast.makeText(this, "Error: $error", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun sendImageMessage() {
        val imageUri = selectedImageUri ?: return
        val text = etMessage.text.toString().trim()

        // Mostrar ProgressDialog mientras se sube la imagen
        val progressDialog = ProgressDialog(this)
        progressDialog.setMessage("Subiendo imagen...")
        progressDialog.setCancelable(false)
        progressDialog.show()

        // Subir la imagen a Firebase Storage
        chatRepository.uploadImageToStorage(
            imageUri,
            onSuccess = { publicUrl ->
                progressDialog.dismiss()
                // Enviar el mensaje con la URL pública
                chatRepository.sendMessageWithImage(
                    receiverId,
                    text,
                    publicUrl,
                    onSuccess = {
                        etMessage.text?.clear()
                        selectedImageUri = null
                        Toast.makeText(this, "Mensaje enviado!", Toast.LENGTH_SHORT).show()
                    },
                    onError = { error ->
                        Toast.makeText(this, "Error: $error", Toast.LENGTH_SHORT).show()
                    }
                )
            },
            onError = { error ->
                progressDialog.dismiss()
                Toast.makeText(this, "Error al subir imagen: $error", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun checkGalleryPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_MEDIA_IMAGES)
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            openGallery()
        }
    }

    private fun openGallery() {
        galleryLauncher.launch("image/*")
    }

    private fun checkCameraPermissions() {
        val permissionsToRequest = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.CAMERA)
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        } else {
            openCamera()
        }
    }

    private fun openCamera() {
        val photoFile = try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val storageDir = getExternalFilesDir(null)
            java.io.File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir).apply {
                selectedImageUri = Uri.fromFile(this)
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error al crear archivo de imagen", Toast.LENGTH_SHORT).show()
            return
        }

        selectedImageUri?.let { cameraLauncher.launch(it) }
    }

    inner class MessagesAdapter(
        private val messages: List<Message>,
        private val currentUserId: String
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        override fun getItemViewType(position: Int): Int {
            val message = messages[position]
            return if (message.senderId == currentUserId) {
                VIEW_TYPE_SENT
            } else {
                VIEW_TYPE_RECEIVED
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            return if (viewType == VIEW_TYPE_SENT) {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_message_sent, parent, false)
                SentMessageViewHolder(view)
            } else {
                val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_message_received, parent, false)
                ReceivedMessageViewHolder(view)
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val message = messages[position]
            if (holder is SentMessageViewHolder) {
                holder.bind(message)
            } else if (holder is ReceivedMessageViewHolder) {
                holder.bind(message)
            }
        }

        override fun getItemCount(): Int = messages.size

        inner class SentMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvMessageText: TextView = itemView.findViewById(R.id.tvMessageText)
            private val tvMessageTime: TextView = itemView.findViewById(R.id.tvMessageTime)
            private val ivMessageImage: ImageView = itemView.findViewById(R.id.ivMessageImage)

            fun bind(message: Message) {
                if (message.imageUrl.isNotEmpty()) {
                    ivMessageImage.visibility = View.VISIBLE
                    try {
                        Glide.with(itemView.context)
                            .load(Uri.parse(message.imageUrl))
                            .placeholder(android.R.drawable.ic_menu_gallery)
                            .error(android.R.drawable.ic_menu_report_image)
                            .into(ivMessageImage)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        ivMessageImage.visibility = View.GONE
                    }
                } else {
                    ivMessageImage.visibility = View.GONE
                }

                if (message.text.isNotEmpty()) {
                    tvMessageText.text = message.text
                    tvMessageText.visibility = View.VISIBLE
                } else {
                    tvMessageText.visibility = View.GONE
                }

                tvMessageTime.text = formatTimestamp(message.timestamp)
            }
        }

        inner class ReceivedMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvMessageText: TextView = itemView.findViewById(R.id.tvMessageText)
            private val tvMessageTime: TextView = itemView.findViewById(R.id.tvMessageTime)
            private val ivMessageImage: ImageView = itemView.findViewById(R.id.ivMessageImage)

            fun bind(message: Message) {
                if (message.imageUrl.isNotEmpty()) {
                    ivMessageImage.visibility = View.VISIBLE
                    try {
                        Glide.with(itemView.context)
                            .load(Uri.parse(message.imageUrl))
                            .placeholder(android.R.drawable.ic_menu_gallery)
                            .error(android.R.drawable.ic_menu_report_image)
                            .into(ivMessageImage)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        ivMessageImage.visibility = View.GONE
                    }
                } else {
                    ivMessageImage.visibility = View.GONE
                }

                if (message.text.isNotEmpty()) {
                    tvMessageText.text = message.text
                    tvMessageText.visibility = View.VISIBLE
                } else {
                    tvMessageText.visibility = View.GONE
                }

                tvMessageTime.text = formatTimestamp(message.timestamp)
            }
        }

        private fun formatTimestamp(timestamp: Long): String {
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }
    }
}
