package com.example.ui.screens.dealer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BuyerEntity
import com.example.data.local.DealerConfigEntity
import com.example.data.local.UserRole
import com.example.ui.AppViewModel
import com.example.ui.components.OfflineSyncBadge
import com.example.ui.components.SignaturePadCard
import com.example.ui.theme.*

enum class DealerTab(val labelBn: String, val icon: ImageVector) {
  DASHBOARD("বিক্রয়", Icons.Filled.PointOfSale),
  BUYERS("ক্রেতা", Icons.Filled.People),
  KHATA("খাতা", Icons.Filled.MenuBook),
  CASHBOOK("ক্যাশ", Icons.Filled.AccountBalanceWallet),
  REPORTS("রিপোর্ট", Icons.Filled.Assessment),
  QUOTA_AUDIT("অডিট", Icons.Filled.FactCheck),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealerPortalScreen(
  viewModel: AppViewModel,
  modifier: Modifier = Modifier,
) {
  val account by viewModel.activeAccount.collectAsStateWithLifecycle()
  val config by viewModel.dealerConfig.collectAsStateWithLifecycle()
  val stocks by viewModel.dealerStocks.collectAsStateWithLifecycle()
  val buyers by viewModel.dealerBuyers.collectAsStateWithLifecycle()
  val sales by viewModel.dealerSales.collectAsStateWithLifecycle()
  val liftings by viewModel.dealerLiftings.collectAsStateWithLifecycle()
  val quotas by viewModel.dealerQuotas.collectAsStateWithLifecycle()
  val cashbookToday by viewModel.dealerCashbookToday.collectAsStateWithLifecycle()
  val cashbookSummary by viewModel.cashbookSummary.collectAsStateWithLifecycle()
  val closings by viewModel.dealerClosings.collectAsStateWithLifecycle()
  val editRequests by viewModel.dealerEditRequests.collectAsStateWithLifecycle()
  val audits by viewModel.dealerAudits.collectAsStateWithLifecycle()
  val inspections by viewModel.dealerInspections.collectAsStateWithLifecycle()
  val tickerNowMs by viewModel.tickerNowMs.collectAsStateWithLifecycle()

  var currentTab by remember { mutableStateOf(DealerTab.DASHBOARD) }
  var showProfileMenu by remember { mutableStateOf(false) }
  var showSettingsDialog by remember { mutableStateOf(false) }
  var selectedBuyerForLedger by remember { mutableStateOf<BuyerEntity?>(null) }

  if (currentTab != DealerTab.DASHBOARD) {
    BackHandler { currentTab = DealerTab.DASHBOARD }
  }

  val dealer = account ?: return

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 720.dp

    Scaffold(
      containerColor = AppBackground,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        Surface(
          color = EmeraldDark,
          shadowElevation = 4.dp,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = dealer.shopName.ifBlank { dealer.displayName },
                style = MaterialTheme.typography.titleMedium,
                color = CardWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "কোড: ${dealer.dealerCode} • ইউনিয়ন: ${dealer.unionName}",
                  style = MaterialTheme.typography.labelSmall,
                  color = SoftMint,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OfflineSyncBadge()
              Box {
                IconButton(
                  onClick = { showProfileMenu = true },
                  modifier = Modifier.testTag("dealer_profile_menu_button"),
                ) {
                  Icon(Icons.Filled.AccountCircle, contentDescription = "প্রোফাইল মেনু", tint = CardWhite, modifier = Modifier.size(30.dp))
                }
                DropdownMenu(
                  expanded = showProfileMenu,
                  onDismissRequest = { showProfileMenu = false },
                ) {
                  DropdownMenuItem(
                    text = { Text("সেটিংস (Settings)") },
                    leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    onClick = {
                      showProfileMenu = false
                      showSettingsDialog = true
                    },
                    modifier = Modifier.testTag("menu_dealer_settings"),
                  )
                  DropdownMenuItem(
                    text = { Text("লগআউট (Logout)") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonText) },
                    onClick = {
                      showProfileMenu = false
                      viewModel.logout()
                    },
                    modifier = Modifier.testTag("menu_dealer_logout"),
                  )
                }
              }
            }
          }
        }
      },
      bottomBar = {
        if (!isExpanded) {
          Column {
            HorizontalDivider(thickness = 1.dp, color = MintBorder)
            NavigationBar(
              containerColor = NavBarBg,
              tonalElevation = 4.dp,
              windowInsets = WindowInsets.navigationBars,
            ) {
              DealerTab.entries.forEach { tab ->
                NavigationBarItem(
                  selected = currentTab == tab,
                  onClick = { currentTab = tab },
                  icon = { Icon(tab.icon, contentDescription = tab.labelBn) },
                  label = {
                    Text(
                      tab.labelBn,
                      style = MaterialTheme.typography.labelSmall,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  },
                  colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = EmeraldDark,
                    selectedTextColor = EmeraldDark,
                    unselectedIconColor = SlateMuted,
                    unselectedTextColor = SlateMuted,
                    indicatorColor = SoftMint,
                  ),
                  modifier = Modifier.testTag("dealer_nav_${tab.name.lowercase()}"),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (isExpanded) {
          NavigationRail(
            containerColor = NavBarBg,
            modifier = Modifier.fillMaxHeight(),
          ) {
            Spacer(modifier = Modifier.height(8.dp))
            DealerTab.entries.forEach { tab ->
              NavigationRailItem(
                selected = currentTab == tab,
                onClick = { currentTab = tab },
                icon = { Icon(tab.icon, contentDescription = tab.labelBn) },
                label = { Text(tab.labelBn, style = MaterialTheme.typography.labelSmall) },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = EmeraldPrimary,
                  selectedTextColor = EmeraldPrimary,
                  indicatorColor = SoftMint,
                ),
              )
            }
          }
          VerticalDivider(color = SlateBorder)
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          when (currentTab) {
            DealerTab.DASHBOARD -> DealerDashboardSaleScreen(
              dealer = dealer,
              config = config,
              stocks = stocks,
              buyers = buyers,
              sales = sales,
              tickerNowMs = tickerNowMs,
              viewModel = viewModel,
              onOpenBuyerLedger = { selectedBuyerForLedger = it },
            )
            DealerTab.BUYERS -> DealerBuyersScreen(
              dealer = dealer,
              buyers = buyers,
              viewModel = viewModel,
              selectedBuyerForLedger = selectedBuyerForLedger,
              onSelectBuyerForLedger = { selectedBuyerForLedger = it },
            )
            DealerTab.KHATA -> DealerKhataScreen(
              dealer = dealer,
              liftings = liftings,
              quotas = quotas,
              stocks = stocks,
              sales = sales,
              editRequests = editRequests,
              viewModel = viewModel,
            )
            DealerTab.CASHBOOK -> DealerCashbookScreen(
              dealer = dealer,
              summary = cashbookSummary,
              entries = cashbookToday,
              closings = closings,
              buyers = buyers,
              viewModel = viewModel,
            )
            DealerTab.REPORTS -> DealerReportsScreen(
              dealer = dealer,
              stocks = stocks,
              sales = sales,
              liftings = liftings,
              summary = cashbookSummary,
            )
            DealerTab.QUOTA_AUDIT -> DealerQuotaAuditScreen(
              dealer = dealer,
              quotas = quotas,
              liftings = liftings,
              editRequests = editRequests,
              audits = audits,
              inspections = inspections,
            )
          }
        }
      }
    }
  }

  // Open Buyer Ledger Drawer/Modal if clicked from Dashboard Last-3-Sales
  if (selectedBuyerForLedger != null && currentTab != DealerTab.BUYERS) {
    BuyerLifetimeLedgerDialog(
      buyer = selectedBuyerForLedger!!,
      viewModel = viewModel,
      onDismiss = { selectedBuyerForLedger = null },
    )
  }

  if (showSettingsDialog && config != null) {
    DealerSettingsDialog(
      dealer = dealer,
      config = config!!,
      viewModel = viewModel,
      onDismiss = { showSettingsDialog = false },
    )
  }
}

@Composable
private fun DealerSettingsDialog(
  dealer: com.example.data.local.UserAccountEntity,
  config: DealerConfigEntity,
  viewModel: AppViewModel,
  onDismiss: () -> Unit,
) {
  var shopAddress by remember { mutableStateOf(dealer.shopAddress) }
  var ureaRetail by remember { mutableStateOf(config.ureaRetailRate.toInt().toString()) }
  var tspRetail by remember { mutableStateOf(config.tspRetailRate.toInt().toString()) }
  var dapRetail by remember { mutableStateOf(config.dapRetailRate.toInt().toString()) }
  var mopRetail by remember { mutableStateOf(config.mopRetailRate.toInt().toString()) }

  var ureaWhole by remember { mutableStateOf(config.ureaWholesaleRate.toInt().toString()) }
  var tspWhole by remember { mutableStateOf(config.tspWholesaleRate.toInt().toString()) }
  var dapWhole by remember { mutableStateOf(config.dapWholesaleRate.toInt().toString()) }
  var mopWhole by remember { mutableStateOf(config.mopWholesaleRate.toInt().toString()) }

  var gatePassEnabled by remember { mutableStateOf(config.gatePassEnabled) }
  var sealText by remember { mutableStateOf(config.digitalSealText) }
  var sigSkipped by remember { mutableStateOf(config.digitalSignatureData.isBlank()) }
  var sigData by remember { mutableStateOf(config.digitalSignatureData) }

  // Godown Manager creation fields
  var gdwName by remember { mutableStateOf("") }
  var gdwCode by remember { mutableStateOf("GDW-${(1000..9999).random()}") }
  var gdwMobile by remember { mutableStateOf("") }
  var createdTempPass by remember { mutableStateOf<String?>(null) }
  var backupInfo by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ডিলার সেটিংস (Settings)", fontWeight = FontWeight.Bold) },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("প্রাতিষ্ঠানিক তথ্য (ডিলার কোড ও ইউনিয়ন পরিবর্তনযোগ্য নয়)", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
        OutlinedTextField(
          value = dealer.dealerCode,
          onValueChange = {},
          readOnly = true,
          enabled = false,
          label = { Text("ডিলার কোড (শুধুমাত্র UAO/Admin)") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = dealer.unionName,
          onValueChange = {},
          readOnly = true,
          enabled = false,
          label = { Text("নির্ধারিত ইউনিয়ন (শুধুমাত্র UAO/Admin)") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = shopAddress,
          onValueChange = { shopAddress = it },
          label = { Text("দোকানের ঠিকানা") },
          modifier = Modifier.fillMaxWidth(),
        )

        HorizontalDivider()
        Text("সরকারি খুচরা মূল্য (প্রতি বস্তা ৳)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = ureaRetail, onValueChange = { ureaRetail = it }, label = { Text("ইউরিয়া") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
          OutlinedTextField(value = tspRetail, onValueChange = { tspRetail = it }, label = { Text("টিএসপি") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = dapRetail, onValueChange = { dapRetail = it }, label = { Text("ডিএপি") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
          OutlinedTextField(value = mopRetail, onValueChange = { mopRetail = it }, label = { Text("এমওপি") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }

        Text("সাব-ডিলার পাইকারি/কমিশন রেট (প্রতি বস্তা ৳)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = ureaWhole, onValueChange = { ureaWhole = it }, label = { Text("ইউরিয়া") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
          OutlinedTextField(value = tspWhole, onValueChange = { tspWhole = it }, label = { Text("টিএসপি") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = dapWhole, onValueChange = { dapWhole = it }, label = { Text("ডিএপি") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
          OutlinedTextField(value = mopWhole, onValueChange = { mopWhole = it }, label = { Text("এমওপি") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }

        HorizontalDivider()
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("গোডাউন গেট পাস (ঐচ্ছিক অতিরিক্ত অপশন)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("ডিফল্টভাবে বন্ধ থাকে; বিক্রয়ে কোনো বাধা দেয় না", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
          }
          Switch(
            checked = gatePassEnabled,
            onCheckedChange = { gatePassEnabled = it },
            modifier = Modifier.testTag("settings_gatepass_switch"),
          )
        }

        OutlinedTextField(
          value = sealText,
          onValueChange = { sealText = it },
          label = { Text("ডিজিটাল সিল টেক্সট") },
          modifier = Modifier.fillMaxWidth(),
        )

        SignaturePadCard(
          isSkipped = sigSkipped,
          hasSignature = sigData.isNotBlank(),
          onToggleSkip = { sigSkipped = it; if (it) sigData = "" },
          onSigned = { sigData = it },
        )

        HorizontalDivider()
        Text("গোডাউন ম্যানেজার আইডি তৈরি করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = gdwName, onValueChange = { gdwName = it }, label = { Text("ম্যানেজারের নাম") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = gdwCode, onValueChange = { gdwCode = it }, label = { Text("লগইন আইডি") }, modifier = Modifier.weight(1f))
          OutlinedTextField(value = gdwMobile, onValueChange = { gdwMobile = it }, label = { Text("মোবাইল") }, modifier = Modifier.weight(1f))
        }
        Button(
          onClick = {
            viewModel.createAccount(
              role = UserRole.GODOWN_MANAGER,
              loginCode = gdwCode,
              displayName = gdwName,
              shopName = dealer.shopName,
              dealerCode = dealer.dealerCode,
              upazila = dealer.upazila,
              unionName = dealer.unionName,
              shopAddress = shopAddress,
              mobile = gdwMobile,
              parentDealerId = dealer.id,
            ) { res ->
              res.onSuccess { temp ->
                createdTempPass = "তৈরি হয়েছে! আইডি: $gdwCode | অস্থায়ী পাসওয়ার্ড: $temp"
                gdwName = ""
              }.onFailure {
                createdTempPass = it.message
              }
            }
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text("গোডাউন ম্যানেজার তৈরি করুন")
        }
        createdTempPass?.let {
          Surface(color = SoftMint, shape = RoundedCornerShape(8.dp)) {
            Text(it, color = EmeraldDark, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
          }
        }

        HorizontalDivider()
        OutlinedButton(
          onClick = {
            viewModel.exportBackupJson { path -> backupInfo = "ব্যাকআপ সংরক্ষিত: $path" }
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Filled.Download, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("অফলাইন ডাটা JSON ব্যাকআপ নিন")
        }
        backupInfo?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = EmeraldDark) }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          viewModel.updateDealerSettings(
            shopAddress = shopAddress,
            config = config.copy(
              ureaRetailRate = ureaRetail.toDoubleOrNull() ?: config.ureaRetailRate,
              tspRetailRate = tspRetail.toDoubleOrNull() ?: config.tspRetailRate,
              dapRetailRate = dapRetail.toDoubleOrNull() ?: config.dapRetailRate,
              mopRetailRate = mopRetail.toDoubleOrNull() ?: config.mopRetailRate,
              ureaWholesaleRate = ureaWhole.toDoubleOrNull() ?: config.ureaWholesaleRate,
              tspWholesaleRate = tspWhole.toDoubleOrNull() ?: config.tspWholesaleRate,
              dapWholesaleRate = dapWhole.toDoubleOrNull() ?: config.dapWholesaleRate,
              mopWholesaleRate = mopWhole.toDoubleOrNull() ?: config.mopWholesaleRate,
              gatePassEnabled = gatePassEnabled,
              digitalSealText = sealText,
              digitalSignatureData = if (sigSkipped) "" else sigData,
            ),
          )
          onDismiss()
        },
        modifier = Modifier.testTag("save_dealer_settings_button"),
      ) {
        Text("সেটিংস সংরক্ষণ")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বন্ধ করুন") }
    },
  )
}
