package com.example.ai

import kotlinx.coroutines.TimeoutCancellationException
import org.json.JSONObject
import java.io.EOFException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/**
 * Translates upstream OpenAI-compatible HTTP status codes, JSON error payloads,
 * and network exceptions into clear, actionable Chinese troubleshooting notes
 * while retaining the concise raw upstream error message for reference.
 */
object UpstreamErrorTranslator {

    fun formatHttpError(
        statusCode: Int,
        rawBody: String?,
        endpointUrl: String? = null
    ): String {
        val extracted = extractUpstreamMessage(rawBody)
        val lower = extracted.lowercase()

        val diagnosis = when {
            lower.contains("invalid_api_key") ||
                lower.contains("incorrect api key") ||
                lower.contains("authentication") ||
                statusCode == 401 ->
                "【鉴权失败 (401)】API Key 无效、已过期或格式有误（请检查是否多粘贴了空格或缺少 sk- 前缀）。"

            lower.contains("insufficient_quota") ||
                lower.contains("insufficient balance") ||
                lower.contains("balance") ||
                lower.contains("billing") ||
                lower.contains("credit") ||
                statusCode == 402 ->
                "【余额不足或未开通计费 ($statusCode)】当前账号额度已耗尽或尚未充值，请前往上游服务商控制台检查余额。"

            lower.contains("unsupported_country") ||
                lower.contains("region") ||
                lower.contains("country") ->
                "【地区访问受限 ($statusCode)】上游接口拒绝了当前网络所在地区，请切换合规网络节点或改用支持直连的中转/反代地址。"

            lower.contains("content_filter") ||
                lower.contains("content_policy") ||
                lower.contains("safety") ||
                lower.contains("prohibited") ||
                lower.contains("moderation") ->
                "【内容安全拦截 ($statusCode)】触发了上游模型的内容审查策略，请调整提示词/角色卡措辞或更换其他模型重试。"

            lower.contains("model_not_found") ||
                lower.contains("does not exist") ||
                lower.contains("invalid model") ||
                lower.contains("no such model") ->
                "【模型不存在或无权限 ($statusCode)】当前填写的 Model ID 不受该接口支持，建议点击「拉取模型」重新选择有效模型。"

            lower.contains("context_length_exceeded") ||
                lower.contains("maximum context length") ||
                lower.contains("too many tokens") ||
                lower.contains("prompt is too long") ||
                statusCode == 413 ->
                "【上下文超长 ($statusCode)】发送的对话历史 + 世界书总 Token 超出了模型上限，请调小最大上下文或开启新存档分支。"

            lower.contains("rate_limit") ||
                lower.contains("too many requests") ||
                lower.contains("quota") ||
                statusCode == 429 ->
                "【请求频率超限 (429)】触发了上游每分钟限流（RPM/TPM），请等待几秒后点击「重试」，或降低并发频率。"

            lower.contains("overloaded") ||
                lower.contains("capacity") ||
                statusCode == 503 ->
                "【上游服务过载或维护中 (503)】当前模型算力节点繁忙，请稍候重试或切换备用 API 方案。"

            statusCode == 400 || statusCode == 422 ->
                "【请求参数错误 ($statusCode)】上游拒绝了本次请求参数（常见原因：模型不支持某些采样参数、角色消息顺序异常或温度超界）。"

            statusCode == 403 ->
                "【拒绝访问 (403)】无权调用该接口或被反代/防火墙（如 Cloudflare）拦截，请检查 Key 权限与网络环境。"

            statusCode == 404 ->
                "【接口路径不存在 (404)】请检查 Base URL 是否填写正确（多数中转站需要在地址末尾包含 /v1）。"

            statusCode == 408 || statusCode == 504 || statusCode == 524 ->
                "【上游网关超时 ($statusCode)】推理模型思考耗时较长或中转站等待超时，请重试、关闭流式或切换更快节点。"

            statusCode in 500..599 ->
                "【上游服务器内部错误 ($statusCode)】属于 API 服务商或反代服务端故障，与手机 App 无关，请稍后重试或更换渠道。"

            else ->
                "【上游接口异常 (HTTP $statusCode)】接口返回了非成功状态，请对照下方原始信息排查。"
        }

        val sb = StringBuilder(diagnosis)
        if (extracted.isNotBlank()) {
            sb.append("\n原始报错：").append(extracted.take(260))
        }
        if (!endpointUrl.isNullOrBlank() && statusCode == 404) {
            sb.append("\n请求地址：").append(endpointUrl)
        }
        return sb.toString()
    }

    fun formatException(e: Throwable, actionLabel: String = "请求上游接口"): String {
        val rawMsg = e.localizedMessage?.take(220).orEmpty()
        val diagnosis = when (e) {
            is TimeoutCancellationException, is SocketTimeoutException ->
                "【连接或读取超时】等待上游服务器响应时间过长（推理模型首字延迟高或网络卡顿），建议检查网络后点击重试。"

            is UnknownHostException ->
                "【域名解析失败 (DNS)】找不到该 API 域名，请检查 Base URL 拼写是否有误，或确认手机网络/代理已正常连通。"

            is ConnectException ->
                "【无法建立连接】目标服务器拒绝连接（若使用本地 Ollama/LM Studio，请确认服务已启动且填写的是局域网 IP 而非 127.0.0.1）。"

            is SSLException ->
                "【HTTPS 证书握手失败】目标中转站的 SSL 证书无效、过期或被网络代理劫持，请检查协议头与网络代理设置。"

            is EOFException ->
                "【连接被上游提前中断】服务器在输出完成前主动断开了数据流，常见于反代超时或内容被中途截断，建议点击「续写」或重试。"

            is IllegalArgumentException ->
                "【配置参数有误】$rawMsg"

            is IllegalStateException -> {
                // Already translated HTTP error or explicit internal message
                return if (rawMsg.startsWith("【")) rawMsg else "【${actionLabel}异常】$rawMsg"
            }

            else ->
                "【${actionLabel}失败】发生网络或解析异常，请检查接口配置与网络连接。"
        }

        return if (rawMsg.isNotBlank() && !diagnosis.contains(rawMsg)) {
            "$diagnosis\n技术详情：$rawMsg"
        } else {
            diagnosis
        }
    }

    private fun extractUpstreamMessage(rawBody: String?): String {
        if (rawBody.isNullOrBlank()) return ""
        val trimmed = rawBody.trim()
        if (trimmed.startsWith("{")) {
            try {
                val json = JSONObject(trimmed)
                val errNode = json.opt("error")
                when (errNode) {
                    is JSONObject -> {
                        val msg = errNode.optString("message", "").trim()
                        val code = errNode.optString("code", "").trim()
                        val type = errNode.optString("type", "").trim()
                        val parts = listOfNotNull(
                            code.takeIf { it.isNotBlank() && it != "null" },
                            type.takeIf { it.isNotBlank() && it != "null" && it != code },
                            msg.takeIf { it.isNotBlank() && it != "null" }
                        )
                        if (parts.isNotEmpty()) return parts.joinToString(" | ")
                    }
                    is String -> if (errNode.isNotBlank()) return errNode
                }
                val directMsg = json.optString("message", "").ifBlank { json.optString("detail", "") }
                if (directMsg.isNotBlank()) return directMsg
            } catch (_: Exception) {
                // Fall back to plain snippet
            }
        }
        // Strip verbose HTML if a reverse proxy returned an HTML error page (e.g. Cloudflare 502)
        return if (trimmed.contains("<html", ignoreCase = true)) {
            val titleMatch = Regex("<title>(.*?)</title>", RegexOption.IGNORE_CASE).find(trimmed)
            titleMatch?.groupValues?.getOrNull(1)?.trim()?.ifBlank { "上游返回了 HTML 错误页（可能是反代/CDN 异常）" }
                ?: "上游返回了 HTML 错误页（可能是反代/CDN 异常）"
        } else {
            trimmed.replace("\n", " ").take(260)
        }
    }
}
