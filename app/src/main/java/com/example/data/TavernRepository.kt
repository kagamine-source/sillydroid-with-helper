package com.example.data

import com.example.util.FullBackupSnapshot
import kotlinx.coroutines.flow.Flow

class TavernRepository(private val dao: TavernDao) {

    val characters: Flow<List<CharacterCardEntity>> = dao.observeCharacters()
    val worldInfoEntries: Flow<List<WorldInfoEntryEntity>> = dao.observeWorldInfoEntries()
    val presets: Flow<List<PromptPresetEntity>> = dao.observePresets()
    val personas: Flow<List<UserPersona>> = dao.observePersonas()
    val apiProfiles: Flow<List<ApiProfileEntity>> = dao.observeApiProfiles()
    val regexRules: Flow<List<RegexRuleEntity>> = dao.observeRegexRules()
    val variables: Flow<List<TavernVariableEntity>> = dao.observeVariables()
    val quickActions: Flow<List<QuickActionEntity>> = dao.observeQuickActions()

    fun observeSessions(characterId: String): Flow<List<ChatSessionEntity>> =
        dao.observeSessionsForCharacter(characterId)

    fun observeMessagesForSession(sessionId: String): Flow<List<ChatMessageEntity>> =
        dao.observeMessagesForSession(sessionId)

    suspend fun ensureSeedDataLoaded() {
        val existingPersonas = dao.getAllPersonasOnce()
        if (existingPersonas.isEmpty()) {
            dao.upsertPersonas(SeedData.starterPersonas)
        }

        // Ensure every existing user character has at least one chat session
        val existingChars = dao.getAllCharactersOnce()
        existingChars.forEach { char ->
            val sessions = dao.getSessionsForCharacterOnce(char.id)
            if (sessions.isEmpty()) {
                val sid = defaultSessionId(char.id)
                dao.upsertSession(
                    ChatSessionEntity(
                        id = sid,
                        characterId = char.id,
                        title = "主线存档 #1",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }

        val existingPresets = dao.getAllPresetsOnce()
        if (existingPresets.isEmpty()) {
            dao.upsertPresets(SeedData.starterPresets)
        }
    }

    suspend fun ensureSessionForCharacter(
        character: CharacterCardEntity,
        userName: String
    ): ChatSessionEntity {
        val sessions = dao.getSessionsForCharacterOnce(character.id)
        if (sessions.isNotEmpty()) {
            return sessions.first()
        }
        return createNewSession(character, userName, "主线存档 #1", 0)
    }

    suspend fun getSessionsOnce(characterId: String): List<ChatSessionEntity> =
        dao.getSessionsForCharacterOnce(characterId)

    suspend fun createNewSession(
        character: CharacterCardEntity,
        userName: String,
        title: String,
        greetingIndex: Int = 0
    ): ChatSessionEntity {
        val now = System.currentTimeMillis()
        val session = ChatSessionEntity(
            id = "session_${character.id}_$now",
            characterId = character.id,
            title = title.ifBlank { "新存档" },
            updatedAt = now
        )
        dao.upsertSession(session)
        insertGreetingMessage(character, session.id, userName, greetingIndex)
        return session
    }

    suspend fun forkSession(
        sourceSessionId: String,
        character: CharacterCardEntity,
        newTitle: String
    ): ChatSessionEntity {
        val now = System.currentTimeMillis()
        val newSession = ChatSessionEntity(
            id = "session_fork_${character.id}_$now",
            characterId = character.id,
            title = newTitle.ifBlank { "分支存档" },
            updatedAt = now
        )
        dao.upsertSession(newSession)
        val sourceMessages = dao.getMessagesForSessionOnce(sourceSessionId)
        val cloned = sourceMessages.mapIndexed { idx, msg ->
            msg.copy(
                id = "msg_fork_${now}_$idx",
                sessionId = newSession.id,
                timestamp = msg.timestamp
            )
        }
        if (cloned.isNotEmpty()) {
            dao.upsertMessages(cloned)
        }
        // Also clone session-scoped variables onto the forked session
        val allVars = dao.getAllVariablesOnce()
        val sourceSessionVars = allVars.filter {
            it.scope == VariableScope.SESSION.name && it.scopeId == sourceSessionId
        }
        if (sourceSessionVars.isNotEmpty()) {
            dao.upsertVariables(
                sourceSessionVars.map { v ->
                    v.copy(
                        id = variableId(VariableScope.SESSION, newSession.id, v.varKey),
                        scopeId = newSession.id,
                        updatedAt = now
                    )
                }
            )
        }
        return newSession
    }

    suspend fun renameSession(sessionId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isNotEmpty()) {
            dao.updateSessionTitle(sessionId, clean, System.currentTimeMillis())
        }
    }

    suspend fun deleteSession(sessionId: String) {
        dao.clearMessagesForSession(sessionId)
        dao.deleteVariablesForScope(VariableScope.SESSION.name, sessionId)
        dao.deleteSession(sessionId)
    }

    suspend fun upsertCharacter(character: CharacterCardEntity, userName: String): ChatSessionEntity {
        dao.upsertCharacter(character)
        val sessions = dao.getSessionsForCharacterOnce(character.id)
        if (sessions.isEmpty()) {
            return createNewSession(character, userName, "主线存档 #1", 0)
        }
        val firstSession = sessions.first()
        val existingMsgs = dao.getMessagesForSessionOnce(firstSession.id)
        if (existingMsgs.isEmpty()) {
            insertGreetingMessage(character, firstSession.id, userName, 0)
        }
        return firstSession
    }

    suspend fun deleteCharacter(characterId: String) {
        dao.clearMessagesForCharacter(characterId)
        dao.deleteSessionsForCharacter(characterId)
        dao.deleteVariablesForScope(VariableScope.CHARACTER.name, characterId)
        dao.deleteCharacter(characterId)
    }

    suspend fun resetSessionWithGreeting(
        sessionId: String,
        character: CharacterCardEntity,
        userName: String,
        greetingIndex: Int = 0
    ) {
        dao.clearMessagesForSession(sessionId)
        insertGreetingMessage(character, sessionId, userName, greetingIndex)
        dao.touchSession(sessionId, System.currentTimeMillis())
    }

    private suspend fun insertGreetingMessage(
        character: CharacterCardEntity,
        sessionId: String,
        userName: String,
        greetingIndex: Int
    ) {
        val greetings = character.allGreetings.map {
            it.replace("{{user}}", userName).replace("{{char}}", character.name)
        }
        val safeIdx = greetingIndex.coerceIn(0, (greetings.size - 1).coerceAtLeast(0))
        dao.upsertMessage(
            ChatMessageEntity(
                id = "init_msg_${character.id}_${System.currentTimeMillis()}",
                characterId = character.id,
                sessionId = sessionId,
                isUser = false,
                speakerName = character.name,
                swipesJson = ChatMessageEntity.encodeSwipes(greetings),
                activeSwipeIndex = safeIdx,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun upsertWorldInfo(entry: WorldInfoEntryEntity) = dao.upsertWorldInfo(entry)

    suspend fun upsertWorldInfoList(entries: List<WorldInfoEntryEntity>) = dao.upsertWorldInfoList(entries)

    suspend fun deleteWorldInfo(id: String) = dao.deleteWorldInfo(id)

    suspend fun getAllPresetsOnce(): List<PromptPresetEntity> = dao.getAllPresetsOnce()

    suspend fun upsertPreset(preset: PromptPresetEntity) = dao.upsertPreset(preset)

    suspend fun setActivePreset(id: String) = dao.setActivePreset(id)

    suspend fun deletePreset(id: String) = dao.deletePreset(id)

    suspend fun upsertPersona(persona: UserPersona) = dao.upsertPersona(persona)

    suspend fun deletePersona(id: String) = dao.deletePersona(id)

    suspend fun upsertApiProfile(profile: ApiProfileEntity) = dao.upsertApiProfile(profile)

    suspend fun deleteApiProfile(id: String) = dao.deleteApiProfile(id)

    // Regex Rules
    suspend fun upsertRegexRule(rule: RegexRuleEntity) = dao.upsertRegexRule(rule)

    suspend fun upsertRegexRules(rules: List<RegexRuleEntity>) = dao.upsertRegexRules(rules)

    suspend fun deleteRegexRule(id: String) = dao.deleteRegexRule(id)

    // Layered Variables
    suspend fun upsertVariable(variable: TavernVariableEntity) = dao.upsertVariable(variable)

    suspend fun upsertVariables(variables: List<TavernVariableEntity>) = dao.upsertVariables(variables)

    suspend fun deleteVariable(id: String) = dao.deleteVariable(id)

    // Quick Actions
    suspend fun upsertQuickAction(action: QuickActionEntity) = dao.upsertQuickAction(action)

    suspend fun deleteQuickAction(id: String) = dao.deleteQuickAction(id)

    suspend fun upsertMessage(message: ChatMessageEntity) {
        dao.upsertMessage(message)
        if (message.sessionId.isNotBlank()) {
            dao.touchSession(message.sessionId, System.currentTimeMillis())
        }
    }

    suspend fun deleteMessage(messageId: String) = dao.deleteMessage(messageId)

    suspend fun getMessagesForSessionOnce(sessionId: String): List<ChatMessageEntity> =
        dao.getMessagesForSessionOnce(sessionId)

    // Full Database Backup & Restore
    suspend fun exportFullBackupSnapshot(): FullBackupSnapshot {
        return FullBackupSnapshot(
            characters = dao.getAllCharactersOnce(),
            worldInfoEntries = dao.getAllWorldInfoOnce(),
            presets = dao.getAllPresetsOnce(),
            personas = dao.getAllPersonasOnce(),
            sessions = dao.getAllSessionsOnce(),
            messages = dao.getAllMessagesOnce(),
            apiProfiles = dao.getAllApiProfilesOnce(),
            regexRules = dao.getAllRegexRulesOnce(),
            variables = dao.getAllVariablesOnce(),
            quickActions = dao.getAllQuickActionsOnce()
        )
    }

    suspend fun restoreFullBackupSnapshot(snapshot: FullBackupSnapshot, replaceAll: Boolean) {
        if (replaceAll) {
            dao.deleteAllMessages()
            dao.deleteAllSessions()
            dao.deleteAllCharacters()
            dao.deleteAllWorldInfo()
            dao.deleteAllPresets()
            dao.deleteAllPersonas()
            dao.deleteAllApiProfiles()
            dao.deleteAllRegexRules()
            dao.deleteAllVariables()
            dao.deleteAllQuickActions()
        }
        if (snapshot.characters.isNotEmpty()) dao.upsertCharacters(snapshot.characters)
        if (snapshot.worldInfoEntries.isNotEmpty()) dao.upsertWorldInfoList(snapshot.worldInfoEntries)
        if (snapshot.presets.isNotEmpty()) dao.upsertPresets(snapshot.presets)
        if (snapshot.personas.isNotEmpty()) dao.upsertPersonas(snapshot.personas)
        if (snapshot.sessions.isNotEmpty()) dao.upsertSessions(snapshot.sessions)
        if (snapshot.messages.isNotEmpty()) dao.upsertMessages(snapshot.messages)
        if (snapshot.apiProfiles.isNotEmpty()) dao.upsertApiProfiles(snapshot.apiProfiles)
        if (snapshot.regexRules.isNotEmpty()) dao.upsertRegexRules(snapshot.regexRules)
        if (snapshot.variables.isNotEmpty()) dao.upsertVariables(snapshot.variables)
        if (snapshot.quickActions.isNotEmpty()) dao.upsertQuickActions(snapshot.quickActions)
        ensureSeedDataLoaded()
    }

    companion object {
        fun defaultSessionId(characterId: String): String = "session_default_$characterId"

        fun variableId(scope: VariableScope, scopeId: String, key: String): String {
            val cleanScopeId = if (scope == VariableScope.GLOBAL) "global" else scopeId.trim()
            return "var_${scope.name}_${cleanScopeId}_${key.trim()}"
        }
    }
}
