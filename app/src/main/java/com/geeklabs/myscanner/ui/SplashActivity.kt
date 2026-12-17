package com.geeklabs.myscanner.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.FrameLayout
import androidx.appcompat.app.AppCompatActivity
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
        val adWidthPixels = if (adContainerView.width == 0) {
            resources.displayMetrics.widthPixels
        } else {
            adContainerView.width
        }
        val density = resources.displayMetrics.density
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
