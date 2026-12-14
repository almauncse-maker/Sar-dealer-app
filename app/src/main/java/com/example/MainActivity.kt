package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.UserRole
import com.example.ui.AppViewModel
import com.example.ui.components.DemoQuickLoginBar
import com.example.ui.screens.FirstTimePasswordChangeScreen
import com.example.ui.screens.HiddenSysAdminLoginScreen
import com.example.ui.screens.PublicEntryScreen
import com.example.ui.screens.dealer.DealerPortalScreen
import com.example.ui.screens.portals.GodownPortalScreen
import com.example.ui.screens.portals.SaaoPortalScreen
import com.example.ui.screens.portals.SuperAdminPortalScreen
import com.example.ui.screens.portals.UaoPortalScreen
import com.example.ui.theme.AppBackground
import com.example.ui.theme.SmartFertilizerTheme
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Support direct /sys-control-admin deep-link intent if launched with route data
    val initialSysAdmin = intent?.data?.path == "/sys-control-admin"

    setContent {
      SmartFertilizerTheme {
        val vm: AppViewModel = viewModel()
        LaunchedEffect(initialSysAdmin) {
          if (initialSysAdmin) vm.setOpenSysAdminLogin(true)
        }
        SmartFertilizerApp(viewModel = vm)
      }
    }
  }
}

@Composable
fun SmartFertilizerApp(viewModel: AppViewModel) {
  val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
  val openSysAdminLogin by viewModel.openSysAdminLogin.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    viewModel.uiMessage.collectLatest { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  val activeRole = remember(activeAccount) {
    activeAccount?.role?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
  }

  if (openSysAdminLogin && activeAccount == null) {
    BackHandler { viewModel.setOpenSysAdminLogin(false) }
  }

  Scaffold(
    containerColor = AppBackground,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
    ) {
      // Top Demo Quick-Login Switcher for testing all 5 roles
      DemoQuickLoginBar(
        activeRole = activeRole,
        onQuickLogin = { role -> viewModel.quickSwitchRole(role) },
        onLogoutToLanding = { viewModel.logout() },
      )

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        val acc = activeAccount
        when {
          acc == null && openSysAdminLogin -> {
            HiddenSysAdminLoginScreen(
              onLogin = { code, pass, roles, cb -> viewModel.login(code, pass, roles, cb) },
              onBackToPublic = { viewModel.setOpenSysAdminLogin(false) },
            )
          }

          acc == null -> {
            PublicEntryScreen(
              onLogin = { code, pass, roles, cb -> viewModel.login(code, pass, roles, cb) },
              onTriggerHiddenAdminRoute = { viewModel.setOpenSysAdminLogin(true) },
            )
          }

          acc.mustChangePassword -> {
            FirstTimePasswordChangeScreen(
              userName = acc.displayName,
              loginCode = acc.loginCode,
              onSavePassword = { newPass, cb -> viewModel.changeOwnPassword(newPass, cb) },
              onLogout = { viewModel.logout() },
            )
          }

          else -> {
            when (activeRole) {
              UserRole.SUPER_ADMIN -> SuperAdminPortalScreen(viewModel = viewModel)
              UserRole.UAO -> UaoPortalScreen(viewModel = viewModel)
              UserRole.SAAO -> SaaoPortalScreen(viewModel = viewModel)
              UserRole.DEALER -> DealerPortalScreen(viewModel = viewModel)
              UserRole.GODOWN_MANAGER -> GodownPortalScreen(viewModel = viewModel)
              null -> PublicEntryScreen(
                onLogin = { code, pass, roles, cb -> viewModel.login(code, pass, roles, cb) },
                onTriggerHiddenAdminRoute = { viewModel.setOpenSysAdminLogin(true) },
              )
            }
          }
        }
      }
    }
  }
}
