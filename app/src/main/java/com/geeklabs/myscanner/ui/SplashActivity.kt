package com.geeklabs.myscanner.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.geeklabs.myscanner.R
import com.geeklabs.myscanner.extensions.launchActivity
import com.geeklabs.myscanner.extensions.withDelay
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {
    private var adView: AdView? = null
    private lateinit var adContainerView: FrameLayout

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = ContextCompat.getColor(this, R.color.colorPrimary)
        setContentView(R.layout.activity_splash)

        adContainerView = findViewById(R.id.adContainerView)
        MobileAds.initialize(this) { loadBanner() }

        withDelay(2000) {
            if (!isFinishing) {
                launchActivity<MainActivity>()
                finish()
            }
        }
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
    }
}
