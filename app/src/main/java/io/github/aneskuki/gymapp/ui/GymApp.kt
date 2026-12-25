package io.github.aneskuki.gymapp.ui

import android.net.Uri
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.data.Gym
import io.github.aneskuki.gymapp.data.GymDevice
import io.github.aneskuki.gymapp.data.GymWithDevices
import io.github.aneskuki.gymapp.domain.exercise.Exercise
import io.github.aneskuki.gymapp.domain.gym.Device
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.plan.newId
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.exchange.ClaudeExportScreen
import io.github.aneskuki.gymapp.exercises.ExerciseListScreen
import io.github.aneskuki.gymapp.exercises.ExerciseScreen
import io.github.aneskuki.gymapp.exercises.ExercisesViewModel
import io.github.aneskuki.gymapp.exercises.OwnExerciseScreen
import io.github.aneskuki.gymapp.exercises.isGerman
import io.github.aneskuki.gymapp.gyms.DeviceScreen
import io.github.aneskuki.gymapp.gyms.GymListScreen
import io.github.aneskuki.gymapp.gyms.GymScreen
import io.github.aneskuki.gymapp.gyms.GymsViewModel
import io.github.aneskuki.gymapp.health.HealthScreen
import io.github.aneskuki.gymapp.onboarding.OnboardingScreen
import io.github.aneskuki.gymapp.onboarding.ProfileEditScreen
import io.github.aneskuki.gymapp.onboarding.ProfileViewModel
import io.github.aneskuki.gymapp.onboarding.TargetsScreen
import io.github.aneskuki.gymapp.plans.GoalScreen
import io.github.aneskuki.gymapp.plans.PlanEditScreen
import io.github.aneskuki.gymapp.plans.PlanListScreen
import io.github.aneskuki.gymapp.plans.PlansViewModel
import io.github.aneskuki.gymapp.plans.WorkoutEditScreen
import io.github.aneskuki.gymapp.settings.ProfileScreen
import io.github.aneskuki.gymapp.settings.SettingsScreen
import io.github.aneskuki.gymapp.ui.theme.AppTheme
import io.github.aneskuki.gymapp.ui.theme.Photo
import java.util.UUID
import kotlin.math.sign
import kotlinx.coroutines.launch

private enum class Tab(val route: String, @param:StringRes val label: Int, @param:StringRes val emptyNote: Int?, val photo: Photo) {
    TODAY("today", R.string.tab_today, R.string.empty_today, Photo.TODAY),
    TRAINING("training", R.string.tab_training, null, Photo.TRAINING),
    FOOD("food", R.string.tab_food, R.string.empty_food, Photo.FOOD),
    PROGRESS("progress", R.string.tab_progress, R.string.empty_progress, Photo.PROGRESS),
}

private const val SETTINGS_ROUTE = "settings"
private const val PROFILE_ROUTE = "profile"
private const val PROFILE_EDIT_ROUTE = "profile_edit/{step}"
private const val TARGETS_ROUTE = "targets"
private const val HEALTH_ROUTE = "health"
private const val CLAUDE_EXPORT_ROUTE = "claude_export"
private const val EXERCISES_ROUTE = "exercises"
private const val EXERCISE_ROUTE = "exercise/{id}"
private const val OWN_EXERCISE_ROUTE = "own_exercise?id={id}&name={name}"
private const val GYMS_ROUTE = "gyms"
private const val GYM_ROUTE = "gym/{id}"
private const val DEVICE_ROUTE = "gym/{id}/device/{device}"
private const val PLANS_ROUTE = "plans"
private const val PLAN_ROUTE = "plan/{id}"

/** Ohne [plan] ist es ein einzelnes Workout. */
private const val WORKOUT_ROUTE = "workout/{id}?plan={plan}"
private const val GOAL_ROUTE = "workout/{id}/exercise/{exercise}?plan={plan}"

/** Mit [replace] tauscht die nächste angetippte Übung diese aus, sonst lassen sich mehrere auf einmal wählen. */
private const val PICK_ROUTE = "workout/{id}/pick?plan={plan}&replace={replace}"

/** Hier stehen unten Knöpfe und manchmal die Tastatur, deshalb fehlen die Tabs. */
private val RoutesWithoutTabs = setOf(
    PROFILE_EDIT_ROUTE, EXERCISES_ROUTE, EXERCISE_ROUTE, OWN_EXERCISE_ROUTE, GYMS_ROUTE, GYM_ROUTE, DEVICE_ROUTE,
    PLANS_ROUTE, PLAN_ROUTE, WORKOUT_ROUTE, GOAL_ROUTE, PICK_ROUTE,
)

private val WorkoutArguments = listOf("plan", "replace").map { navArgument(it) { nullable = true } }

/** Zeigt das Onboarding, bis es fertig ist, danach die App. */
@Composable
fun GymApp() {
    val application = LocalContext.current.applicationContext as GymApplication
    val viewModel = viewModel { ProfileViewModel(application.database.profileDao()) }
    val saved = viewModel.state.collectAsState().value
    val stage = when {
        saved == null -> Stage.LOADING
        saved.openStep != null -> Stage.ONBOARDING
        else -> Stage.MAIN
    }
    AnimatedContent(stage, Modifier.fillMaxSize().then(AppTheme.current.pageBackground), transitionSpec = { crossfade() }) { shown ->
        when {
            saved == null || shown == Stage.LOADING -> Unit
            // Beim Ausblenden ist kein Schritt mehr offen, dann bleibt der letzte stehen.
            shown == Stage.ONBOARDING -> OnboardingScreen(saved.openStep ?: OnboardingStep.entries.last(), saved.profile, viewModel::change, viewModel::open)
            else -> MainPages(saved.profile, viewModel::change)
        }
    }
}

private enum class Stage { LOADING, ONBOARDING, MAIN }

/** Tabs liegen nebeneinander: Die neue Seite kommt aus der Richtung, in der ihr Tab liegt. `null`, wenn eine der Seiten kein Tab ist. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection(): Int? {
    fun position(entry: NavBackStackEntry) = Tab.entries.indexOfFirst { it.route == entry.destination.route }
    val from = position(initialState)
    val to = position(targetState)
    return if (from < 0 || to < 0) null else (to - from).sign
}

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(forward: Boolean) = tabDirection()?.let { direction ->
    slideInHorizontally(Motion.page()) { it * direction / 8 } + fadeIn(Motion.quick())
} ?: pageEnter(forward)

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(forward: Boolean) = tabDirection()?.let { direction ->
    slideOutHorizontally(Motion.page()) { -it * direction / 8 } + fadeOut(Motion.quick())
} ?: pageExit(forward)

@Composable
private fun MainPages(profile: Profile, onProfileChange: (Profile) -> Unit) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route

    val application = LocalContext.current.applicationContext as GymApplication
    val isGerman = isGerman()
    val exercises = viewModel(key = "exercises $isGerman") { ExercisesViewModel(application.exercises, isGerman) }
    val gyms = viewModel { GymsViewModel(application.database.gymDao()) }
    val plans = viewModel { PlansViewModel(application.plans) }

    // Eine Seite, die gerade wegschiebt, nimmt noch Tipper an. Blättern darf nur die aktuelle, sonst geht ein Doppeltipp zwei Seiten weit.
    fun NavBackStackEntry.isCurrent() = id == navController.currentBackStackEntry?.id
    fun NavBackStackEntry.open(route: String) {
        if (isCurrent()) navController.navigate(route) { launchSingleTop = true }
    }
    fun NavBackStackEntry.goBack() {
        if (isCurrent()) navController.popBackStack()
    }

    Column(Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Tab.TODAY.route,
            modifier = Modifier.weight(1f),
            enterTransition = { enter(forward = true) },
            exitTransition = { exit(forward = true) },
            popEnterTransition = { enter(forward = false) },
            popExitTransition = { exit(forward = false) },
        ) {
            Tab.entries.forEach { tab ->
                composable(tab.route) { entry ->
                    val openSettings = { entry.open(SETTINGS_ROUTE) }
                    TabScreen(tab, openSettings) {
                        if (tab == Tab.TRAINING) {
                            val allPlans = plans.plans.collectAsState().value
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
            composable(SETTINGS_ROUTE) { entry ->
                SettingsScreen(
                    onBack = { entry.goBack() },
                    onOpenProfile = { entry.open(PROFILE_ROUTE) },
                    onOpenGyms = { entry.open(GYMS_ROUTE) },
                    onOpenHealth = { entry.open(HEALTH_ROUTE) },
                    onOpenClaudeExport = { entry.open(CLAUDE_EXPORT_ROUTE) },
                )
            }
            composable(PROFILE_ROUTE) { entry ->
                ProfileScreen(
                    profile = profile,
                    onBack = { entry.goBack() },
                    onEdit = { step -> entry.open(PROFILE_EDIT_ROUTE.replace("{step}", step.name)) },
                    onOpenTargets = { entry.open(TARGETS_ROUTE) },
                )
            }
            composable(TARGETS_ROUTE) { entry -> TargetsScreen(profile, onBack = { entry.goBack() }) }
            composable(PROFILE_EDIT_ROUTE) { entry ->
                ProfileEditScreen(
                    step = OnboardingStep.valueOf(checkNotNull(entry.arguments?.getString("step"))),
                    profile = profile,
                    onSave = onProfileChange,
                    onBack = { entry.goBack() },
                )
            }
            composable(HEALTH_ROUTE) { entry -> HealthScreen(onBack = { entry.goBack() }) }
            composable(CLAUDE_EXPORT_ROUTE) { entry -> ClaudeExportScreen(onBack = { entry.goBack() }) }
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
                exercises.catalog.collectAsState().value?.get(id)?.let { ExerciseScreen(it, onBack = { entry.goBack() }) }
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
                    onCreatePlan = { entry.open(PLAN_ROUTE.replace("{id}", newId())) },
                    onOpenWorkout = { entry.open(workoutRoute(WORKOUT_ROUTE, it.id)) },
                    onCreateWorkout = { entry.open(workoutRoute(WORKOUT_ROUTE, newId())) },
                )
            }
            composable(PLAN_ROUTE) { entry ->
                val id = checkNotNull(entry.arguments?.getString("id"))
                val all = plans.plans.collectAsState().value ?: return@composable
                val saved = rememberLast(all.find { it.id == id })
                val plan = saved ?: newPlan(id, all)
                PlanEditScreen(
                    plan = plan,
                    isNew = saved == null,
                    catalog = exercises.catalog.collectAsState().value,
                    onChange = { plans.change(plan, it) },
                    onOpenDay = { day -> entry.open(workoutRoute(WORKOUT_ROUTE, day.id, plan.id)) },
                    onAddDay = { entry.open(workoutRoute(WORKOUT_ROUTE, newId(), plan.id)) },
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
                var chosen by rememberSaveable { mutableStateOf(emptyList<String>()) }
                fun change(change: (List<PlannedExercise>) -> List<PlannedExercise>) {
                    plans.change(place.workout, place.plan) { it.copy(exercises = change(it.exercises)) }
                    entry.goBack()
                }
                ExerciseListScreen(
                    catalog = exercises.catalog.collectAsState().value,
                    onBack = { entry.goBack() },
                    onOpen = { exercise ->
                        if (replace == null) {
                            chosen = if (exercise.id in chosen) chosen - exercise.id else chosen + exercise.id
                        } else {
                            change { all -> all.map { if (it.id == replace) it.copy(exerciseId = exercise.id) else it } }
                        }
                    },
                    onCreate = { name -> entry.open(OWN_EXERCISE_ROUTE.replace("id={id}&", "").replace("{name}", Uri.encode(name))) },
                    title = stringResource(if (replace == null) R.string.exercises else R.string.exercise_swap),
                    chosen = chosen.takeIf { replace == null },
                ) {
                    AnimatedVisibility(chosen.isNotEmpty(), enter = expandVertically(Motion.quick()) + fadeIn(Motion.quick()), exit = shrinkVertically(Motion.quick()) + fadeOut(Motion.quick())) {
                        MainButton(pluralStringResource(R.plurals.exercises_add, chosen.size, chosen.size)) {
                            val added = chosen.map { PlannedExercise(newId(), it) }
                            if (entry.isCurrent()) change { it + added }
                        }
                    }
                }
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
            TabBar(
                currentRoute = currentRoute,
                onSelect = { tab ->
                    // Erst wenn die Leiste steht, sonst schiebt sie sich beim Speichern unter den tippenden Finger.
                    if (!transition.isRunning) {
                        navController.navigate(tab.route) {
                            popUpTo(Tab.TODAY.route)
                            launchSingleTop = true
                        }
                    }
                },
            )
        }
    }
}

/** Der letzte Wert, der da war. So bleibt Gelöschtes stehen, bis die Seite weg ist. */
@Composable
private fun <T : Any> rememberLast(value: T?): T? {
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
    val plan = entry.arguments?.getString("plan")?.let { planId -> all.find { it.id == planId } ?: newPlan(planId, all) }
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

/** Das erste Studio ist gleich der Standard. */
@Composable
private fun newGym(id: String, others: Int) =
    Gym(id, if (others == 0) stringResource(R.string.gym_first) else stringResource(R.string.gym_next, others + 1), isDefault = others == 0)

/** Oben das Bild mit dem Namen des Tabs, darunter die dunkle Tafel. */
@Composable
private fun TabScreen(tab: Tab, onOpenSettings: () -> Unit, content: @Composable () -> Unit) {
    val theme = AppTheme.current
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            theme.Motif(tab.photo, stringResource(tab.label), Modifier.fillMaxSize())
            SettingsButton(onOpenSettings, Modifier.align(Alignment.TopEnd))
        }
        CompositionLocalProvider(LocalContentColor provides theme.colors.onPanel) {
            Column(Modifier.fillMaxWidth().background(theme.colors.panel).padding(horizontal = PageMargin, vertical = 8.dp)) {
                content()
                if (tab.emptyNote != null) Text(stringResource(tab.emptyNote), Modifier.padding(vertical = 16.dp), LocalContentColor.current, style = theme.type.body)
            }
        }
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconAction(R.drawable.ic_settings, stringResource(R.string.settings), onClick, modifier.statusBarsPadding().padding(8.dp).lightBehind())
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
