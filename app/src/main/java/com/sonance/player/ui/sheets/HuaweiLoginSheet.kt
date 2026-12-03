package com.sonance.player.ui.sheets

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material3.ModalBottomSheet
import com.sonance.player.SonanceViewModel
import com.sonance.player.data.huawei.HuaweiAuth
import com.sonance.player.ui.theme.LocalSkin
import com.sonance.player.ui.theme.solidSurface
import kotlinx.coroutines.launch

/**
 * 华为账号登录。
 *
 * 两种方式，都走华为官方 OAuth 页面：
 * 1. 扫码登录：用桌面 UA 打开授权页，页面给出官方二维码，手机「华为账号 / 浏览器」扫一扫确认，
 *    确认后页面跳转 `hms://redirect_uri`，本机拦截后直接完成登录（不需要把手机上的地址手工抄回来）。
 * 2. 账号登录：手机 UA 打开同一授权页，用华为账号 + 短信验证码登录。
 *
 * 两条路径都靠 [WebViewClient] 拦截 `hms://redirect_uri` 拿到 code，再交给 ViewModel 换 token。
 */
private const val UaDesktop =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) " +
        "Chrome/128.0.0.0 Safari/537.36 Edg/128.0.0.0"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HuaweiLoginSheet(vm: SonanceViewModel, onDismiss: () -> Unit) {
    val skin = LocalSkin.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val authorizeUrl = remember { HuaweiAuth.begin() }
    var scanMode by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("正在加载华为账号页面…") }
    var webView by remember { mutableStateOf<WebView?>(null) }

    fun handle(callback: String) {
        if (status.startsWith("正在完成")) return
        status = "正在完成登录…"
        scope.launch {
            val error = vm.completeHuaweiLogin(callback)
            if (error == null) onDismiss() else status = error
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = skin.surface.solidSurface(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 20.dp)) {
            Text(
                "登录华为音乐",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = skin.text
            )
            Text(
                if (scanMode) "用手机「华为账号」扫一扫上方二维码，确认后本机自动登录。"
                else "在下方官方页面输入华为账号与短信验证码。",
                style = MaterialTheme.typography.labelSmall,
                color = skin.textMuted,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
            Row(
                modifier = Modifier.padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LoginModeChip("扫码登录", scanMode) {
                    if (!scanMode) {
                        scanMode = true
                        status = "正在加载华为账号页面…"
                    }
                }
                LoginModeChip("账号登录", !scanMode) {
                    if (scanMode) {
                        scanMode = false
                        status = "正在加载华为账号页面…"
                    }
                }
            }
            key(scanMode) {
                AndroidView(
                    modifier = Modifier.fillMaxWidth().height(520.dp),
                    factory = { context ->
                        WebView(context).apply {
                            val view = this
                            webView = this
                            setBackgroundColor(Color.WHITE)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                databaseEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                textZoom = 100
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    forceDark = WebSettings.FORCE_DARK_OFF
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    isAlgorithmicDarkeningAllowed = false
                                }
                                allowFileAccess = false
                                allowContentAccess = false
                                setSupportMultipleWindows(false)
                                // 扫码模式走桌面 UA：华为账号登录页只有桌面形态才出二维码入口。
                                userAgentString = if (scanMode) {
                                    UaDesktop
                                } else {
                                    userAgentString.replace("; wv", "").replace("Version/4.0 ", "")
                                }
                            }
                            CookieManager.getInstance().apply {
                                setAcceptCookie(true)
                                setAcceptThirdPartyCookies(view, true)
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView,
                                    request: WebResourceRequest
                                ): Boolean {
                                    val url = request.url.toString()
                                    if (url.startsWith("hms://redirect_uri", ignoreCase = true)) {
                                        handle(url)
                                        return true
                                    }
                                    return !allowed(url)
                                }

                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    if (url != null && url.startsWith("hms://redirect_uri", ignoreCase = true)) {
                                        handle(url)
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    // 华为登录页在深色 WebView 里会把部分按钮渲染成透明底，导致按钮“消失”。
                                    // 强制浅色配色，并把计算后仍为透明的按钮补成白底描边，保证扫码/登录按钮可见。
                                    view?.evaluateJavascript(
                                        """
                                        (function(){
                                          document.documentElement.style.colorScheme='light';
                                          var st=document.createElement('style');
                                          st.textContent='html,body{background:#ffffff !important;color-scheme:light !important;}';
                                          (document.head||document.documentElement).appendChild(st);
                                          function fix(){
                                            document.querySelectorAll('button,input[type=submit],[role=button],[class*=btn],[class*=button]').forEach(function(e){
                                              var cs=getComputedStyle(e);
                                              if(cs.backgroundColor==='rgba(0, 0, 0, 0)'||cs.backgroundColor==='transparent'){
                                                e.style.backgroundColor='#ffffff';
                                                e.style.color='#111111';
                                                e.style.border='1px solid #c9ced6';
                                                e.style.boxShadow='none';
                                                e.style.opacity='1';
                                              }
                                            });
                                          }
                                          fix(); setTimeout(fix, 600); setTimeout(fix, 1800);
                                        })();
                                        """.trimIndent(),
                                        null
                                    )
                                    if (status == "正在加载华为账号页面…") {
                                        status = if (scanMode) "用手机华为账号扫一扫二维码，确认后自动登录"
                                        else "请输入华为账号与短信验证码"
                                    }
                                }
                            }
                            loadUrl(authorizeUrl)
                        }
                    }
                )
            }
            Text(
                status,
                style = MaterialTheme.typography.labelSmall,
                color = skin.textMuted,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webView?.stopLoading()
            webView?.destroy()
            webView = null
        }
    }
}

@Composable
private fun LoginModeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val skin = LocalSkin.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (selected) skin.accent else skin.textMuted,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) skin.accentGlow else skin.surface2)
            .border(
                1.dp,
                if (selected) skin.accent.copy(alpha = 0.5f) else skin.border,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

private fun allowed(url: String): Boolean {
    if (url.startsWith("about:") || url.startsWith("https://appassets.androidplatform.net")) return true
    val parsed = runCatching { java.net.URI(url) }.getOrNull() ?: return false
    if (parsed.scheme != "https") return false
    val host = parsed.host?.lowercase() ?: return false
    return host.endsWith(".huawei.com") || host.endsWith(".hicloud.com") || host == "huawei.com"
}
