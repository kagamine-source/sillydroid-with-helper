package com.example.util

import android.util.Base64
import com.example.data.CharacterCardEntity
import com.example.data.PromptBlock
import com.example.data.PromptBlockType
import com.example.data.PromptPresetEntity
import com.example.data.WorldInfoEntryEntity
import com.example.data.WorldInfoPosition
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32
import java.util.zip.Inflater

data class ImportedCardResult(
    val character: CharacterCardEntity,
    val embeddedWorldInfo: List<WorldInfoEntryEntity>
)

object TavernCardCodec {

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    /**
     * Parses a SillyTavern PNG Character Card (V1 or V2) by extracting `tEXt`, `zTXt`, or `iTXt`
     * chunks with keyword `chara` or `ccv3`, decoding the Base64 JSON payload, and converting it
     * to a CharacterCardEntity + optional embedded WorldInfoEntryEntity list.
     */
    fun parsePngCharacterCard(pngBytes: ByteArray, savedAvatarPath: String?): ImportedCardResult {
        require(pngBytes.size > 16) { "无效的 PNG 文件：文件过小" }
        for (i in PNG_SIGNATURE.indices) {
            if (pngBytes[i] != PNG_SIGNATURE[i]) {
                throw IllegalArgumentException("文件不是标准的 PNG 格式图片")
            }
        }

        var offset = 8
        var extractedJson: String? = null

        while (offset + 8 <= pngBytes.size) {
            val length = ByteBuffer.wrap(pngBytes, offset, 4).int
            val typeBytes = pngBytes.copyOfRange(offset + 4, offset + 8)
            val chunkType = String(typeBytes, StandardCharsets.US_ASCII)
            val dataStart = offset + 8
            val dataEnd = dataStart + length
            if (length < 0 || dataEnd + 4 > pngBytes.size) break

            val chunkData = pngBytes.copyOfRange(dataStart, dataEnd)
            when (chunkType) {
                "tEXt" -> {
                    val nullIdx = chunkData.indexOf(0.toByte())
                    if (nullIdx > 0) {
                        val keyword = String(chunkData, 0, nullIdx, StandardCharsets.ISO_8859_1)
                        if (keyword.equals("chara", ignoreCase = true) || keyword.equals("ccv3", ignoreCase = true)) {
                            val base64Text = String(
                                chunkData,
                                nullIdx + 1,
                                chunkData.size - nullIdx - 1,
                                StandardCharsets.ISO_8859_1
                            ).trim()
                            extractedJson = decodeBase64ToUtf8(base64Text)
                        }
                    }
                }
                "iTXt" -> {
                    val nullIdx = chunkData.indexOf(0.toByte())
                    if (nullIdx > 0) {
                        val keyword = String(chunkData, 0, nullIdx, StandardCharsets.UTF_8)
                        if (keyword.equals("chara", ignoreCase = true) || keyword.equals("ccv3", ignoreCase = true)) {
                            // Skip compression flag (1), compression method (1), language tag (null-term), translated keyword (null-term)
                            var cursor = nullIdx + 3
                            while (cursor < chunkData.size && chunkData[cursor] != 0.toByte()) cursor++
                            cursor++
                            while (cursor < chunkData.size && chunkData[cursor] != 0.toByte()) cursor++
                            cursor++
                            if (cursor < chunkData.size) {
                                val textPart = String(
                                    chunkData,
                                    cursor,
                                    chunkData.size - cursor,
                                    StandardCharsets.UTF_8
                                ).trim()
                                extractedJson = if (textPart.startsWith("{")) {
                                    textPart
                                } else {
                                    decodeBase64ToUtf8(textPart)
                                }
                            }
                        }
                    }
                }
                "zTXt" -> {
                    val nullIdx = chunkData.indexOf(0.toByte())
                    if (nullIdx > 0 && nullIdx + 2 < chunkData.size) {
                        val keyword = String(chunkData, 0, nullIdx, StandardCharsets.ISO_8859_1)
                        if (keyword.equals("chara", ignoreCase = true)) {
                            val compressed = chunkData.copyOfRange(nullIdx + 2, chunkData.size)
                            val decompressed = inflateZlib(compressed)
                            val base64Text = String(decompressed, StandardCharsets.UTF_8).trim()
                            extractedJson = decodeBase64ToUtf8(base64Text)
                        }
                    }
                }
                "IEND" -> break
            }

            if (!extractedJson.isNullOrBlank()) break
            offset = dataEnd + 4 // skip 4-byte CRC
        }

        if (extractedJson.isNullOrBlank()) {
            // If user selected a normal anime portrait PNG without embedded Tavern metadata,
            // create a customizable character template using this portrait!
            val fallbackChar = CharacterCardEntity(
                id = "char_png_${System.currentTimeMillis()}",
                name = "自定义立绘角色",
                subtitle = "从本地 PNG 立绘创建",
                avatarResName = "",
                customAvatarPath = savedAvatarPath,
                description = "{{char}}是一位通过本地 PNG 立绘导入的全新角色。你可以在角色编辑面板中随时补充她的背景设定与性格特征。",
                personality = "灵动鲜活、富有个性，等待与{{user}}展开全新的故事。",
                scenario = "{{user}}与{{char}}在星穹酒馆相遇。",
                firstMessage = "*看到{{user}}走近，{{char}}微笑着抬起头望向你。*\n\n“你好呀，{{user}}！很高兴在这里遇见你，今天想聊些什么呢？”",
                tagsCsv = "自定义立绘,本地导入"
            )
            return ImportedCardResult(fallbackChar, emptyList())
        }

        return parseCharacterCardJson(extractedJson, savedAvatarPath)
    }

    /**
     * Parses a Character Card V1 or V2 JSON string into CharacterCardEntity + embedded World Info.
     */
    fun parseCharacterCardJson(jsonString: String, savedAvatarPath: String? = null): ImportedCardResult {
        val root = JSONObject(jsonString)
        val dataObj = root.optJSONObject("data") ?: root

        val charId = "char_${System.currentTimeMillis()}"
        val name = dataObj.optString("name", root.optString("name", "未命名角色")).ifBlank { "未命名角色" }
        val description = dataObj.optString("description", root.optString("description", ""))
        val personality = dataObj.optString("personality", root.optString("personality", ""))
        val scenario = dataObj.optString("scenario", root.optString("scenario", ""))
        val firstMes = dataObj.optString("first_mes", root.optString("first_mes", "你好，{{user}}！"))
        val mesExample = dataObj.optString("mes_example", root.optString("mes_example", ""))
        val systemPrompt = dataObj.optString("system_prompt", "")
        val postHistory = dataObj.optString("post_history_instructions", "")
        val creatorNotes = dataObj.optString("creator_notes", dataObj.optString("creatorcomment", ""))

        val altGreetingsArr = dataObj.optJSONArray("alternate_greetings") ?: JSONArray()
        val tagsArr = dataObj.optJSONArray("tags")
        val tagsCsv = if (tagsArr != null) {
            (0 until tagsArr.length()).mapNotNull { tagsArr.optString(it).takeIf { s -> s.isNotBlank() } }.joinToString(",")
        } else {
            "导入角色卡,TavernV2"
        }

        // Parse embedded character_book (Lorebook / World Info) if present
        val embeddedEntries = mutableListOf<WorldInfoEntryEntity>()
        val charBook = dataObj.optJSONObject("character_book")
        if (charBook != null) {
            val entriesNode = charBook.opt("entries")
            when (entriesNode) {
                is JSONArray -> {
                    for (i in 0 until entriesNode.length()) {
                        entriesNode.optJSONObject(i)?.let { entryObj ->
                            parseSingleWorldInfoJson(entryObj, charId, i)?.let { embeddedEntries.add(it) }
                        }
                    }
                }
                is JSONObject -> {
                    val keys = entriesNode.keys()
                    var idx = 0
                    while (keys.hasNext()) {
                        val k = keys.next()
                        entriesNode.optJSONObject(k)?.let { entryObj ->
                            parseSingleWorldInfoJson(entryObj, charId, idx++)?.let { embeddedEntries.add(it) }
                        }
                    }
                }
            }
        }

        val character = CharacterCardEntity(
            id = charId,
            name = name,
            subtitle = creatorNotes.lineSequence().firstOrNull()?.take(28)?.ifBlank { "SillyTavern V2 角色卡" }
                ?: "SillyTavern V2 角色卡",
            avatarResName = "",
            customAvatarPath = savedAvatarPath,
            description = description,
            personality = personality,
            scenario = scenario,
            firstMessage = firstMes,
            alternateGreetingsJson = altGreetingsArr.toString(),
            mesExample = mesExample,
            systemPromptOverride = systemPrompt,
            postHistoryInstructions = postHistory,
            creatorNotes = creatorNotes,
            tagsCsv = tagsCsv,
            accentColorHex = "#FF7EB3"
        )

        return ImportedCardResult(character, embeddedEntries)
    }

    /**
     * Exports a CharacterCardEntity + its WorldInfo entries into a standard SillyTavern V2 JSON object.
     */
    fun exportCharacterCardV2Json(
        character: CharacterCardEntity,
        worldInfo: List<WorldInfoEntryEntity>
    ): String {
        val altArr = try {
            JSONArray(character.alternateGreetingsJson)
        } catch (_: Exception) {
            JSONArray()
        }
        val tagsArr = JSONArray(character.tags)

        val bookEntries = JSONArray()
        worldInfo.forEachIndexed { index, wi ->
            val keysArr = JSONArray(wi.primaryKeys)
            val secKeysArr = JSONArray(wi.secondaryKeys)
            bookEntries.put(
                JSONObject().apply {
                    put("id", index + 1)
                    put("comment", wi.title)
                    put("keys", keysArr)
                    put("secondary_keys", secKeysArr)
                    put("content", wi.content)
                    put("enabled", wi.enabled)
                    put("constant", wi.constant)
                    put("insertion_order", wi.insertionOrder)
                    put("position", if (wi.position == WorldInfoPosition.BEFORE_CHAR.name) "before_char" else "after_char")
                    put("depth", wi.depth)
                }
            )
        }

        val dataObj = JSONObject().apply {
            put("name", character.name)
            put("description", character.description)
            put("personality", character.personality)
            put("scenario", character.scenario)
            put("first_mes", character.firstMessage)
            put("mes_example", character.mesExample)
            put("creator_notes", character.creatorNotes)
            put("system_prompt", character.systemPromptOverride)
            put("post_history_instructions", character.postHistoryInstructions)
            put("alternate_greetings", altArr)
            put("tags", tagsArr)
            put("character_book", JSONObject().apply {
                put("name", "${character.name} 专属世界书")
                put("entries", bookEntries)
            })
        }

        val root = JSONObject().apply {
            put("spec", "chara_card_v2")
            put("spec_version", "2.0")
            put("name", character.name)
            put("description", character.description)
            put("personality", character.personality)
            put("scenario", character.scenario)
            put("first_mes", character.firstMessage)
            put("mes_example", character.mesExample)
            put("data", dataObj)
        }
        return root.toString(2)
    }

    /**
     * Injects a `tEXt` chunk (`chara\0<base64_v2_json>`) into a PNG byte array right before `IEND`
     * so the exported PNG can be directly imported into SillyTavern PC / SillyDroid.
     */
    fun embedCharacterIntoPng(
        sourcePngBytes: ByteArray,
        character: CharacterCardEntity,
        worldInfo: List<WorldInfoEntryEntity>
    ): ByteArray {
        val jsonStr = exportCharacterCardV2Json(character, worldInfo)
        val base64Payload = Base64.encodeToString(
            jsonStr.toByteArray(StandardCharsets.UTF_8),
            Base64.NO_WRAP
        )
        val keywordBytes = "chara".toByteArray(StandardCharsets.ISO_8859_1)
        val textBytes = base64Payload.toByteArray(StandardCharsets.ISO_8859_1)

        val chunkData = ByteArray(keywordBytes.size + 1 + textBytes.size)
        System.arraycopy(keywordBytes, 0, chunkData, 0, keywordBytes.size)
        chunkData[keywordBytes.size] = 0
        System.arraycopy(textBytes, 0, chunkData, keywordBytes.size + 1, textBytes.size)

        val chunkType = "tEXt".toByteArray(StandardCharsets.US_ASCII)
        val crc = CRC32()
        crc.update(chunkType)
        crc.update(chunkData)
        val crcValue = crc.value.toInt()

        val out = ByteArrayOutputStream(sourcePngBytes.size + chunkData.size + 12)
        // Verify PNG signature; if valid, copy chunks except prior 'chara' tEXt and insert before IEND
        val isPng = sourcePngBytes.size > 16 &&
            PNG_SIGNATURE.indices.all { sourcePngBytes[it] == PNG_SIGNATURE[it] }

        if (!isPng) {
            throw IllegalArgumentException("导出基底图片需要是 PNG 格式")
        }

        out.write(PNG_SIGNATURE)
        var offset = 8
        var inserted = false

        while (offset + 8 <= sourcePngBytes.size) {
            val length = ByteBuffer.wrap(sourcePngBytes, offset, 4).int
            val typeStr = String(sourcePngBytes, offset + 4, 4, StandardCharsets.US_ASCII)
            val totalChunkBytes = 8 + length + 4
            if (length < 0 || offset + totalChunkBytes > sourcePngBytes.size) break

            if (typeStr == "IEND" && !inserted) {
                writePngChunk(out, chunkType, chunkData, crcValue)
                inserted = true
            }
            out.write(sourcePngBytes, offset, totalChunkBytes)
            offset += totalChunkBytes
        }

        if (!inserted) {
            writePngChunk(out, chunkType, chunkData, crcValue)
        }
        return out.toByteArray()
    }

    private fun writePngChunk(
        out: ByteArrayOutputStream,
        chunkType: ByteArray,
        chunkData: ByteArray,
        crcValue: Int
    ) {
        val header = ByteBuffer.allocate(4).putInt(chunkData.size).array()
        val crcBytes = ByteBuffer.allocate(4).putInt(crcValue).array()
        out.write(header)
        out.write(chunkType)
        out.write(chunkData)
        out.write(crcBytes)
    }

    /**
     * Parses a SillyTavern World Info / Lorebook JSON file (`{"entries": ...}`).
     */
    fun parseWorldInfoJson(jsonString: String): List<WorldInfoEntryEntity> {
        val root = JSONObject(jsonString)
        val entriesNode = root.opt("entries") ?: return emptyList()
        val result = mutableListOf<WorldInfoEntryEntity>()
        when (entriesNode) {
            is JSONArray -> {
                for (i in 0 until entriesNode.length()) {
                    entriesNode.optJSONObject(i)?.let { obj ->
                        parseSingleWorldInfoJson(obj, null, i)?.let { result.add(it) }
                    }
                }
            }
            is JSONObject -> {
                val keys = entriesNode.keys()
                var idx = 0
                while (keys.hasNext()) {
                    val k = keys.next()
                    entriesNode.optJSONObject(k)?.let { obj ->
                        parseSingleWorldInfoJson(obj, null, idx++)?.let { result.add(it) }
                    }
                }
            }
        }
        return result
    }

    fun exportWorldInfoJson(entries: List<WorldInfoEntryEntity>): String {
        val entriesObj = JSONObject()
        entries.forEachIndexed { idx, wi ->
            entriesObj.put(
                idx.toString(),
                JSONObject().apply {
                    put("uid", idx)
                    put("comment", wi.title)
                    put("key", JSONArray(wi.primaryKeys))
                    put("keysecondary", JSONArray(wi.secondaryKeys))
                    put("content", wi.content)
                    put("disable", !wi.enabled)
                    put("constant", wi.constant)
                    put("order", wi.insertionOrder)
                    put("position", wi.position)
                    put("depth", wi.depth)
                }
            )
        }
        return JSONObject().apply {
            put("name", "SillyDroid Exported WorldBook")
            put("entries", entriesObj)
        }.toString(2)
    }

    fun exportPresetJson(preset: PromptPresetEntity): String {
        return JSONObject().apply {
            put("name", preset.name)
            put("description", preset.description)
            put("temperature", preset.temperature.toDouble())
            put("top_p", preset.topP.toDouble())
            put("top_k", preset.topK)
            put("openai_max_context", preset.maxContextTokens)
            put("openai_max_tokens", preset.maxResponseTokens)
            put("repetition_penalty", preset.repetitionPenalty.toDouble())
            put("wi_scan_depth", preset.wiScanDepth)
            put("authors_note", preset.authorsNote)
            put("authors_note_depth", preset.authorsNoteDepth)
            put("prompts", JSONArray(preset.promptBlocksJson))
        }.toString(2)
    }

    fun parsePresetJson(
        jsonString: String,
        fallbackName: String? = null
    ): PromptPresetEntity {
        val obj = JSONObject(jsonString)
        val parsedBlocks = parseNormalizedPresetBlocks(obj)
        val blocksJson = PromptBlock.listToJson(
            if (parsedBlocks.isNotEmpty()) parsedBlocks else com.example.data.SeedData.defaultPromptBlocks()
        )

        val resolvedName = obj.optString("name", "")
            .trim()
            .ifBlank { fallbackName?.trim().orEmpty() }
            .ifBlank { "导入预设方案" }

        val repPenalty = when {
            obj.has("repetition_penalty") -> obj.optDouble("repetition_penalty", 1.08)
            obj.has("rep_pen") -> obj.optDouble("rep_pen", 1.08)
            else -> 1.08
        }

        val rawMaxResponse = when {
            obj.has("openai_max_tokens") -> obj.optInt("openai_max_tokens", 4096)
            obj.has("max_completion_tokens") -> obj.optInt("max_completion_tokens", 4096)
            obj.has("max_tokens") -> obj.optInt("max_tokens", 4096)
            else -> 4096
        }
        val safeMaxResponse = if (rawMaxResponse <= 0) 0 else rawMaxResponse.coerceIn(64, 65536)

        val rawMaxContext = when {
            obj.has("openai_max_context") -> obj.optInt("openai_max_context", 16384)
            obj.has("max_context") -> obj.optInt("max_context", 16384)
            else -> 16384
        }

        return PromptPresetEntity(
            id = "preset_${System.currentTimeMillis()}",
            name = resolvedName,
            description = obj.optString("description", "从外部 JSON 导入的 SillyTavern 预设"),
            isActive = true,
            temperature = obj.optDouble("temperature", 0.92).toFloat().coerceIn(0.1f, 2.0f),
            topP = obj.optDouble("top_p", 0.95).toFloat().coerceIn(0.1f, 1.0f),
            topK = obj.optInt("top_k", 40).coerceIn(1, 200),
            maxContextTokens = rawMaxContext.coerceIn(1024, 262144),
            maxResponseTokens = safeMaxResponse,
            repetitionPenalty = repPenalty.toFloat().coerceIn(1.0f, 2.0f),
            wiScanDepth = obj.optInt("wi_scan_depth", 5).coerceIn(1, 20),
            authorsNote = obj.optString("authors_note", ""),
            authorsNoteDepth = obj.optInt("authors_note_depth", 2).coerceIn(0, 10),
            promptBlocksJson = blocksJson
        )
    }

    /**
     * Normalizes both SillyDroid native presets (`prompts` with `type`/`id`) and
     * standard SillyTavern Chat Completion presets (`prompts` + `prompt_order`),
     * honoring `prompt_order` enabled states and deduplicating blocks/markers so
     * re-importing or importing complex community presets never produces duplicate prompts.
     */
    private fun parseNormalizedPresetBlocks(root: JSONObject): List<PromptBlock> {
        val promptsArr = root.optJSONArray("prompts") ?: return emptyList()
        if (promptsArr.length() == 0) return emptyList()

        // Detect SillyDroid native preset JSON (items carry explicit `type` matching PromptBlockType)
        val firstObj = promptsArr.optJSONObject(0)
        val isNativeFormat = firstObj != null &&
            firstObj.has("type") &&
            !root.has("prompt_order")

        if (isNativeFormat) {
            val nativeBlocks = (0 until promptsArr.length()).mapNotNull { idx ->
                promptsArr.optJSONObject(idx)?.let { PromptBlock.fromJson(it, fallbackIndex = idx) }
            }
            return ensureEssentialMarkers(PromptBlock.deduplicate(nativeBlocks))
        }

        // Standard SillyTavern Chat Completion Preset format (`prompts` + optional `prompt_order`)
        val promptDefById = LinkedHashMap<String, JSONObject>()
        for (i in 0 until promptsArr.length()) {
            val p = promptsArr.optJSONObject(i) ?: continue
            val ident = p.optString("identifier", "").ifBlank { p.optString("id", "st_prompt_$i") }
            // Keep latest definition if a preset JSON itself has duplicate identifiers
            promptDefById[ident] = p
        }

        val selectedOrderArr = selectBestSillyTavernPromptOrder(root.optJSONArray("prompt_order"))
        val orderedBlocks = mutableListOf<PromptBlock>()
        val consumedIds = HashSet<String>()

        fun convertSillyTavernPrompt(ident: String, p: JSONObject, enabledOverride: Boolean?, idx: Int): PromptBlock? {
            val isMarker = p.optBoolean("marker", p.optBoolean("isMarker", false))
            val mappedType = PromptBlock.mapSillyTavernIdentifierToType(ident, isMarker) ?: return null
            val enabled = enabledOverride ?: p.optBoolean("enabled", true)
            val content = p.optString("content", "")
            // Skip completely empty non-marker placeholder prompts unless they are standard main/jailbreak slots
            if (!isMarker &&
                mappedType == PromptBlockType.CUSTOM_PROMPT &&
                content.isBlank() &&
                !enabled
            ) {
                return null
            }
            val title = p.optString("name", "").ifBlank { p.optString("title", "") }.ifBlank {
                when (mappedType) {
                    PromptBlockType.MAIN_SYSTEM -> "主系统指令 (Main Prompt)"
                    PromptBlockType.WORLD_INFO_BEFORE -> "世界书 · 角色设定前"
                    PromptBlockType.CHAR_DEFINITIONS -> "角色核心设定"
                    PromptBlockType.USER_PERSONA -> "玩家人设"
                    PromptBlockType.WORLD_INFO_AFTER -> "世界书 · 角色设定后"
                    PromptBlockType.EXAMPLES_DIALOGUE -> "对话示例"
                    PromptBlockType.AUTHORS_NOTE -> "作者注释"
                    PromptBlockType.CHAT_HISTORY -> "对话历史"
                    PromptBlockType.POST_HISTORY_JAILBREAK -> "后置指令 (PHI / Jailbreak)"
                    PromptBlockType.CUSTOM_PROMPT -> "自定义提示词 #${idx + 1}"
                }
            }
            val role = p.optString("role", "system").lowercase().let {
                if (it in setOf("system", "user", "assistant")) it else "system"
            }
            return PromptBlock(
                id = ident,
                title = title,
                type = mappedType,
                role = role,
                enabled = enabled,
                content = content,
                isMarker = isMarker || mappedType != PromptBlockType.MAIN_SYSTEM &&
                    mappedType != PromptBlockType.POST_HISTORY_JAILBREAK &&
                    mappedType != PromptBlockType.CUSTOM_PROMPT
            )
        }

        if (selectedOrderArr != null && selectedOrderArr.length() > 0) {
            for (i in 0 until selectedOrderArr.length()) {
                val entry = selectedOrderArr.optJSONObject(i) ?: continue
                val ident = entry.optString("identifier", "").trim()
                if (ident.isEmpty() || !consumedIds.add(ident)) continue
                val defObj = promptDefById[ident]
                val enabled = entry.optBoolean("enabled", true)
                if (defObj != null) {
                    convertSillyTavernPrompt(ident, defObj, enabled, i)?.let { orderedBlocks.add(it) }
                } else {
                    // Built-in marker referenced only in prompt_order
                    val mapped = PromptBlock.mapSillyTavernIdentifierToType(ident, isMarker = true)
                    if (mapped != null) {
                        orderedBlocks.add(
                            PromptBlock(
                                id = ident,
                                title = ident,
                                type = mapped,
                                role = "system",
                                enabled = enabled,
                                content = "",
                                isMarker = true
                            )
                        )
                    }
                }
            }
            // Append remaining unplaced prompts as disabled so user can opt-in without duplicating active prompts
            var extraIdx = orderedBlocks.size
            for ((ident, defObj) in promptDefById) {
                if (!consumedIds.add(ident)) continue
                convertSillyTavernPrompt(ident, defObj, enabledOverride = false, idx = extraIdx++)?.let {
                    orderedBlocks.add(it)
                }
            }
        } else {
            var idx = 0
            for ((ident, defObj) in promptDefById) {
                convertSillyTavernPrompt(ident, defObj, enabledOverride = null, idx = idx++)?.let {
                    orderedBlocks.add(it)
                }
            }
        }

        return ensureEssentialMarkers(PromptBlock.deduplicate(orderedBlocks))
    }

    private fun selectBestSillyTavernPromptOrder(promptOrderArr: JSONArray?): JSONArray? {
        if (promptOrderArr == null || promptOrderArr.length() == 0) return null
        // SillyTavern stores active custom order under character_id 100001 (fallback 100000)
        var fallbackOrder: JSONArray? = null
        for (i in 0 until promptOrderArr.length()) {
            val item = promptOrderArr.optJSONObject(i) ?: continue
            val order = item.optJSONArray("order") ?: continue
            if (order.length() == 0) continue
            if (item.optInt("character_id", -1) == 100001) {
                return order
            }
            fallbackOrder = order
        }
        return fallbackOrder
    }

    private fun ensureEssentialMarkers(blocks: List<PromptBlock>): List<PromptBlock> {
        val result = blocks.toMutableList()
        if (result.none { it.type == PromptBlockType.CHAR_DEFINITIONS }) {
            result.add(
                PromptBlock(
                    id = "charDescription",
                    title = "角色核心设定",
                    type = PromptBlockType.CHAR_DEFINITIONS,
                    role = "system",
                    enabled = true,
                    content = "",
                    isMarker = true
                )
            )
        }
        if (result.none { it.type == PromptBlockType.CHAT_HISTORY }) {
            result.add(
                PromptBlock(
                    id = "chatHistory",
                    title = "对话历史",
                    type = PromptBlockType.CHAT_HISTORY,
                    role = "system",
                    enabled = true,
                    content = "",
                    isMarker = true
                )
            )
        }
        return result
    }

    private fun parseSingleWorldInfoJson(
        obj: JSONObject,
        characterId: String?,
        index: Int
    ): WorldInfoEntryEntity? {
        val content = obj.optString("content", "").trim()
        if (content.isEmpty()) return null

        val keysArr = obj.optJSONArray("keys") ?: obj.optJSONArray("key")
        val keysCsv = if (keysArr != null) {
            (0 until keysArr.length()).mapNotNull { keysArr.optString(it).takeIf { s -> s.isNotBlank() } }
                .joinToString(", ")
        } else {
            obj.optString("key", "")
        }

        val secArr = obj.optJSONArray("secondary_keys") ?: obj.optJSONArray("keysecondary")
        val secCsv = if (secArr != null) {
            (0 until secArr.length()).mapNotNull { secArr.optString(it).takeIf { s -> s.isNotBlank() } }
                .joinToString(", ")
        } else {
            ""
        }

        val title = obj.optString("comment", obj.optString("name", "词条 #${index + 1}"))
            .ifBlank { keysCsv.take(18).ifBlank { "词条 #${index + 1}" } }

        val enabled = if (obj.has("enabled")) {
            obj.optBoolean("enabled", true)
        } else {
            !obj.optBoolean("disable", false)
        }

        return WorldInfoEntryEntity(
            id = "wi_${System.currentTimeMillis()}_$index",
            characterId = characterId,
            title = title,
            keysCsv = keysCsv,
            secondaryKeysCsv = secCsv,
            content = content,
            enabled = enabled,
            constant = obj.optBoolean("constant", false),
            position = WorldInfoPosition.AFTER_CHAR.name,
            depth = obj.optInt("depth", 4),
            insertionOrder = obj.optInt("insertion_order", obj.optInt("order", (index + 1) * 10))
        )
    }

    private fun decodeBase64ToUtf8(base64Str: String): String {
        val clean = base64Str.replace("\n", "").replace("\r", "").trim()
        val decoded = Base64.decode(clean, Base64.DEFAULT)
        return String(decoded, StandardCharsets.UTF_8)
    }

    private fun inflateZlib(compressed: ByteArray): ByteArray {
        val inflater = Inflater()
        inflater.setInput(compressed)
        val bos = ByteArrayOutputStream(compressed.size * 2)
        val buffer = ByteArray(1024)
        while (!inflater.finished()) {
            val count = inflater.inflate(buffer)
            if (count == 0 && inflater.needsInput()) break
            bos.write(buffer, 0, count)
        }
        inflater.end()
        return bos.toByteArray()
    }
}
