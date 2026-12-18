package com.eljedai.rivalsnake.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.eljedai.rivalsnake.AppScreen
import com.eljedai.rivalsnake.RivalsViewModel
import com.eljedai.rivalsnake.ui.screens.GameScreen
import com.eljedai.rivalsnake.ui.screens.HomeScreen
import com.eljedai.rivalsnake.ui.screens.HowToScreen
import com.eljedai.rivalsnake.ui.screens.RecordsScreen
import com.eljedai.rivalsnake.ui.screens.SettingsScreen
import com.eljedai.rivalsnake.ui.theme.Ink

@Composable
fun RivalsSnakeApp(viewModel: RivalsViewModel) {

    BackHandler(enabled = viewModel.screen != AppScreen.HOME && viewModel.screen != AppScreen.GAME) {
        viewModel.goBack()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Ink, Ink))),
    ) {
        AnimatedContent(
            targetState = viewModel.screen,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            label = "screen",
        ) { screen ->
            when (screen) {
                AppScreen.HOME -> HomeScreen(viewModel)
                AppScreen.GAME -> GameScreen(viewModel)
                AppScreen.RECORDS -> RecordsScreen(viewModel)
                AppScreen.SETTINGS -> SettingsScreen(viewModel)
                AppScreen.HOW_TO -> HowToScreen(viewModel)
            }
        }
    }
}
