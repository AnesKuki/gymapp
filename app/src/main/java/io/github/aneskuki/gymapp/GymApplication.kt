package io.github.aneskuki.gymapp

import android.app.Application
import androidx.room.Room
import io.github.aneskuki.gymapp.data.AppDatabase

class GymApplication : Application() {
    val database by lazy { Room.databaseBuilder(this, AppDatabase::class.java, "gym.db").build() }
}
