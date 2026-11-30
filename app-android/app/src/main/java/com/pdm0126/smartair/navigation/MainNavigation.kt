package com.pdm0126.smartair.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.pdm0126.smartair.ui.AppColors
import com.pdm0126.smartair.view.screens.Alert.AlertScreen
import com.pdm0126.smartair.view.screens.Auth.LoginScreen
import com.pdm0126.smartair.view.screens.Auth.RegisterScreen
import com.pdm0126.smartair.view.screens.AutoRoute.AutoRouteScreen
import com.pdm0126.smartair.view.screens.Connection.ConnectionScreen
import com.pdm0126.smartair.view.screens.Control.ControlScreen
import com.pdm0126.smartair.view.screens.History.HistoryScreen
import com.pdm0126.smartair.view.screens.Home.HomeScreen
import com.pdm0126.smartair.view.screens.Profile.ProfileScreen
import com.pdm0126.smartair.view.screens.Report.ReportScreen
import com.pdm0126.smartair.view.screens.Welcome.WelcomeScreen
import com.pdm0126.smartair.viewmodel.AuthViewModel

@Composable
fun CarApp(authViewModel: AuthViewModel = viewModel()) {

  val isLoggedIn by authViewModel.isLoggedIn.collectAsState()

  var startRoute by remember { mutableStateOf<Routes?>(null) }

  LaunchedEffect(isLoggedIn) {
    if (startRoute == null && isLoggedIn != null) {
      startRoute = if (isLoggedIn == true) Routes.Home else Routes.Welcome
    }
  }

  val start = startRoute

  if (start == null) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(AppColors.Cream)
    )
  } else {
    CarNavigation(
      startRoute = start,
      authViewModel = authViewModel
    )
  }
}

@Composable
private fun CarNavigation(
  startRoute: Routes,
  authViewModel: AuthViewModel
) {

  val backStack = rememberNavBackStack(startRoute)

  val goToTab: (Routes) -> Unit = { route ->

    if (backStack.lastOrNull() != route) {

      backStack.clear()
      backStack.add(Routes.Home)

      if (route != Routes.Home) {
        backStack.add(route)
      }
    }
  }

  NavDisplay(
    backStack = backStack,

    onBack = {
      backStack.removeLastOrNull()
    },

    entryProvider = entryProvider {

      // BIENVENIDA
      entry<Routes.Welcome> {
        WelcomeScreen(
          navigateToHome = {
            backStack.removeLastOrNull()
            backStack.add(Routes.Login)
          }
        )
      }

      // CONEXIÓN
      entry<Routes.Connection> {
        ConnectionScreen(
          navigateBack = {
            backStack.removeLastOrNull()
          }
        )
      }

      // INICIO
      entry<Routes.Home> {
        HomeScreen(
          onTabClick = goToTab,

          navigateToControl = {
            goToTab(Routes.Control)
          },

          navigateToRoute = {
            goToTab(Routes.AutoRoute)
          },

          navigateToConnection = {
            backStack.add(Routes.Connection)
          }
        )
      }

      // CONTROL MANUAL
      entry<Routes.Control> {
        ControlScreen(
          onTabClick = goToTab
        )
      }

      // RECORRIDO AUTOMÁTICO
      entry<Routes.AutoRoute> {
        AutoRouteScreen(
          onTabClick = goToTab,
          navigateToAlert = { backStack.add(Routes.Alert) },
          navigateToReport = { id -> backStack.add(Routes.Report(id)) }
        )
      }

      // REPORTE INDIVIDUAL
      entry<Routes.Report> { key ->
        ReportScreen(reportId = key.reportId, onTabClick = goToTab)
      }

      // ALERTA
      entry<Routes.Alert> {
        AlertScreen(
          navigateToHistory = { goToTab(Routes.History) },
          navigateBack = { backStack.removeLastOrNull() }
        )
      }

      // HISTORIAL
      entry<Routes.History> {
        HistoryScreen(
          onTabClick = goToTab,
          navigateToReport = { id -> backStack.add(Routes.Report(id)) }
        )
      }

      //PERFIL
      entry<Routes.Profile> {
        val user by authViewModel.currentUser.collectAsState()
        ProfileScreen(
          userName = user?.name ?: "",
          onTabClick = goToTab,
          navigateBack = { backStack.removeLastOrNull() },
          onLogout = { authViewModel.logout { backStack.clear(); backStack.add(Routes.Welcome) } }
        )
      }

      //INICIO DE SESION
      entry<Routes.Login> {
        LoginScreen(
          onLoginSuccess = {
            backStack.clear()
            backStack.add(Routes.Home)
          },
          navigateToRegister = {
            backStack.add(Routes.Register)
          }
        )
      }

      //REGISTRO
      entry<Routes.Register> {
        RegisterScreen(
          onRegisterSuccess = {
            backStack.clear()
            backStack.add(Routes.Home)
          },
          navigateBack = {
            backStack.removeLastOrNull()
          },
          navigateToLogin = {
            backStack.removeLastOrNull()
          }
        )
      }
    },

    transitionSpec = {
      slideInHorizontally(
        initialOffsetX = { it },
        animationSpec = tween(500)
      ) togetherWith slideOutHorizontally(
        targetOffsetX = { -it },
        animationSpec = tween(500)
      )
    },

    popTransitionSpec = {
      slideInHorizontally(
        initialOffsetX = { -it },
        animationSpec = tween(500)
      ) togetherWith slideOutHorizontally(
        targetOffsetX = { it },
        animationSpec = tween(500)
      )
    },

    predictivePopTransitionSpec = {
      slideInHorizontally(
        initialOffsetX = { -it },
        animationSpec = tween(250)
      ) togetherWith slideOutHorizontally(
        targetOffsetX = { it },
        animationSpec = tween(250)
      )
    }
  )
}