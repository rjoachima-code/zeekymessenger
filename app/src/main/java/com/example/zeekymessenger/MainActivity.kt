package com.example.zeekymessenger

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Telephony
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.zeekymessenger.im.ZeekyUserManager
import com.example.zeekymessenger.scheduler.IncomingSmsReceiver
import com.example.zeekymessenger.ui.TooltipOverlayView
import com.example.zeekymessenger.viewmodel.MainViewModel
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch
import java.util.concurrent.Executor

class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()
    
    private lateinit var recyclerView: RecyclerView
    private lateinit var recyclerViewActive: RecyclerView
    private lateinit var adapter: InboxAdapter
    private lateinit var activeAdapter: ActiveUserAdapter
    private lateinit var tooltipOverlay: TooltipOverlayView
    private lateinit var executor: Executor
    private lateinit var biometricPrompt: androidx.biometric.BiometricPrompt
    private lateinit var promptInfo: androidx.biometric.BiometricPrompt.PromptInfo

    private val smsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            viewModel.loadSmsThreads()
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val readSmsGranted = permissions[Manifest.permission.READ_SMS] ?: false
        if (readSmsGranted) {
            viewModel.loadSmsThreads()
            checkShowTour()
        } else {
            Toast.makeText(this, getString(R.string.permission_denied), Toast.LENGTH_LONG).show()
        }
    }

    private val pickContactLauncher = registerForActivityResult(
        ActivityResultContracts.PickContact()
    ) { contactUri: Uri? ->
        contactUri?.let { uri ->
            resolveContactAndStartChat(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupRecyclerViews()
        setupListeners()
        observeViewModel()

        tooltipOverlay = findViewById(R.id.tooltipOverlay)

        setupBiometric()
        showBiometricPrompt()

        checkPermissionsAndLoad()
    }

    private fun setupRecyclerViews() {
        recyclerView = findViewById(R.id.recyclerViewInbox)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = InboxAdapter(emptyList()) { threadId ->
            deleteThread(threadId)
        }
        recyclerView.adapter = adapter

        recyclerViewActive = findViewById(R.id.recyclerViewActiveUsers)
        recyclerViewActive.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        activeAdapter = ActiveUserAdapter(emptyList()) { thread ->
            startConversation(thread.address, thread.contactName ?: thread.address)
        }
        recyclerViewActive.adapter = activeAdapter
    }

    private fun setupListeners() {
        findViewById<ChipGroup>(R.id.filterChipGroup).setOnCheckedStateChangeListener { _, checkedIds ->
            val selectedId = checkedIds.firstOrNull() ?: -1
            viewModel.applyFilters(null, selectedId)
        }

        findViewById<FloatingActionButton>(R.id.fabNewMessage).setOnClickListener {
            pickContactLauncher.launch(null)
        }
        
        findViewById<ImageView>(R.id.imageProfileHeader).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        
        findViewById<View>(R.id.buttonSearchHeader).setOnClickListener {
            Toast.makeText(this, "Search coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.filteredThreads.collect { threads ->
                        adapter.updateList(threads)
                    }
                }
                launch {
                    viewModel.threads.collect { allThreads ->
                        activeAdapter.updateList(allThreads)
                    }
                }
            }
        }
    }

    private fun checkPermissionsAndLoad() {
        val requiredPermissions = arrayOf(
            Manifest.permission.READ_SMS,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.CAMERA
        )
        
        val missingPermissions = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isEmpty()) {
            viewModel.loadSmsThreads()
            checkShowTour()
        } else {
            requestPermissionLauncher.launch(requiredPermissions)
        }
    }

    private fun checkShowTour() {
        val prefs = getSharedPreferences("tour", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("completed", false)) {
            startTour()
        }
    }

    private fun startTour() {
        val fab = findViewById<View>(R.id.fabNewMessage)
        tooltipOverlay.show(
            fab,
            getString(R.string.tooltip_media_title),
            getString(R.string.tooltip_media_body),
            false
        ) {
            val profile = findViewById<View>(R.id.imageProfileHeader)
            tooltipOverlay.show(
                profile,
                getString(R.string.tooltip_custom_title),
                getString(R.string.tooltip_custom_body),
                true
            ) {
                tooltipOverlay.visibility = View.GONE
                getSharedPreferences("tour", Context.MODE_PRIVATE).edit().putBoolean("completed", true).apply()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        LocalBroadcastManager.getInstance(this).registerReceiver(
            smsReceiver, IntentFilter(IncomingSmsReceiver.ACTION_SMS_RECEIVED)
        )
    }

    override fun onStop() {
        super.onStop()
        LocalBroadcastManager.getInstance(this).unregisterReceiver(smsReceiver)
    }

    private fun setupBiometric() {
        executor = ContextCompat.getMainExecutor(this)
        biometricPrompt = androidx.biometric.BiometricPrompt(this, executor,
            object : androidx.biometric.BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: androidx.biometric.BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                }
            })

        promptInfo = androidx.biometric.BiometricPrompt.PromptInfo.Builder()
            .setTitle("Biometric login for Zeeky Messenger")
            .setSubtitle("Log in using your biometric credential")
            .setNegativeButtonText("Use account password")
            .build()
    }

    private fun showBiometricPrompt() {
        biometricPrompt.authenticate(promptInfo)
    }

    private fun resolveContactAndStartChat(contactUri: Uri) {
        val projection = arrayOf(ContactsContract.Contacts._ID)
        contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val contactId = cursor.getString(0)
                val phoneCursor = contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    null,
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                    arrayOf(contactId),
                    null
                )
                
                phoneCursor?.use { pCursor ->
                    if (pCursor.moveToFirst()) {
                        val number = pCursor.getString(pCursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                        val name = pCursor.getString(pCursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME))
                        
                        startConversation(number, name)
                    }
                }
            }
        }
    }

    private fun startConversation(number: String, name: String) {
        val threadId = findThreadIdForAddress(number)
        val intent = Intent(this, ConversationActivity::class.java).apply {
            putExtra("thread_id", threadId)
            putExtra("address", name)
            putExtra("phone_number", number)
            putExtra("is_zeeky", ZeekyUserManager.isUserZeekyEnabled(number))
        }
        startActivity(intent)
    }

    private fun findThreadIdForAddress(address: String): Long {
        val uri = Uri.parse("content://sms/conversations")
        val projection = arrayOf(Telephony.Sms.THREAD_ID)
        val selection = "address = ?"
        val selectionArgs = arrayOf(address)
        
        contentResolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getLong(0)
            }
        }
        return -1L
    }

    private fun deleteThread(threadId: Long) {
        AlertDialog.Builder(this)
            .setTitle("Delete Conversation?")
            .setMessage("This will remove all messages in this thread.")
            .setPositiveButton("Delete") { _, _ ->
                val uri = Uri.parse("content://sms/conversations/$threadId")
                contentResolver.delete(uri, null, null)
                viewModel.loadSmsThreads()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
