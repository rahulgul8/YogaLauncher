package `in`.tuwi.yogaphone.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [AppEntryEntity::class, UsageAggregateEntity::class, UsageRuleEntity::class, UsageDayEntity::class,
    TimeboxSessionEntity::class, FocusSessionEntity::class, FocusScheduleEntity::class, InterventionEventEntity::class,
    CategoryEntity::class, ProfileEntity::class,
    HeldNotificationEntity::class, NotificationRuleEntity::class, UsageHourEntity::class,
    PlannedBreakEntity::class, `in`.tuwi.yogaphone.widgets.WidgetEntity::class], version = 9, exportSchema = true)
abstract class YogaDatabase : RoomDatabase() {
    abstract fun appEntryDao(): AppEntryDao
    abstract fun usageDao(): UsageDao
    abstract fun focusDao(): FocusDao
    abstract fun organizeDao(): OrganizeDao
    abstract fun quietDao(): QuietDao
    abstract fun widgetDao(): `in`.tuwi.yogaphone.widgets.WidgetDao
    abstract fun plannedBreakDao(): PlannedBreakDao

    companion object {
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `planned_breaks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `startMillis` INTEGER NOT NULL,
                        `endMillis` INTEGER NOT NULL,
                        `apps` TEXT NOT NULL,
                        `includeShorts` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `endedEarlyAt` INTEGER
                    )
                """.trimIndent())
            }
        }

        // Version 8 is the first released schema (app/schemas). From here on every schema change needs a
        // Migration added below; only a downgrade (installing an older build over a newer one) wipes data.
        fun create(context: Context): YogaDatabase = Room.databaseBuilder(
            context.applicationContext,
            YogaDatabase::class.java,
            "yoga-launcher.db",
        ).addMigrations(MIGRATION_8_9).fallbackToDestructiveMigrationOnDowngrade().build()
    }
}

