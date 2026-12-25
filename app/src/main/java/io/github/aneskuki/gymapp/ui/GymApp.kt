package io.github.aneskuki.gymapp.ui

import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.aneskuki.gymapp.GymApplication
import io.github.aneskuki.gymapp.R
import io.github.aneskuki.gymapp.domain.profile.OnboardingStep
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.exchange.ClaudeExportScreen
import io.github.aneskuki.gymapp.health.HealthScreen
import io.github.aneskuki.gymapp.onboarding.OnboardingScreen
import io.github.aneskuki.gymapp.onboarding.ProfileEditScreen
import io.github.aneskuki.gymapp.onboarding.ProfileViewModel
import io.github.aneskuki.gymapp.onboarding.TargetsScreen
import io.github.aneskuki.gymapp.settings.ProfileScreen
import io.github.aneskuki.gymapp.settings.SettingsScreen
import io.github.aneskuki.gymapp.ui.theme.AppTheme

private enum class Tab(val route: String, @param:StringRes val label: Int, @param:StringRes val emptyNote: Int) {
    TODAY("today", R.string.tab_today, R.string.empty_today),
    TRAINING("training", R.string.tab_training, R.string.empty_training),
    FOOD("food", R.string.tab_food, R.string.empty_food),
    PROGRESS("progress", R.string.tab_progress, R.string.empty_progress),
}

private const val SETTINGS_ROUTE = "settings"
private const val PROFILE_ROUTE = "profile"
private const val PROFILE_EDIT_ROUTE = "profile_edit/{step}"
private const val TARGETS_ROUTE = "targets"
private const val HEALTH_ROUTE = "health"
private const val CLAUDE_EXPORT_ROUTE = "claude_export"

/** Zeigt das Onboarding, bis es fertig ist, danach die App. */
@Composable
fun GymApp() {
    val application = LocalContext.current.applicationContext as GymApplication
    val viewModel = viewModel { ProfileViewModel(application.database.profileDao()) }
    val saved = viewModel.state.collectAsState().value
    val openStep = saved?.openStep
    when {
        saved == null -> Box(Modifier.fillMaxSize().then(AppTheme.current.pageBackground))
        openStep != null -> OnboardingScreen(openStep, saved.profile, viewModel::change, viewModel::open)
        else -> MainPages(saved.profile, viewModel::change)
    }
}

@Composable
private fun MainPages(profile: Profile, onProfileChange: (Profile) -> Unit) {
    val navController = rememberNavController()
    val currentRoute = navController.currentBackStackEntryAsState().value?.destination?.route
    val openSettings = { navController.navigate(SETTINGS_ROUTE) { launchSingleTop = true } }

    Column(Modifier.fillMaxSize().background(AppTheme.current.colors.background)) {
        NavHost(
            navController = navController,
            startDestination = Tab.TODAY.route,
            modifier = Modifier.weight(1f),
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            Tab.entries.forEach { tab ->
                composable(tab.route) {
                    if (tab == Tab.TODAY) TodayScreen(openSettings) else EmptyTabScreen(tab, openSettings)
                }
            }
            composable(SETTINGS_ROUTE) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenProfile = { navController.navigate(PROFILE_ROUTE) },
                    onOpenHealth = { navController.navigate(HEALTH_ROUTE) },
                    onOpenClaudeExport = { navController.navigate(CLAUDE_EXPORT_ROUTE) },
                )
            }
            composable(PROFILE_ROUTE) {
                ProfileScreen(
                    profile = profile,
                    onBack = { navController.popBackStack() },
                    onEdit = { step -> navController.navigate(PROFILE_EDIT_ROUTE.replace("{step}", step.name)) { launchSingleTop = true } },
                    onOpenTargets = { navController.navigate(TARGETS_ROUTE) { launchSingleTop = true } },
                )
            }
            composable(TARGETS_ROUTE) { TargetsScreen(profile, onBack = { navController.popBackStack() }) }
            composable(PROFILE_EDIT_ROUTE) { entry ->
                ProfileEditScreen(
                    step = OnboardingStep.valueOf(checkNotNull(entry.arguments?.getString("step"))),
                    profile = profile,
                    onSave = onProfileChange,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(HEALTH_ROUTE) { HealthScreen(onBack = { navController.popBackStack() }) }
            composable(CLAUDE_EXPORT_ROUTE) { ClaudeExportScreen(onBack = { navController.popBackStack() }) }
        }
        // Beim Ändern stehen unten der Knopf und die Tastatur.
        if (currentRoute != PROFILE_EDIT_ROUTE) {
            TabBar(
                currentRoute = currentRoute,
                onSelect = { tab ->
                    navController.navigate(tab.route) {
                        popUpTo(Tab.TODAY.route)
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}

@Composable
private fun TodayScreen(onOpenSettings: () -> Unit) {
    val theme = AppTheme.current
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            theme.Motif(stringResource(R.string.tab_today), Modifier.fillMaxSize())
            SettingsButton(onOpenSettings, Modifier.align(Alignment.TopEnd))
        }
        Text(
            text = stringResource(R.string.empty_today),
            style = theme.type.body,
            color = theme.colors.onPanel,
            modifier = Modifier.fillMaxWidth().background(theme.colors.panel).padding(horizontal = 32.dp, vertical = 24.dp),
        )
    }
}

@Composable
private fun EmptyTabScreen(tab: Tab, onOpenSettings: () -> Unit) {
    val theme = AppTheme.current
    Box(Modifier.fillMaxSize().then(theme.pageBackground)) {
        SettingsButton(onOpenSettings, Modifier.align(Alignment.TopEnd))
        Column(Modifier.statusBarsPadding().padding(start = 32.dp, end = 32.dp, top = 56.dp)) {
            Text(
                text = stringResource(tab.label),
                style = theme.type.title,
                color = theme.colors.onBackground,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(tab.emptyNote),
                style = theme.type.body,
                color = theme.colors.onBackground,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick, modifier.statusBarsPadding().padding(8.dp)) {
        Icon(
            painter = painterResource(R.drawable.ic_settings),
            contentDescription = stringResource(R.string.settings),
            tint = AppTheme.current.colors.onBackground,
        )
    }
}

@Composable
private fun TabBar(currentRoute: String?, onSelect: (Tab) -> Unit) {
    val theme = AppTheme.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(theme.colors.panel)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .selectableGroup(),
    ) {
        Tab.entries.forEach { tab ->
            val selected = tab.route == currentRoute
            Row(
                modifier = Modifier
                    .weight(1f)
                    .selectable(selected, role = Role.Tab) { onSelect(tab) }
                    .testTag("tab_${tab.route}")
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Der Platz bleibt immer frei, sonst springt der Name beim Auswählen.
                val markerColor = if (selected) theme.colors.accent else Color.Transparent
                Box(Modifier.size(8.dp).background(markerColor, theme.shapes.marker))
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
