package io.github.aneskuki.gymapp

import android.app.Application
import androidx.room.Room
import io.github.aneskuki.gymapp.backup.BackupService
import io.github.aneskuki.gymapp.data.AppDatabase
import io.github.aneskuki.gymapp.exercises.ExerciseRepository
import io.github.aneskuki.gymapp.nutrition.FoodRepository
import io.github.aneskuki.gymapp.plans.PlanRepository
import io.github.aneskuki.gymapp.training.TrainingRepository

class GymApplication : Application() {
    val database by lazy { Room.databaseBuilder(this, AppDatabase::class.java, "gym.db").build() }
    val exercises by lazy { ExerciseRepository(assets, database.ownExerciseDao()) }
    val plans by lazy { PlanRepository(database.planDao()) }
    val trainings by lazy { TrainingRepository(database.trainingDao()) }
    val foods by lazy { FoodRepository(assets, database.foodDao()) }
    val backups by lazy { BackupService(this, database) }
}
