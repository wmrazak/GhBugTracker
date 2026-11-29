package com.example.ghbugtracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Issue::class],
    version = 1,
    exportSchema = false
)
abstract class IssueDatabase : RoomDatabase() {

    abstract fun issueDao(): IssueDao

    companion object {

        @Volatile
        private var INSTANCE: IssueDatabase? = null

        fun getDatabase(context: Context): IssueDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    IssueDatabase::class.java,
                    "ghbugtracker_database"
                ).build()

                INSTANCE = instance

                instance
            }
        }
    }
}