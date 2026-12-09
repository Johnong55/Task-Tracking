package com.kinetic.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.kinetic.app.data.local.dao.FocusSessionDao
import com.kinetic.app.data.local.dao.LearningPlanDao
import com.kinetic.app.data.local.dao.MilestoneNodeDao
import com.kinetic.app.data.local.dao.UnlockedRelicDao
import com.kinetic.app.data.local.entity.FocusSessionEntity
import com.kinetic.app.data.local.entity.LearningPlanEntity
import com.kinetic.app.data.local.entity.MilestoneNodeEntity
import com.kinetic.app.data.local.entity.UnlockedRelicEntity

@Database(
    entities = [
        LearningPlanEntity::class,
        MilestoneNodeEntity::class,
        FocusSessionEntity::class,
        UnlockedRelicEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(KineticConverters::class)
abstract class KineticDatabase : RoomDatabase() {
    abstract fun learningPlanDao(): LearningPlanDao
    abstract fun milestoneNodeDao(): MilestoneNodeDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun unlockedRelicDao(): UnlockedRelicDao

    companion object {
        private const val DB_NAME = "kinetic_blueprint.db"

        fun create(context: Context): KineticDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                KineticDatabase::class.java,
                DB_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
