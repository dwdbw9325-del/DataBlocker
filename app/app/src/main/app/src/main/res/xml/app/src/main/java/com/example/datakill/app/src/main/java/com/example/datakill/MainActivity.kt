package com.example.datakill

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.UserManager
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.DataOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var dpm: DevicePolicyManager
    private lateinit var adminComponent: ComponentName
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, AdminReceiver::class.java)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
        }

        statusText = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 48)
        }

        val disableBtn = Button(this).apply {
            text = "כבה חבילת גלישה לצמיתות"
            setOnClickListener { disableMobileDataPermanently() }
        }

        val enableBtn = Button(this).apply {
            text = "אפשר גלישה חזרה"
            setOnClickListener { enableMobileData() }
        }

        layout.addView(statusText)
        layout.addView(disableBtn)
        layout.addView(enableBtn)
        setContentView(layout)

        updateStatus()
    }

    private fun disableMobileDataPermanently() {
        val rootOk = runRootCommand("svc data disable && settings put global mobile_data 0")
        var locked = false

        if (dpm.isDeviceOwnerApp(packageName)) {
            dpm.addUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_MOBILE_NETWORKS)
            locked = true
        }

        when {
            rootOk && locked -> showToast("הגלישה כובתה וננעלה לצמיתות")
            rootOk -> showToast("הגלישה כובתה (לנעילה מההגדרות יש להגדיר Device Owner)")
            locked -> showToast("שינוי הגדרות ננעל, אך נדרש Root לכיבוי אוטומטי")
            else -> showToast("נדרש Root או Shizuku/ADB לכיבוי הנתונים")
        }
        updateStatus()
    }

    private fun enableMobileData() {
        if (dpm.isDeviceOwnerApp(packageName)) {
            dpm.clearUserRestriction(adminComponent, UserManager.DISALLOW_CONFIG_MOBILE_NETWORKS)
        }
        val rootOk = runRootCommand("svc data enable && settings put global mobile_data 1")
        showToast(if (rootOk) "חבילת הגלישה הופעלה" else "שוחררה נעילת הגדרות")
        updateStatus()
    }

    private fun updateStatus() {
        val isOwner = dpm.isDeviceOwnerApp(packageName)
        statusText.text = if (isOwner) {
            "סטטוס: האפליקציה מוגדרת כ-Device Owner (נעילה פעילה)"
        } else {
            "סטטוס: אפליקציה רגילה (מומלץ להגדיר Device Owner)"
        }
    }

    private fun runRootCommand(command: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("su")
            DataOutputStream(process.outputStream).use { os ->
                os.writeBytes("$command\n")
                os.writeBytes("exit\n")
                os.flush()
            }
            process.waitFor() == 0
        } catch (e: Exception) {
            false
        }
    }

    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }
}
