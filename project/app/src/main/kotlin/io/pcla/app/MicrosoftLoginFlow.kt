package io.pcla.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import io.pcla.app.ui.AccountState
import io.pcla.core.auth.MicrosoftLogin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * 正版登录的那一跳：在 App 内的 WebView 里打开**微软自己的页面**输密码，回到 App 后拿 code 换账号。
 *
 * 为什么不把账号密码抄进启动器的网页框里：密码只该进 login.live.com，启动器经手一次就多一份泄露面；
 * 而且微软在浏览器里能处理双重验证、验证码、陌生设备提醒，这些自己模仿不出来。
 *
 * 为什么用 WebView 而不是系统浏览器：redirect_uri 是 https://login.live.com/oauth20_desktop.srf，
 * Android 12+ 不会把未验证的 https 链接交回 App，系统浏览器那条路收不到回调；
 * 在 WebView 里拦截这个地址就与系统版本无关（见 MicrosoftLoginActivity）。
 */
object MicrosoftLoginFlow {

    private const val REQUEST_CODE = 0x4D53 // "MS"
    private const val PREF = "msa_login"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var pending: ((String?) -> Unit)? = null
    private var busy = false

    /** 发起登录。[onDone] 在结果回来后于主线程调用，参数是给玩家看的一句话。 */
    fun start(activity: Activity, onDone: (String?) -> Unit = {}) {
        if (busy) {
            onDone("正在登录中，先去浏览器完成授权")
            return
        }
        pending = onDone
        busy = true
        val state = UUID.randomUUID().toString()
        activity.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("state", state).apply()
        val intent = Intent(activity, MicrosoftLoginActivity::class.java).apply {
            putExtra(MicrosoftLoginActivity.EXTRA_AUTHORIZE_URL, MicrosoftLogin.authorizeUrl(state))
        }
        try {
            // 回调由 WebView 拦截 redirect_uri 后转发回 onResult（见 MicrosoftLoginActivity）。
            activity.startActivity(intent)
        } catch (t: Throwable) {
            busy = false
            pending = null
            Toast.makeText(activity, "打不开登录页：" + (t.message ?: "未知原因"), Toast.LENGTH_LONG).show()
            onDone("打不开登录页")
        }
    }

    /** 登录页被关掉（用户按返回）时复位状态，并给发起方一个“取消”的结果。 */
    fun cancel() {
        if (!busy) return
        busy = false
        val cb = pending
        pending = null
        cb?.invoke(null)
    }

    /** MainActivity.onNewIntent / onActivityResult 转发到这里。 */
    fun onResult(context: Context, data: Uri?) {
        if (!busy) return
        val expected = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("state", null)
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove("state").apply()
        val cb = pending
        pending = null
        if (data == null) {
            busy = false
            cb?.invoke(null) // 玩家按了返回，不算错
            return
        }
        val gotState = data.getQueryParameter("state")
        if (!expected.isNullOrBlank() && gotState != null && gotState != expected) {
            busy = false
            cb?.invoke("登录回调对不上（state 不一致），可能是别的程序发起的，请重新登录")
            return
        }
        val (code, err) = MicrosoftLogin.parseRedirect(data.toString())
        if (code == null) {
            busy = false
            LaunchLog.append(context, "微软登录未完成：$err")
            cb?.invoke(err)
            return
        }
        LaunchLog.append(context, "拿到微软授权码，开始换账号")
        // busy 要等换完令牌才复位，否则用户马上再点一次登录会并发跑两份授权流程
        scope.launch {
            val result = withContext(Dispatchers.IO) { MicrosoftAuth.finishLogin(code) }
            busy = false
            when (result) {
                is MicrosoftAuth.Result.Ok -> {
                    AccountStore.upsert(context, result.account, result.refreshToken)
                    AccountState.notifyAccountChanged()
                    LaunchLog.append(context, "正版登录成功：${result.account.name}")
                    Toast.makeText(context, "已登录：${result.account.name}", Toast.LENGTH_SHORT).show()
                    cb?.invoke(null)
                }
                is MicrosoftAuth.Result.Failed -> {
                    LaunchLog.append(context, "正版登录失败：${result.message}")
                    Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                    cb?.invoke(result.message)
                }
            }
        }
    }
}
