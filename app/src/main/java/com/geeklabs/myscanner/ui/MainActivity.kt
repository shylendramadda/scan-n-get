package com.geeklabs.myscanner.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.RecyclerView
import au.com.bytecode.opencsv.CSVWriter
import com.geeklabs.myscanner.App
import com.geeklabs.myscanner.R
import com.geeklabs.myscanner.extensions.applySchedulers
import com.geeklabs.myscanner.extensions.toast
import com.geeklabs.myscanner.extensions.visible
import com.geeklabs.myscanner.models.User
import com.geeklabs.myscanner.usecase.UserUseCase
import com.geeklabs.myscanner.utils.AlertButtonClickListener
import com.geeklabs.myscanner.utils.AppUtils
import com.geeklabs.myscanner.utils.Constants
import com.geeklabs.myscanner.utils.PermissionUtils
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.zxing.integration.android.IntentIntegrator
import com.journeyapps.barcodescanner.CaptureActivity
import io.reactivex.Single
import io.reactivex.disposables.CompositeDisposable
import java.io.File
import java.io.FileWriter
import java.io.IOException
import javax.inject.Inject


class MainActivity : AppCompatActivity(), AlertButtonClickListener {

    @Inject
    lateinit var userUseCase: UserUseCase
    lateinit var userAdapter: UserAdapter
    private val disposables = CompositeDisposable()
    private var alertDialog: AlertDialog? = null
    private var contents = ""
    private var adView: AdView? = null
    private lateinit var adContainerView: FrameLayout

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = ContextCompat.getColor(this, R.color.colorPrimary)
        setContentView(R.layout.activity_main)
        (application as App).applicationComponent.inject(this)

        adContainerView = findViewById(R.id.adContainerView)
        MobileAds.initialize(this) { loadBanner() }

        userAdapter = UserAdapter()
        findViewById<RecyclerView>(R.id.rcvUsers).adapter = userAdapter
        findViewById<FloatingActionButton>(R.id.fbScanner).setOnClickListener {
            launchBarCodeScanner()
        }
        loadUsers()
        askPermissions()
    }

    private fun loadBanner() {
        adView = AdView(this).apply {
            setAdSize(getAdSize() ?: AdSize.BANNER)
            adUnitId = "ca-app-pub-1442001515615390/6660590040"
        }
        adContainerView.removeAllViews()
        adContainerView.addView(adView)
        val adRequest = AdRequest.Builder().build()
        adView?.loadAd(adRequest)
    }

    private fun getAdSize(): AdSize? {
        val displayMetrics = resources.displayMetrics
        val adWidthPixels = displayMetrics.widthPixels
        val density = displayMetrics.density
        val adWidth = (adWidthPixels / density).toInt()
        return AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(this, adWidth)
    }

    private fun askPermissions() {
        if (Build.VERSION.SDK_INT >= 23) {
            try {
                val permissionUtils = PermissionUtils(this)
                permissionUtils.requestAllMandatoryPermissions()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun loadUsers() {
        disposables.add(
            userUseCase.getAll()
                .applySchedulers()
                .doOnSubscribe { findViewById<ProgressBar>(R.id.progressBar).visible = true }
                .doFinally { findViewById<ProgressBar>(R.id.progressBar).visible = false }
                .subscribe({
                    userAdapter.mList = it
                    userAdapter.notifyItemRangeChanged(0, it.size)
                    findViewById<TextView>(R.id.tvNoData).visible = it.isEmpty()
                }, {
                    toast(getString(R.string.something_went_wrong))
                })
        )
    }

    private fun launchBarCodeScanner() {
        try {
            val intentIntegrator = IntentIntegrator(this)
            intentIntegrator.setPrompt("Scan a barcode or QR Code")
            intentIntegrator.setOrientationLocked(false)
            intentIntegrator.setBeepEnabled(true)
            intentIntegrator.captureActivity = CaptureActivity::class.java
            intentIntegrator.initiateScan()
        } catch (e: Exception) {
            toast(getString(R.string.something_went_wrong))
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK) return
        val intentResult = IntentIntegrator.parseActivityResult(requestCode, resultCode, data)
        if (intentResult != null) {
            val contents = intentResult.contents
            if (contents == null) {
                toast("Cancelled")
            } else {
                this.contents = contents
                println("User:$contents")
                showAlert("Info:", contents)
            }
        } else {
            super.onActivityResult(requestCode, resultCode, data)
        }
    }

    private fun showAlert(title: String, msg: String) {
        alertDialog = AppUtils.showAlertWithActions(
            this, title,
            msg, this, "Add", "Cancel"
        )
    }

    override fun onPositiveClicked() {
        saveInfo()
        alertDialog?.dismiss()
        alertDialog = null
    }

    override fun onNegativeClicked() {
        contents = ""
        alertDialog?.dismiss()
        alertDialog = null
    }

    private fun saveInfo() {
        if (contents.isEmpty()) {
            toast("Content should not be empty")
            return
        }
        val user = User()
        user.rawData = contents
        user.createdTime = System.currentTimeMillis()
        disposables.add(
            userUseCase.execute(user)
                .applySchedulers()
                .subscribe({
                    loadUsers()
                }, {
                    toast(getString(R.string.something_went_wrong))
                })
        )
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater = menuInflater
        inflater.inflate(R.menu.main_menu, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_export -> convertToCsv()
        }
        return super.onOptionsItemSelected(item)
    }

    private fun convertToCsv() {
        if (userAdapter.mList.isEmpty()) {
            toast("Please scan and add at least one to export")
            return
        }
        try {
            val rootPath = externalCacheDir
            val root = File(rootPath?.absolutePath + "/temp/")
            val destFile = File(root, Constants.csvName)
            if (!destFile.exists()) {
                destFile.parentFile?.mkdirs()
                destFile.createNewFile()
            }
            val csvWrite = CSVWriter(FileWriter(destFile))
            disposables.add(Single.just(Unit)
                .applySchedulers()
                .doOnSubscribe { findViewById<ProgressBar>(R.id.progressBar).visible = true }
                .doFinally { findViewById<ProgressBar>(R.id.progressBar).visible = false }
                .subscribe({
                    userAdapter.mList.forEach {
                        val arrStr =
                            arrayOf(
                                it.id.toString(),
                                it.rawData,
                                AppUtils.dateFormat1(it.createdTime)
                            )
                        csvWrite.writeNext(*arrStr)
                    }
                    csvWrite.close()
                    startFileShareIntent(destFile.absolutePath)
                }, {
                    toast(getString(R.string.something_went_wrong))
                })
            )
        } catch (e: IOException) {
            Log.e("MainActivity", e.message, e)
        }
    }

    private fun startFileShareIntent(filePath: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "*/*"
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            putExtra(
                Intent.EXTRA_SUBJECT,
                "Sharing file from the ScanNGet"
            )
            putExtra(
                Intent.EXTRA_TEXT,
                "Sharing file from the ScanNGet"
            )
            val fileURI = FileProvider.getUriForFile(
                this@MainActivity, this@MainActivity.packageName + ".provider",
                File(filePath)
            )
            putExtra(Intent.EXTRA_STREAM, fileURI)
        }
        startActivity(shareIntent)
    }

    override fun onPause() {
        adView?.pause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        adView?.resume()
    }

    override fun onDestroy() {
        adView?.destroy()
        super.onDestroy()
        disposables.clear()
    }
}
