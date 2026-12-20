package io.pcla.app

import android.app.Activity
import android.net.Uri
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import io.pcla.core.auth.MicrosoftLogin

/**
 * In-app WebView for the Microsoft OAuth page.
 *
 * The redirect_uri is https://login.live.com/oauth20_desktop.srf. Android 12+ does not route an
 * unverified https link back into this app, so the old "system browser + login.live.com scheme"
 * path never received the callback. Loading the authorize page in a WebView and intercepting the
 * redirect here works on every supported Android version. The password is still typed on
 * Microsoft's own page, never into a field of ours.
 */
class MicrosoftLoginActivity : Activity() {

    private var handled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_AUTHORIZE_URL)
        if (url.isNullOrBlank()) {
            finish()
            return
        }
        val web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val target = request?.url?.toString() ?: return false
                if (target.startsWith(MicrosoftLogin.REDIRECT_URL)) {
                    handled = true
                    MicrosoftLoginFlow.onResult(this@MicrosoftLoginActivity, Uri.parse(target))
                    finish()
                    return true
                }
                return false
            }
        }
        setContentView(web)
        web.loadUrl(url)
    }

    override fun onDestroy() {
        super.onDestroy()
        // 用户按返回键退出 WebView：没有回调，但 busy 必须复位，否则之后点登录一直提示“正在登录中”
        if (!handled) MicrosoftLoginFlow.cancel()
    }

    companion object {
        const val EXTRA_AUTHORIZE_URL = "authorize_url"
    }
}
