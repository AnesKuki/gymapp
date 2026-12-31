package io.github.aneskuki.gymapp

import android.app.Application
import androidx.health.connect.client.HealthConnectClient
import androidx.room.Room
import io.github.aneskuki.gymapp.ai.GeminiClient
import io.github.aneskuki.gymapp.ai.KeyStore
import io.github.aneskuki.gymapp.backup.BackupService
import io.github.aneskuki.gymapp.data.AppDatabase
import io.github.aneskuki.gymapp.exercises.ExerciseRepository
import io.github.aneskuki.gymapp.health.HealthRepository
import io.github.aneskuki.gymapp.net.Http
import io.github.aneskuki.gymapp.net.Internet
import io.github.aneskuki.gymapp.nutrition.BarcodeScanner
import io.github.aneskuki.gymapp.nutrition.FoodRepository
import io.github.aneskuki.gymapp.nutrition.GoogleScanner
import io.github.aneskuki.gymapp.nutrition.OpenFoodFactsClient
import io.github.aneskuki.gymapp.plans.PlanRepository
import io.github.aneskuki.gymapp.training.TrainingRepository
import java.io.File

class GymApplication : Application() {
    /** Tests setzen hier einen Ersatz ein. */
    var http: Http = Internet
    var scanner: BarcodeScanner = GoogleScanner.PRODUCTS
    var qrScanner: BarcodeScanner = GoogleScanner.QR
    var googleKey: (File) -> KeyStore = { KeyStore(it) }

    /** `null`, wenn Health Connect auf dem Handy fehlt. */
    var healthConnect: () -> HealthConnectClient? = {
        if (HealthConnectClient.getSdkStatus(this) == HealthConnectClient.SDK_AVAILABLE) HealthConnectClient.getOrCreate(this) else null
    }

    /** Nimmt immer, was gerade in [http] steht. */
    private val web = Http { url, headers, body -> http.send(url, headers, body) }
    private val version get() = packageManager.getPackageInfo(packageName, 0).versionName

    val database by lazy { Room.databaseBuilder(this, AppDatabase::class.java, "gym.db").build() }
    val exercises by lazy { ExerciseRepository(assets, database.ownExerciseDao()) }
    val plans by lazy { PlanRepository(database.planDao()) }
    val trainings by lazy { TrainingRepository(database.trainingDao()) }
    val foods by lazy { FoodRepository(assets, database.foodDao(), OpenFoodFactsClient(web, "Gym/$version (https://github.com/AnesKuki/gymapp)")) }
    val health by lazy { HealthRepository(database.healthDao(), { healthConnect() }) }
    val keys by lazy { googleKey(File(noBackupFilesDir, "google-key")) }
    val gemini by lazy { GeminiClient(web) }
    val backups by lazy { BackupService(this, database) }
}
