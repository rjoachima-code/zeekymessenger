package com.example.zeekymessenger

import android.Manifest
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.Color
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import android.telephony.SmsManager
import android.view.HapticFeedbackConstants
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zeekymessenger.ai.SmartReplyHelper
import com.example.zeekymessenger.db.ChatSettings
import com.example.zeekymessenger.db.ZeekyDatabase
import com.example.zeekymessenger.im.EncryptionEngine
import com.example.zeekymessenger.im.HybridMessageRouter
import com.example.zeekymessenger.scheduler.SmsScheduler
import com.example.zeekymessenger.ui.ParticleEffectView
import com.example.zeekymessenger.ui.StickerPickerBottomSheet
import com.example.zeekymessenger.ui.TooltipOverlayView
import com.example.zeekymessenger.viewmodel.ChatViewModel
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.imageview.ShapeableImageView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.*

class ConversationActivity : AppCompatActivity() {

    private val viewModel: ChatViewModel by viewModels()

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: MessageAdapter
    private lateinit var particleEffectView: ParticleEffectView
    private lateinit var suggestionChipGroup: ChipGroup
    private lateinit var suggestionScrollView: View
    private lateinit var textTypingIndicator: TextView
    private lateinit var buttonMic: ImageButton
    private lateinit var buttonSend: ImageButton
    private lateinit var tooltipOverlay: TooltipOverlayView
    private lateinit var cameraPreview: PreviewView
    
    private var threadId: Long = -1
    private var phoneNumber: String? = null
    private var isZeekyMode: Boolean = false
    private lateinit var messageRouter: HybridMessageRouter
    
    private var mediaRecorder: MediaRecorder? = null
    private var audioFile: File? = null
    private var mediaPlayer: MediaPlayer? = null
    
    private var photoUri: Uri? = null

    private val DELIVERED_ACTION = "com.example.zeekymessenger.SMS_DELIVERED"
    private val handler = Handler(Looper.getMainLooper())
    private val pendingSends = mutableMapOf<Long, Runnable>()

    private val deliveredReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.loadMessages()
        }
    }

    private val pickMedia = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            sendMediaMessage(uri)
        }
    }

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success && photoUri != null) {
            sendMediaMessage(photoUri!!)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_conversation)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.conversationRoot)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        threadId = intent.getLongExtra("thread_id", -1)
        phoneNumber = intent.getStringExtra("phone_number")
        isZeekyMode = intent.getBooleanExtra("is_zeeky", false)
        val displayAddress = intent.getStringExtra("address") ?: "Messages"

        viewModel.init(threadId, isZeekyMode)
        messageRouter = HybridMessageRouter(this)

        setupUI(displayAddress)
        setupSwipeGestures()
        observeViewModel()
        
        if (isZeekyMode) {
            simulateTyping()
        }
        
        checkShowChatTour()
    }

    private fun setupUI(displayAddress: String) {
        findViewById<ImageButton>(R.id.buttonBack).setOnClickListener { finish() }
        findViewById<TextView>(R.id.textHeaderName).text = displayAddress
        val headerAvatar: ShapeableImageView = findViewById(R.id.imageHeaderAvatar)
        
        if (phoneNumber != null) {
            val contactInfo = ContactHelper.resolveContact(this, phoneNumber!!)
            if (contactInfo.photoUri != null) {
                headerAvatar.setImageURI(Uri.parse(contactInfo.photoUri))
                headerAvatar.setPadding(0, 0, 0, 0)
            }
        }

        particleEffectView = findViewById(R.id.particleEffectView)
        suggestionChipGroup = findViewById(R.id.suggestionChipGroup)
        suggestionScrollView = findViewById(R.id.suggestionScrollView)
        textTypingIndicator = findViewById(R.id.textTypingIndicator)
        tooltipOverlay = findViewById(R.id.tooltipOverlay)
        cameraPreview = findViewById(R.id.cameraPreview)
        
        buttonMic = findViewById(R.id.buttonMic)
        buttonSend = findViewById(R.id.buttonSend)

        recyclerView = findViewById(R.id.recyclerViewMessages)
        val layoutManager = LinearLayoutManager(this)
        layoutManager.stackFromEnd = true
        recyclerView.layoutManager = layoutManager
        
        adapter = MessageAdapter(
            onUndoClick = { position -> cancelMessage(position) },
            onLongClick = { position -> showActionMenu(position) },
            onVoicePlayClick = { position -> playVoiceNote(position) }
        )
        recyclerView.adapter = adapter

        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy < 0) { 
                    val firstVisible = layoutManager.findFirstVisibleItemPosition()
                    if (firstVisible <= 5) {
                        viewModel.loadMoreMessages()
                    }
                }
            }
        })

        findViewById<ImageButton>(R.id.buttonCameraInput).setOnClickListener {
            prepareCamera()
        }

        findViewById<ImageButton>(R.id.buttonAttach).setOnClickListener {
            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        findViewById<ImageButton>(R.id.buttonStickers).setOnClickListener {
            val picker = StickerPickerBottomSheet { url, isGif ->
                sendSticker(url, isGif)
            }
            picker.show(supportFragmentManager, "StickerPicker")
        }

        buttonSend.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            prepareSendMessage()
        }

        buttonMic.setOnLongClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            startRecording()
            true
        }
        
        buttonMic.setOnTouchListener { _, event ->
            if (event.action == android.view.MotionEvent.ACTION_UP) {
                stopRecording()
            }
            false
        }

        val editMessage = findViewById<EditText>(R.id.editMessage)
        editMessage.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (s.isNullOrBlank()) {
                    buttonSend.visibility = View.GONE
                    buttonMic.visibility = View.VISIBLE
                } else {
                    buttonMic.visibility = View.GONE
                    buttonSend.visibility = View.VISIBLE
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        registerReceiver(deliveredReceiver, IntentFilter(DELIVERED_ACTION), RECEIVER_EXPORTED)
    }

    private fun setupSwipeGestures() {
        val swipeHandler = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(r: RecyclerView, vh: RecyclerView.ViewHolder, t: RecyclerView.ViewHolder) = false
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                val message = adapter.currentList[position]
                if (direction == ItemTouchHelper.RIGHT) {
                    findViewById<EditText>(R.id.editMessage).hint = "Replying to: ${message.body.take(20)}..."
                    adapter.notifyItemChanged(position)
                } else {
                    Toast.makeText(this@ConversationActivity, "Sent at: ${Date(message.date)}", Toast.LENGTH_SHORT).show()
                    adapter.notifyItemChanged(position)
                }
            }
        }
        ItemTouchHelper(swipeHandler).attachToRecyclerView(recyclerView)
    }

    private fun prepareCamera() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.CAMERA), 2)
            return
        }

        val photoFile = File(externalCacheDir, "camera_photo_${System.currentTimeMillis()}.jpg")
        photoUri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", photoFile)
        photoUri?.let { takePhoto.launch(it) }
    }

    private fun startRecording() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.RECORD_AUDIO), 3)
            return
        }

        audioFile = File(externalCacheDir, "voice_note_${System.currentTimeMillis()}.mp4")
        mediaRecorder = MediaRecorder(this).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(audioFile?.absolutePath)
            prepare()
            start()
        }
        Toast.makeText(this, "Recording...", Toast.LENGTH_SHORT).show()
    }

    private fun stopRecording() {
        mediaRecorder?.apply {
            try {
                stop()
            } catch (e: Exception) {
                e.printStackTrace()
            }
            release()
        }
        mediaRecorder = null
        if (audioFile != null && audioFile!!.exists()) {
            sendVoiceNote(audioFile!!)
        }
    }

    private fun sendVoiceNote(file: File) {
        val newMsg = SmsMessage(
            id = System.currentTimeMillis(),
            body = "Voice Note",
            date = System.currentTimeMillis(),
            isSent = true,
            audioUri = file.absolutePath,
            isIM = isZeekyMode
        )
        val currentList = adapter.currentList.toMutableList()
        currentList.add(newMsg)
        adapter.submitList(currentList)
        recyclerView.scrollToPosition(currentList.size - 1)
    }

    private fun playVoiceNote(position: Int) {
        val message = adapter.currentList[position]
        if (message.audioUri != null) {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(message.audioUri)
                prepare()
                start()
                setOnCompletionListener { release() }
            }
        }
    }

    private fun startCameraPreview() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = cameraPreview.surfaceProvider
            }
            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, preview)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.messages.collect { messages ->
                        adapter.submitList(messages)
                    }
                }
                launch {
                    viewModel.chatSettings.collect { settings ->
                        settings?.let { adapter.updateSettings(it) }
                    }
                }
            }
        }
    }

    private fun simulateTyping() {
        handler.postDelayed({
            textTypingIndicator.visibility = View.VISIBLE
            handler.postDelayed({
                textTypingIndicator.visibility = View.GONE
            }, 3000)
        }, 2000)
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(deliveredReceiver)
        pendingSends.values.forEach { handler.removeCallbacks(it) }
        mediaPlayer?.release()
    }

    private fun showActionMenu(position: Int) {
        val message = adapter.currentList[position]
        val options = arrayOf("Edit", "Delete", "Copy")
        AlertDialog.Builder(this)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showEditDialog(position)
                    1 -> confirmDelete(message.id)
                    2 -> copyToClipboard(message.body)
                }
            }
            .show()
    }

    private fun confirmDelete(msgId: Long) {
        AlertDialog.Builder(this)
            .setTitle("Delete Message?")
            .setMessage("This will remove the message from your device.")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteMessage(msgId)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun copyToClipboard(text: String) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText("ZeekyMessage", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    private fun checkShowChatTour() {
        val prefs = getSharedPreferences("tour", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("chat_completed", false)) {
            startChatTour()
        }
    }

    private fun startChatTour() {
        tooltipOverlay.show(
            buttonMic,
            getString(R.string.tooltip_safety_title),
            getString(R.string.tooltip_safety_body),
            true
        ) {
            tooltipOverlay.visibility = View.GONE
            getSharedPreferences("tour", Context.MODE_PRIVATE).edit().putBoolean("chat_completed", true).apply()
        }
    }

    private fun prepareSendMessage() {
        val editMessage = findViewById<EditText>(R.id.editMessage)
        val messageText = editMessage.text.toString()
        if (messageText.isBlank()) return

        val msgId = System.currentTimeMillis()
        val newMsg = SmsMessage(
            id = msgId,
            body = messageText,
            date = System.currentTimeMillis(),
            isSent = true,
            deliveryStatus = SmsMessage.STATUS_PENDING,
            isUndoable = true,
            isIM = isZeekyMode
        )
        
        val currentList = adapter.currentList.toMutableList()
        currentList.add(newMsg)
        adapter.submitList(currentList)
        recyclerView.scrollToPosition(currentList.size - 1)
        
        editMessage.setText("")
        suggestionScrollView.visibility = View.GONE

        val runnable = Runnable {
            actualSendMessage(msgId, messageText)
        }
        pendingSends[msgId] = runnable
        handler.postDelayed(runnable, 5000)
    }

    private fun actualSendMessage(msgId: Long, text: String) {
        if (phoneNumber == null) return
        messageRouter.sendMessage(phoneNumber!!, text) { success, _ ->
            if (success) {
                viewModel.loadMessages()
            } else {
                Toast.makeText(this, "Failed to send message", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun cancelMessage(position: Int) {
        val message = adapter.currentList[position]
        handler.removeCallbacks(pendingSends[message.id]!!)
        pendingSends.remove(message.id)
        val currentList = adapter.currentList.toMutableList()
        currentList.removeAt(position)
        adapter.submitList(currentList)
        Toast.makeText(this, "Message cancelled", Toast.LENGTH_SHORT).show()
    }

    private fun showEditDialog(position: Int) {
        val message = adapter.currentList[position]
        if (!message.isSent || message.isSticker) return

        val input = EditText(this).apply {
            setText(message.body)
            setSelection(message.body.length)
        }

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.edit_message_title))
            .setView(input)
            .setPositiveButton(getString(R.string.save)) { _, _ ->
                val newBody = input.text.toString()
                if (newBody != message.body) {
                    message.body = newBody
                    message.isEdited = true
                    adapter.notifyItemChanged(position)
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun sendMediaMessage(uri: Uri) {
        val newMsg = SmsMessage(
            id = System.currentTimeMillis(),
            body = "Photo attached",
            date = System.currentTimeMillis(),
            isSent = true,
            mediaUri = uri.toString(),
            mimeType = "image/*",
            isIM = isZeekyMode
        )
        val currentList = adapter.currentList.toMutableList()
        currentList.add(newMsg)
        adapter.submitList(currentList)
        recyclerView.scrollToPosition(currentList.size - 1)
    }

    private fun sendSticker(url: String, isGif: Boolean) {
        val newMsg = SmsMessage(
            id = System.currentTimeMillis(),
            body = "",
            date = System.currentTimeMillis(),
            isSent = true,
            mediaUri = url,
            isSticker = true,
            isIM = isZeekyMode
        )
        val currentList = adapter.currentList.toMutableList()
        currentList.add(newMsg)
        adapter.submitList(currentList)
        recyclerView.scrollToPosition(currentList.size - 1)
    }

    private fun showDateTimePicker() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(this, { _, year, month, day ->
            TimePickerDialog(this, { _, hour, minute ->
                val scheduledCalendar = Calendar.getInstance()
                scheduledCalendar.set(year, month, day, hour, minute)
                
                val editMessage = findViewById<EditText>(R.id.editMessage)
                val messageText = editMessage.text.toString()
                
                if (messageText.isNotBlank() && phoneNumber != null) {
                    SmsScheduler.scheduleSms(
                        this,
                        phoneNumber!!,
                        messageText,
                        scheduledCalendar.timeInMillis
                    )
                    Toast.makeText(this, "Message scheduled!", Toast.LENGTH_SHORT).show()
                    editMessage.setText("")
                }
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_conversation, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_chat_settings -> {
                showChatSettingsDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showChatSettingsDialog() {
        val colors = arrayOf("Messenger Blue", "Electric Cyan", "Vibrant Pink", "Classic Gray")
        val hexColors = intArrayOf(0xFF3B82F6.toInt(), 0xFF06B6D4.toInt(), 0xFFFF2D55.toInt(), 0xFF8E8E93.toInt())

        AlertDialog.Builder(this)
            .setTitle("Chat Appearance")
            .setItems(colors) { _, which ->
                viewModel.saveChatSettings(hexColors[which])
            }
            .show()
    }
}
