package com.ironlog.notebook

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ironlog.notebook.ui.screens.*
import com.ironlog.notebook.ui.theme.*

enum class NavTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Outlined.EditNote),
    FOOD("Food", Icons.Outlined.Restaurant),
    HISTORY("History", Icons.Outlined.CalendarMonth),
    PROGRESS("Stats", Icons.Outlined.ShowChart),
    SPLIT("Split", Icons.Outlined.ViewWeek),
    PROFILE("Profile", Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            IronLogTheme {
                val vm: MainViewModel = viewModel()
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                var currentTab by remember { mutableStateOf(NavTab.TODAY) }

                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            val hasStepPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACTIVITY_RECOGNITION
                                ) == PackageManager.PERMISSION_GRANTED
                            if (hasStepPerm) {
                                vm.startStepTracking()
                            }
                        } else if (event == Lifecycle.Event.ON_PAUSE) {
                            vm.stopStepTracking()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        vm.stopStepTracking()
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize().background(BgBlack),
                    containerColor = BgBlack,
                    bottomBar = {
                        NavigationBar(
                            containerColor = SurfaceDark,
                            tonalElevation = 0.dp
                        ) {
                            NavTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(20.dp)) },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AccentPrimary,
                                        selectedTextColor = AccentPrimary,
                                        indicatorColor = AccentPrimary.copy(alpha = 0.14f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        when (currentTab) {
                            NavTab.TODAY -> TodayScreen(
                                vm = vm,
                                onOpenProfile = { currentTab = NavTab.PROFILE },
                                onOpenFoodTab = { currentTab = NavTab.FOOD }
                            )
                            NavTab.FOOD -> FoodScreen(
                                vm = vm,
                                onOpenLogCardio = { currentTab = NavTab.TODAY }
                            )
                            NavTab.HISTORY -> HistoryScreen(
                                vm = vm,
                                onOpenDateInEditor = { dateIso ->
                                    vm.selectDate(dateIso)
                                    currentTab = NavTab.TODAY
                                }
                            )
                            NavTab.PROGRESS -> ProgressScreen(vm)
                            NavTab.SPLIT -> SplitScreen(vm)
                            NavTab.PROFILE -> ProfileScreen(vm)
                        }
                    }
                }
            }
        }
    }
}
