package com.checkin.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.checkin.app.data.prefs.LanguageCode
import com.checkin.app.domain.theme.ThemePalettes
import com.checkin.app.ui.component.BottomNavBar
import com.checkin.app.ui.screen.HomeScreen
import com.checkin.app.ui.screen.SettingsScreen
import com.checkin.app.ui.screen.StatisticsScreen
import com.checkin.app.ui.screen.TemplateEditorScreen
import com.checkin.app.ui.screen.TemplateScreen
import com.checkin.app.ui.theme.CheckInAppTheme
import com.checkin.app.viewmodel.SettingsState
import com.checkin.app.viewmodel.settingsState
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/** 应用语言偏好到 Context（非 system 时覆盖 Locale）。 */
internal fun Context.applyLanguage(code: String): Context {
    val locale = LanguageCode.toLocale(code) ?: return this
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}

/**
 * 主Activity
 * 应用的入口点
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        // 应用用户语言偏好（Application 的注入早于 Activity attachBaseContext）
        val languageCode = (newBase.applicationContext as? CheckInApp)?.let { app ->
            runBlocking { app.languageRepository.languageCode.first() }
        } ?: LanguageCode.SYSTEM
        super.attachBaseContext(newBase.applyLanguage(languageCode))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 启用边到边显示
        enableEdgeToEdge()

        // 设置状态栏样式
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false

        setContent {
            // 语言切换时重建 Activity 应用新 locale
            val languageCode by (application as CheckInApp).languageRepository.languageCode
                .collectAsState(initial = LanguageCode.SYSTEM)
            var lastLanguage by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(languageCode) {
                if (lastLanguage != null && languageCode != lastLanguage) {
                    recreate()
                }
                lastLanguage = languageCode
            }

            // 监听深色模式与主题色设置
            val settingsState = settingsState()
            val isDarkMode = settingsState.isDarkMode
            val accent = ThemePalettes.byId(settingsState.themeId) ?: ThemePalettes.DEFAULT

            CheckInAppTheme(darkTheme = isDarkMode, accent = accent) {
                val navController = rememberNavController()
                var currentRoute by remember { mutableStateOf("home") }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        BottomNavBar(
                            currentRoute = currentRoute,
                            onNavigate = { route ->
                                currentRoute = route
                                navController.navigate(route) {
                                    popUpTo(navController.graph.startDestinationId) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("home") { HomeScreen() }
                        composable("stats") { StatisticsScreen() }
                        composable("templates") {
                            TemplateScreen(
                                onCreateNew = {
                                    currentRoute = "template_editor"
                                    navController.navigate("template_editor")
                                },
                                onEditTemplate = { templateId ->
                                    currentRoute = "template_editor/$templateId"
                                    navController.navigate("template_editor/$templateId")
                                }
                            )
                        }
                        composable("settings") { SettingsScreen() }
                        // 模板编辑器 - 新建
                        composable("template_editor") {
                            TemplateEditorScreen(
                                templateId = null,
                                onNavigateBack = {
                                    currentRoute = "templates"
                                    navController.popBackStack()
                                }
                            )
                        }
                        // 模板编辑器 - 编辑现有
                        composable(
                            "template_editor/{templateId}",
                            arguments = listOf(navArgument("templateId") { type = NavType.LongType })
                        ) { backStackEntry ->
                            val templateId = backStackEntry.arguments?.getLong("templateId")
                            TemplateEditorScreen(
                                templateId = templateId,
                                onNavigateBack = {
                                    currentRoute = "templates"
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
