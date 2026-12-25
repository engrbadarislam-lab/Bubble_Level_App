package com.lw.bubble.level.ui.nav

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lw.bubble.level.AppContainer
import com.lw.bubble.level.R
import com.lw.bubble.level.ads.AdManager
import com.lw.bubble.level.ads.AppOpenAdManager
import com.lw.bubble.level.ads.rememberAdGate
import com.lw.bubble.level.billing.PremiumManager
import com.lw.bubble.level.data.PremiumFeature
import com.lw.bubble.level.ui.common.InAppReview
import com.lw.bubble.level.ui.common.findActivity
import com.lw.bubble.level.ui.laser.LaserScreen
import com.lw.bubble.level.ui.level.LevelScreen
import com.lw.bubble.level.ui.level.LevelViewModel
import com.lw.bubble.level.ui.menu.AppearanceScreen
import com.lw.bubble.level.ui.menu.LanguageScreen
import com.lw.bubble.level.ui.menu.MenuScreen
import com.lw.bubble.level.ui.menu.MenuViewModel
import com.lw.bubble.level.ui.menu.PaywallScreen
import com.lw.bubble.level.ui.onboarding.OnboardingScreen
import com.lw.bubble.level.ui.onboarding.OnboardingStore
import com.lw.bubble.level.ui.records.NoteEditorScreen
import com.lw.bubble.level.ui.records.NoteEditorViewModel
import com.lw.bubble.level.ui.records.RecordsScreen
import com.lw.bubble.level.ui.records.RecordsViewModel
import com.lw.bubble.level.ui.ruler.RulerCalibrationScreen
import com.lw.bubble.level.ui.ruler.RulerScreen
import com.lw.bubble.level.ui.ruler.RulerViewModel
import com.lw.bubble.level.ui.splash.SplashScreen

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LEVEL = "level"
    const val MENU = "menu"
    const val APPEARANCE = "appearance"
    const val LANGUAGE = "language"
    const val RULER = "ruler"
    const val RULER_CALIBRATION = "ruler_calibration"
    const val LASER = "laser"
    const val PAYWALL = "paywall"
    const val RECORDS = "records"
    const val NOTE_EDITOR = "note_editor/{noteId}"
}

@Composable
fun AppNav(container: AppContainer) {
    val nav = rememberNavController()
    val context = LocalContext.current

    val levelVm: LevelViewModel = viewModel(factory = LevelViewModel.Factory(container))
    val menuVm: MenuViewModel = viewModel(factory = MenuViewModel.Factory(container))
    val rulerVm: RulerViewModel = viewModel(factory = RulerViewModel.Factory(container))
    val recordsVm: RecordsViewModel = viewModel(factory = RecordsViewModel.Factory(container))

    val access by menuVm.access.collectAsStateWithLifecycle()
    val isPremium by PremiumManager.isPremiumFlow.collectAsStateWithLifecycle()
    val adsEnabled = !isPremium && AdManager.canShowAds

    val adGate = rememberAdGate()

    val adNotReady = stringResource(R.string.ad_not_ready)
    val unlocked24h = stringResource(R.string.unlocked_24h)

    NavHost(navController = nav, startDestination = Routes.SPLASH) {

        composable(Routes.SPLASH) {
            SplashScreen(
                onFinished = {
                    AppOpenAdManager.appOpenAllowedHere = true
                    // First install → onboarding; afterwards → straight to the level.
                    val next = if (OnboardingStore.isDone(context)) Routes.LEVEL else Routes.ONBOARDING
                    nav.navigate(next) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    nav.navigate(Routes.LEVEL) {
                        // Onboarding must not be reachable via Back.
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.LEVEL) {
            // Google in-app review: asked on Home after a short pause (once per run).
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(2_000)
                context.findActivity()?.let { InAppReview.maybeAsk(it) }
            }
            LevelScreen(
                vm = levelVm,
                adsEnabled = adsEnabled,
                laserLocked = !access.isUnlocked(PremiumFeature.LASER_LEVEL),
                onOpenRuler = {
                    adGate.showInterstitial("ads_ruler_inter") { nav.navigate(Routes.RULER) }
                },
                onOpenLaser = {
                    if (access.isUnlocked(PremiumFeature.LASER_LEVEL)) {
                        nav.navigate(Routes.LASER)
                    } else {
                        var earned = false
                        adGate.showRewarded(
                            "ads_laser_rewarded",
                            onEarned = {
                                earned = true
                                menuVm.grantTimedUnlock(PremiumFeature.LASER_LEVEL)
                                Toast.makeText(context, unlocked24h, Toast.LENGTH_SHORT).show()
                                nav.navigate(Routes.LASER)
                            },
                            onDone = {
                                if (!earned) Toast.makeText(context, adNotReady, Toast.LENGTH_SHORT).show()
                            },
                        )
                    }
                },
                onOpenRecords = {
                    adGate.showInterstitial("ads_records_inter") { nav.navigate(Routes.RECORDS) }
                },
                onOpenMenu = { nav.navigate(Routes.MENU) },
                onOpenPremium = { nav.navigate(Routes.PAYWALL) },
            )
        }

        composable(Routes.MENU) {
            MenuScreen(
                vm = menuVm,
                adsEnabled = adsEnabled,
                onBack = { nav.popBackStack() },
                onOpenAppearance = { nav.navigate(Routes.APPEARANCE) },
                onOpenLanguage = { nav.navigate(Routes.LANGUAGE) },
                onRemoveAds = { nav.navigate(Routes.PAYWALL) },
                onLockedFeature = { feature ->
                    var earned = false
                    adGate.showRewarded(
                        "ads_menu_rewarded",
                        onEarned = {
                            earned = true
                            menuVm.grantTimedUnlock(feature)
                            Toast.makeText(context, unlocked24h, Toast.LENGTH_SHORT).show()
                        },
                        onDone = {
                            if (!earned) Toast.makeText(context, adNotReady, Toast.LENGTH_SHORT).show()
                        },
                    )
                },
                onDebugResetEntitlements = { menuVm.clearEntitlements() },
            )
        }

        composable(Routes.APPEARANCE) {
            AppearanceScreen(
                vm = menuVm,
                onBack = { nav.popBackStack() },
                onShowPaywall = { feature ->
                    var earned = false
                    adGate.showRewarded(
                        "ads_appearance_rewarded",
                        onEarned = {
                            earned = true
                            menuVm.grantTimedUnlock(feature)
                            Toast.makeText(context, unlocked24h, Toast.LENGTH_SHORT).show()
                        },
                        onDone = {
                            if (!earned) Toast.makeText(context, adNotReady, Toast.LENGTH_SHORT).show()
                        },
                    )
                },
            )
        }

        composable(Routes.LANGUAGE) {
            LanguageScreen(onBack = { nav.popBackStack() })
        }

        composable(Routes.RULER) {
            RulerScreen(
                vm = rulerVm,
                onBack = { nav.popBackStack() },
                onCalibrate = { nav.navigate(Routes.RULER_CALIBRATION) },
            )
        }

        composable(Routes.RULER_CALIBRATION) {
            RulerCalibrationScreen(vm = rulerVm, onDone = { nav.popBackStack() })
        }

        composable(Routes.LASER) {
            LaserScreen(levelVm = levelVm, onBack = { nav.popBackStack() })
        }

        composable(Routes.PAYWALL) {
            PaywallScreen(
                billing = container.billing,
                onClose = { nav.popBackStack() },
            )
        }

        composable(Routes.RECORDS) {
            RecordsScreen(
                vm = recordsVm,
                adsEnabled = adsEnabled,
                onBack = { nav.popBackStack() },
                onOpenNote = { id -> nav.navigate("note_editor/$id") },
            )
        }

        composable(
            route = Routes.NOTE_EDITOR,
            arguments = listOf(navArgument("noteId") { type = NavType.LongType }),
        ) { entry ->
            val noteId = entry.arguments?.getLong("noteId") ?: 0L
            val editorVm: NoteEditorViewModel =
                viewModel(factory = NoteEditorViewModel.Factory(container, noteId))
            NoteEditorScreen(vm = editorVm, onDone = { nav.popBackStack() })
        }
    }
}