package top.niunaijun.blackboxa.view.gms

import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import top.niunaijun.blackbox.BlackBoxCore
import top.niunaijun.blackboxa.R

class GoogleAccountActivity : AppCompatActivity() {

    private lateinit var layoutEmpty: LinearLayout
    private lateinit var imgEmptyBox: ImageView
    private lateinit var listAccounts: ListView
    private lateinit var tvGmsStatus: TextView
    private val accounts = mutableListOf<String>()
    private lateinit var adapter: AccountsAdapter
    private var userId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_google_account)
        userId = intent.getIntExtra("userID", 0)

        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val btnAddAccount = findViewById<Button>(R.id.btnAddAccount)
        val btnManageGms = findViewById<Button>(R.id.btnManageGms)
        layoutEmpty = findViewById(R.id.layoutEmpty)
        imgEmptyBox = findViewById(R.id.imgEmptyBox)
        listAccounts = findViewById(R.id.listAccounts)
        tvGmsStatus = findViewById(R.id.tvGmsStatus)

        adapter = AccountsAdapter()
        listAccounts.adapter = adapter

        tvGmsStatus.startAnimation(AnimationUtils.loadAnimation(this, R.anim.fade_up))
        imgEmptyBox.startAnimation(AnimationUtils.loadAnimation(this, R.anim.float_pulse))

        btnBack.setOnClickListener {
            finish()
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        }

        btnManageGms.setOnClickListener {
            GmsManagerActivity.start(this)
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }

        btnAddAccount.setOnClickListener {
            launchAddGoogleAccount()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val gmsInstalled = try {
            BlackBoxCore.get().isInstallGms(userId)
        } catch (e: Exception) {
            false
        }
        if (gmsInstalled) {
            tvGmsStatus.text = "خدمات Google (GMS) مفعّلة للمساحة #$userId"
            tvGmsStatus.setTextColor(getColor(R.color.status_ok))
        } else {
            tvGmsStatus.text = "خدمات Google (GMS) غير مفعّلة بعد — اضغط تفعيل بالأسفل"
            tvGmsStatus.setTextColor(getColor(R.color.status_warn))
        }

        accounts.clear()
        try {
            val am = AccountManager.get(this)
            val googleAccounts = am.getAccountsByType("com.google")
            googleAccounts.forEach { acc ->
                if (!acc.name.isNullOrEmpty()) {
                    accounts.add(acc.name)
                }
            }
        } catch (_: Exception) {
        }
        adapter.notifyDataSetChanged()

        if (accounts.isEmpty()) {
            layoutEmpty.visibility = View.VISIBLE
            listAccounts.visibility = View.GONE
        } else {
            layoutEmpty.visibility = View.GONE
            listAccounts.visibility = View.VISIBLE
        }
    }

    private fun launchAddGoogleAccount() {
        // First try launching Play Store inside BlackBox if GMS is installed
        try {
            if (BlackBoxCore.get().isInstallGms(userId)) {
                val ok = BlackBoxCore.get().launchApk("com.android.vending", userId)
                if (ok) {
                    Toast.makeText(this, "تم فتح Google Play داخل الناسخ لتسجيل الدخول", Toast.LENGTH_SHORT).show()
                    return
                }
            }
        } catch (_: Exception) {
        }

        // Fallback: system Google Account sign-in dialog
        try {
            val am = AccountManager.get(this)
            am.addAccount("com.google", null, null, null, this, null, null)
            return
        } catch (_: Exception) {
        }

        try {
            val intent = Intent(Settings.ACTION_ADD_ACCOUNT)
            intent.putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "فعّل خدمات GMS أولاً من زر الإدارة بالأعلى", Toast.LENGTH_LONG).show()
        }
    }

    private inner class AccountsAdapter : BaseAdapter() {
        override fun getCount(): Int = accounts.size
        override fun getItem(position: Int): Any = accounts[position]
        override fun getItemId(position: Int): Long = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val v = convertView ?: LayoutInflater.from(this@GoogleAccountActivity)
                .inflate(R.layout.item_google_account, parent, false)
            v.findViewById<TextView>(R.id.tvAccountEmail).text = accounts[position]
            return v
        }
    }

    companion object {
        fun start(context: Context, userId: Int = 0) {
            val intent = Intent(context, GoogleAccountActivity::class.java)
            intent.putExtra("userID", userId)
            context.startActivity(intent)
        }
    }
}
