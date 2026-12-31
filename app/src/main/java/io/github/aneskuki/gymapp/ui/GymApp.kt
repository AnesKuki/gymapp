package io.github.aneskuki.gymapp.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.aneskuki.gymapp.AppLink
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.ai.KeyScreen
import io.github.aneskuki.gymapp.ai.KeyViewModel
import io.github.aneskuki.gymapp.ai.SuggestScreen
import io.github.aneskuki.gymapp.ai.SuggestViewModel
import io.github.aneskuki.gymapp.backup.BackupScreen
import io.github.aneskuki.gymapp.calendar.CalendarScreen
import io.github.aneskuki.gymapp.calendar.DoneTrainingScreen
import io.github.aneskuki.gymapp.calendar.WatchDayScreen
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.GymDevice
import io.github.aneskuki.gymapp.data.GymWithDevices
import io.github.aneskuki.gymapp.data.HealthValue
import io.github.aneskuki.gymapp.data.OwnFood
import io.github.aneskuki.gymapp.data.SavedServing
import io.github.aneskuki.gymapp.data.TrainedCount
import io.github.aneskuki.gymapp.data.barcodeId
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.exercise.ExerciseCatalog
import io.github.aneskuki.gymapp.domain.food.Food
import io.github.aneskuki.gymapp.domain.food.Ingredient
import io.github.aneskuki.gymapp.domain.food.Meal
import io.github.aneskuki.gymapp.domain.food.MealTime
import io.github.aneskuki.gymapp.domain.food.Origin
import io.github.aneskuki.gymapp.domain.food.Serving
import io.github.aneskuki.gymapp.domain.food.suggestServing
import io.github.aneskuki.gymapp.domain.formatClock
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.gym.below
import io.github.aneskuki.gymapp.domain.health.HealthKind
import io.github.aneskuki.gymapp.domain.health.apartFrom
import io.github.aneskuki.gymapp.domain.health.isSameAs
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.plan.devices
import io.github.aneskuki.gymapp.domain.plan.newId
import io.github.aneskuki.gymapp.domain.plan.suggestPlan
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.progress.HistoryKey
import io.github.aneskuki.gymapp.domain.progress.Record
import io.github.aneskuki.gymapp.domain.progress.historyKey
import io.github.aneskuki.gymapp.domain.progress.metrics
import io.github.aneskuki.gymapp.domain.progress.of
import io.github.aneskuki.gymapp.domain.report.ReportData
import io.github.aneskuki.gymapp.domain.report.Span
import io.github.aneskuki.gymapp.domain.report.Tip
import io.github.aneskuki.gymapp.domain.report.Topic
import io.github.aneskuki.gymapp.domain.report.of
import io.github.aneskuki.gymapp.domain.report.report
import io.github.aneskuki.gymapp.domain.targets.dailyTargets
import io.github.aneskuki.gymapp.domain.training.TrainedExercise
import io.github.aneskuki.gymapp.domain.training.Training
import io.github.aneskuki.gymapp.domain.training.nextWorkout
import io.github.aneskuki.gymapp.exchange.ExportFacts
import io.github.aneskuki.gymapp.exchange.ExportScreen
import io.github.aneskuki.gymapp.exchange.PlanImportScreen
import io.github.aneskuki.gymapp.exchange.PlanShareScreen
import io.github.aneskuki.gymapp.exercises.ExerciseListScreen
import io.github.aneskuki.gymapp.exercises.ExerciseScreen
import io.github.aneskuki.gymapp.exercises.ExercisesViewModel
import io.github.aneskuki.gymapp.exercises.OwnExerciseScreen
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.exercises.own
import io.github.aneskuki.gymapp.gyms.DeviceScreen
import io.github.aneskuki.gymapp.gyms.GymListScreen
import io.github.aneskuki.gymapp.gyms.GymScreen
import io.github.aneskuki.gymapp.gyms.GymsViewModel
import io.github.aneskuki.gymapp.health.HealthScreen
import io.github.aneskuki.gymapp.health.HealthViewModel
import io.github.aneskuki.gymapp.health.TodayNumbers
import io.github.aneskuki.gymapp.health.WeightScreen
import io.github.aneskuki.gymapp.nutrition.DiaryScreen
import io.github.aneskuki.gymapp.nutrition.FoodAmountScreen
import io.github.aneskuki.gymapp.nutrition.FoodEditScreen
import io.github.aneskuki.gymapp.nutrition.FoodFacts
import io.github.aneskuki.gymapp.nutrition.FoodOptions
import io.github.aneskuki.gymapp.nutrition.FoodSearchScreen
import io.github.aneskuki.gymapp.nutrition.FoodViewModel
import io.github.aneskuki.gymapp.nutrition.MealEditScreen
import io.github.aneskuki.gymapp.nutrition.PhotoEstimateScreen
import io.github.aneskuki.gymapp.nutrition.PhotoEstimateViewModel
import io.github.aneskuki.gymapp.nutrition.ProductLookupScreen
import io.github.aneskuki.gymapp.nutrition.ScanProblem
import io.github.aneskuki.gymapp.nutrition.ScanResult
import io.github.aneskuki.gymapp.nutrition.label
import io.github.aneskuki.gymapp.onboarding.Measured
import io.github.aneskuki.gymapp.onboarding.OnboardingScreen
import io.github.aneskuki.gymapp.onboarding.PlanSuggestionScreen
import io.github.aneskuki.gymapp.onboarding.ProfileEditScreen
import io.github.aneskuki.gymapp.onboarding.ProfileViewModel
import io.github.aneskuki.gymapp.onboarding.TargetsScreen
import io.github.aneskuki.gymapp.onboarding.rememberDraft
import io.github.aneskuki.gymapp.plans.GoalScreen
import io.github.aneskuki.gymapp.plans.PlanEditScreen
import io.github.aneskuki.gymapp.plans.PlanListScreen
import io.github.aneskuki.gymapp.plans.PlansViewModel
import io.github.aneskuki.gymapp.plans.WorkoutEditScreen
import io.github.aneskuki.gymapp.plans.label
import io.github.aneskuki.gymapp.progress.ExerciseProgressScreen
import io.github.aneskuki.gymapp.progress.ProgressPanel
import io.github.aneskuki.gymapp.progress.TrainedListScreen
import io.github.aneskuki.gymapp.progress.TrendKinds
import io.github.aneskuki.gymapp.progress.TrendScreen
import io.github.aneskuki.gymapp.progress.TrendsScreen
import io.github.aneskuki.gymapp.progress.label
import io.github.aneskuki.gymapp.progress.sevenDayAverage
import io.github.aneskuki.gymapp.reminders.ReminderAlarms
import io.github.aneskuki.gymapp.reminders.RemindersScreen
import io.github.aneskuki.gymapp.reports.ReportScreen
import io.github.aneskuki.gymapp.reports.reportData
import io.github.aneskuki.gymapp.reports.words
import io.github.aneskuki.gymapp.settings.ProfileScreen
import io.github.aneskuki.gymapp.settings.SettingsScreen
import io.github.aneskuki.gymapp.training.GlowRow
import io.github.aneskuki.gymapp.training.RestAlarm
import io.github.aneskuki.gymapp.training.StartScreen
import io.github.aneskuki.gymapp.training.SummaryScreen
import io.github.aneskuki.gymapp.training.SwapScreen
import io.github.aneskuki.gymapp.training.TrainingListScreen
import io.github.aneskuki.gymapp.training.TrainingPage
import io.github.aneskuki.gymapp.training.TrainingViewModel
import io.github.aneskuki.gymapp.training.WorkoutPickScreen
import io.github.aneskuki.gymapp.training.durationText
import io.github.aneskuki.gymapp.training.nameOf
import io.github.aneskuki.gymapp.training.restLeft
import io.github.aneskuki.gymapp.ui.PageMargin
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import io.github.aneskuki.gymapp.widget.dayFacts
import io.github.aneskuki.gymapp.widget.updateWidgets
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Year
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private enum class Tab(val route: String, @param:StringRes val label: Int, @param:StringRes val emptyNote: Int?, val photo: Photo) {
    TODAY("today", R.string.tab_today, null, Photo.TODAY),
    TRAINING("training", R.string.tab_training, null, Photo.TRAINING),
    FOOD("food", R.string.tab_food, null, Photo.FOOD),
    PROGRESS("progress", R.string.tab_progress, R.string.empty_progress, Photo.PROGRESS),
}

private const val SETTINGS_ROUTE = "settings"
private const val PROFILE_ROUTE = "profile"
private const val PROFILE_EDIT_ROUTE = "profile_edit/{step}"
private const val TARGETS_ROUTE = "targets"
private const val HEALTH_ROUTE = "health"
private const val REPORTS_ROUTE = "reports"
private const val TRENDS_ROUTE = "trends"
private const val TREND_ROUTE = "trends/{kind}"

/** Ohne [day] ein neuer Eintrag, sonst der von Hand an diesem Tag. */
private const val WEIGHT_ROUTE = "weight?day={day}"
private const val WATCH_ROUTE = "watch/{day}"
private const val CLAUDE_EXPORT_ROUTE = "claude_export"
private const val BACKUP_ROUTE = "backup"
private const val REMINDERS_ROUTE = "reminders"
private const val EXERCISES_ROUTE = "exercises"
private const val EXERCISE_ROUTE = "exercise/{id}"
private const val OWN_EXERCISE_ROUTE = "own_exercise?id={id}&name={name}"
private const val GYMS_ROUTE = "gyms"
private const val GYM_ROUTE = "gym/{id}"
private const val DEVICE_ROUTE = "gym/{id}/device/{device}"
private const val PLANS_ROUTE = "plans"
private const val PLAN_ROUTE = "plan/{id}"
private const val PLAN_SHARE_ROUTE = "plan/{id}/share"
private const val PLAN_GET_ROUTE = "plans/get"
private const val SUGGEST_ROUTE = "suggest_ai"

/** Ohne [plan] ist es ein einzelnes Workout. */
private const val WORKOUT_ROUTE = "workout/{id}?plan={plan}"
private const val GOAL_ROUTE = "workout/{id}/exercise/{exercise}?plan={plan}"

/** Mit [replace] tauscht die nächste angetippte Übung diese aus, sonst lassen sich mehrere auf einmal wählen. */
private const val PICK_ROUTE = "workout/{id}/pick?plan={plan}&replace={replace}"

private const val SUGGESTION_ROUTE = "suggestion"

/** Ohne [id] ein freies Training. */
private const val START_ROUTE = "start?id={id}"
private const val START_PICK_ROUTE = "start/pick"
private const val TRAINING_ROUTE = "run"
private const val TRAINING_LIST_ROUTE = "run/all"
private const val SWAP_ROUTE = "run/swap/{id}"

/** Mit [replace] tauscht es diese Übung aus, mit [plan] auch im Plan. Sonst kommen Übungen dazu. */
private const val TRAINING_PICK_ROUTE = "run/pick?replace={replace}&plan={plan}"
private const val SUMMARY_ROUTE = "summary/{id}"

/** Ein fertiges Training aus dem Kalender. */
private const val DONE_ROUTE = "done/{id}"
private const val TRAINED_LIST_ROUTE = "trained"
private const val EXERCISE_PROGRESS_ROUTE = "trained/{id}"

/** [target] ist der Name aus [MealTime] oder die gespeicherte Mahlzeit, zu der die Zutat kommt. So auch in den nächsten Routen. */
private const val FOOD_SEARCH_ROUTE = "food/search/{target}"
private const val FOOD_AMOUNT_ROUTE = "food/amount/{target}/{food}"
private const val FOOD_SCANNED_ROUTE = "food/scanned/{target}/{barcode}"

/** Mit [food] ändert es dieses eigene Lebensmittel, sonst entsteht eins mit dem Namen [name]. */
private const val FOOD_EDIT_ROUTE = "food/edit/{target}?food={food}&name={name}"
private const val FOOD_ENTRY_ROUTE = "food/entry/{id}"
private const val FOOD_PHOTO_ROUTE = "food/photo/{target}"
private const val ESTIMATE_ROUTE = "food/estimate/{id}"
private const val ESTIMATE_VALUES_ROUTE = "food/estimate/{id}/values"
private const val KEY_ROUTE = "key?target={target}"

/** Mit [new] gibt es die Mahlzeit noch nicht. */
private const val MEAL_ROUTE = "food/meal/{id}?new={new}"
private const val INGREDIENT_ROUTE = "food/meal/{id}/{ingredient}"

/** Hier stehen unten Knöpfe und manchmal die Tastatur, deshalb fehlen die Tabs. */
private val RoutesWithoutTabs = setOf(
    PROFILE_EDIT_ROUTE, EXERCISES_ROUTE, EXERCISE_ROUTE, OWN_EXERCISE_ROUTE, GYMS_ROUTE, GYM_ROUTE, DEVICE_ROUTE,
    PLANS_ROUTE, PLAN_ROUTE, PLAN_SHARE_ROUTE, PLAN_GET_ROUTE, SUGGEST_ROUTE, WORKOUT_ROUTE, GOAL_ROUTE, PICK_ROUTE,
    SUGGESTION_ROUTE, START_ROUTE, START_PICK_ROUTE, TRAINING_ROUTE, TRAINING_LIST_ROUTE, SWAP_ROUTE, TRAINING_PICK_ROUTE, SUMMARY_ROUTE,
    DONE_ROUTE, TRAINED_LIST_ROUTE, EXERCISE_PROGRESS_ROUTE, BACKUP_ROUTE, CLAUDE_EXPORT_ROUTE, FOOD_SEARCH_ROUTE, FOOD_AMOUNT_ROUTE, FOOD_SCANNED_ROUTE, FOOD_EDIT_ROUTE, FOOD_ENTRY_ROUTE, MEAL_ROUTE, INGREDIENT_ROUTE,
    FOOD_PHOTO_ROUTE, ESTIMATE_ROUTE, ESTIMATE_VALUES_ROUTE, KEY_ROUTE, TREND_ROUTE, WEIGHT_ROUTE,
)

private val WorkoutArguments = listOf("plan", "replace").map { navArgument(it) { nullable = true } }

/** Zeigt das Onboarding, bis es fertig ist, danach die App. Kommt ein [link], öffnet sie dessen Seite. */
@Composable
fun GymApp(link: AppLink? = null, onLinkOpened: () -> Unit = {}) {
    val application = LocalContext.current.applicationContext as GymApplication
    val viewModel = viewModel { ProfileViewModel(application.database.profileDao()) }
    val saved = viewModel.state.collectAsState().value
    // Direkt nach dem Onboarding geht es mit dem Planvorschlag weiter.
    var isNew by rememberSaveable { mutableStateOf(false) }
    val stage = when {
        saved == null -> Stage.LOADING
        saved.openStep != null -> Stage.ONBOARDING
        else -> Stage.MAIN
    }
    AnimatedContent(stage, Modifier.fillMaxSize().then(AppTheme.current.pageBackground), transitionSpec = { crossfade() }) { shown ->
        when {
            saved == null || shown == Stage.LOADING -> Unit
            // Beim Ausblenden ist kein Schritt mehr offen, dann bleibt der letzte stehen.
            shown == Stage.ONBOARDING -> OnboardingScreen(
                saved.openStep ?: OnboardingStep.entries.last(), saved.profile, viewModel { KeyViewModel(application.keys, application.gemini) }, viewModel::change,
                onOpen = { step ->
                    if (step == null) isNew = true
                    viewModel.open(step)
                },
                onRestored = viewModel::reload,
            )
            else -> MainPages(saved.profile, viewModel::change, viewModel::reload, startRoute = if (isNew) SUGGESTION_ROUTE else Tab.TODAY.route, link, onLinkOpened)
        }
    }
}

private enum class Stage { LOADING, ONBOARDING, MAIN }

private fun NavController.openTab(tab: Tab) = navigate(tab.route) {
    popUpTo(Tab.TODAY.route)
    launchSingleTop = true
}

/** Was in den letzten drei Monaten gemessen wurde und die Tagesziele ändern könnte. */
private fun Map<HealthKind, List<HealthValue>>.measured(): Measured {
    val recent = mapValues { (_, values) -> values.filter { it.day > LocalDate.now().minusDays(90) } }
    val weight = recent[HealthKind.WEIGHT]?.ifEmpty { null }?.sevenDayAverage()?.let { (it * 10).roundToInt() / 10.0 }
    return Measured(weight, recent[HealthKind.RESTING_KCAL]?.lastOrNull()?.value?.roundToInt())
}

/** Tabs liegen nebeneinander: Die neue Seite kommt aus der Richtung, in der ihr Tab liegt. `null`, wenn eine der Seiten kein Tab ist. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection(): Int? {
    fun position(entry: NavBackStackEntry) = Tab.entries.indexOfFirst { it.route == entry.destination.route }
    val from = position(initialState)
    val to = position(targetState)
    return if (from < 0 || to < 0) null else (to - from).sign
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(forward: Boolean) = tabDirection()?.let { tabEnter(it, forward) } ?: pageEnter(forward)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(forward: Boolean) = tabDirection()?.let { tabExit(it, forward) } ?: pageExit(forward)

@Composable
private fun MainPages(profile: Profile, onProfileChange: (Profile) -> Unit, onRestored: () -> Unit, startRoute: String, link: AppLink?, onLinkOpened: () -> Unit) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    val application = LocalContext.current.applicationContext as GymApplication
    val resources = LocalResources.current
    val isGerman = isGerman()
    val exercises = viewModel(key = "exercises $isGerman") { ExercisesViewModel(application.exercises, isGerman) }
    val gyms = viewModel { GymsViewModel(application.database.gymDao()) }
    val plans = viewModel { PlansViewModel(application.plans) }
    val trainings = viewModel { TrainingViewModel(application.trainings, RestAlarm(application)) }
    val foods = viewModel(key = "foods $isGerman") { FoodViewModel(application.foods, isGerman) }
    val key = viewModel { KeyViewModel(application.keys, application.gemini) }
    val keyEnding = key.lastFour.collectAsState().value
    val estimates = viewModel(key = "estimates $isGerman") { PhotoEstimateViewModel(application.keys, application.gemini, isGerman) }
    val suggesting = viewModel(key = "suggesting $isGerman") { SuggestViewModel(createSavedStateHandle(), application.keys, application.gemini, isGerman) }
    // Google erlaubt die Nutzung erst ab 18.
    val canUseAi = profile.isAdult(Year.now().value)
    val running = trainings.running.collectAsState().value
    // Schon hier geladen, sonst ist der Verlauf beim ersten Öffnen kurz leer.
    val finished = trainings.finished.collectAsState().value
    val foodLog = foods.log.collectAsState().value
    val health = viewModel { HealthViewModel(application.health) }
    val healthValues = health.values.collectAsState().value
    val watchWorkouts = health.workouts.collectAsState().value
    // Was als eigenes Training zählt, steht nicht noch einmal da.
    val moved = remember(watchWorkouts, finished) { if (finished == null) null else watchWorkouts?.apartFrom(finished) }
    val measured = remember(healthValues) { healthValues.orEmpty().measured() }

    // Bei jedem Öffnen und jedem Zurückkommen. Health Connect gibt Daten nur her, solange die App offen ist.
    LifecycleResumeEffect(health) {
        health.sync()
        foods.refreshToday()
        onPauseOrDispose { }
    }

    // Ändern kann sich beides nur, solange die App offen ist.
    LaunchedEffect(Unit) { application.dayFacts().collect { updateWidgets(application) } }
    LaunchedEffect(Unit) { application.database.reminderDao().all().collect { ReminderAlarms(application).set(it) } }

    // Läuft beim Öffnen der App noch ein Training, geht es genau dort weiter.
    var isOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (isOpened) return@LaunchedEffect
        isOpened = true
        if (link == null && application.trainings.running.first() != null) navController.navigate(TRAINING_ROUTE) { launchSingleTop = true }
    }
    var planFile by rememberSaveable { mutableStateOf<Uri?>(null) }
    LaunchedEffect(link) {
        fun NavController.openOver(tab: Tab, route: String) {
            openTab(tab)
            navigate(route) { launchSingleTop = true }
        }
        when (link?.page) {
            null -> return@LaunchedEffect
            AppLink.Page.TODAY -> navController.openTab(Tab.TODAY)
            AppLink.Page.TRAINING -> navController.openTab(Tab.TRAINING)
            AppLink.Page.FOOD -> navController.openTab(Tab.FOOD)
            AppLink.Page.STEPS -> navController.openOver(Tab.TODAY, TREND_ROUTE.replace("{kind}", HealthKind.STEPS.name))
            AppLink.Page.REPORTS -> navController.openOver(Tab.PROGRESS, REPORTS_ROUTE)
            AppLink.Page.PLAN_FILE -> {
                planFile = link.file
                navController.openOver(Tab.TRAINING, PLAN_GET_ROUTE)
            }
        }
        onLinkOpened()
    }

    // Eine Seite, die gerade wegschiebt, nimmt noch Tipper an. Blättern darf nur die aktuelle, sonst geht ein Doppeltipp zwei Seiten weit.
    fun NavBackStackEntry.isCurrent() = id == navController.currentBackStackEntry?.id
    fun NavBackStackEntry.open(route: String) {
        if (isCurrent()) navController.navigate(route) { launchSingleTop = true }
    }
    fun NavBackStackEntry.openTab(tab: Tab) {
        if (isCurrent()) navController.openTab(tab)
    }
    fun NavBackStackEntry.goBack() {
        if (isCurrent()) navController.popBackStack()
    }

    /** Öffnet [route] so, dass „Zurück“ danach zu [below] führt. */
    fun NavBackStackEntry.openAbove(below: String, route: String) {
        if (isCurrent()) navController.navigate(route) { popUpTo(below) }
    }

    /** Öffnet [route] anstelle dieser Seite. */
    fun NavBackStackEntry.replaceWith(route: String) {
        if (isCurrent()) navController.navigate(route) { popUpTo(destination.id) { inclusive = true } }
    }
    fun NavBackStackEntry.openProgress(exerciseId: String) = open(EXERCISE_PROGRESS_ROUTE.replace("{id}", Uri.encode(exerciseId)))
    fun NavBackStackEntry.openTrend(kind: HealthKind) = open(TREND_ROUTE.replace("{kind}", kind.name))
    fun NavBackStackEntry.openWatchDay(day: LocalDate) = open(WATCH_ROUTE.replace("{day}", "$day"))
    fun NavBackStackEntry.openDone(trainingId: String) = open(DONE_ROUTE.replace("{id}", trainingId))

    /** Alles für Berichte und Export, `null`, solange noch etwas lädt. */
    @Composable
    fun collectedData(): ReportData? {
        val catalog = exercises.catalog.collectAsState().value ?: return null
        val food = foods.days.collectAsState().value ?: return null
        val histories = trainings.histories.collectAsState().value ?: return null
        val allGyms = gyms.gyms.collectAsState().value ?: return null
        if (finished == null || healthValues == null) return null
        return remember(profile, finished, food, healthValues, histories, catalog, allGyms) { reportData(profile, finished, food, healthValues, histories, catalog, allGyms) }
    }

    /** Was es im Standardstudio gibt. Ohne Studio zählt die Angabe aus dem Onboarding, wie beim Planvorschlag. */
    @Composable
    fun usualDevices(home: GymWithDevices?): Set<Device> = home?.available ?: remember(profile.equipment) { profile.equipment.flatMapTo(mutableSetOf()) { it.devices } }

    @Composable
    fun exportFacts(withGymNames: Boolean): ExportFacts? {
        val data = collectedData() ?: return null
        val catalog = exercises.catalog.collectAsState().value ?: return null
        val allPlans = plans.plans.collectAsState().value ?: return null
        val allGyms = gyms.gyms.collectAsState().value ?: return null
        val today = LocalDate.now()
        val tips = remember(data, today) { data.report(Span.WEEK.of(today).previous(), today).tips }.map { tip -> tip.words(catalog).let { "${it.title}: ${it.text}" } }
        return remember(data, catalog, allPlans, allGyms, tips) { ExportFacts(data, allPlans.find { it.isActive }, catalog, tips, if (withGymNames) allGyms.associate { it.gym.id to it.gym.name } else emptyMap()) }
    }

    Column(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.weight(1f),
            enterTransition = { enter(forward = true) },
            exitTransition = { exit(forward = true) },
            popEnterTransition = { enter(forward = false) },
            popExitTransition = { exit(forward = false) },
        ) {
            Tab.entries.forEach { tab ->
                composable(tab.route) { entry ->
                    val openSettings = { entry.open(SETTINGS_ROUTE) }
                    if (tab == Tab.PROGRESS) {
                        if (finished == null || moved == null || healthValues == null) return@composable
                        val trends = TrendKinds.count { it in healthValues }
                        if (finished.isNotEmpty() || moved.isNotEmpty() || trends > 0) {
                            CalendarScreen(
                                trainings = finished,
                                moved = moved,
                                goal = profile.trainingDays ?: 1,
                                planned = plans.plans.collectAsState().value?.find { it.isActive }?.days.orEmpty().mapNotNullTo(mutableSetOf()) { it.weekday },
                                onOpen = { entry.openDone(it.id) },
                                onOpenMoved = { entry.openWatchDay(it) },
                                onOpenSettings = openSettings,
                            ) {
                                GlowRow(stringResource(R.string.reports_spans), stringResource(R.string.reports), { entry.open(REPORTS_ROUTE) }, Modifier.fullWidth())
                                val trained = trainings.trained.collectAsState().value ?: return@CalendarScreen
                                val catalog = exercises.catalog.collectAsState().value ?: return@CalendarScreen
                                LatestProgress(trained, catalog, trainings) { entry.openProgress(it) }
                                if (trained.isNotEmpty()) LinkRow(stringResource(R.string.exercises), { entry.open(TRAINED_LIST_ROUTE) }, count = trained.size)
                                if (trends > 0) LinkRow(stringResource(R.string.body_and_sleep), { entry.open(TRENDS_ROUTE) }, count = trends)
                            }
                            return@composable
                        }
                    }
                    if (tab == Tab.FOOD) {
                        LifecycleResumeEffect(foods) {
                            foods.refreshToday()
                            onPauseOrDispose { }
                        }
                        if (foodLog != null) {
                            DiaryScreen(
                                log = foodLog,
                                targets = dailyTargets(profile, Year.now().value),
                                onShow = foods::show,
                                onAdd = { meal -> entry.open(FOOD_SEARCH_ROUTE.replace("{target}", meal.name)) },
                                onOpen = { eaten -> entry.open(FOOD_ENTRY_ROUTE.replace("{id}", eaten.id)) },
                                onSaveMeal = { meal, entries ->
                                    if (entry.isCurrent()) {
                                        val id = newId()
                                        foods.change(Meal(id, resources.getString(meal.label))) { new -> new.copy(ingredients = entries.map { Ingredient(newId(), it.serving) }) }
                                        entry.open(MEAL_ROUTE.replace("{id}", id).substringBefore('?'))
                                    }
                                },
                                onOpenSettings = openSettings,
                            )
                        }
                        return@composable
                    }
                    val row: @Composable () -> Unit = {
                        if (running == null && (tab == Tab.TODAY || tab == Tab.TRAINING)) {
                            NextTrainingRow(
                                plans = plans.plans.collectAsState().value,
                                latest = trainings.latest.collectAsState().value,
                                onOpen = { workout -> entry.open(START_ROUTE.replace("{id}", workout.id)) },
                                onChoose = { entry.open(START_PICK_ROUTE) },
                            )
                        }
                    }
                    TabScreen(tab, openSettings, row) {
                        if (tab == Tab.TODAY) {
                            TodayNumbers(
                                eaten = foods.eatenToday.collectAsState().value,
                                targets = dailyTargets(profile, Year.now().value),
                                sleepGoalMinutes = profile.sleepGoalMinutes,
                                values = healthValues,
                                sync = health.state.collectAsState().value,
                                known = health.syncs.collectAsState().value.keys,
                                onOpenFood = { entry.openTab(Tab.FOOD) },
                                onOpen = { entry.openTrend(it) },
                                onConnect = { entry.open(HEALTH_ROUTE) },
                            )
                        }
                        if (tab == Tab.TRAINING) {
                            val allPlans = plans.plans.collectAsState().value?.filterNot { it.isDraft }
                            val planCount = plans.workouts.collectAsState().value?.let { workouts -> allPlans?.let { it.size + workouts.size } }
                            val active = allPlans?.find { it.isActive }
                            if (active != null) LinkRow(stringResource(R.string.plan_first), { entry.open(PLAN_ROUTE.replace("{id}", active.id)) }, value = active.name)
                            LinkRow(stringResource(R.string.plans_and_workouts), { entry.open(PLANS_ROUTE) }, count = planCount)
                            LinkRow(stringResource(R.string.exercises), { entry.open(EXERCISES_ROUTE) }, count = exercises.catalog.collectAsState().value?.size)
                            LinkRow(stringResource(R.string.gyms_and_devices), { entry.open(GYMS_ROUTE) }, count = gyms.gyms.collectAsState().value?.size)
                        }
                    }
                }
            }
            composable(FOOD_SEARCH_ROUTE) { entry ->
                val target = foodTarget(entry, foods)
                val context = LocalContext.current
                FoodSearchScreen(
                    title = target.mealTime?.let { stringResource(it.label) } ?: stringResource(R.string.ingredient),
                    catalog = foods.catalog.collectAsState().value,
                    latest = foods.latest.collectAsState().value,
                    favorites = foods.favorites.collectAsState().value,
                    suggest = foods::suggest,
                    onOpen = { food -> entry.open(target.route(FOOD_AMOUNT_ROUTE).replace("{food}", food.id)) },
                    onAdd = { food ->
                        if (entry.isCurrent()) {
                            target.add(foods.suggest(food), target.mealTime)
                            navController.popBackStack(target.origin, inclusive = false)
                        }
                    },
                    scan = { application.scanner.scan(context)?.let { entry.open(target.route(FOOD_SCANNED_ROUTE).replace("{barcode}", it)) } },
                    onPhoto = if (!canUseAi || target.mealTime == null) null else ({
                        estimates.clear()
                        entry.open(target.route(if (keyEnding.isNullOrEmpty()) KEY_ROUTE else FOOD_PHOTO_ROUTE))
                    }),
                    onCreateFood = { name -> entry.open(target.route(FOOD_EDIT_ROUTE).replace("food={food}&", "").replace("{name}", Uri.encode(name))) },
                    onCreateMeal = if (target.mealTime == null) null else ({ entry.open(MEAL_ROUTE.replace("{id}", newId()).replace("{new}", "true")) }),
                    onBack = { entry.goBack() },
                )
            }
            composable(FOOD_AMOUNT_ROUTE) { entry ->
                val target = foodTarget(entry, foods)
                val food = rememberLast(foods.catalog.collectAsState().value?.get(entry.arguments?.getString("food").orEmpty())) ?: return@composable
                val latest = foods.latest.collectAsState().value ?: return@composable
                // Der Vorschlag bleibt stehen, auch wenn sich danach etwas ändert.
                val last = remember(food.id) { latest.find { it.serving.foodId == food.id }?.serving }
                FoodAmountScreen(
                    serving = suggestServing(food, food.name(isGerman), last),
                    mealTime = target.mealTime,
                    saveLabel = stringResource(if (target.mealTime == null) R.string.ingredient_add else R.string.food_add),
                    onSave = { serving, meal ->
                        if (entry.isCurrent()) {
                            target.add(serving, meal)
                            navController.popBackStack(target.origin, inclusive = false)
                        }
                    },
                    onDelete = null,
                    onBack = { entry.goBack() },
                ) {
                    FoodOptions(
                        food = food,
                        isFavorite = food.id in foods.favorites.collectAsState().value.orEmpty(),
                        onFavorite = { foods.setFavorite(food.id, it) },
                        onEdit = when (food.origin) {
                            Origin.BUNDLED -> null
                            Origin.MEAL -> ({ entry.open(MEAL_ROUTE.replace("{id}", food.id).substringBefore('?')) })
                            Origin.OWN, Origin.SCANNED -> ({ entry.open(target.route(FOOD_EDIT_ROUTE).replace("{food}", food.id).substringBefore('&')) })
                        },
                    )
                }
            }
            composable(FOOD_PHOTO_ROUTE) { entry ->
                val target = foodTarget(entry, foods)
                PhotoEstimateScreen(
                    viewModel = estimates,
                    onOpen = { entry.open(ESTIMATE_ROUTE.replace("{id}", it.foodId)) },
                    onAdd = { estimated ->
                        if (entry.isCurrent()) {
                            estimated.forEach { foods.add(it, checkNotNull(target.mealTime), isEstimate = true) }
                            navController.popBackStack(target.origin, inclusive = false)
                        }
                    },
                    onByHand = { entry.goBack() },
                    onOpenKey = { entry.open(KEY_ROUTE.substringBefore('?')) },
                    onBack = { entry.goBack() },
                )
            }
            composable(ESTIMATE_ROUTE) { entry ->
                val estimate = rememberLast(estimates.state.collectAsState().value.foods.find { it.foodId == entry.arguments?.getString("id") }) ?: return@composable
                FoodAmountScreen(
                    serving = estimate,
                    mealTime = null,
                    saveLabel = stringResource(R.string.save),
                    onSave = { serving, _ ->
                        if (entry.isCurrent()) {
                            estimates.change(serving)
                            entry.goBack()
                        }
                    },
                    onDelete = { estimates.remove(estimate.foodId) },
                    onBack = { entry.goBack() },
                ) {
                    SecondButton(stringResource(R.string.food_change), { entry.open(ESTIMATE_VALUES_ROUTE.replace("{id}", estimate.foodId)) }, Modifier.padding(top = 24.dp))
                }
            }
            composable(ESTIMATE_VALUES_ROUTE) { entry ->
                val estimate = rememberLast(estimates.state.collectAsState().value.foods.find { it.foodId == entry.arguments?.getString("id") }) ?: return@composable
                FoodEditScreen(
                    title = estimate.name,
                    note = null,
                    facts = estimate.per100.let { FoodFacts(estimate.name, it.kcal, it.protein, it.carbs, it.fat, estimate.portionGrams) },
                    onSave = { name, per100, portionGrams ->
                        if (entry.isCurrent()) {
                            estimates.change(suggestServing(Food(estimate.foodId, name, name, per100, portionGrams), name, last = estimate))
                            entry.goBack()
                        }
                    },
                    onDelete = null,
                    onBack = { entry.goBack() },
                )
            }
            composable(KEY_ROUTE, listOf(navArgument("target") { nullable = true })) { entry ->
                // Wer vom Essen kommt, macht danach gleich mit dem Foto weiter.
                val target = entry.arguments?.getString("target")
                KeyScreen(key, onSaved = { if (target == null) entry.goBack() else entry.replaceWith(FOOD_PHOTO_ROUTE.replace("{target}", target)) }, onBack = { entry.goBack() })
            }
            composable(FOOD_SCANNED_ROUTE) { entry ->
                val target = foodTarget(entry, foods)
                val barcode = checkNotNull(entry.arguments?.getString("barcode"))
                val amountRoute = target.route(FOOD_AMOUNT_ROUTE).replace("{food}", barcodeId(barcode))
                val result = produceState<ScanResult?>(null, barcode) { value = foods.lookUp(barcode) }.value
                AnimatedContent(result, transitionSpec = { crossfade() }) { shown ->
                    if (shown is ScanResult.ByHand) {
                        FoodEditScreen(
                            title = shown.facts.name.ifEmpty { stringResource(R.string.food_new) },
                            note = stringResource(shown.problem.note),
                            facts = shown.facts,
                            onSave = { name, per100, portionGrams ->
                                if (entry.isCurrent()) {
                                    foods.save(OwnFood(barcodeId(barcode), name, per100, portionGrams, isScanned = shown.problem == ScanProblem.INCOMPLETE))
                                    entry.replaceWith(amountRoute)
                                }
                            },
                            onDelete = null,
                            onBack = { entry.goBack() },
                        )
                    } else {
                        ProductLookupScreen(barcode, onBack = { entry.goBack() })
                    }
                }
                if (result is ScanResult.Found) LaunchedEffect(Unit) { entry.replaceWith(amountRoute) }
            }
            composable(FOOD_EDIT_ROUTE, listOf(navArgument("food") { nullable = true }, navArgument("name") { defaultValue = "" })) { entry ->
                val target = foodTarget(entry, foods)
                val foodId = entry.arguments?.getString("food")
                val food = rememberLast(foods.catalog.collectAsState().value?.get(foodId.orEmpty()))
                if (foodId != null && food == null) return@composable
                FoodEditScreen(
                    title = stringResource(if (food == null) R.string.food_new else R.string.food_own_one),
                    note = null,
                    facts = food?.let { FoodFacts(it.german, it.per100.kcal, it.per100.protein, it.per100.carbs, it.per100.fat, it.portionGrams) }
                        ?: FoodFacts(entry.arguments?.getString("name").orEmpty(), portionGrams = 100.0),
                    onSave = { name, per100, portionGrams ->
                        if (entry.isCurrent()) {
                            val id = foodId ?: newId()
                            foods.save(OwnFood(id, name, per100, portionGrams, isScanned = food?.origin == Origin.SCANNED))
                            if (food == null) entry.replaceWith(target.route(FOOD_AMOUNT_ROUTE).replace("{food}", id)) else entry.goBack()
                        }
                    },
                    onDelete = food?.let {
                        {
                            if (entry.isCurrent()) {
                                foods.deleteOwnFood(it.id)
                                navController.popBackStack(FOOD_SEARCH_ROUTE, inclusive = false)
                            }
                        }
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(FOOD_ENTRY_ROUTE) { entry ->
                val id = entry.arguments?.getString("id")
                val shown = rememberLast(foodLog?.entries?.find { it.id == id })
                if (shown == null) {
                    // Android hat die App beendet, danach zeigt das Tagebuch wieder heute und kennt den Eintrag von gestern nicht.
                    if (foodLog != null) LaunchedEffect(Unit) { entry.goBack() }
                    return@composable
                }
                FoodAmountScreen(
                    serving = shown.serving,
                    mealTime = shown.meal,
                    saveLabel = stringResource(R.string.save),
                    onSave = { serving, meal ->
                        if (entry.isCurrent()) {
                            foods.save(shown.copy(saved = SavedServing(serving), meal = meal ?: shown.meal))
                            entry.goBack()
                        }
                    },
                    onDelete = { foods.delete(shown.id) },
                    onBack = { entry.goBack() },
                )
            }
            composable(MEAL_ROUTE, listOf(navArgument("new") { nullable = true })) { entry ->
                val id = checkNotNull(entry.arguments?.getString("id"))
                val all = foods.meals.collectAsState().value ?: return@composable
                val saved = all.find { it.id == id }
                // Eine gerade gespeicherte kommt erst einen Moment später.
                if (entry.arguments?.getString("new") == null && rememberLast(saved) == null) return@composable
                var deleted by remember { mutableStateOf<Meal?>(null) }
                val meal = deleted ?: saved ?: newMeal(id, all.size)
                MealEditScreen(
                    meal = meal,
                    onChange = { foods.change(meal, it) },
                    onAdd = { entry.open(FOOD_SEARCH_ROUTE.replace("{target}", id)) },
                    onOpen = { entry.open(INGREDIENT_ROUTE.replace("{id}", id).replace("{ingredient}", it.id)) },
                    onDelete = {
                        if (entry.isCurrent()) {
                            deleted = meal
                            foods.deleteMeal(id)
                            // Darunter liegt manchmal noch die Menge dieser Mahlzeit.
                            if (!navController.popBackStack(FOOD_SEARCH_ROUTE, inclusive = false)) entry.goBack()
                        }
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(INGREDIENT_ROUTE) { entry ->
                val meal = rememberLast(foods.meals.collectAsState().value?.find { it.id == entry.arguments?.getString("id") }) ?: return@composable
                val ingredient = rememberLast(meal.ingredients.find { it.id == entry.arguments?.getString("ingredient") }) ?: return@composable
                FoodAmountScreen(
                    serving = ingredient.serving,
                    mealTime = null,
                    saveLabel = stringResource(R.string.save),
                    onSave = { serving, _ ->
                        if (entry.isCurrent()) {
                            foods.change(meal) { stored -> stored.copy(ingredients = stored.ingredients.map { if (it.id == ingredient.id) it.copy(serving = serving) else it }) }
                            entry.goBack()
                        }
                    },
                    onDelete = { foods.change(meal) { stored -> stored.copy(ingredients = stored.ingredients.filter { it.id != ingredient.id }) } },
                    onBack = { entry.goBack() },
                )
            }
            composable(SETTINGS_ROUTE) { entry ->
                SettingsScreen(
                    keyEnding = keyEnding,
                    onBack = { entry.goBack() },
                    onOpenProfile = { entry.open(PROFILE_ROUTE) },
                    onOpenGyms = { entry.open(GYMS_ROUTE) },
                    onOpenHealth = { entry.open(HEALTH_ROUTE) },
                    onOpenReminders = { entry.open(REMINDERS_ROUTE) },
                    onOpenClaudeExport = { entry.open(CLAUDE_EXPORT_ROUTE) },
                    onOpenKey = if (canUseAi) ({ entry.open(KEY_ROUTE.substringBefore('?')) }) else null,
                    onOpenBackup = { entry.open(BACKUP_ROUTE) },
                )
            }
            composable(BACKUP_ROUTE) { entry -> BackupScreen(canSave = true, onRestored = onRestored, onBack = { entry.goBack() }) }
            composable(PROFILE_ROUTE) { entry ->
                ProfileScreen(
                    profile = profile,
                    onBack = { entry.goBack() },
                    onEdit = { step -> entry.open(PROFILE_EDIT_ROUTE.replace("{step}", step.name)) },
                    onOpenTargets = { entry.open(TARGETS_ROUTE) },
                )
            }
            composable(TARGETS_ROUTE) { entry -> TargetsScreen(profile, measured, onProfileChange, onBack = { entry.goBack() }) }
            composable(PROFILE_EDIT_ROUTE) { entry ->
                ProfileEditScreen(
                    step = OnboardingStep.valueOf(checkNotNull(entry.arguments?.getString("step"))),
                    profile = profile,
                    onSave = onProfileChange,
                    onBack = { entry.goBack() },
                )
            }
            composable(HEALTH_ROUTE) { entry ->
                HealthScreen(
                    state = health.state.collectAsState().value,
                    values = healthValues.orEmpty(),
                    workouts = watchWorkouts.orEmpty(),
                    syncs = health.syncs.collectAsState().value,
                    permissions = health::permissions,
                    onSync = health::sync,
                    onBack = { entry.goBack() },
                )
            }
            composable(REPORTS_ROUTE) { entry ->
                ReportScreen(
                    data = collectedData() ?: return@composable,
                    catalog = exercises.catalog.collectAsState().value ?: return@composable,
                    onTakeKcal = { onProfileChange(profile.withCorrectedKcal(it, LocalDate.now())) },
                    open = { tip ->
                        when (tip) {
                            is Tip.MoreSleep -> ({ entry.openTrend(HealthKind.SLEEP) })
                            is Tip.ChangeKcal -> ({ entry.openTrend(HealthKind.WEIGHT) })
                            is Tip.MoreWeight -> ({ entry.openProgress(tip.steps.first().exerciseId) })
                            is Tip.Plateau -> ({ entry.openProgress(tip.exerciseId) })
                            is Tip.MoreProtein, is Tip.TrainMore -> null
                        }
                    },
                    onSuggest = if (canUseAi) ({ entry.open(SUGGEST_ROUTE) }) else null,
                    onFill = { topic ->
                        when (topic) {
                            Topic.PROTEIN -> entry.openTab(Tab.FOOD)
                            Topic.SLEEP -> entry.open(HEALTH_ROUTE)
                            Topic.WEIGHT -> entry.openTrend(HealthKind.WEIGHT)
                            Topic.TRAININGS, Topic.PROGRESS -> Unit
                        }
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(TRENDS_ROUTE) { entry -> TrendsScreen(healthValues ?: return@composable, profile, onOpen = { entry.openTrend(it) }, onBack = { entry.goBack() }) }
            composable(TREND_ROUTE) { entry ->
                val kind = HealthKind.valueOf(checkNotNull(entry.arguments?.getString("kind")))
                TrendScreen(
                    kind = kind,
                    values = (healthValues ?: return@composable)[kind].orEmpty(),
                    profile = profile,
                    onEdit = { day -> entry.open(if (day == null) WEIGHT_ROUTE.substringBefore('?') else WEIGHT_ROUTE.replace("{day}", "$day")) },
                    onOpenTargets = if (kind == HealthKind.WEIGHT && measured.suggestions(profile).isNotEmpty()) ({ entry.open(TARGETS_ROUTE) }) else null,
                    onBack = { entry.goBack() },
                )
            }
            composable(WEIGHT_ROUTE, listOf(navArgument("day") { nullable = true })) { entry ->
                val weights = (healthValues ?: return@composable)[HealthKind.WEIGHT].orEmpty()
                val day = entry.arguments?.getString("day")?.let(LocalDate::parse)
                WeightScreen(
                    day = day ?: LocalDate.now(),
                    kilograms = (weights.find { it.day == day } ?: weights.lastOrNull())?.value ?: profile.weightKg ?: 80.0,
                    onSave = { chosen, kilograms ->
                        if (entry.isCurrent()) {
                            health.saveWeight(chosen, kilograms)
                            entry.goBack()
                        }
                    },
                    onDelete = day?.let {
                        {
                            if (entry.isCurrent()) {
                                health.deleteWeight(it)
                                entry.goBack()
                            }
                        }
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(WATCH_ROUTE) { entry ->
                val day = LocalDate.parse(checkNotNull(entry.arguments?.getString("day")))
                WatchDayScreen(day, (moved ?: return@composable).filter { it.startedAt.day() == day }, onBack = { entry.goBack() })
            }
            composable(REMINDERS_ROUTE) { entry ->
                val scope = rememberCoroutineScope()
                val dao = application.database.reminderDao()
                RemindersScreen(remember { dao.all() }.collectAsState(null).value ?: return@composable, onChange = { scope.launch { dao.save(it) } }, onBack = { entry.goBack() })
            }
            composable(CLAUDE_EXPORT_ROUTE) { entry -> ExportScreen(exportFacts(withGymNames = true) ?: return@composable, onBack = { entry.goBack() }) }
            composable(EXERCISES_ROUTE) { entry ->
                ExerciseListScreen(
                    catalog = exercises.catalog.collectAsState().value,
                    onBack = { entry.goBack() },
                    onOpen = { exercise ->
                        val route = if (exercise.group == Exercise.Group.OWN) OWN_EXERCISE_ROUTE.replace("&name={name}", "") else EXERCISE_ROUTE
                        entry.open(route.replace("{id}", Uri.encode(exercise.id)))
                    },
                    onCreate = { name -> entry.open(OWN_EXERCISE_ROUTE.replace("id={id}&", "").replace("{name}", Uri.encode(name))) },
                )
            }
            composable(EXERCISE_ROUTE) { entry ->
                val id = checkNotNull(entry.arguments?.getString("id"))
                exercises.catalog.collectAsState().value?.get(id)?.let { exercise ->
                    val isTrained = trainings.trained.collectAsState().value?.any { it.exerciseId == id } == true
                    ExerciseScreen(exercise, onOpenProgress = { entry.openProgress(id) }.takeIf { isTrained }, onBack = { entry.goBack() })
                }
            }
            composable(OWN_EXERCISE_ROUTE, listOf(navArgument("id") { nullable = true }, navArgument("name") { defaultValue = "" })) { entry ->
                val id = entry.arguments?.getString("id")
                val shown = rememberLast(exercises.catalog.collectAsState().value?.get(id.orEmpty()))
                if (id == null || shown != null) {
                    OwnExerciseScreen(
                        exercise = shown,
                        suggestedName = entry.arguments?.getString("name").orEmpty(),
                        onSave = exercises::save,
                        onDelete = exercises::delete,
                        onBack = { entry.goBack() },
                    )
                }
            }
            composable(PLANS_ROUTE) { entry ->
                PlanListScreen(
                    plans = plans.plans.collectAsState().value,
                    workouts = plans.workouts.collectAsState().value,
                    catalog = exercises.catalog.collectAsState().value,
                    onBack = { entry.goBack() },
                    onOpenPlan = { entry.open(PLAN_ROUTE.replace("{id}", it.id)) },
                    onSuggest = { entry.open(SUGGESTION_ROUTE) },
                    onAskAi = if (canUseAi) ({ entry.open(SUGGEST_ROUTE) }) else null,
                    onGet = {
                        planFile = null
                        entry.open(PLAN_GET_ROUTE)
                    },
                    onCreatePlan = { entry.open(PLAN_ROUTE.replace("{id}", newId())) },
                    onOpenWorkout = { entry.open(workoutRoute(WORKOUT_ROUTE, it.id)) },
                    onCreateWorkout = { entry.open(workoutRoute(WORKOUT_ROUTE, newId())) },
                )
            }
            composable(PLAN_ROUTE) { entry ->
                val id = checkNotNull(entry.arguments?.getString("id"))
                val all = plans.plans.collectAsState().value ?: return@composable
                val saved = rememberLast(all.find { it.id == id })
                val plan = saved ?: newPlan(id, all.filterNot { it.isDraft })
                PlanEditScreen(
                    plan = plan,
                    isNew = saved == null,
                    catalog = exercises.catalog.collectAsState().value,
                    onChange = { plans.change(plan, it) },
                    onOpenDay = { day -> entry.open(workoutRoute(WORKOUT_ROUTE, day.id, plan.id)) },
                    onAddDay = { entry.open(workoutRoute(WORKOUT_ROUTE, newId(), plan.id)) },
                    onShare = { entry.open(PLAN_SHARE_ROUTE.replace("{id}", plan.id)) },
                    onCopy = { name ->
                        plans.copy(plan, name)
                        entry.goBack()
                    },
                    onDelete = {
                        plans.delete(plan)
                        entry.goBack()
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(SUGGEST_ROUTE) { entry ->
                val home = (gyms.gyms.collectAsState().value ?: return@composable).find { it.gym.isDefault }
                SuggestScreen(
                    viewModel = suggesting,
                    hasKey = !(keyEnding ?: return@composable).isEmpty(),
                    facts = exportFacts(withGymNames = false) ?: return@composable,
                    devices = usualDevices(home),
                    onOpenKey = { entry.open(KEY_ROUTE.substringBefore('?')) },
                    onTake = { plan, changed ->
                        if (changed != null) onProfileChange(changed)
                        if (plan == null) {
                            entry.replaceWith(TARGETS_ROUTE)
                        } else {
                            plans.change(plan.copy(isActive = true)) { it }
                            entry.replaceWith(PLAN_ROUTE.replace("{id}", plan.id))
                        }
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(PLAN_SHARE_ROUTE) { entry ->
                val plan = rememberLast(plans.plans.collectAsState().value?.find { it.id == entry.arguments?.getString("id") }) ?: return@composable
                val catalog = exercises.catalog.collectAsState().value ?: return@composable
                PlanShareScreen(plan, remember(catalog) { catalog.own() }, onBack = { entry.goBack() })
            }
            composable(PLAN_GET_ROUTE) { entry ->
                val all = plans.plans.collectAsState().value ?: return@composable
                val home = (gyms.gyms.collectAsState().value ?: return@composable).find { it.gym.isDefault && it.available != null }
                val context = LocalContext.current
                PlanImportScreen(
                    catalog = exercises.catalog.collectAsState().value ?: return@composable,
                    devices = usualDevices(home),
                    placeName = home?.gym?.name ?: stringResource(R.string.plan_your_profile),
                    complaints = profile.complaints,
                    hasActivePlan = all.any { it.isActive },
                    file = planFile,
                    scan = { application.qrScanner.scan(context) },
                    onTake = { plan, own ->
                        if (entry.isCurrent()) {
                            own.forEach(exercises::save)
                            plans.change(plan) { it }
                            entry.replaceWith(PLAN_ROUTE.replace("{id}", plan.id))
                        }
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(WORKOUT_ROUTE, WorkoutArguments) { entry ->
                val place = plans.place(entry) ?: return@composable
                val workout = place.workout
                WorkoutEditScreen(
                    workout = workout,
                    isInPlan = place.plan != null,
                    isNew = place.isNew,
                    catalog = exercises.catalog.collectAsState().value,
                    onChange = { plans.change(workout, place.plan, it) },
                    onOpenExercise = { entry.open(workoutRoute(GOAL_ROUTE, workout.id, place.plan?.id).replace("{exercise}", it.id)) },
                    onAddExercise = { entry.open(workoutRoute(PICK_ROUTE, workout.id, place.plan?.id)) },
                    onDelete = {
                        plans.delete(workout)
                        entry.goBack()
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(GOAL_ROUTE, WorkoutArguments) { entry ->
                val id = checkNotNull(entry.arguments?.getString("exercise"))
                val place = plans.place(entry) ?: return@composable
                val catalog = exercises.catalog.collectAsState().value ?: return@composable
                val planned = rememberLast(place.workout.exercises.find { it.id == id }) ?: return@composable
                fun change(change: (List<PlannedExercise>) -> List<PlannedExercise>) =
                    plans.change(place.workout, place.plan) { it.copy(exercises = change(it.exercises)) }
                GoalScreen(
                    exercise = catalog[planned.exerciseId],
                    goal = planned.goal,
                    onChange = { newGoal -> change { all -> all.map { if (it.id == id) it.copy(goal = newGoal(it.goal)) else it } } },
                    onReplace = { entry.open(workoutRoute(PICK_ROUTE, place.workout.id, place.plan?.id, replace = id)) },
                    onRemove = {
                        change { all -> all.filter { it.id != id } }
                        entry.goBack()
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(PICK_ROUTE, WorkoutArguments) { entry ->
                val replace = entry.arguments?.getString("replace")
                val place = plans.place(entry) ?: return@composable
                PickPage(
                    catalog = exercises.catalog.collectAsState().value,
                    isSwap = replace != null,
                    onBack = { entry.goBack() },
                    onCreate = { name -> entry.open(OWN_EXERCISE_ROUTE.replace("id={id}&", "").replace("{name}", Uri.encode(name))) },
                    onPick = { ids ->
                        if (entry.isCurrent()) {
                            plans.change(place.workout, place.plan) { workout ->
                                workout.copy(
                                    exercises = if (replace == null) {
                                        workout.exercises + ids.map { PlannedExercise(newId(), it) }
                                    } else {
                                        workout.exercises.map { if (it.id == replace) it.copy(exerciseId = ids.first()) else it }
                                    },
                                )
                            }
                            entry.goBack()
                        }
                    },
                )
            }
            composable(SUGGESTION_ROUTE) { entry ->
                val all = plans.plans.collectAsState().value ?: return@composable
                val home = gyms.gyms.collectAsState().value ?: return@composable
                // Das Standard-Studio weiß genauer, was da ist. Ohne Studio zählt die Angabe aus dem Onboarding.
                val devices = home.find { it.gym.isDefault }?.devices?.filter { it.isThere }?.mapNotNullTo(mutableSetOf()) { it.kind }
                // shortcut: ein offener Vorschlag bleibt, auch wenn sich das Profil ändert. Neu wird er nach „Vorschlag verwerfen“.
                val suggestion = remember(profile, devices) { if (devices.isNullOrEmpty()) suggestPlan(profile) else suggestPlan(profile, devices) }
                val others = all.filterNot { it.isDraft }
                val fresh = rememberDraft(suggestion, newPlan("", others).name)
                val saved = rememberLast(all.find { it.isDraft })
                LaunchedEffect(Unit) { if (saved == null) plans.change(fresh) { it } }
                val draft = saved ?: return@composable
                // Direkt nach dem Onboarding liegt nichts darunter. Nicht merken, denn bei der Zurück-Geste steht die Seite schon da, bevor sie an der Reihe ist.
                val isFirst = navController.currentBackStackEntryAsState().value?.id == entry.id && navController.previousBackStackEntry == null
                fun leave() {
                    if (entry.isCurrent() && navController.previousBackStackEntry == null) navController.navigate(Tab.TODAY.route) { popUpTo(SUGGESTION_ROUTE) { inclusive = true } } else entry.goBack()
                }
                BackHandler(isFirst) { leave() }
                PlanSuggestionScreen(
                    plan = draft,
                    suggestion = suggestion,
                    profile = profile,
                    catalog = exercises.catalog.collectAsState().value,
                    onOpenDay = { day -> entry.open(workoutRoute(WORKOUT_ROUTE, day.id, draft.id)) },
                    onTake = {
                        plans.change(draft) { it.copy(isDraft = false, isActive = true) }
                        leave()
                    },
                    onDiscard = {
                        plans.delete(draft)
                        leave()
                    },
                    onBack = { leave() },
                )
            }
            composable(START_ROUTE, listOf(navArgument("id") { nullable = true })) { entry ->
                val id = entry.arguments?.getString("id")
                val allPlans = plans.plans.collectAsState().value ?: return@composable
                val single = plans.workouts.collectAsState().value ?: return@composable
                val allGyms = gyms.gyms.collectAsState().value ?: return@composable
                val workout = rememberLast((allPlans.flatMap { it.days } + single).find { it.id == id })
                if (id != null && workout == null) return@composable
                val latest = trainings.latest.collectAsState().value
                var chosenGym by rememberSaveable { mutableStateOf<String?>(null) }
                val gymId = listOf(chosenGym, latest?.gymId, allGyms.find { it.gym.isDefault }?.gym?.id).firstOrNull { gym -> allGyms.any { it.gym.id == gym } }
                val name = workout?.name ?: stringResource(R.string.training_free)
                StartScreen(
                    workout = workout,
                    catalog = exercises.catalog.collectAsState().value ?: return@composable,
                    gyms = allGyms,
                    gymId = gymId,
                    complaints = profile.complaints,
                    onSelectGym = { chosenGym = it },
                    onStart = { fitting ->
                        if (entry.isCurrent()) {
                            trainings.start(Training.of(fitting, name, gymId, Instant.now()))
                            entry.openAbove(Tab.TODAY.route, TRAINING_ROUTE)
                        }
                    },
                    onChooseOther = { entry.open(START_PICK_ROUTE) },
                    onBack = { entry.goBack() },
                )
            }
            composable(START_PICK_ROUTE) { entry ->
                WorkoutPickScreen(
                    plans = plans.plans.collectAsState().value.orEmpty().filterNot { it.isDraft },
                    workouts = plans.workouts.collectAsState().value.orEmpty(),
                    catalog = exercises.catalog.collectAsState().value,
                    onPick = { workout -> entry.openAbove(Tab.TODAY.route, if (workout == null) START_ROUTE.substringBefore('?') else START_ROUTE.replace("{id}", workout.id)) },
                    onBack = { entry.goBack() },
                )
            }
            composable(TRAINING_ROUTE) { entry ->
                val training = rememberLast(running) ?: return@composable
                val catalog = exercises.catalog.collectAsState().value ?: return@composable
                val allGyms = gyms.gyms.collectAsState().value ?: return@composable
                // Eine gerade getauschte Übung ist erst einen Moment später gespeichert, so lange bleibt die alte.
                val shown = rememberLast(training.exercises.find { it.id == trainings.shownId }) ?: training.current() ?: training.exercises.lastOrNull()
                fun end() {
                    if (!entry.isCurrent()) return
                    trainings.end(training)
                    entry.openAbove(Tab.TODAY.route, SUMMARY_ROUTE.replace("{id}", training.id))
                }
                fun discard() {
                    if (!entry.isCurrent()) return
                    trainings.delete(training)
                    entry.goBack()
                }
                if (shown == null) {
                    TrainingListScreen(
                        training = training,
                        catalog = catalog,
                        gymName = allGyms.find { it.gym.id == training.gymId }?.gym?.name,
                        onOpen = {},
                        onAdd = { entry.open(TRAINING_PICK_ROUTE.substringBefore('?')) },
                        onEnd = ::end,
                        onDiscard = ::discard,
                        onBack = { entry.goBack() },
                    )
                } else {
                    TrainingPage(
                        training = training,
                        shown = shown,
                        catalog = catalog,
                        gyms = allGyms,
                        complaints = profile.complaints,
                        trainings = trainings,
                        onEnd = ::end,
                        onDiscard = ::discard,
                        onOpenList = { entry.open(TRAINING_LIST_ROUTE) },
                        onSwap = { entry.open(SWAP_ROUTE.replace("{id}", it.id)) },
                        onOpenDevice = { entry.open(DEVICE_ROUTE.replace("{id}", it.gymId).replace("{device}", it.id)) },
                        onBack = { entry.goBack() },
                    )
                }
            }
            composable(TRAINING_LIST_ROUTE) { entry ->
                val training = rememberLast(running) ?: return@composable
                TrainingListScreen(
                    training = training,
                    catalog = exercises.catalog.collectAsState().value,
                    gymName = gyms.gyms.collectAsState().value?.find { it.gym.id == training.gymId }?.gym?.name,
                    onOpen = {
                        if (entry.isCurrent()) trainings.shownId = it.id
                        entry.goBack()
                    },
                    onAdd = { entry.open(TRAINING_PICK_ROUTE.substringBefore('?')) },
                    onEnd = {
                        if (entry.isCurrent()) {
                            trainings.end(training)
                            entry.openAbove(Tab.TODAY.route, SUMMARY_ROUTE.replace("{id}", training.id))
                        }
                    },
                    onDiscard = {
                        if (entry.isCurrent()) {
                            trainings.delete(training)
                            navController.popBackStack(TRAINING_ROUTE, inclusive = true)
                        }
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(SWAP_ROUTE) { entry ->
                val id = checkNotNull(entry.arguments?.getString("id"))
                val training = rememberLast(running) ?: return@composable
                val catalog = exercises.catalog.collectAsState().value ?: return@composable
                val old = rememberLast(training.exercises.find { it.id == id }) ?: return@composable
                SwapScreen(
                    exerciseId = old.exerciseId,
                    catalog = catalog,
                    devices = gyms.gyms.collectAsState().value?.find { it.gym.id == training.gymId }?.available,
                    canChangePlan = old.plannedId != null,
                    onPick = { exercise, isForPlan ->
                        if (entry.isCurrent()) {
                            trainings.swap(training, old, exercise.id)
                            old.plannedId?.takeIf { isForPlan }?.let { plans.swap(it, exercise.id) }
                            entry.goBack()
                        }
                    },
                    onOpenAll = { isForPlan -> entry.open(TRAINING_PICK_ROUTE.replace("{replace}", id).replace("{plan}", "$isForPlan")) },
                    onSkip = {
                        if (entry.isCurrent()) {
                            val next = training.nextAfter(id)
                            trainings.change(training) { all -> all.changed(id) { it.copy(isSkipped = true) } }
                            if (next == null) {
                                entry.openAbove(TRAINING_ROUTE, TRAINING_LIST_ROUTE)
                            } else {
                                trainings.shownId = next.id
                                entry.goBack()
                            }
                        }
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(TRAINING_PICK_ROUTE, WorkoutArguments) { entry ->
                val replace = entry.arguments?.getString("replace")
                val training = rememberLast(running) ?: return@composable
                PickPage(
                    catalog = exercises.catalog.collectAsState().value,
                    isSwap = replace != null,
                    onBack = { entry.goBack() },
                    onCreate = { name -> entry.open(OWN_EXERCISE_ROUTE.replace("id={id}&", "").replace("{name}", Uri.encode(name))) },
                    onPick = { ids ->
                        if (entry.isCurrent()) {
                            val old = training.exercises.find { it.id == replace }
                            if (old == null) {
                                val added = ids.map { TrainedExercise(newId(), it, SetGoal()) }
                                trainings.change(training) { it.copy(exercises = it.exercises + added) }
                                trainings.shownId = added.first().id
                            } else {
                                trainings.swap(training, old, ids.first())
                                if (entry.arguments?.getString("plan") == "true") old.plannedId?.let { plans.swap(it, ids.first()) }
                            }
                            navController.popBackStack(TRAINING_ROUTE, inclusive = false)
                        }
                    },
                )
            }
            composable(SUMMARY_ROUTE) { entry ->
                val id = checkNotNull(entry.arguments?.getString("id"))
                val training = rememberLast(remember(id) { trainings.training(id) }.collectAsState(null).value?.takeIf { it.endedAt != null }) ?: return@composable
                val catalog = exercises.catalog.collectAsState().value ?: return@composable
                val records by produceState<List<Record>?>(null, id, catalog) { value = trainings.records(training, catalog) }
                SummaryScreen(
                    training = training,
                    records = records ?: return@composable,
                    catalog = catalog,
                    onOpenExercise = { entry.openProgress(it) },
                    onNote = { note -> trainings.change(training) { it.copy(note = note) } },
                    onContinue = {
                        if (entry.isCurrent()) {
                            trainings.resume(training)
                            entry.openAbove(Tab.TODAY.route, TRAINING_ROUTE)
                        }
                    },
                    onDone = { entry.goBack() },
                )
            }
            composable(DONE_ROUTE) { entry ->
                val id = checkNotNull(entry.arguments?.getString("id"))
                val training = rememberLast(remember(id) { trainings.training(id) }.collectAsState(null).value) ?: return@composable
                DoneTrainingScreen(
                    training = training,
                    catalog = exercises.catalog.collectAsState().value ?: return@composable,
                    gymName = gyms.gyms.collectAsState().value?.find { it.gym.id == training.gymId }?.gym?.name,
                    others = trainings.finished.collectAsState().value.orEmpty().filter { it.id != id && it.startedAt.day() == training.startedAt.day() },
                    watch = remember(watchWorkouts, finished, id) {
                        finished?.find { it.id == id }?.let { row -> watchWorkouts?.filter { it.isSameAs(row) }?.maxByOrNull { Duration.between(it.startedAt, it.endedAt) } }
                    },
                    onOpen = { entry.openDone(it.id) },
                    onOpenMoved = training.startedAt.day().let { day -> if (moved.orEmpty().any { it.startedAt.day() == day }) ({ entry.openWatchDay(day) }) else null },
                    onOpenExercise = { entry.openProgress(it) },
                    onNote = { note -> trainings.change(training) { it.copy(note = note) } },
                    onDelete = {
                        if (entry.isCurrent()) {
                            trainings.delete(training)
                            entry.goBack()
                        }
                    },
                    onBack = { entry.goBack() },
                )
            }
            composable(TRAINED_LIST_ROUTE) { entry ->
                TrainedListScreen(
                    trained = trainings.trained.collectAsState().value ?: return@composable,
                    catalog = exercises.catalog.collectAsState().value ?: return@composable,
                    onOpen = { entry.openProgress(it) },
                    onBack = { entry.goBack() },
                )
            }
            composable(EXERCISE_PROGRESS_ROUTE) { entry ->
                val id = checkNotNull(entry.arguments?.getString("id"))
                ExerciseProgressScreen(
                    exerciseId = id,
                    catalog = exercises.catalog.collectAsState().value ?: return@composable,
                    // Wird das letzte Training gelöscht, bleibt die Seite stehen, bis sie zu ist.
                    history = rememberLast(remember(id) { trainings.history(id) }.collectAsState(null).value?.ifEmpty { null }) ?: return@composable,
                    gymNames = gyms.gyms.collectAsState().value.orEmpty().associate { it.gym.id to it.gym.name },
                    onOpen = { entry.openDone(it.trainingId) },
                    onBack = { entry.goBack() },
                )
            }
            composable(GYMS_ROUTE) { entry ->
                GymListScreen(
                    gyms = gyms.gyms.collectAsState().value,
                    onBack = { entry.goBack() },
                    onOpen = { gym -> entry.open(GYM_ROUTE.replace("{id}", gym.id)) },
                    onCreate = { entry.open(GYM_ROUTE.replace("{id}", UUID.randomUUID().toString())) },
                )
            }
            composable(GYM_ROUTE) { entry ->
                val id = checkNotNull(entry.arguments?.getString("id"))
                val all = gyms.gyms.collectAsState().value ?: return@composable
                val saved = rememberLast(all.find { it.gym.id == id })
                val shown = saved ?: GymWithDevices(newGym(id, all.size), emptyList())
                GymScreen(
                    shown = shown,
                    isNew = saved == null,
                    onSave = gyms::save,
                    onOpenDevice = { device -> entry.open(DEVICE_ROUTE.replace("{id}", id).replace("{device}", device.id)) },
                    onCreateDevice = { entry.open(DEVICE_ROUTE.replace("{id}", id).replace("{device}", UUID.randomUUID().toString())) },
                    onDelete = { gyms.delete(shown.gym) },
                    onBack = { entry.goBack() },
                )
            }
            composable(DEVICE_ROUTE) { entry ->
                val gymId = checkNotNull(entry.arguments?.getString("id"))
                val id = checkNotNull(entry.arguments?.getString("device"))
                val all = gyms.gyms.collectAsState().value ?: return@composable
                val gym = all.find { it.gym.id == gymId }
                val saved = rememberLast(gym?.devices?.find { it.id == id })
                val shownGym = gym?.gym ?: newGym(gymId, all.size)
                DeviceScreen(
                    device = saved ?: GymDevice(gymId, id, weights = Device.LAT_PULLDOWN.weights),
                    gymName = shownGym.name,
                    onSave = { gyms.save(shownGym, listOf(it)) },
                    onDelete = saved?.takeIf { it.kind == null }?.let { { gyms.delete(it) } },
                    onBack = { entry.goBack() },
                )
            }
        }
        AnimatedVisibility(
            visible = currentRoute !in RoutesWithoutTabs,
            enter = expandVertically(Motion.page(), expandFrom = Alignment.Top),
            exit = shrinkVertically(Motion.page(), shrinkTowards = Alignment.Top),
        ) {
            Column {
                val shownTraining = rememberLast(running)
                AnimatedVisibility(running != null, enter = expandVertically(Motion.page()), exit = shrinkVertically(Motion.page())) {
                    if (shownTraining != null) {
                        val rest = restLeft(shownTraining)
                        GlowRow(
                            label = stringResource(if (rest > 0) R.string.rest else R.string.training_running),
                            title = shownTraining.name,
                            onClick = { if (currentRoute !in RoutesWithoutTabs) navController.navigate(TRAINING_ROUTE) { launchSingleTop = true } },
                            trailing = if (rest > 0) formatClock(rest) else durationText(shownTraining),
                        )
                    }
                }
                TabBar(
                    currentRoute = currentRoute,
                    onSelect = { tab ->
                        // Erst wenn die Leiste steht, sonst schiebt sie sich beim Speichern unter den tippenden Finger.
                        // Der offene Tab bleibt stehen, sonst lädt er bei jedem Tipp neu und wackelt.
                        if (!transition.isRunning && tab.route != navController.currentDestination?.route) navController.openTab(tab)
                    },
                )
            }
        }
    }
}

/** Übungen aus dem Katalog: eine zum Tauschen, die ein Tipp gleich übernimmt, sonst beliebig viele. */
@Composable
private fun PickPage(catalog: ExerciseCatalog?, isSwap: Boolean, onBack: () -> Unit, onCreate: (String) -> Unit, onPick: (List<String>) -> Unit) {
    var chosen by rememberSaveable { mutableStateOf(emptyList<String>()) }
    ExerciseListScreen(
        catalog = catalog,
        onBack = onBack,
        onOpen = { exercise ->
            if (isSwap) onPick(listOf(exercise.id)) else chosen = if (exercise.id in chosen) chosen - exercise.id else chosen + exercise.id
        },
        onCreate = onCreate,
        title = stringResource(if (isSwap) R.string.exercise_swap else R.string.exercises),
        chosen = chosen.takeIf { !isSwap },
    ) {
        AnimatedVisibility(chosen.isNotEmpty(), enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
            MainButton(pluralStringResource(R.plurals.exercises_add, chosen.size, chosen.size)) { onPick(chosen) }
        }
    }
}

/** Die Kurve der Übung, die zuletzt dran war. Ein Tipp zeigt alles. */
@Composable
private fun LatestProgress(trained: List<TrainedCount>, catalog: ExerciseCatalog, trainings: TrainingViewModel, onOpen: (String) -> Unit) {
    val latest = trained.firstOrNull() ?: return
    val exercise = catalog[latest.exerciseId]
    val history = remember(latest.exerciseId) { trainings.history(latest.exerciseId) }.collectAsState(null).value
    // An Maschinen zählt nur das Studio, in dem man zuletzt war.
    val sessions = history?.let { all -> all.of(exercise?.historyKey(all.lastOrNull()?.gymId) ?: HistoryKey(latest.exerciseId)) }
    if (sessions.isNullOrEmpty()) return
    Column(Modifier.fullWidth().clickable(role = Role.Button) { onOpen(latest.exerciseId) }.padding(horizontal = PageMargin)) {
        val metric = sessions.metrics().first()
        ProgressPanel(sessions, metric, stringResource(R.string.exercise_summary, catalog.nameOf(latest.exerciseId), stringResource(metric.label)), 150.dp)
    }
    HorizontalDivider(color = LocalContentColor.current.copy(alpha = .15f))
}

/** Was heute oder als Nächstes dran ist. Ohne aktiven Plan geht es zur Auswahl. */
@Composable
private fun NextTrainingRow(plans: List<Plan>?, latest: Training?, onOpen: (Workout) -> Unit, onChoose: () -> Unit) {
    if (plans == null) return
    val next = plans.find { it.isActive }?.nextWorkout(LocalDate.now(), latest)
    if (next == null) {
        GlowRow(stringResource(R.string.plan_none), stringResource(R.string.training_start), onChoose)
        return
    }
    val weekday = next.workout.weekday
    val label = when {
        next.isToday -> stringResource(R.string.training_today)
        weekday != null -> stringResource(R.string.training_next_day, weekday.label())
        else -> stringResource(R.string.training_later)
    }
    GlowRow(label, next.workout.name, { onOpen(next.workout) })
}

/** Der letzte Wert, der da war. So bleibt Gelöschtes stehen, bis die Seite weg ist. */
@Composable
internal fun <T : Any> rememberLast(value: T?): T? {
    var last by remember { mutableStateOf(value) }
    if (value != null) last = value
    return last
}

private fun workoutRoute(route: String, id: String, plan: String? = null, replace: String? = null): String {
    val optional = listOfNotNull(plan?.let { "plan=$it" }, replace?.let { "replace=$it" })
    return route.substringBefore('?').replace("{id}", id) + if (optional.isEmpty()) "" else optional.joinToString("&", prefix = "?")
}

/** Das Workout einer Seite und der Plan, in dem es steht. */
private class Place(val plan: Plan?, val workout: Workout, val isNew: Boolean)

/** `null`, solange die Datenbank noch lädt. Was es noch nicht gibt, entsteht mit der ersten Änderung. */
@Composable
private fun PlansViewModel.place(entry: NavBackStackEntry): Place? {
    val all = plans.collectAsState().value ?: return null
    val single = workouts.collectAsState().value ?: return null
    val id = checkNotNull(entry.arguments?.getString("id"))
    val plan = entry.arguments?.getString("plan")?.let { planId -> all.find { it.id == planId } ?: newPlan(planId, all.filterNot { it.isDraft }) }
    val siblings = plan?.days ?: single
    val saved = rememberLast(siblings.find { it.id == id })
    val name = stringResource(if (plan == null) R.string.workout_next else R.string.day_next, siblings.size + 1)
    return Place(plan, saved ?: Workout(id, name, plan?.freeWeekday()), isNew = saved == null)
}

/** Gibt es noch keinen aktiven Plan, ist es gleich dieser. */
@Composable
private fun newPlan(id: String, others: List<Plan>) = Plan(
    id = id,
    name = if (others.isEmpty()) stringResource(R.string.plan_first) else stringResource(R.string.plan_next, others.size + 1),
    isActive = others.none { it.isActive },
)

@Composable
private fun newMeal(id: String, others: Int) = Meal(id, if (others == 0) stringResource(R.string.meal_first) else stringResource(R.string.meal_next, others + 1))

/** Wohin das gesuchte Lebensmittel kommt: ins Tagebuch oder, ohne [mealTime], als Zutat in eine Mahlzeit. [origin] ist die Seite, auf der es dann weitergeht. */
private class FoodTarget(private val argument: String, val mealTime: MealTime?, val add: (Serving, MealTime?) -> Unit) {
    val origin = if (mealTime == null) MEAL_ROUTE else Tab.FOOD.route

    fun route(route: String) = route.replace("{target}", argument)
}

@Composable
private fun foodTarget(entry: NavBackStackEntry, foods: FoodViewModel): FoodTarget {
    val argument = checkNotNull(entry.arguments?.getString("target"))
    val mealTime = MealTime.entries.find { it.name == argument }
    if (mealTime != null) return FoodTarget(argument, mealTime) { serving, chosen -> foods.add(serving, chosen ?: mealTime) }
    val new = newMeal(argument, foods.meals.collectAsState().value.orEmpty().size)
    return FoodTarget(argument, null) { serving, _ -> foods.change(new) { it.copy(ingredients = it.ingredients + Ingredient(newId(), serving)) } }
}

/** Das erste Studio ist gleich der Standard. */
@Composable
private fun newGym(id: String, others: Int) =
    Gym(id, if (others == 0) stringResource(R.string.gym_first) else stringResource(R.string.gym_next, others + 1), isDefault = others == 0)

/** So hoch bleibt das Bild eines Tabs mindestens. Passt der Rest dann nicht mehr auf den Bildschirm, scrollt die Seite. */
private val SmallestMotif = 200.dp

/** Oben das Bild mit dem Namen des Tabs, darunter glühend [row] und die dunkle Tafel. */
@Composable
private fun TabScreen(tab: Tab, onOpenSettings: () -> Unit, row: @Composable () -> Unit, content: @Composable () -> Unit) {
    val theme = AppTheme.current
    val motif: @Composable () -> Unit = {
        Box {
            theme.Motif(tab.photo, stringResource(tab.label), Modifier.fillMaxSize())
            SettingsButton(onOpenSettings, Modifier.align(Alignment.TopEnd))
        }
    }
    val rest: @Composable () -> Unit = {
        Column {
            row()
            CompositionLocalProvider(LocalContentColor provides theme.colors.onPanel) {
                Column(Modifier.fillMaxWidth().background(theme.colors.panel).padding(horizontal = PageMargin, vertical = 8.dp)) {
                    content()
                    if (tab.emptyNote != null) Text(stringResource(tab.emptyNote), Modifier.padding(vertical = 16.dp), LocalContentColor.current, style = theme.type.body)
                }
            }
        }
    }
    // Ohne Federn am Rand: Meist passt alles, dann soll sich nichts bewegen.
    Layout(listOf(motif, rest), Modifier.fillMaxSize().verticalScroll(rememberScrollState(), overscrollEffect = null)) { (motifs, rests), constraints ->
        val below = rests.single().measure(constraints.copy(minHeight = 0))
        // Beim Scrollen ist die Höhe des Bildschirms die kleinste erlaubte.
        val above = motifs.single().measure(Constraints.fixed(constraints.maxWidth, maxOf(SmallestMotif.roundToPx(), constraints.minHeight - below.height)))
        layout(constraints.maxWidth, above.height + below.height) {
            above.place(0, 0)
            below.place(0, above.height)
        }
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onClick, modifier.statusBarsPadding().padding(top = 8.dp, end = PageMargin))
}

private val MarkerSize = 8.dp

/** Die Marke des gewählten Tabs gleitet nach [place]. Ohne Ziel blendet sie dort aus, wo sie zuletzt war. */
@Composable
private fun Modifier.slidingMarker(place: Offset?): Modifier {
    val theme = AppTheme.current
    val position = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val visibility = remember { Animatable(0f) }
    LaunchedEffect(place) {
        if (place == null) {
            visibility.animateTo(0f, Motion.quick())
        } else {
            if (visibility.value == 0f) position.snapTo(place)
            launch { visibility.animateTo(1f, Motion.quick()) }
            position.animateTo(place, spring(dampingRatio = .8f, stiffness = Spring.StiffnessMediumLow))
        }
    }
    return drawBehind {
        val outline = theme.shapes.marker.createOutline(Size(MarkerSize.toPx(), MarkerSize.toPx()), layoutDirection, this)
        translate(position.value.x, position.value.y) { drawOutline(outline, theme.colors.accent, alpha = visibility.value) }
    }
}

@Composable
private fun TabBar(currentRoute: String?, onSelect: (Tab) -> Unit) {
    val theme = AppTheme.current
    val haptics = LocalHapticFeedback.current
    var bar by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val markerPlaces = remember { mutableStateMapOf<Tab, Offset>() }
    Row(
        Modifier
            .fillMaxWidth()
            .background(theme.colors.panel)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .onPlaced { bar = it }
            .slidingMarker(markerPlaces[Tab.entries.find { it.route == currentRoute }])
            .selectableGroup(),
    ) {
        Tab.entries.forEach { tab ->
            val selected = tab.route == currentRoute
            Row(
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected, role = Role.Tab) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(tab)
                    }
                    .testTag("tab_${tab.route}")
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Der Platz bleibt immer frei, sonst springt der Name beim Auswählen.
                Box(Modifier.size(MarkerSize).onPlaced { marker -> bar?.let { markerPlaces[tab] = it.localPositionOf(marker) } })
                BasicText(
                    text = stringResource(tab.label),
                    style = theme.type.label.copy(color = theme.colors.onPanel),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = theme.type.label.fontSize),
                )
            }
        }
    }
}
