package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CharacterCardEntity::class,
        WorldInfoEntryEntity::class,
        PromptPresetEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        UserPersona::class,
        ApiProfileEntity::class,
        RegexRuleEntity::class,
        TavernVariableEntity::class,
        QuickActionEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class TavernDatabase : RoomDatabase() {
    abstract fun tavernDao(): TavernDao

    companion object {
        @Volatile
        private var INSTANCE: TavernDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `user_personas` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `chat_sessions` (
                        `id` TEXT NOT NULL,
                        `characterId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `api_profiles` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `engineMode` TEXT NOT NULL,
                        `baseUrl` TEXT NOT NULL,
                        `apiKey` TEXT NOT NULL,
                        `model` TEXT NOT NULL,
                        `availableModelsJson` TEXT NOT NULL,
                        `streamEnabled` INTEGER NOT NULL,
                        `reasoningEffort` TEXT NOT NULL DEFAULT 'off',
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "ALTER TABLE `chat_messages` ADD COLUMN `sessionId` TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `chat_sessions` (`id`, `characterId`, `title`, `updatedAt`)
                    SELECT 'session_default_' || `id`, `id`, '主线存档 #1', `createdAt` FROM `characters`
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE `chat_messages`
                    SET `sessionId` = 'session_default_' || `characterId`
                    WHERE `sessionId` = ''
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `api_profiles` ADD COLUMN `reasoningFormat` TEXT NOT NULL DEFAULT 'AUTO_UPSTREAM'"
                )
                db.execSQL(
                    "ALTER TABLE `api_profiles` ADD COLUMN `reasoningLevelsCsv` TEXT NOT NULL DEFAULT 'off,none,minimal,low,medium,high,xhigh,max'"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `regex_rules` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `characterId` TEXT,
                        `findRegex` TEXT NOT NULL,
                        `replaceString` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `applyToUser` INTEGER NOT NULL,
                        `applyToAi` INTEGER NOT NULL,
                        `affectDisplay` INTEGER NOT NULL,
                        `affectPrompt` INTEGER NOT NULL,
                        `minDepth` INTEGER NOT NULL,
                        `maxDepth` INTEGER NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tavern_variables` (
                        `id` TEXT NOT NULL,
                        `scope` TEXT NOT NULL,
                        `scopeId` TEXT NOT NULL,
                        `varKey` TEXT NOT NULL,
                        `varValue` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `quick_actions` (
                        `id` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `characterId` TEXT,
                        `actionType` TEXT NOT NULL,
                        `payload` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `orderIndex` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): TavernDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TavernDatabase::class.java,
                    "sillydroid_tavern.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
