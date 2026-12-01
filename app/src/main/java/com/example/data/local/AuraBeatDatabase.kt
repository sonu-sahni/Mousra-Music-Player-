package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.local.dao.AnalyticsDao
import com.example.data.local.dao.MusicDao
import com.example.data.local.dao.UserDao
import com.example.data.local.entity.ListeningEventEntity
import com.example.data.local.entity.PlaylistEntity
import com.example.data.local.entity.PlaylistSongCrossRef
import com.example.data.local.entity.SongEntity
import com.example.data.local.entity.UserProfileEntity

@Database(
    entities = [
        SongEntity::class,
        PlaylistEntity::class,
        PlaylistSongCrossRef::class,
        ListeningEventEntity::class,
        UserProfileEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AuraBeatDatabase : RoomDatabase() {
    abstract fun musicDao(): MusicDao
    abstract fun analyticsDao(): AnalyticsDao
    abstract fun userDao(): UserDao
}
