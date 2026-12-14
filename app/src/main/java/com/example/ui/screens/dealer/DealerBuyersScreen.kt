package com.example.ui.screens.dealer

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.BuyerEntity
import com.example.data.local.UserAccountEntity
import com.example.ui.AppViewModel
import com.example.ui.components.InAppCameraDialog
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.util.Formatters
import com.example.util.NidOcrSimulator

@Composable
fun DealerBuyersScreen(
  dealer: UserAccountEntity,
  buyers: List<BuyerEntity>,
  viewModel: AppViewModel,
  selectedBuyerForLedger: BuyerEntity?,
  onSelectBuyerForLedger: (BuyerEntity?) -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeTab by remember { mutableStateOf("FARMER") }
  var searchQuery by remember { mutableStateOf("") }
  var showFormDialog by remember { mutableStateOf(false) }
  var editingBuyer by remember { mutableStateOf<BuyerEntity?>(null) }

  val filtered = remember(buyers, activeTab, searchQuery) {
    buyers.filter { b ->
      b.buyerType == activeTab && (
        searchQuery.isBlank() ||
          b.name.contains(searchQuery, ignoreCase = true) ||
          b.mobile.contains(searchQuery, ignoreCase = true) ||
          b.nidOrLicense.contains(searchQuery, ignoreCase = true) ||
          b.licenseNo.contains(searchQuery, ignoreCase = true) ||
          b.villageOrBazar.contains(searchQuery, ignoreCase = true)
        )
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("কৃষক ও সাব-ডিলার তালিকা", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      Button(
        onClick = {
          editingBuyer = null
          showFormDialog = true
        },
        modifier = Modifier.testTag("add_buyer_button"),
      ) {
        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("নতুন যোগ")
      }
    }

    // Segmented tabs
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
      FilterChip(
        selected = activeTab == "FARMER",
        onClick = { activeTab = "FARMER" },
        label = { Text("কৃষক তালিকা (${buyers.count { it.buyerType == "FARMER" }})") },
        modifier = Modifier.weight(1f).testTag("buyers_tab_farmer"),
      )
      FilterChip(
        selected = activeTab == "SUB_DEALER",
        onClick = { activeTab = "SUB_DEALER" },
        label = { Text("সাব-ডিলার তালিকা (${buyers.count { it.buyerType == "SUB_DEALER" }})") },
        modifier = Modifier.weight(1f).testTag("buyers_tab_subdealer"),
      )
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
      placeholder = { Text("নাম, মোবাইল, এনআইডি বা গ্রাম দিয়ে খুঁজুন") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("buyers_search_input"),
    )

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
      if (filtered.isEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, SlateBorder),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(Icons.Filled.PeopleOutline, contentDescription = null, tint = SlateMuted, modifier = Modifier.size(36.dp))
              Spacer(modifier = Modifier.height(6.dp))
              Text("কোনো ক্রেতা পাওয়া যায়নি", color = SlateMuted)
            }
          }
        }
      } else {
        items(filtered, key = { it.id }) { buyer ->
          Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, SlateBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectBuyerForLedger(buyer) }
              .testTag("buyer_card_${buyer.id}"),
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(buyer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text(
                    "${buyer.mobile} • ${buyer.villageOrBazar}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                  if (buyer.isIncomplete()) {
                    StatusBadge(
                      text = "তথ্য অসম্পূর্ণ",
                      containerColor = AmberSurface,
                      contentColor = AmberText,
                      borderColor = AmberBorder,
                    )
                  }
                  IconButton(onClick = {
                    editingBuyer = buyer
                    showFormDialog = true
                  }) {
                    Icon(Icons.Filled.Edit, contentDescription = "সম্পাদনা", tint = EmeraldPrimary)
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (buyer.buyerType == "FARMER") {
                    if (buyer.defaultCrop.isNotBlank()) {
                      "এনআইডি: ${buyer.nidOrLicense.ifBlank { "-" }} • ফসল: ${buyer.defaultCrop}"
                    } else {
                      "এনআইডি: ${buyer.nidOrLicense.ifBlank { "-" }} • পিতা: ${buyer.shopOrFatherName.ifBlank { "-" }}"
                    }
                  } else {
                    "দোকান: ${buyer.shopOrFatherName.ifBlank { "-" }} • এনআইডি: ${buyer.nidOrLicense.ifBlank { "-" }} • লাইসেন্স: ${buyer.licenseNo.ifBlank { "-" }}"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = SlateMuted,
                )
                if (buyer.totalDue > 0) {
                  StatusBadge(
                    text = "বাকি: ${Formatters.formatTaka(buyer.totalDue)}",
                    containerColor = CrimsonSurface,
                    contentColor = CrimsonText,
                    borderColor = CrimsonBorder,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showFormDialog) {
    BuyerRegistrationDialog(
      dealerUnion = dealer.unionName,
      initialBuyer = editingBuyer,
      defaultType = activeTab,
      onDismiss = { showFormDialog = false },
      onSave = { type, name, fatherOrShop, mobile, nid, license, village, crop, land, unit ->
        viewModel.saveOrUpdateBuyer(
          existingId = editingBuyer?.id,
          buyerType = type,
          name = name,
          shopOrFatherName = fatherOrShop,
          mobile = mobile,
          nidOrLicense = nid,
          licenseNo = license,
          villageOrBazar = village,
          unionName = dealer.unionName,
          defaultCrop = crop,
          defaultLandArea = land,
          defaultLandUnit = unit,
        ) { res ->
          if (res.isSuccess) showFormDialog = false else viewModel.notify(res.exceptionOrNull()?.message ?: "ত্রুটি")
        }
      },
    )
  }

  selectedBuyerForLedger?.let { buyer ->
    BuyerLifetimeLedgerDialog(
      buyer = buyer,
      viewModel = viewModel,
      onDismiss = { onSelectBuyerForLedger(null) },
    )
  }
}

@Composable
private fun BuyerRegistrationDialog(
  dealerUnion: String,
  initialBuyer: BuyerEntity?,
  defaultType: String,
  onDismiss: () -> Unit,
  onSave: (String, String, String, String, String, String, String, String, String, String) -> Unit,
) {
  var buyerType by remember { mutableStateOf(initialBuyer?.buyerType ?: defaultType) }
  var name by remember { mutableStateOf(initialBuyer?.name ?: "") }
  var fatherOrShop by remember { mutableStateOf(initialBuyer?.shopOrFatherName ?: "") }
  var mobile by remember { mutableStateOf(initialBuyer?.mobile ?: "") }
  var nidOrLicense by remember { mutableStateOf(initialBuyer?.nidOrLicense ?: "") }
  var licenseNo by remember { mutableStateOf(initialBuyer?.licenseNo ?: "") }
  var village by remember { mutableStateOf(initialBuyer?.villageOrBazar ?: "") }
  val crop = initialBuyer?.defaultCrop ?: ""
  val land = initialBuyer?.defaultLandArea ?: ""
  val landUnit = initialBuyer?.defaultLandUnit ?: "শতক"
  var scanCounter by remember { mutableIntStateOf(0) }
  var ocrNote by remember { mutableStateOf<String?>(null) }
  var validationError by remember { mutableStateOf<String?>(null) }

  var capturedNidUriString by rememberSaveable { mutableStateOf<String?>(null) }
  val capturedNidUri = capturedNidUriString?.let { Uri.parse(it) }
  var showCameraDialog by remember { mutableStateOf(false) }

  fun applySimulatedOcr() {
    val result = NidOcrSimulator.simulateScanFromCapturedPhoto(scanCounter++)
    if (name.isBlank()) name = result.name
    if (fatherOrShop.isBlank()) fatherOrShop = result.fatherName
    nidOrLicense = result.nidNumber
    if (village.isBlank()) village = result.village
    ocrNote = "NID স্ক্যান সফল! এনআইডি (${result.nidNumber}) অটো-ফিল হয়েছে।"
  }

  val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
    if (uri != null) {
      capturedNidUriString = uri.toString()
      applySimulatedOcr()
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initialBuyer == null) "নতুন ক্রেতা নিবন্ধন" else "ক্রেতার তথ্য হালনাগাদ", fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (initialBuyer == null) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = buyerType == "FARMER", onClick = { buyerType = "FARMER" }, label = { Text("কৃষক") })
            FilterChip(selected = buyerType == "SUB_DEALER", onClick = { buyerType = "SUB_DEALER" }, label = { Text("সাব-ডিলার") })
          }
        }

        // NID Camera Scan
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
          FilledTonalButton(
            onClick = { showCameraDialog = true },
            modifier = Modifier.weight(1f).testTag("nid_camera_scan_button"),
          ) {
            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("NID ক্যামেরা স্ক্যান", style = MaterialTheme.typography.labelSmall)
          }
          OutlinedButton(
            onClick = {
              pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("গ্যালারি OCR", style = MaterialTheme.typography.labelSmall)
          }
        }
        if (capturedNidUri != null) {
          AsyncImage(
            model = capturedNidUri,
            contentDescription = "NID কার্ডের ছবি",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(8.dp)),
          )
        }
        ocrNote?.let {
          Surface(color = SoftMint, shape = RoundedCornerShape(8.dp)) {
            Text(it, style = MaterialTheme.typography.labelSmall, color = EmeraldDark, modifier = Modifier.padding(8.dp))
          }
        }

        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("নাম *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("মোবাইল নম্বর *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
          value = village,
          onValueChange = { village = it },
          label = { Text(if (buyerType == "FARMER") "গ্রাম * (ইউনিয়ন: $dealerUnion)" else "ইউনিয়ন / বাজার *") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = fatherOrShop,
          onValueChange = { fatherOrShop = it },
          label = { Text(if (buyerType == "FARMER") "পিতার নাম *" else "দোকানের নাম (ঐচ্ছিক)") },
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = nidOrLicense,
          onValueChange = { nidOrLicense = it },
          label = { Text(if (buyerType == "FARMER") "এনআইডি নম্বর *" else "এনআইডি নম্বর (ঐচ্ছিক)") },
          modifier = Modifier.fillMaxWidth().testTag("buyer_nid_input"),
        )
        if (buyerType == "SUB_DEALER") {
          OutlinedTextField(
            value = licenseNo,
            onValueChange = { licenseNo = it },
            label = { Text("লাইসেন্স নম্বর (ঐচ্ছিক)") },
            modifier = Modifier.fillMaxWidth().testTag("buyer_license_input"),
          )
        }
        validationError?.let { err ->
          Surface(color = CrimsonSurface, border = BorderStroke(1.dp, CrimsonBorder), shape = RoundedCornerShape(8.dp)) {
            Text(err, style = MaterialTheme.typography.labelSmall, color = CrimsonText, modifier = Modifier.padding(8.dp))
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        if (buyerType == "FARMER" && (name.isBlank() || mobile.isBlank() || village.isBlank() || fatherOrShop.isBlank() || nidOrLicense.isBlank())) {
          validationError = "কৃষকের কোনো তথ্য ঐচ্ছিক নয়—নাম, মোবাইল, গ্রাম, পিতার নাম ও এনআইডি সবগুলো পূরণ করুন।"
        } else {
          validationError = null
          onSave(buyerType, name, fatherOrShop, mobile, nidOrLicense, licenseNo, village, crop, land, landUnit)
        }
      }) {
        Text("সংরক্ষণ")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
  )

  if (showCameraDialog) {
    InAppCameraDialog(
      title = "NID কার্ডের ছবি তুলুন",
      filePrefix = "nid",
      onDismiss = { showCameraDialog = false },
      onPhotoCaptured = { uri ->
        capturedNidUriString = uri.toString()
        showCameraDialog = false
        applySimulatedOcr()
      },
    )
  }
}

@Composable
fun BuyerLifetimeLedgerDialog(
  buyer: BuyerEntity,
  viewModel: AppViewModel,
  onDismiss: () -> Unit,
) {
  val buyerSales by viewModel.observeBuyerSales(buyer.id).collectAsStateWithLifecycle(initialValue = emptyList())
  val editLogs by viewModel.observeBuyerEditLogs(buyer.id).collectAsStateWithLifecycle(initialValue = emptyList())

  val totalUrea = buyerSales.sumOf { it.ureaBags }
  val totalTsp = buyerSales.sumOf { it.tspBags }
  val totalDap = buyerSales.sumOf { it.dapBags }
  val totalMop = buyerSales.sumOf { it.mopBags }
  val bySeason = buyerSales.groupBy { it.season }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("লাইফটাইম লেজার: ${buyer.name}", fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          "মোবাইল: ${buyer.mobile} | ঠিকানা: ${buyer.villageOrBazar} | মোট বকেয়া: ${Formatters.formatTaka(buyer.totalDue)}",
          style = MaterialTheme.typography.bodySmall,
          color = SlateMuted,
        )

        Surface(color = SoftMint, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("সর্বমোট ক্রয়কৃত সার (বস্তা)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = EmeraldDark)
            Text("ইউরিয়া: $totalUrea | টিএসপি: $totalTsp | ডিএপি: $totalDap | এমওপি: $totalMop", style = MaterialTheme.typography.bodySmall)
          }
        }

        if (bySeason.isNotEmpty()) {
          Text("মৌসুম ভিত্তিক সার বিবরণ:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          bySeason.forEach { (season, list) ->
            val bags = list.sumOf { it.ureaBags + it.tspBags + it.dapBags + it.mopBags }
            val amt = list.sumOf { it.totalAmount }
            Text("• $season: $bags বস্তা (${Formatters.formatTaka(amt)})", style = MaterialTheme.typography.bodySmall)
          }
        }

        Text("সম্পূর্ণ মেমো ইতিহাস (${buyerSales.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        buyerSales.forEach { s ->
          Surface(color = AppBackground, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(8.dp)) {
              Text("${s.memoNo} (${s.saleDateDisplay}) • ${Formatters.formatTaka(s.totalAmount)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Text("U:${s.ureaBags} T:${s.tspBags} D:${s.dapBags} M:${s.mopBags} | বাকি: ${Formatters.formatTaka(s.dueAmount)}", style = MaterialTheme.typography.bodySmall)
            }
          }
        }

        if (editLogs.isNotEmpty()) {
          Text("তথ্য পরিবর্তনের ইতিহাস (Edit Log)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          editLogs.forEach { log ->
            Text("• ${Formatters.formatDateTime(log.editedAt)}: ${log.summary}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
          }
        }
      }
    },
    confirmButton = { Button(onClick = onDismiss) { Text("বন্ধ করুন") } },
  )
}
