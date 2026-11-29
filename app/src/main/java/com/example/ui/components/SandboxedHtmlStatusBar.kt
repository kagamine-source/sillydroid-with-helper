package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.VariableScope
import com.example.ui.theme.DialogueBorderGlow
import com.example.ui.theme.TextMutedSlate
import com.example.ui.theme.TextPrimarySnow
import com.example.ui.theme.TextSecondaryMist
import org.json.JSONObject
import java.io.ByteArrayInputStream

/**
 * Strictly sandboxed WebView container for rendering SillyTavern / Tavern-Helper
 * HTML/CSS/JS status bars and interactive character UI panels.
 *
 * Security boundaries:
 * - File/content URI access, DOM storage, database, geolocation, and popups are disabled.
 * - All external navigation and outbound subresource network requests are blocked (403),
 *   preventing untrusted card scripts from exfiltrating chat data or variables.
 * - Exposes only a narrow, sanitized JS bridge (`SillyHelperBridge`) for sending user actions,
 *   updating scoped variables, and reporting rendered widget height.
 */
@Composable
fun SandboxedHtmlStatusBar(
    htmlContent: String,
    variablesJsonSnapshot: String,
    charName: String,
    userName: String,
    onSendAction: (String) -> Unit,
    onSetVariable: (VariableScope, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isCollapsed by remember { mutableStateOf(false) }
    var showSourceCode by remember { mutableStateOf(false) }
    var widgetHeightDp by remember { mutableIntStateOf(168) }

    val latestOnSend by rememberUpdatedState(onSendAction)
    val latestOnSetVar by rememberUpdatedState(onSetVariable)

    val wrappedDocument = remember(htmlContent, variablesJsonSnapshot, charName, userName) {
        buildSandboxedDocument(
            bodyHtml = htmlContent,
            variablesJson = variablesJsonSnapshot,
            charName = charName,
            userName = userName
        )
    }

    GeometricSurface(
        backgroundColor = Color(0xFF111319),
        borderColor = DialogueBorderGlow,
        shape = RoundedCornerShape(11.dp),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sandboxed_html_status_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Minimalist monochrome header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF161922))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Widgets,
                        contentDescription = "前端状态栏",
                        tint = TextSecondaryMist,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "前端状态面板 · 沙箱隔离",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = TextSecondaryMist
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GeometricChip(
                        backgroundColor = Color(0xFF111319),
                        isSelected = showSourceCode,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
                        onClick = { showSourceCode = !showSourceCode },
                        modifier = Modifier.testTag("html_widget_source_toggle")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = "查看源码",
                                tint = if (showSourceCode) TextPrimarySnow else TextMutedSlate,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (showSourceCode) "渲染" else "源码",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (showSourceCode) TextPrimarySnow else TextSecondaryMist
                            )
                        }
                    }

                    GeometricChip(
                        backgroundColor = Color(0xFF111319),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp),
                        onClick = { isCollapsed = !isCollapsed },
                        modifier = Modifier.testTag("html_widget_collapse_toggle")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isCollapsed) "展开" else "收起",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextSecondaryMist
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isCollapsed) "展开状态栏" else "收起状态栏",
                                tint = TextMutedSlate,
                                modifier = Modifier
                                    .size(13.dp)
                                    .graphicsLayer { rotationZ = if (isCollapsed) 0f else 180f }
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !isCollapsed,
                enter = GeometricMotion.accordionEnter(),
                exit = GeometricMotion.accordionExit()
            ) {
                if (showSourceCode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .background(Color(0xFF0C0E13))
                            .border(0.5.dp, DialogueBorderGlow)
                            .verticalScroll(rememberScrollState())
                            .padding(10.dp)
                    ) {
                        Text(
                            text = htmlContent,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            ),
                            color = TextSecondaryMist
                        )
                    }
                } else {
                    SandboxedWebViewBody(
                        documentHtml = wrappedDocument,
                        heightDp = widgetHeightDp,
                        onHeightChange = { h -> widgetHeightDp = h.coerceIn(56, 520) },
                        onSendAction = { latestOnSend(it) },
                        onSetVariable = { scope, k, v -> latestOnSetVar(scope, k, v) }
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SandboxedWebViewBody(
    documentHtml: String,
    heightDp: Int,
    onHeightChange: (Int) -> Unit,
    onSendAction: (String) -> Unit,
    onSetVariable: (VariableScope, String, String) -> Unit
) {
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val bridge = remember(onHeightChange, onSendAction, onSetVariable) {
        SillyHelperJsBridge(
            mainHandler = mainHandler,
            onHeightReport = onHeightChange,
            onAction = onSendAction,
            onSetVar = onSetVariable
        )
    }

    var webViewFailed by remember { mutableStateOf(false) }

    if (webViewFailed) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0E1015))
                .padding(10.dp)
        ) {
            Text(
                text = "当前运行环境不支持 WebView 渲染，可点击右上角「源码」查看状态栏内容。",
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedSlate
            )
        }
        return
    }

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp),
        factory = { context ->
            runCatching {
                WebView(context).apply {
                    setBackgroundColor(AndroidColor.TRANSPARENT)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    settings.apply {
                        javaScriptEnabled = true
                        allowFileAccess = false
                        allowContentAccess = false
                        domStorageEnabled = false
                        databaseEnabled = false
                        javaScriptCanOpenWindowsAutomatically = false
                        setSupportMultipleWindows(false)
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        builtInZoomControls = false
                        displayZoomControls = false
                        loadWithOverviewMode = true
                        useWideViewPort = false
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            // Strictly block all external/scheme navigation inside status cards
                            return true
                        }

                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val scheme = request?.url?.scheme?.lowercase().orEmpty()
                            if (scheme == "about" || scheme == "data") {
                                return super.shouldInterceptRequest(view, request)
                            }
                            // Block outbound network & file/content fetches to protect privacy
                            return WebResourceResponse(
                                "text/plain",
                                "utf-8",
                                403,
                                "Blocked by Sandbox",
                                emptyMap(),
                                ByteArrayInputStream(ByteArray(0))
                            )
                        }
                    }
                    addJavascriptInterface(bridge, "SillyDroidBridge")
                    tag = ""
                }
            }.getOrElse {
                webViewFailed = true
                android.view.View(context)
            }
        },
        update = { view ->
            val wv = view as? WebView ?: return@AndroidView
            if (wv.tag != documentHtml) {
                wv.tag = documentHtml
                wv.loadDataWithBaseURL(
                    "about:blank",
                    documentHtml,
                    "text/html",
                    "utf-8",
                    null
                )
            }
        }
    )
}

private class SillyHelperJsBridge(
    private val mainHandler: Handler,
    private val onHeightReport: (Int) -> Unit,
    private val onAction: (String) -> Unit,
    private val onSetVar: (VariableScope, String, String) -> Unit
) {
    @JavascriptInterface
    fun reportHeight(cssPixels: Int) {
        if (cssPixels <= 0) return
        val clamped = cssPixels.coerceIn(56, 520)
        mainHandler.post { onHeightReport(clamped) }
    }

    @JavascriptInterface
    fun sendAction(rawText: String?) {
        val clean = rawText?.trim()?.take(1500).orEmpty()
        if (clean.isEmpty()) return
        mainHandler.post { onAction(clean) }
    }

    @JavascriptInterface
    fun setVariable(scopeStr: String?, key: String?, value: String?) {
        val cleanKey = key?.trim()?.take(120).orEmpty()
        if (cleanKey.isEmpty()) return
        val cleanValue = value?.take(4000).orEmpty()
        val resolvedScope = when (scopeStr?.trim()?.uppercase()) {
            "GLOBAL" -> VariableScope.GLOBAL
            "CHARACTER", "CHAR" -> VariableScope.CHARACTER
            else -> VariableScope.SESSION
        }
        mainHandler.post { onSetVar(resolvedScope, cleanKey, cleanValue) }
    }
}

private fun safeJsString(raw: String): String {
    return JSONObject.quote(raw)
        .replace("<", "\\u003C")
        .replace(">", "\\u003E")
        .replace("\u2028", "\\u2028")
        .replace("\u2029", "\\u2029")
}

private fun buildSandboxedDocument(
    bodyHtml: String,
    variablesJson: String,
    charName: String,
    userName: String
): String {
    val quotedVars = safeJsString(variablesJson.ifBlank { "{}" })
    val quotedChar = safeJsString(charName)
    val quotedUser = safeJsString(userName)

    val isFullDoc = bodyHtml.contains("<html", ignoreCase = true) ||
        bodyHtml.contains("<!doctype", ignoreCase = true)

    val helperScript = """
        <meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; img-src data:; font-src data:;">
        <style>
            html, body {
                margin: 0;
                padding: 8px;
                background: transparent;
                color: #F2F4F8;
                font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                font-size: 13px;
                line-height: 1.5;
                box-sizing: border-box;
                overflow-x: hidden;
                color-scheme: dark;
            }
            * { box-sizing: border-box; max-width: 100%; }
            button { cursor: pointer; }
        </style>
        <script>
            (function() {
                var _vars = {};
                try { _vars = JSON.parse($quotedVars); } catch(e) { _vars = {}; }
                var _char = $quotedChar;
                var _user = $quotedUser;

                function _cleanSlashCmd(cmd) {
                    if (!cmd) return "";
                    var s = String(cmd).trim();
                    s = s.replace(/^\/(sendas|send|sys|echo)\s+/i, "");
                    return s;
                }

                window.TavernHelper = {
                    getVariables: function() { return Object.assign({}, _vars); },
                    getVariable: function(k) { return _vars[k] !== undefined ? _vars[k] : ""; },
                    setVariable: function(k, v, scope) {
                        _vars[k] = String(v === undefined || v === null ? "" : v);
                        if (window.SillyDroidBridge) {
                            window.SillyDroidBridge.setVariable(scope || "SESSION", String(k), _vars[k]);
                        }
                    },
                    sendAction: function(text) {
                        if (window.SillyDroidBridge && text) {
                            window.SillyDroidBridge.sendAction(String(text));
                        }
                    },
                    triggerSlash: function(cmd) {
                        var cleaned = _cleanSlashCmd(cmd);
                        if (cleaned && window.SillyDroidBridge) {
                            window.SillyDroidBridge.sendAction(cleaned);
                        }
                    },
                    getCharName: function() { return _char; },
                    getUserName: function() { return _user; }
                };
                window.triggerSlash = window.TavernHelper.triggerSlash;
                window.getVariables = window.TavernHelper.getVariables;
                window.setVariable = window.TavernHelper.setVariable;

                function _reportSize() {
                    if (!window.SillyDroidBridge) return;
                    var h = Math.max(
                        document.documentElement ? document.documentElement.scrollHeight : 0,
                        document.body ? document.body.scrollHeight : 0
                    );
                    if (h > 0) {
                        window.SillyDroidBridge.reportHeight(Math.ceil(h) + 6);
                    }
                }
                window.addEventListener("DOMContentLoaded", function() {
                    _reportSize();
                    setTimeout(_reportSize, 120);
                    setTimeout(_reportSize, 360);
                    if (typeof ResizeObserver !== "undefined" && document.body) {
                        try {
                            new ResizeObserver(_reportSize).observe(document.body);
                        } catch(e) {}
                    }
                });
                window.addEventListener("load", _reportSize);
            })();
        </script>
    """.trimIndent()

    return if (isFullDoc) {
        val headOpenMatch = Regex("<head\\b[^>]*>", RegexOption.IGNORE_CASE).find(bodyHtml)
        if (headOpenMatch != null) {
            val insertAt = headOpenMatch.range.last + 1
            bodyHtml.substring(0, insertAt) + "\n" + helperScript + "\n" + bodyHtml.substring(insertAt)
        } else {
            "$helperScript\n$bodyHtml"
        }
    } else {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="utf-8" />
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0" />
            $helperScript
        </head>
        <body>
            $bodyHtml
        </body>
        </html>
        """.trimIndent()
    }
}
