package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "user_progress")
data class UserProgressEntity(
    @PrimaryKey val id: Int = 1,
    val totalXp: Int = 0,
    val level: Int = 1,
    val currentStreakDays: Int = 0,
    val lastActiveDate: String = "",
    val notesPlayedCount: Int = 0
)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val section: String, // "western" or "turkish"
    val completed: Boolean = false,
    val bestScore: Int = 0,
    val completedAtMillis: Long = 0L
)

@Entity(tableName = "practice_logs")
data class PracticeLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val section: String,
    val instrumentId: String,
    val noteLabel: String,
    val frequencyHz: Double,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "weak_questions")
data class WeakQuestionEntity(
    @PrimaryKey val questionId: String,
    val section: String, // "western" or "turkish"
    val topicLabel: String,
    val questionText: String,
    val optionsPipeSeparated: String,
    val correctIndex: Int,
    val explanationText: String,
    val wrongCount: Int = 1,
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val optionsList: List<String>
        get() = optionsPipeSeparated.split("||")
}

@Entity(tableName = "saved_melodies")
data class SavedMelodyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val section: String, // "western" or "turkish"
    val instrumentId: String,
    val durationMs: Long,
    val noteCount: Int,
    val eventsJson: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_stats")
data class GameStatsEntity(
    @PrimaryKey val id: Int = 1,
    val earCorrect: Int = 0,
    val earTotal: Int = 0,
    val echoWins: Int = 0,
    val singWins: Int = 0,
    val dailyCompletedCount: Int = 0,
    val lastDailyDate: String = ""
)

@Entity(tableName = "unlocked_badges")
data class UnlockedBadgeEntity(
    @PrimaryKey val badgeId: String,
    val unlockedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface ProgressDao {
    @Query("SELECT * FROM user_progress WHERE id = 1")
    fun observeUserProgress(): Flow<UserProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserProgress(progress: UserProgressEntity)

    @Query("SELECT * FROM lesson_progress ORDER BY lessonId ASC")
    fun observeAllLessons(): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLesson(lesson: LessonProgressEntity)

    @Insert
    suspend fun insertPracticeLog(log: PracticeLogEntity)

    @Query("SELECT COUNT(*) FROM practice_logs")
    fun observePracticeCount(): Flow<Int>

    @Query("DELETE FROM practice_logs WHERE timestampMillis < :cutoffMillis")
    suspend fun pruneOldLogs(cutoffMillis: Long)

    // Weak-topic review queue
    @Query("SELECT * FROM weak_questions ORDER BY updatedAtMillis DESC")
    fun observeWeakQuestions(): Flow<List<WeakQuestionEntity>>

    @Query("SELECT * FROM weak_questions WHERE questionId = :questionId LIMIT 1")
    suspend fun getWeakQuestion(questionId: String): WeakQuestionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeakQuestion(item: WeakQuestionEntity)

    @Query("DELETE FROM weak_questions WHERE questionId = :questionId")
    suspend fun deleteWeakQuestion(questionId: String)

    // Saved melodies (Stage 4 Ezgi Kaydet-Dinle)
    @Query("SELECT * FROM saved_melodies ORDER BY createdAtMillis DESC")
    fun observeSavedMelodies(): Flow<List<SavedMelodyEntity>>

    @Insert
    suspend fun insertMelody(melody: SavedMelodyEntity): Long

    @Query("DELETE FROM saved_melodies WHERE id = :id")
    suspend fun deleteMelody(id: Long)

    // Stage 5 Games & Badges
    @Query("SELECT * FROM game_stats WHERE id = 1")
    fun observeGameStats(): Flow<GameStatsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGameStats(stats: GameStatsEntity)

    @Query("SELECT * FROM unlocked_badges")
    fun observeUnlockedBadges(): Flow<List<UnlockedBadgeEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBadge(badge: UnlockedBadgeEntity)
}

@Database(
    entities = [
        UserProgressEntity::class,
        LessonProgressEntity::class,
        PracticeLogEntity::class,
        WeakQuestionEntity::class,
        SavedMelodyEntity::class,
        GameStatsEntity::class,
        UnlockedBadgeEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class PerdeNotaDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: PerdeNotaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS weak_questions (
                        questionId TEXT NOT NULL PRIMARY KEY,
                        section TEXT NOT NULL,
                        topicLabel TEXT NOT NULL,
                        questionText TEXT NOT NULL,
                        optionsPipeSeparated TEXT NOT NULL,
                        correctIndex INTEGER NOT NULL,
                        explanationText TEXT NOT NULL,
                        wrongCount INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_melodies (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        section TEXT NOT NULL,
                        instrumentId TEXT NOT NULL,
                        durationMs INTEGER NOT NULL,
                        noteCount INTEGER NOT NULL,
                        eventsJson TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS game_stats (
                        id INTEGER NOT NULL PRIMARY KEY,
                        earCorrect INTEGER NOT NULL,
                        earTotal INTEGER NOT NULL,
                        echoWins INTEGER NOT NULL,
                        singWins INTEGER NOT NULL,
                        dailyCompletedCount INTEGER NOT NULL,
                        lastDailyDate TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS unlocked_badges (
                        badgeId TEXT NOT NULL PRIMARY KEY,
                        unlockedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): PerdeNotaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PerdeNotaDatabase::class.java,
                    "perdenota_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class ProgressRepository(private val dao: ProgressDao) {
    val userProgress: Flow<UserProgressEntity?> = dao.observeUserProgress()
    val lessons: Flow<List<LessonProgressEntity>> = dao.observeAllLessons()
    val practiceCount: Flow<Int> = dao.observePracticeCount()
    val weakQuestions: Flow<List<WeakQuestionEntity>> = dao.observeWeakQuestions()
    val savedMelodies: Flow<List<SavedMelodyEntity>> = dao.observeSavedMelodies()
    val gameStats: Flow<GameStatsEntity?> = dao.observeGameStats()
    val unlockedBadges: Flow<List<UnlockedBadgeEntity>> = dao.observeUnlockedBadges()

    suspend fun ensureInitialized() {
        dao.upsertUserProgress(UserProgressEntity(id = 1))
        dao.upsertGameStats(GameStatsEntity(id = 1))
    }

    suspend fun recordNotePlayed(
        section: String,
        instrumentId: String,
        noteLabel: String,
        frequencyHz: Double,
        current: UserProgressEntity
    ) {
        dao.insertPracticeLog(
            PracticeLogEntity(
                section = section,
                instrumentId = instrumentId,
                noteLabel = noteLabel,
                frequencyHz = frequencyHz
            )
        )
        val newNotesCount = current.notesPlayedCount + 1
        val newXp = if (newNotesCount % 10 == 0) current.totalXp + 5 else current.totalXp
        val newLevel = (newXp / 100) + 1
        dao.upsertUserProgress(
            current.copy(
                totalXp = newXp,
                level = newLevel,
                notesPlayedCount = newNotesCount
            )
        )
    }

    suspend fun completeLesson(
        lessonId: String,
        section: String,
        scorePercent: Int,
        xpReward: Int,
        existingBestScore: Int?,
        current: UserProgressEntity
    ) {
        val isFirstCompletion = existingBestScore == null
        val best = maxOf(existingBestScore ?: 0, scorePercent.coerceIn(0, 100))
        dao.upsertLesson(
            LessonProgressEntity(
                lessonId = lessonId,
                section = section,
                completed = true,
                bestScore = best,
                completedAtMillis = System.currentTimeMillis()
            )
        )
        val bonus = if (isFirstCompletion) xpReward + (if (scorePercent == 100) 10 else 0) else 5
        awardXp(bonus, current)
    }

    suspend fun recordWrongQuestion(
        questionId: String,
        section: String,
        topicLabel: String,
        questionText: String,
        options: List<String>,
        correctIndex: Int,
        explanationText: String
    ) {
        val existing = dao.getWeakQuestion(questionId)
        val count = (existing?.wrongCount ?: 0) + 1
        dao.upsertWeakQuestion(
            WeakQuestionEntity(
                questionId = questionId,
                section = section,
                topicLabel = topicLabel,
                questionText = questionText,
                optionsPipeSeparated = options.joinToString("||"),
                correctIndex = correctIndex,
                explanationText = explanationText,
                wrongCount = count,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun resolveWeakQuestion(questionId: String, answeredCorrectly: Boolean) {
        val existing = dao.getWeakQuestion(questionId) ?: return
        if (answeredCorrectly) {
            if (existing.wrongCount <= 1) {
                dao.deleteWeakQuestion(questionId)
            } else {
                dao.upsertWeakQuestion(
                    existing.copy(
                        wrongCount = existing.wrongCount - 1,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        } else {
            dao.upsertWeakQuestion(
                existing.copy(
                    wrongCount = existing.wrongCount + 1,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveMelody(
        title: String,
        section: String,
        instrumentId: String,
        durationMs: Long,
        noteCount: Int,
        eventsJson: String
    ): Long {
        return dao.insertMelody(
            SavedMelodyEntity(
                title = title.trim().ifBlank { "Kayıtlı Ezgi" },
                section = section,
                instrumentId = instrumentId,
                durationMs = durationMs.coerceAtLeast(100L),
                noteCount = noteCount,
                eventsJson = eventsJson
            )
        )
    }

    suspend fun deleteMelody(id: Long) {
        dao.deleteMelody(id)
    }

    suspend fun recordEarResult(correct: Boolean, currentStats: GameStatsEntity): GameStatsEntity {
        val updated = currentStats.copy(
            earTotal = currentStats.earTotal + 1,
            earCorrect = currentStats.earCorrect + if (correct) 1 else 0
        )
        dao.upsertGameStats(updated)
        return updated
    }

    suspend fun recordEchoWin(currentStats: GameStatsEntity): GameStatsEntity {
        val updated = currentStats.copy(echoWins = currentStats.echoWins + 1)
        dao.upsertGameStats(updated)
        return updated
    }

    suspend fun recordSingWin(currentStats: GameStatsEntity): GameStatsEntity {
        val updated = currentStats.copy(singWins = currentStats.singWins + 1)
        dao.upsertGameStats(updated)
        return updated
    }

    suspend fun recordDailyComplete(dateKey: String, currentStats: GameStatsEntity): GameStatsEntity {
        val alreadyToday = currentStats.lastDailyDate == dateKey
        val updated = currentStats.copy(
            dailyCompletedCount = currentStats.dailyCompletedCount + if (alreadyToday) 0 else 1,
            lastDailyDate = dateKey
        )
        dao.upsertGameStats(updated)
        return updated
    }

    suspend fun unlockBadge(badgeId: String) {
        dao.insertBadge(UnlockedBadgeEntity(badgeId = badgeId))
    }

    suspend fun awardXp(points: Int, current: UserProgressEntity) {
        if (points <= 0) return
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val today = fmt.format(java.util.Date())
        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val yesterday = fmt.format(cal.time)

        val newStreak = when (current.lastActiveDate) {
            today -> current.currentStreakDays.coerceAtLeast(1)
            yesterday -> current.currentStreakDays + 1
            else -> 1
        }
        val newXp = current.totalXp + points
        val newLevel = (newXp / 100) + 1
        dao.upsertUserProgress(
            current.copy(
                totalXp = newXp,
                level = newLevel,
                currentStreakDays = newStreak,
                lastActiveDate = today
            )
        )
    }
}
