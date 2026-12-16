package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ClubQuestionEntity::class,
        QuestionProgressEntity::class,
        QuizSessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PhysioDatabase : RoomDatabase() {
    abstract fun physioDao(): PhysioDao

    companion object {
        @Volatile
        private var INSTANCE: PhysioDatabase? = null

        fun getInstance(context: Context): PhysioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PhysioDatabase::class.java,
                    "physio_qbank.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
