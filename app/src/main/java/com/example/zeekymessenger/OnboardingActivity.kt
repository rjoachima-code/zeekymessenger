package com.example.zeekymessenger

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Telephony
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

class OnboardingActivity : AppCompatActivity() {

    private val requestDefaultSmsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // Whether they accepted or not, we proceed to Main to handle permissions
        proceedToMain()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Check if already completed
        val prefs = getSharedPreferences("onboarding", Context.MODE_PRIVATE)
        if (prefs.getBoolean("completed", false)) {
            proceedToMain()
            return
        }

        setContentView(R.layout.activity_onboarding)

        findViewById<MaterialButton>(R.id.buttonOnboardingStart).setOnClickListener {
            requestDefaultSms()
        }
    }

    private fun requestDefaultSms() {
        if (packageName != Telephony.Sms.getDefaultSmsPackage(this)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = getSystemService(RoleManager::class.java)
                if (roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
                    val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS)
                    requestDefaultSmsLauncher.launch(intent)
                } else {
                    proceedToMain()
                }
            } else {
                val intent = Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT)
                intent.putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, packageName)
                requestDefaultSmsLauncher.launch(intent)
            }
        } else {
            proceedToMain()
        }
    }

    private fun proceedToMain() {
        getSharedPreferences("onboarding", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("completed", true)
            .apply()
            
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
