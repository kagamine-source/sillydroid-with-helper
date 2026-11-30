package com.example.ai

import android.util.Log
import com.example.data.AiEngineMode
import com.example.data.ApiConnectionConfig
import com.example.data.CharacterCardEntity
import com.example.data.PromptPresetEntity
import com.example.data.ReasoningParamFormat
import com.example.data.UserPersona
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.random.Random

private const val TAG = "AiInferenceService"

data class FetchedModelsResult(
    val models: List<String>,
    val detectedReasoningFormat: ReasoningParamFormat? = null,
    val detectedReasoningLevelsCsv: String? = null
)

class AiInferenceService {

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Streams response chunks strictly aligned with verified official OpenAI-compatible specs:
     * - Google Gemini OpenAI Compatibility (`/v1beta/openai`): `reasoning_effort` (`none|minimal|low|medium|high|xhigh`)
     * - DeepSeek Official API: `thinking: {"type": "enabled"|"disabled"}` + `reasoning_effort` (`none|low|high|max`) + `reasoning_content`
     * - OpenAI Official API: `reasoning_effort` + `max_completion_tokens`
     * - OpenRouter Unified API: `reasoning: {"effort": ...}` / `{"enabled": false}` + `reasoning` / `reasoning_details`
     * - Generic OpenAI-compatible relays & local servers: follows user's upstream reasoning configuration.
     */
    fun streamCompletion(
        assembled: AssembledPromptResult,
        character: CharacterCardEntity,
        persona: UserPersona,
        preset: PromptPresetEntity,
        apiConfig: ApiConnectionConfig,
        isImpersonate: Boolean = false,
        isContinue: Boolean = false,
        onFinishReason: ((String) -> Unit)? = null
    ): Flow<String> = flow {
        when (apiConfig.engineMode) {
            AiEngineMode.LOCAL_VN_DIRECTOR -> {
                val fullResponse = synthesizeLocalVisualNovelReply(
                    assembled = assembled,
                    character = character,
                    persona = persona,
                    isImpersonate = isImpersonate,
                    isContinue = isContinue
                )
                val sb = StringBuilder()
                val step = 3
                var i = 0
                while (i < fullResponse.length) {
                    val end = (i + step).coerceAtMost(fullResponse.length)
                    sb.append(fullResponse.substring(i, end))
                    emit(sb.toString())
                    delay(18L)
                    i = end
                }
            }

            AiEngineMode.CUSTOM_OPENAI -> {
                val baseUrl = apiConfig.customBaseUrl.trim().trimEnd('/')
                require(baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
                    "请先填写有效的自定义 API Base URL（需以 http:// 或 https:// 开头）"
                }
                val modelId = apiConfig.customModel.trim()
                if (modelId.isEmpty()) {
                    throw IllegalStateException("【未选择模型】请先在自定义 API 设置中点击「拉取模型」导入上游模型列表，或在输入框右侧切换栏中选择已导入模型。")
                }

                val endpoint = resolveChatCompletionsEndpoint(baseUrl)
                val lowerModel = modelId.lowercase()
                val isOfficialOpenAi = endpoint.contains("api.openai.com", ignoreCase = true)
                val isStrictOpenAiOSeries = isStrictOpenAiOSeries(lowerModel)
                val usesMaxCompletionTokens = isStrictOpenAiOSeries ||
                    (isOfficialOpenAi && (lowerModel.startsWith("gpt-5") || lowerModel.contains("/gpt-5")))

                val normalizedTurns = normalizeTurnsForModernSpec(assembled.turns)
                val messagesArr = JSONArray()
                normalizedTurns.forEach { turn ->
                    messagesArr.put(
                        JSONObject().apply {
                            put("role", turn.role)
                            put("content", turn.content)
                        }
                    )
                }

                val payload = JSONObject().apply {
                    put("model", modelId)
                    put("messages", messagesArr)
                    put("stream", apiConfig.streamEnabled)

                    if (preset.maxResponseTokens > 0) {
                        if (usesMaxCompletionTokens) {
                            put("max_completion_tokens", preset.maxResponseTokens)
                        } else {
                            put("max_tokens", preset.maxResponseTokens)
                        }
                    }

                    if (!isStrictOpenAiOSeries) {
                        put("temperature", preset.temperature.toDouble())
                        put("top_p", preset.topP.toDouble())
                    }

                    applyUpstreamReasoningParams(
                        payload = this,
                        endpoint = endpoint,
                        effortRaw = apiConfig.reasoningEffort,
                        configuredFormat = apiConfig.reasoningFormat
                    )
                }

                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .header("Accept", if (apiConfig.streamEnabled) "text/event-stream" else "application/json")

                if (apiConfig.customApiKey.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer ${apiConfig.customApiKey.trim()}")
                }

                val call = okHttpClient.newCall(reqBuilder.build())
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            val errBody = response.body?.string()
                            throw IllegalStateException(
                                UpstreamErrorTranslator.formatHttpError(
                                    statusCode = response.code,
                                    rawBody = errBody,
                                    endpointUrl = endpoint
                                )
                            )
                        }

                        val body = response.body
                            ?: throw IllegalStateException("【响应为空】上游服务器返回了 200 成功状态，但响应体为空。")
                        val contentType = response.header("Content-Type").orEmpty()
                        val source = body.source()

                        // Detect SSE stream even when proxies omit or mislabel Content-Type: text/event-stream
                        val isEventStream = if (!apiConfig.streamEnabled) {
                            false
                        } else if (contentType.contains("event-stream", ignoreCase = true)) {
                            true
                        } else if (contentType.contains("application/json", ignoreCase = true)) {
                            false
                        } else {
                            val peeked = source.peek()
                            var firstNonWs: Char? = null
                            var inspected = 0
                            while (inspected < 128 && !peeked.exhausted()) {
                                val b = peeked.readByte().toInt().toChar()
                                inspected++
                                if (!b.isWhitespace()) {
                                    firstNonWs = b
                                    break
                                }
                            }
                            firstNonWs != '{' && firstNonWs != '['
                        }

                        if (isEventStream) {
                            val reasoningBuf = StringBuilder()
                            val contentBuf = StringBuilder()
                            var lastFinishReason = ""
                            var streamInterrupted = false

                            try {
                                while (true) {
                                    val line = source.readUtf8Line() ?: break
                                    val trimmed = line.trim()
                                    if (trimmed.startsWith("data:")) {
                                        val dataStr = trimmed.removePrefix("data:").trim()
                                        if (dataStr == "[DONE]") break
                                        if (dataStr.startsWith("{")) {
                                            try {
                                                val json = JSONObject(dataStr)
                                                if (json.has("error") && !json.has("choices")) {
                                                    throw IllegalStateException(
                                                        UpstreamErrorTranslator.formatHttpError(
                                                            statusCode = 200,
                                                            rawBody = dataStr,
                                                            endpointUrl = endpoint
                                                        )
                                                    )
                                                }
                                                val choices = json.optJSONArray("choices")
                                                if (choices != null && choices.length() > 0) {
                                                    val first = choices.getJSONObject(0)
                                                    val fr = extractOptionalString(first, "finish_reason")
                                                    if (fr.isNotEmpty()) {
                                                        lastFinishReason = fr
                                                    }
                                                    val delta = first.optJSONObject("delta")
                                                        ?: first.optJSONObject("message")
                                                    val (rDelta, cDelta) = extractReasoningAndContent(delta)

                                                    var changed = false
                                                    if (rDelta.isNotEmpty()) {
                                                        reasoningBuf.append(rDelta)
                                                        changed = true
                                                    }
                                                    if (cDelta.isNotEmpty()) {
                                                        contentBuf.append(cDelta)
                                                        changed = true
                                                    }
                                                    if (changed) {
                                                        emit(
                                                            combineReasoningAndContent(
                                                                reasoning = reasoningBuf.toString(),
                                                                content = contentBuf.toString(),
                                                                finished = false
                                                            )
                                                        )
                                                    }
                                                }
                                            } catch (ise: IllegalStateException) {
                                                throw ise
                                            } catch (_: Exception) {
                                                // Ignore malformed partial SSE chunk
                                            }
                                        }
                                    }
                                }
                            } catch (e: CancellationException) {
                                call.cancel()
                                throw e
                            } catch (ioe: java.io.IOException) {
                                // Preserve already-received output instead of discarding on abrupt mid-stream EOF
                                if (contentBuf.isNotEmpty() || reasoningBuf.isNotEmpty()) {
                                    streamInterrupted = true
                                } else {
                                    throw ioe
                                }
                            }

                            val finalOutput = combineReasoningAndContent(
                                reasoning = reasoningBuf.toString(),
                                content = contentBuf.toString(),
                                finished = true
                            )
                            if (finalOutput.isBlank()) {
                                throw IllegalStateException("【空响应】上游流式接口正常结束，但未返回任何文本内容（请检查模型是否触发安全策略或 max_tokens 过小）。")
                            }
                            emit(finalOutput)
                            if (streamInterrupted) {
                                onFinishReason?.invoke("stream_interrupted")
                            } else if (lastFinishReason.isNotEmpty()) {
                                onFinishReason?.invoke(lastFinishReason)
                            }
                        } else {
                            val rawJson = source.readUtf8()
                            val json = try {
                                JSONObject(rawJson)
                            } catch (_: Exception) {
                                throw IllegalStateException(
                                    "【响应解析失败】上游未返回标准 JSON 数据，请检查 Base URL 是否指向 OpenAI 兼容端点。\n原始内容：${rawJson.take(180)}"
                                )
                            }
                            if (json.has("error") && !json.has("choices")) {
                                throw IllegalStateException(
                                    UpstreamErrorTranslator.formatHttpError(
                                        statusCode = response.code,
                                        rawBody = rawJson,
                                        endpointUrl = endpoint
                                    )
                                )
                            }
                            val choices = json.optJSONArray("choices")
                            val firstChoice = choices?.optJSONObject(0)
                            val finishReason = extractOptionalString(firstChoice, "finish_reason")
                            val messageObj = firstChoice?.optJSONObject("message")
                            val (reasoning, content) = extractReasoningAndContent(messageObj)
                            val combined = combineReasoningAndContent(reasoning, content, finished = true)
                            if (combined.isBlank()) {
                                throw IllegalStateException("【响应缺少正文】接口响应中未包含 choices[0].message.content，请检查上游模型兼容性。")
                            }
                            emit(combined)
                            if (finishReason.isNotEmpty()) {
                                onFinishReason?.invoke(finishReason)
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    call.cancel()
                    throw e
                } catch (e: Exception) {
                    throw IllegalStateException(UpstreamErrorTranslator.formatException(e, "调用对话接口"), e)
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Applies verified official thinking/reasoning parameters based on upstream protocol config.
     * When `effort` is "off" / "default" / blank or format is DISABLED, omits all thinking fields
     * so the upstream server uses its own default configuration.
     */
    private fun applyUpstreamReasoningParams(
        payload: JSONObject,
        endpoint: String,
        effortRaw: String,
        configuredFormat: ReasoningParamFormat
    ) {
        val effort = effortRaw.trim()
        val lowerEffort = effort.lowercase()
        if (effort.isEmpty() ||
            lowerEffort == "off" ||
            lowerEffort == "default" ||
            configuredFormat == ReasoningParamFormat.DISABLED
        ) {
            return
        }

        val resolvedFormat = if (configuredFormat == ReasoningParamFormat.AUTO_UPSTREAM) {
            detectReasoningFormatForUrl(endpoint)
        } else {
            configuredFormat
        }

        val isDisabling = lowerEffort == "none" || lowerEffort == "disabled" || lowerEffort == "false"

        when (resolvedFormat) {
            ReasoningParamFormat.OPENROUTER_REASONING_OBJECT -> {
                val reasoningObj = JSONObject()
                if (isDisabling) {
                    reasoningObj.put("enabled", false)
                } else {
                    reasoningObj.put("effort", effort)
                }
                payload.put("reasoning", reasoningObj)
            }

            ReasoningParamFormat.DEEPSEEK_THINKING_AND_EFFORT -> {
                if (isDisabling) {
                    payload.put("thinking", JSONObject().put("type", "disabled"))
                    payload.put("reasoning_effort", "none")
                } else {
                    payload.put("thinking", JSONObject().put("type", "enabled"))
                    payload.put("reasoning_effort", effort)
                }
            }

            ReasoningParamFormat.OPENAI_REASONING_EFFORT,
            ReasoningParamFormat.AUTO_UPSTREAM -> {
                payload.put("reasoning_effort", effort)
            }

            ReasoningParamFormat.DISABLED -> Unit
        }
    }

    fun detectReasoningFormatForUrl(url: String): ReasoningParamFormat {
        return when {
            url.contains("openrouter.ai", ignoreCase = true) ->
                ReasoningParamFormat.OPENROUTER_REASONING_OBJECT
            url.contains("api.deepseek.com", ignoreCase = true) ->
                ReasoningParamFormat.DEEPSEEK_THINKING_AND_EFFORT
            else ->
                ReasoningParamFormat.OPENAI_REASONING_EFFORT
        }
    }

    fun detectDefaultLevelsForUrl(url: String): String {
        return when {
            url.contains("api.deepseek.com", ignoreCase = true) ->
                "off,none,low,high,max"
            url.contains("generativelanguage.googleapis.com", ignoreCase = true) ->
                "off,none,minimal,low,medium,high,xhigh"
            url.contains("openrouter.ai", ignoreCase = true) ->
                "off,none,minimal,low,medium,high,xhigh"
            url.contains("api.openai.com", ignoreCase = true) ->
                "off,none,minimal,low,medium,high,xhigh"
            else ->
                "off,none,minimal,low,medium,high,xhigh,max"
        }
    }

    private fun resolveChatCompletionsEndpoint(baseUrl: String): String {
        return when {
            baseUrl.endsWith("/chat/completions") -> baseUrl
            baseUrl.endsWith("/v1beta/openai") -> "$baseUrl/chat/completions"
            baseUrl.endsWith("/v1/openai") -> "$baseUrl/chat/completions"
            baseUrl.contains("generativelanguage.googleapis.com", ignoreCase = true) &&
                !baseUrl.contains("/openai", ignoreCase = true) ->
                "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions"
            baseUrl.endsWith("/v1") -> "$baseUrl/chat/completions"
            else -> "$baseUrl/v1/chat/completions"
        }
    }

    private fun resolveModelsEndpoint(baseUrl: String): String {
        return when {
            baseUrl.endsWith("/models") -> baseUrl
            baseUrl.endsWith("/v1beta/openai") -> "$baseUrl/models"
            baseUrl.endsWith("/v1/openai") -> "$baseUrl/models"
            baseUrl.contains("generativelanguage.googleapis.com", ignoreCase = true) &&
                !baseUrl.contains("/openai", ignoreCase = true) ->
                "https://generativelanguage.googleapis.com/v1beta/openai/models"
            baseUrl.endsWith("/v1") -> "$baseUrl/models"
            else -> "$baseUrl/v1/models"
        }
    }

    private fun isStrictOpenAiOSeries(lowerModel: String): Boolean {
        val pureName = lowerModel.substringAfterLast("/")
        return pureName.startsWith("o1") || pureName.startsWith("o3") || pureName.startsWith("o4")
    }

    /**
     * Merges adjacent leading system blocks into a single unified system prompt so strict
     * OpenAI-compatible endpoints accept them cleanly.
     */
    private fun normalizeTurnsForModernSpec(turns: List<AssembledChatTurn>): List<AssembledChatTurn> {
        if (turns.isEmpty()) return turns
        val result = mutableListOf<AssembledChatTurn>()
        val leadingSystems = mutableListOf<String>()
        var pastLeadingSystem = false

        for (turn in turns) {
            if (!pastLeadingSystem && turn.role == "system") {
                if (turn.content.isNotBlank()) leadingSystems.add(turn.content)
            } else {
                if (!pastLeadingSystem) {
                    if (leadingSystems.isNotEmpty()) {
                        result.add(
                            AssembledChatTurn(
                                role = "system",
                                label = "System Prompt",
                                content = leadingSystems.joinToString("\n\n")
                            )
                        )
                    }
                    pastLeadingSystem = true
                }
                result.add(turn)
            }
        }
        if (!pastLeadingSystem && leadingSystems.isNotEmpty()) {
            result.add(
                AssembledChatTurn(
                    role = "system",
                    label = "System Prompt",
                    content = leadingSystems.joinToString("\n\n")
                )
            )
        }
        if (result.none { it.role == "user" }) {
            result.add(
                AssembledChatTurn(
                    role = "user",
                    label = "Trigger",
                    content = "(请继续当前剧情)"
                )
            )
        }
        return result
    }

    /**
     * Extracts reasoning/thought tokens and visible content across verified provider schemas:
     * - DeepSeek / vLLM / SGLang: `reasoning_content`
     * - OpenRouter: `reasoning` string and `reasoning_details` array
     * - Gemini OpenAI-compat: `thinking` / `thought` / `extra_content.google.thought`
     * - Structured content arrays: `[{"type":"thinking"|"reasoning",...}, {"type":"text",...}]`
     */
    private fun extractReasoningAndContent(obj: JSONObject?): Pair<String, String> {
        if (obj == null) return "" to ""
        val reasoningSb = StringBuilder()
        val contentSb = StringBuilder()

        val directReasoning = extractOptionalString(obj, "reasoning_content")
            .ifEmpty { extractOptionalString(obj, "reasoning") }
            .ifEmpty { extractOptionalString(obj, "thinking") }
            .ifEmpty { extractOptionalString(obj, "thought") }
        if (directReasoning.isNotEmpty()) {
            reasoningSb.append(directReasoning)
        }

        // OpenRouter structured `reasoning_details` array fallback
        if (reasoningSb.isEmpty()) {
            val detailsArr = obj.optJSONArray("reasoning_details")
            if (detailsArr != null) {
                for (i in 0 until detailsArr.length()) {
                    val item = detailsArr.optJSONObject(i) ?: continue
                    val detailText = extractOptionalString(item, "text")
                        .ifEmpty { extractOptionalString(item, "summary") }
                    if (detailText.isNotEmpty()) {
                        reasoningSb.append(detailText)
                    }
                }
            }
        }

        // Gemini OpenAI-compat `extra_content.google.thought`
        val extraContent = obj.optJSONObject("extra_content")
        val googleExtra = extraContent?.optJSONObject("google")
        val googleThought = extractOptionalString(googleExtra, "thought")
        if (googleThought.isNotEmpty() && reasoningSb.isEmpty()) {
            reasoningSb.append(googleThought)
        }

        // String `content` or structured array `content`
        val contentNode = obj.opt("content")
        when (contentNode) {
            is String -> {
                if (contentNode != "null") contentSb.append(contentNode)
            }
            is JSONArray -> {
                for (i in 0 until contentNode.length()) {
                    val part = contentNode.optJSONObject(i) ?: continue
                    val partType = part.optString("type", "").lowercase()
                    when (partType) {
                        "thinking", "thought", "reasoning" -> {
                            val t = extractOptionalString(part, "thinking")
                                .ifEmpty { extractOptionalString(part, "thought") }
                                .ifEmpty { extractOptionalString(part, "text") }
                            if (t.isNotEmpty()) reasoningSb.append(t)
                        }
                        "text", "output_text", "" -> {
                            val t = extractOptionalString(part, "text")
                            if (t.isNotEmpty()) contentSb.append(t)
                        }
                    }
                }
            }
        }

        if (contentSb.isEmpty() && !obj.has("content")) {
            val fallbackText = extractOptionalString(obj, "text")
            if (fallbackText.isNotEmpty()) {
                contentSb.append(fallbackText)
            }
        }

        return reasoningSb.toString() to contentSb.toString()
    }

    private fun extractOptionalString(obj: JSONObject?, key: String): String {
        if (obj == null || !obj.has(key) || obj.isNull(key)) return ""
        val value = obj.optString(key, "")
        return if (value == "null") "" else value
    }

    private fun combineReasoningAndContent(
        reasoning: String,
        content: String,
        finished: Boolean
    ): String {
        if (reasoning.isEmpty()) return content
        return if (content.isEmpty() && !finished) {
            "<think>\n$reasoning"
        } else {
            "<think>\n$reasoning\n</think>\n\n$content"
        }
    }

    private fun synthesizeLocalVisualNovelReply(
        assembled: AssembledPromptResult,
        character: CharacterCardEntity,
        persona: UserPersona,
        isImpersonate: Boolean,
        isContinue: Boolean
    ): String {
        val lastUserLine = assembled.turns.lastOrNull { it.role == "user" }?.content.orEmpty()
        val triggeredLore = assembled.triggeredWorldInfo

        if (isImpersonate) {
            val drafts = listOf(
                "*${persona.name}目光微动，迎上${character.name}的视线，轻声回应。* “关于刚才提到的事，我想听听你接下来的想法。”",
                "*${persona.name}停顿了片刻，若有所思地点了点头。* “这样的话，不如我们顺着这条线索继续往下看看吧，${character.name}。”"
            )
            return drafts[Random.nextInt(drafts.size)]
        }

        if (isContinue) {
            return "*${character.name}微微停顿了一瞬，似乎又想起了什么重要的细节，神情柔和了几分，继续顺着刚才的话补充道。*\n\n" +
                "“对了，${persona.name}，刚才没说完的那部分其实才是最关键的……”"
        }

        val specificWi = triggeredLore.firstOrNull { !it.constant } ?: triggeredLore.firstOrNull()
        val loreFlavor = if (specificWi != null) {
            val cleanLore = specificWi.content.replace(Regex("【.*?】"), "").trim().take(80)
            "（已触发世界书『${specificWi.title}』：$cleanLore）"
        } else ""

        val cleanedInput = lastUserLine.replace("*", "").replace("\"", "").trim().take(36)
        return "*${character.name}注视着${persona.name}，神情随着你的话语浮现出细腻的变化。$loreFlavor*\n\n" +
            "“${if (cleanedInput.isNotEmpty()) "关于你提到的『$cleanedInput』，" else ""}看来我们的故事才刚刚展开呢，${persona.name}。”\n\n" +
            "*（当前为离线本地测试模式；可在右侧「引擎/备份」中接入自定义 OpenAI 兼容 API 并拉取您的上游模型列表。）*"
    }

    /**
     * Fetches the available model list strictly from the user's custom `/models` endpoint
     * and inspects upstream endpoint / response metadata to suggest matching reasoning levels.
     */
    suspend fun fetchCustomModels(baseUrlInput: String, apiKey: String): Result<FetchedModelsResult> =
        withContext(Dispatchers.IO) {
            try {
                val baseUrl = baseUrlInput.trim().trimEnd('/')
                require(baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
                    "接口地址需以 http:// 或 https:// 开头"
                }
                val modelsUrl = resolveModelsEndpoint(baseUrl)
                val reqBuilder = Request.Builder().url(modelsUrl).get()
                if (apiKey.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer ${apiKey.trim()}")
                }
                withTimeout(30_000L) {
                    okHttpClient.newCall(reqBuilder.build()).execute().use { response ->
                        if (!response.isSuccessful) {
                            val errBody = response.body?.string()
                            return@withTimeout Result.failure(
                                IllegalStateException(
                                    UpstreamErrorTranslator.formatHttpError(
                                        statusCode = response.code,
                                        rawBody = errBody,
                                        endpointUrl = modelsUrl
                                    )
                                )
                            )
                        }
                        val raw = response.body?.string().orEmpty()
                        val json = try {
                            JSONObject(raw)
                        } catch (_: Exception) {
                            return@withTimeout Result.failure(
                                IllegalStateException("【模型列表解析失败】上游返回的不是有效 JSON，请确认该接口支持 /models 端点。")
                            )
                        }

                        val models = mutableListOf<String>()
                        val upstreamLevels = LinkedHashSet<String>()

                        val dataArr = json.optJSONArray("data")
                        if (dataArr != null) {
                            for (idx in 0 until dataArr.length()) {
                                val item = dataArr.optJSONObject(idx) ?: continue
                                val rawId = item.optString("id", "").trim()
                                if (rawId.isNotEmpty()) {
                                    models.add(rawId.removePrefix("models/"))
                                }
                                // Check if upstream exposes reasoning effort options in /models metadata
                                val effortsArr = item.optJSONArray("supported_reasoning_efforts")
                                    ?: item.optJSONArray("reasoning_efforts")
                                if (effortsArr != null) {
                                    for (j in 0 until effortsArr.length()) {
                                        val lv = effortsArr.optString(j, "").trim()
                                        if (lv.isNotEmpty()) upstreamLevels.add(lv)
                                    }
                                }
                            }
                        } else {
                            // Fallback for native Gemini `/models` response shape (`models[].name`)
                            val geminiModels = json.optJSONArray("models")
                            if (geminiModels != null) {
                                for (idx in 0 until geminiModels.length()) {
                                    val item = geminiModels.optJSONObject(idx) ?: continue
                                    val rawName = item.optString("name", "").trim()
                                    if (rawName.isNotEmpty()) {
                                        models.add(rawName.removePrefix("models/"))
                                    }
                                }
                            }
                        }

                        val distinctModels = models.distinct()
                        if (distinctModels.isEmpty()) {
                            Result.failure(
                                IllegalStateException("【模型列表为空】接口连通成功，但未返回任何模型 ID（您仍可手动输入 Model ID 使用）。")
                            )
                        } else {
                            val detectedFormat = detectReasoningFormatForUrl(modelsUrl)
                            val detectedLevels = if (upstreamLevels.isNotEmpty()) {
                                (listOf("off") + upstreamLevels.toList()).distinct().joinToString(",")
                            } else {
                                detectDefaultLevelsForUrl(modelsUrl)
                            }
                            Result.success(
                                FetchedModelsResult(
                                    models = distinctModels,
                                    detectedReasoningFormat = detectedFormat,
                                    detectedReasoningLevelsCsv = detectedLevels
                                )
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch custom models", e)
                Result.failure(IllegalStateException(UpstreamErrorTranslator.formatException(e, "拉取模型列表"), e))
            }
        }
}
