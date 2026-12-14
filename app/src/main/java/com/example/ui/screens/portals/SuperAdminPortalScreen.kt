package com.example.ui.screens.portals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.UserRole
import com.example.data.local.UserAccountSummary
import com.example.ui.AppViewModel
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.util.Formatters

@Composable
fun SuperAdminPortalScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier,
) {
  val account by viewModel.activeAccount.collectAsStateWithLifecycle()
  val userSummaries by viewModel.allUserSummaries.collectAsStateWithLifecycle()
  val defaultTrialDays by viewModel.defaultTrialDays.collectAsStateWithLifecycle()

  var showCreateDialog by remember { mutableStateOf(false) }
  var tempPasswordBanner by remember { mutableStateOf<String?>(null) }

  Scaffold(
    containerColor = AppBackground,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      Surface(color = EmeraldDark, shadowElevation = 4.dp) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("সুপার অ্যাডমিন কন্ট্রোল (/sys-control-admin)", style = MaterialTheme.typography.titleMedium, color = CardWhite, fontWeight = FontWeight.Bold)
            Text(account?.displayName ?: "", style = MaterialTheme.typography.labelSmall, color = SoftMint)
          }
          IconButton(onClick = { viewModel.logout() }, modifier = Modifier.testTag("admin_logout_button")) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "লগআউট", tint = CrimsonSurface)
          }
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = modifier
        .fillMaxSize()
        .padding(innerPadding)
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Zero-Knowledge Privacy Banner
      item {
        Surface(
          color = BlueSurface,
          border = BorderStroke(1.dp, BlueBorder),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = BlueText)
            Text(
              "জিরো-নলেজ প্রাইভেসি নীতি সক্রিয়: সুপার অ্যাডমিন কোনো ডিলারের ব্যক্তিগত বাকি তালিকা, লাভ-ক্ষতি, দৈনিক ক্যাশবুক বা UAO অডিট মন্তব্য দেখতে পারবেন না।",
              style = MaterialTheme.typography.bodySmall,
              color = BlueText,
            )
          }
        }
      }

      // Default Trial Period Control (7 / 15 / 30 days)
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, MintBorder),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("নতুন ডিলারের ডিফল্ট ফ্রি ট্রায়াল মেয়াদ নির্ধারণ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(7, 15, 30).forEach { days ->
                FilterChip(
                  selected = defaultTrialDays == days,
                  onClick = { viewModel.setDefaultTrialDays(days) },
                  label = { Text("$days দিন") },
                  modifier = Modifier.testTag("trial_days_$days"),
                )
              }
            }
          }
        }
      }

      tempPasswordBanner?.let { banner ->
        item {
          Surface(color = SoftMint, border = BorderStroke(1.dp, EmeraldPrimary), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text(banner, style = MaterialTheme.typography.bodySmall, color = EmeraldDark, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
              IconButton(onClick = { tempPasswordBanner = null }) { Icon(Icons.Filled.Close, contentDescription = "বন্ধ") }
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("UAO ও ডিলার অ্যাকাউন্ট তালিকা (${userSummaries.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Button(onClick = { showCreateDialog = true }, modifier = Modifier.testTag("admin_create_user_button")) {
            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("নতুন ID তৈরি")
          }
        }
      }

      items(userSummaries.filter { it.role != UserRole.SUPER_ADMIN.name }, key = { it.id }) { user ->
        SuperAdminUserCard(
          user = user,
          onToggleStatus = { viewModel.toggleSubscription(user.id) },
          onResetPassword = {
            viewModel.resetPasswordToTemp(user.id) { res ->
              res.onSuccess { temp ->
                tempPasswordBanner = "${user.loginCode} এর নতুন অস্থায়ী পাসওয়ার্ড: $temp (প্রথম লগইনে পরিবর্তন বাধ্যতামূলক)"
              }
            }
          },
        )
      }
    }
  }

  if (showCreateDialog) {
    CreateUserByAdminDialog(
      defaultTrialDays = defaultTrialDays,
      onDismiss = { showCreateDialog = false },
      onCreate = { role, code, name, shop, dealerCode, upazila, union, mobile ->
        viewModel.createAccount(role, code, name, shop, dealerCode, upazila, union, "", mobile) { res ->
          res.onSuccess { temp ->
            tempPasswordBanner = "নতুন ${role.titleBn} তৈরি হয়েছে! আইডি: $code | অস্থায়ী পাসওয়ার্ড: $temp"
            showCreateDialog = false
          }.onFailure { err ->
            viewModel.notify(err.message ?: "ত্রুটি")
          }
        }
      },
    )
  }
}

@Composable
private fun SuperAdminUserCard(
  user: UserAccountSummary,
  onToggleStatus: () -> Unit,
  onResetPassword: () -> Unit,
) {
  val isActive = user.subscriptionStatus == "ACTIVE"
  Card(
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    border = BorderStroke(1.dp, SlateBorder),
    shape = RoundedCornerShape(12.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
          Text(user.shopName.ifBlank { user.displayName }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text("আইডি: ${user.loginCode} • রোল: ${user.role} • উপজেলা: ${user.upazila}", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
          Text("ট্রায়াল: ${user.trialDays} দিন (মেয়াদ: ${Formatters.formatDate(user.trialExpiresAt)})", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        }
        StatusBadge(
          text = if (isActive) "Active" else "Suspended",
          containerColor = if (isActive) SoftMint else CrimsonSurface,
          contentColor = if (isActive) EmeraldDark else CrimsonText,
          borderColor = if (isActive) MintBorder else CrimsonBorder,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onToggleStatus, modifier = Modifier.weight(1f)) {
          Text(if (isActive) "Suspend করুন" else "Active করুন")
        }
        FilledTonalButton(onClick = onResetPassword, modifier = Modifier.weight(1f)) {
          Text("পাসওয়ার্ড রিসেট")
        }
      }
    }
  }
}

@Composable
private fun CreateUserByAdminDialog(
  defaultTrialDays: Int,
  onDismiss: () -> Unit,
  onCreate: (UserRole, String, String, String, String, String, String, String) -> Unit,
) {
  var role by remember { mutableStateOf(UserRole.DEALER) }
  var loginCode by remember { mutableStateOf("") }
  var displayName by remember { mutableStateOf("") }
  var shopName by remember { mutableStateOf("") }
  var dealerCode by remember { mutableStateOf("") }
  var upazila by remember { mutableStateOf("শিবগঞ্জ") }
  var unionName by remember { mutableStateOf("মোহনপুর") }
  var mobile by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("নতুন UAO / ডিলার তৈরি ($defaultTrialDays দিন ট্রায়াল)", fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = role == UserRole.DEALER, onClick = { role = UserRole.DEALER }, label = { Text("সার ডিলার") })
          FilterChip(selected = role == UserRole.UAO, onClick = { role = UserRole.UAO }, label = { Text("UAO অফিসার") })
        }
        OutlinedTextField(value = loginCode, onValueChange = { loginCode = it }, label = { Text("লগইন আইডি *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("ব্যক্তির নাম *") }, modifier = Modifier.fillMaxWidth())
        if (role == UserRole.DEALER) {
          OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("প্রতিষ্ঠানের নাম") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = dealerCode, onValueChange = { dealerCode = it }, label = { Text("ডিলার কোড (BCIC/BADC)") }, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = unionName, onValueChange = { unionName = it }, label = { Text("ইউনিয়ন") }, modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(value = upazila, onValueChange = { upazila = it }, label = { Text("উপজেলা") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("মোবাইল") }, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(onClick = { onCreate(role, loginCode, displayName, shopName, dealerCode, upazila, unionName, mobile) }) {
        Text("তৈরি করুন")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
  )
}
