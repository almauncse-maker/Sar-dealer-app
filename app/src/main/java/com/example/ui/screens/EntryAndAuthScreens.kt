package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.UserRole
import com.example.data.repository.AuthResult
import com.example.ui.components.OfflineSyncBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*

private enum class PortalCategory(
  val titleBn: String,
  val subtitleBn: String,
  val badgeBn: String,
  val icon: ImageVector,
  val allowedRoles: Set<UserRole>,
  val demoHint: String,
  val defaultId: String,
  val defaultPass: String,
) {
  OFFICER(
    titleBn = "কৃষি অফিসার পোর্টাল",
    subtitleBn = "উপজেলা কৃষি অফিসার (UAO) এবং ইউনিয়ন পর্যায়ের ফিল্ড অফিসার (SAAO) লগইন।",
    badgeBn = "UAO / SAAO",
    icon = Icons.Filled.VerifiedUser,
    allowedRoles = setOf(UserRole.UAO, UserRole.SAAO),
    demoHint = "ডেমো: UAO-101 / uao123  অথবা  SAAO-201 / saao123",
    defaultId = "UAO-101",
    defaultPass = "uao123",
  ),
  DEALER(
    titleBn = "সার ডিলার পোর্টাল",
    subtitleBn = "BCIC ও BADC অনুমোদিত ডিলারদের ৫-ধাপ বিক্রয়, খাতা, ক্যাশবুক ও রিপোর্ট পোর্টাল।",
    badgeBn = "BCIC / BADC",
    icon = Icons.Filled.Storefront,
    allowedRoles = setOf(UserRole.DEALER),
    demoHint = "ডেমো: BCIC-1042 / dealer123",
    defaultId = "BCIC-1042",
    defaultPass = "dealer123",
  ),
  GODOWN(
    titleBn = "গোডাউন ম্যানেজমেন্ট পোর্টাল",
    subtitleBn = "গোডাউন ম্যানেজারের জন্য বর্তমান মজুদ দেখা ও অনলাইন/অফলাইন গেট পাস ডেলিভারি যাচাই।",
    badgeBn = "Gate Pass",
    icon = Icons.Filled.Warehouse,
    allowedRoles = setOf(UserRole.GODOWN_MANAGER),
    demoHint = "ডেমো: GDW-1042 / godown123",
    defaultId = "GDW-1042",
    defaultPass = "godown123",
  ),
}

@Composable
fun PublicEntryScreen(
  onLogin: (String, String, Set<UserRole>, (AuthResult) -> Unit) -> Unit,
  onTriggerHiddenAdminRoute: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedPortal by remember { mutableStateOf<PortalCategory?>(null) }
  var versionTapCount by remember { mutableIntStateOf(0) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 20.dp, vertical = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Hero Brand Card
    Card(
      colors = CardDefaults.cardColors(containerColor = EmeraldDark),
      border = BorderStroke(1.dp, EmeraldPrimary),
      elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(Brush.horizontalGradient(listOf(EmeraldDark, EmeraldPrimary)))
          .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_app_emblem),
          contentDescription = "স্মার্ট সার ডিলার লোগো",
          modifier = Modifier
            .size(58.dp)
            .clip(RoundedCornerShape(12.dp)),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "স্মার্ট সার ডিলার ম্যানেজমেন্ট সফটওয়্যার",
            style = MaterialTheme.typography.titleLarge,
            color = CardWhite,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "BCIC ও BADC অনুমোদিত ডিলার, গোডাউন ও কৃষি কর্মকর্তাদের সমন্বিত অফলাইন ডিজিটাল খাতা",
            style = MaterialTheme.typography.bodySmall,
            color = SoftMint,
          )
          Spacer(modifier = Modifier.height(8.dp))
          OfflineSyncBadge()
        }
      }
    }

    Text(
      text = "পোর্টাল নির্বাচন করে লগইন করুন",
      style = MaterialTheme.typography.titleMedium,
      color = SlateInk,
      fontWeight = FontWeight.Bold,
    )

    // Strictly 3 clean portal cards on Public Entry Screen
    PortalCategory.entries.forEach { portal ->
      Card(
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, SlateBorder),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("portal_card_${portal.name.lowercase()}")
          .clickable { selectedPortal = portal },
      ) {
        Row(
          modifier = Modifier
            .padding(18.dp)
            .fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(
            color = SoftMint,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(52.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = portal.icon,
                contentDescription = portal.titleBn,
                tint = EmeraldPrimary,
                modifier = Modifier.size(28.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = portal.titleBn,
                style = MaterialTheme.typography.titleMedium,
                color = SlateInk,
                fontWeight = FontWeight.Bold,
              )
              StatusBadge(text = portal.badgeBn)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = portal.subtitleBn,
              style = MaterialTheme.typography.bodySmall,
              color = SlateMuted,
            )
          }
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = "প্রবেশ করুন",
            tint = EmeraldPrimary,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Subtle hidden route trigger (/sys-control-admin) without exposing a 4th card on public landing
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clickable {
          versionTapCount++
          if (versionTapCount >= 5) {
            versionTapCount = 0
            onTriggerHiddenAdminRoute()
          }
        }
        .padding(vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "জিরো-নলেজ এনক্রিপ্টেড অফলাইন সিস্টেম • ভার্সন ১.০",
        style = MaterialTheme.typography.labelSmall,
        color = SlateMuted,
      )
    }
  }

  selectedPortal?.let { portal ->
    PortalLoginDialog(
      title = portal.titleBn,
      hint = portal.demoHint,
      initialCode = portal.defaultId,
      initialPassword = portal.defaultPass,
      onDismiss = { selectedPortal = null },
      onSubmit = { code, pass, onError ->
        onLogin(code, pass, portal.allowedRoles) { res ->
          when (res) {
            is AuthResult.Success -> selectedPortal = null
            is AuthResult.Error -> onError(res.message)
          }
        }
      },
    )
  }
}

@Composable
fun HiddenSysAdminLoginScreen(
  onLogin: (String, String, Set<UserRole>, (AuthResult) -> Unit) -> Unit,
  onBackToPublic: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var loginCode by remember { mutableStateOf("sysadmin") }
  var password by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = CardWhite),
      border = BorderStroke(1.dp, SlateBorder),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        StatusBadge(text = "/sys-control-admin", containerColor = BlueSurface, contentColor = BlueText, borderColor = BlueBorder)
        Text("সুপার অ্যাডমিন সিস্টেম কন্ট্রোল", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
          "জিরো-নলেজ নীতি: সুপার অ্যাডমিন ডিলারের ব্যক্তিগত বাকি, লাভ-ক্ষতি বা UAO অডিট মন্তব্য দেখতে পারেন না।",
          style = MaterialTheme.typography.bodySmall,
          color = SlateMuted,
        )
        OutlinedTextField(
          value = loginCode,
          onValueChange = { loginCode = it },
          label = { Text("অ্যাডমিন আইডি") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_login_id"),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("পাসওয়ার্ড (ডেমো: admin123)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_login_password"),
        )
        errorMsg?.let {
          Text(it, color = CrimsonText, style = MaterialTheme.typography.bodySmall)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(onClick = onBackToPublic, modifier = Modifier.weight(1f)) {
            Text("ফিরে যান")
          }
          Button(
            onClick = {
              onLogin(loginCode, password, setOf(UserRole.SUPER_ADMIN)) { res ->
                if (res is AuthResult.Error) errorMsg = res.message
              }
            },
            modifier = Modifier.weight(1f).testTag("admin_login_submit"),
          ) {
            Text("প্রবেশ করুন")
          }
        }
      }
    }
  }
}

@Composable
fun FirstTimePasswordChangeScreen(
  userName: String,
  loginCode: String,
  onSavePassword: (String, (Boolean, String?) -> Unit) -> Unit,
  onLogout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var newPass by remember { mutableStateOf("") }
  var confirmPass by remember { mutableStateOf("") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(AppBackground)
      .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      colors = CardDefaults.cardColors(containerColor = CardWhite),
      border = BorderStroke(1.dp, MintBorder),
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StatusBadge(text = "প্রথম লগইন নিরাপত্তা যাচাই", containerColor = AmberSurface, contentColor = AmberText, borderColor = AmberBorder)
        Text("নতুন পাসওয়ার্ড সেট করুন", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
          "স্বাগতম $userName ($loginCode)। জিরো-নলেজ গোপনীয়তা নিশ্চিত করতে অস্থায়ী পাসওয়ার্ড পরিবর্তন করে আপনার নিজস্ব গোপন পাসওয়ার্ড সেট করুন।",
          style = MaterialTheme.typography.bodySmall,
          color = SlateMuted,
        )
        OutlinedTextField(
          value = newPass,
          onValueChange = { newPass = it },
          label = { Text("নতুন পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_password_input"),
        )
        OutlinedTextField(
          value = confirmPass,
          onValueChange = { confirmPass = it },
          label = { Text("পুনরায় নতুন পাসওয়ার্ড দিন") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("confirm_password_input"),
        )
        errorMsg?.let { Text(it, color = CrimsonText, style = MaterialTheme.typography.bodySmall) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(onClick = onLogout, modifier = Modifier.weight(1f)) {
            Text("লগআউট")
          }
          Button(
            onClick = {
              if (newPass != confirmPass) {
                errorMsg = "দুটি পাসওয়ার্ড মেলেনি।"
              } else {
                onSavePassword(newPass) { ok, err ->
                  if (!ok) errorMsg = err
                }
              }
            },
            modifier = Modifier.weight(1f).testTag("save_new_password_button"),
          ) {
            Text("সংরক্ষণ করুন")
          }
        }
      }
    }
  }
}

@Composable
private fun PortalLoginDialog(
  title: String,
  hint: String,
  initialCode: String,
  initialPassword: String,
  onDismiss: () -> Unit,
  onSubmit: (String, String, (String) -> Unit) -> Unit,
) {
  var code by remember { mutableStateOf(initialCode) }
  var password by remember { mutableStateOf(initialPassword) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(hint, style = MaterialTheme.typography.labelSmall, color = EmeraldDark)
        OutlinedTextField(
          value = code,
          onValueChange = { code = it },
          label = { Text("ইউজার / ডিলার আইডি") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("login_code_input"),
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text("পাসওয়ার্ড") },
          visualTransformation = PasswordVisualTransformation(),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
        )
        error?.let {
          Text(it, color = CrimsonText, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(code, password) { err -> error = err } },
        modifier = Modifier.testTag("login_submit_button"),
      ) {
        Text("লগইন")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}
