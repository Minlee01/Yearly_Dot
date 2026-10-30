package com.example.yearlydot.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.yearlydot.R
import com.example.yearlydot.ui.calendar.CalendarScreen
import com.example.yearlydot.ui.detail.DayDetailScreen
import com.example.yearlydot.ui.detail.DayDetailViewModel.Companion.ARG_ALLOW_FUTURE
import com.example.yearlydot.ui.detail.DayDetailViewModel.Companion.ARG_DATE
import com.example.yearlydot.ui.home.HomeScreen
import com.example.yearlydot.ui.settings.SettingsScreen
import com.example.yearlydot.ui.special.SpecialDayScreen
import java.time.LocalDate

private enum class Tab(val route: String, @param:StringRes val label: Int, val icon: ImageVector) {
    Home("home", R.string.tab_home, Icons.Default.Home),
    Calendar("calendar", R.string.tab_calendar, Icons.Default.DateRange),
    Special("special", R.string.tab_special, Icons.Default.Star),
    Settings("settings", R.string.tab_settings, Icons.Default.Settings)
}

private const val DAY_ROUTE = "day/{$ARG_DATE}?$ARG_ALLOW_FUTURE={$ARG_ALLOW_FUTURE}"

// allowFuture: 달력에서 진입한 경우에만 미래 날짜 메모를 허용한다(FR-19)
fun dayRoute(date: LocalDate, allowFuture: Boolean = false) = "day/$date?$ARG_ALLOW_FUTURE=$allowFuture"

/** @param openDate 시작하자마자 열 상세 날짜(위젯 탭) */
@Composable
fun AppNavHost(
    openDate: LocalDate? = null,
    navController: NavHostController = rememberNavController()
) {
    LaunchedEffect(openDate) {
        if (openDate != null) navController.navigate(dayRoute(openDate))
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentTab = Tab.entries.firstOrNull { currentDestination.isOn(it) }

    Scaffold(
        bottomBar = {
            // 상세 화면에서는 하단 탭을 숨긴다
            if (currentTab != null) {
                NavigationBar {
                    Tab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == currentTab,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.label)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Home.route,
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(Tab.Home.route) {
                HomeScreen(onDayClick = { navController.navigate(dayRoute(it)) })
            }
            composable(Tab.Calendar.route) {
                // 달력의 "기록하러 가기"로 들어온 경우에만 미래 날짜 메모를 허용한다(FR-17, FR-19)
                CalendarScreen(onAddRecord = { navController.navigate(dayRoute(it, allowFuture = true)) })
            }
            composable(Tab.Special.route) { SpecialDayScreen() }
            composable(Tab.Settings.route) { SettingsScreen() }
            composable(
                route = DAY_ROUTE,
                arguments = listOf(
                    navArgument(ARG_DATE) { type = NavType.StringType },
                    navArgument(ARG_ALLOW_FUTURE) {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { entry ->
                DayDetailScreen(
                    onBack = {
                        // 뒤로가기를 연타해도 한 번만 pop 되게 한다
                        if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                            navController.popBackStack()
                        }
                    }
                )
            }
        }
    }
}

private fun NavDestination?.isOn(tab: Tab) = this?.hierarchy?.any { it.route == tab.route } == true
