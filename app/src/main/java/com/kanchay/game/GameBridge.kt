package com.kanchay.game

import android.webkit.JavascriptInterface

/** `window.KanchayApp` inside the game page. Only the bundled game page is ever loaded in the WebView. */
class GameBridge(private val activity: MainActivity) {

    @JavascriptInterface
    fun isApp(): Boolean = true

    @JavascriptInterface
    fun isRewardedReady(): Boolean = activity.ads.isRewardedReady()

    @JavascriptInterface
    fun loadRewarded() {
        activity.runOnUiThread { activity.ads.loadRewarded() }
    }

    @JavascriptInterface
    fun showRewarded() {
        activity.runOnUiThread { activity.ads.showRewarded() }
    }

    @JavascriptInterface
    fun onLevelDone(level: Int) {
        activity.runOnUiThread { activity.ads.onLevelDone(level) }
    }
}
