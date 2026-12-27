package com.rick.bazi

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rick.bazi.ui.BaziAppAnalysisScreen
import com.rick.bazi.ui.BaziHealthScreen
import com.rick.bazi.ui.BaziPrivacyPolicyScreen
import com.rick.bazi.ui.BaziSettingsScreen
import com.rick.bazi.ui.BaziStartScreen
import com.rick.bazi.ui.BaziViewModel
import com.rick.bazi.ui.*

enum class BaziScreen(@StringRes val title: Int) {

    PrivacyPolicy(title = R.string.app_bazi_privacy_policy),
    Start(title = R.string.app_bazi_title),
    Pan(title = R.string.app_bazi_paipan),
    XiPan(title = R.string.app_bazi_xipan),
    Analysis(title = R.string.app_bazi_analysis),
    Health(title = R.string.app_bazi_health),
    Summary(title = R.string.app_bazi_suanming),
    Marriage(title = R.string.app_bazi_result),
    Wealth(title = R.string.app_bazi_wealth),
    Hazard(title = R.string.app_bazi_hazard),
    Settings(title = R.string.app_bazi_settings),

}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun BaziApp(
    baziModel: BaziViewModel = viewModel(),
    navController: NavHostController = rememberNavController()
) {
    val baziUIInfo by baziModel.uiState.collectAsState()
    NavHost(
        navController = navController,
        startDestination = BaziScreen.PrivacyPolicy.name,
        modifier = Modifier
            .fillMaxSize()
    ) {
        composable(route = BaziScreen.PrivacyPolicy.name) {
            BaziPrivacyPolicyScreen(
                onNextButtonClicked = {
                    navController.navigate(BaziScreen.Start.name)
                },
                navController = navController,
                baziInfo = baziUIInfo,
                baziModel = baziModel,
                onCancelButtonClicked = {
                },
                onSendButtonClicked = { subject: String, summary: String -> {}

                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(dimensionResource(R.dimen.padding_medium))
            )
        }

        composable(route = BaziScreen.Start.name) {
            BaziStartScreen(
                navController = navController,
                baziInfo = baziUIInfo,
                baziModel = baziModel,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(dimensionResource(R.dimen.padding_medium))
            )
        }

        composable(route = BaziScreen.Pan.name) {
            BaZiPanScreen(
                navController = navController,
                onCancelButtonClicked = {
                    navigateToStart(navController)
                },
                onSendButtonClicked = { subject: String, Start: String -> {}

                },
                baziModel = baziModel,
                baziInfo = baziUIInfo,
                modifier = Modifier.fillMaxHeight()
            )
        }

        composable(route = BaziScreen.XiPan.name) {
            BaziXiPanScreen(
                onCancelButtonClicked = {
                    navigateToPaipan(navController)
                },
                baziInfo = baziUIInfo,
                modifier = Modifier.fillMaxHeight()
            )
        }

        composable(route = BaziScreen.Summary.name) {
            BaziSummaryScreen(
                onCancelButtonClicked = {
                    navigateToPaipan(navController)
                },
                onSendButtonClicked = { subject: String, summary: String -> {}

                },
                baziInfo = baziUIInfo,
                modifier = Modifier.fillMaxHeight()
            )
        }
        composable(route = BaziScreen.Marriage.name) {
            BaziMarriageAnalysisScreen(
                onCancelButtonClicked = {
                    navigateToPaipan(navController)
                },
                onSendButtonClicked = { subject: String, summary: String -> {}

                },
                baziModel = baziModel,
                baziInfo = baziUIInfo,
                modifier = Modifier.fillMaxHeight()
            )
        }

        composable(route = BaziScreen.Analysis.name) {
            BaziAppAnalysisScreen(
                onCancelButtonClicked = {
                    navigateToPaipan(navController)
                },
                onSendButtonClicked = { subject: String, Pan: String -> {}

                },
                baziInfo = baziUIInfo,
                baziModel = baziModel,
                navController = navController,
                modifier = Modifier.fillMaxHeight()
            )
        }

        composable(route = BaziScreen.Health.name) {
            BaziHealthScreen(
                onCancelButtonClicked = {
                    navigateToPaipan(navController)
                },
                onSendButtonClicked = { subject: String, summary: String -> {}

                },
                baziInfo = baziUIInfo,
                baziModel = baziModel,
                modifier = Modifier.fillMaxHeight()
            )
        }

        composable(route = BaziScreen.Wealth.name) {
            BaziWealthScreen(
                onCancelButtonClicked = {
                    navigateToPaipan(navController)
                },
                onSendButtonClicked = { subject: String, summary: String -> {}

                },
                baziModel = baziModel,
                baziInfo = baziUIInfo,
                modifier = Modifier.fillMaxHeight()
            )
        }

        composable(route = BaziScreen.Hazard.name) {
            BaziHazardScreen(
                onCancelButtonClicked = {
                    navigateToPaipan(navController)
                },
                onSendButtonClicked = { subject: String, summary: String -> {}

                },
                baziModel = baziModel,
                baziInfo = baziUIInfo,
                modifier = Modifier.fillMaxHeight()
            )
        }

        composable(route = BaziScreen.Settings.name) {
            BaziSettingsScreen(
                onBack = { navController.popBackStack() },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun navigateToPaipan(
    navController: NavHostController
) {
    navController.popBackStack(BaziScreen.Pan.name, inclusive = false)
}

private fun navigateToStart(
    navController: NavHostController
) {
    navController.popBackStack(BaziScreen.Start.name, inclusive = false)
}
