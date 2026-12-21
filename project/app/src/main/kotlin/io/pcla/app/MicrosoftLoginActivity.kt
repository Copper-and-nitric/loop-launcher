package io.pcla.app

import android.app.Activity
import android.graphics.Bitmap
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
                    finishWith(target)
                    return true
                }
                return false
            }

            // 有些 ROM/WebView 对服务端 302 只触发 onPageStarted 不触发 shouldOverrideUrlLoading，
            // 两条路都拦一次，避免登录页已经拿到 code 却卡在空白页。
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                if (url != null && url.startsWith(MicrosoftLogin.REDIRECT_URL)) finishWith(url)
            }
        }
        setContentView(web)
        web.loadUrl(url)
    }

    private fun finishWith(target: String) {
        if (handled) return
        handled = true
        MicrosoftLoginFlow.onResult(this, Uri.parse(target))
        finish()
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
