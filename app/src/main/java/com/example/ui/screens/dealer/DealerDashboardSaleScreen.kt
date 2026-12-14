package com.example.ui.screens.dealer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.AppViewModel
import com.example.ui.components.SignaturePadCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StockKpiGrid
import com.example.ui.theme.*
import com.example.util.Formatters
import com.example.util.PdfReportGenerator
import com.example.util.SignatureCodec
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DealerDashboardSaleScreen(
  dealer: UserAccountEntity,
  config: DealerConfigEntity?,
  stocks: List<FertilizerStockEntity>,
  buyers: List<BuyerEntity>,
  sales: List<SaleEntity>,
  tickerNowMs: Long,
  viewModel: AppViewModel,
  onOpenBuyerLedger: (BuyerEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val todayDisp = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()) }
  val todaysSales = remember(sales, todayDisp) { sales.filter { it.saleDateDisplay == todayDisp } }

  // 5-Step Sale Wizard State
  var currentStep by remember { mutableIntStateOf(1) }
  var isBuyerDetailsExpanded by remember { mutableStateOf(false) }
  var buyerType by remember { mutableStateOf("FARMER") } // FARMER or SUB_DEALER
  var searchQuery by remember { mutableStateOf("") }
  var matchedBuyerId by remember { mutableStateOf<Long?>(null) }

  var buyerName by remember { mutableStateOf("") }
  var fatherOrShop by remember { mutableStateOf("") }
  var mobile by remember { mutableStateOf("") }
  var nidOrLicense by remember { mutableStateOf("") }
  var licenseNo by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var season by remember { mutableStateOf("রবি") }
  var crop by remember { mutableStateOf("ধান") }
  var landArea by remember { mutableStateOf("") }
  var landUnit by remember { mutableStateOf("শতক") }

  var ureaQty by remember { mutableStateOf("0") }
  var tspQty by remember { mutableStateOf("0") }
  var dapQty by remember { mutableStateOf("0") }
  var mopQty by remember { mutableStateOf("0") }
  var paymentMode by remember { mutableStateOf("FULL_CASH") } // FULL_CASH, FULL_DUE, PARTIAL
  var partialPaidInput by remember { mutableStateOf("0") }
  var signatureAuthMode by remember { mutableStateOf("SIGNATURE") } // SIGNATURE, FINGERPRINT, SKIP
  var signatureSkipped by remember { mutableStateOf(false) }
  var signatureData by remember { mutableStateOf("") }

  var receiptType by remember { mutableStateOf<String?>(null) } // POS, HW, DIG (null until user chooses)
  var memoNo by remember { mutableStateOf("") }
  var otpCode by remember { mutableStateOf("") }
  var handwrittenNote by remember { mutableStateOf("") }
  var showFullMemoPreviewDialog by remember { mutableStateOf(false) }
  var isDuplicateMemo by remember { mutableStateOf(false) }
  var formError by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(receiptType, config?.lastPosSerial, config?.lastDigSerial) {
    val cfg = config ?: return@LaunchedEffect
    when (receiptType) {
      "POS" -> memoNo = "POS-${cfg.lastPosSerial + 1}"
      "HW" -> if (memoNo.startsWith("POS-") || memoNo.startsWith("DIG-")) memoNo = ""
      "DIG" -> {
        memoNo = "DIG-${cfg.lastDigSerial + 1}"
        if (otpCode.isBlank()) otpCode = ((1000..9999).random()).toString()
      }
      else -> memoNo = ""
    }
  }

  LaunchedEffect(memoNo) {
    if (memoNo.isNotBlank()) {
      isDuplicateMemo = viewModel.repository.checkDuplicateMemo(dealer.id, memoNo)
    } else {
      isDuplicateMemo = false
    }
  }

  val cfg = config ?: DealerConfigEntity(dealerId = dealer.id)
  val uInt = ureaQty.toIntOrNull()?.coerceAtLeast(0) ?: 0
  val tInt = tspQty.toIntOrNull()?.coerceAtLeast(0) ?: 0
  val dInt = dapQty.toIntOrNull()?.coerceAtLeast(0) ?: 0
  val mInt = mopQty.toIntOrNull()?.coerceAtLeast(0) ?: 0

  val calculatedTotal = if (buyerType == "FARMER") {
    uInt * cfg.ureaRetailRate + tInt * cfg.tspRetailRate + dInt * cfg.dapRetailRate + mInt * cfg.mopRetailRate
  } else {
    uInt * cfg.ureaWholesaleRate + tInt * cfg.tspWholesaleRate + dInt * cfg.dapWholesaleRate + mInt * cfg.mopWholesaleRate
  }
  val previewPaidAmount = when (paymentMode) {
    "FULL_CASH" -> calculatedTotal
    "FULL_DUE" -> 0.0
    else -> (partialPaidInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, calculatedTotal)
  }
  val previewDueAmount = (calculatedTotal - previewPaidAmount).coerceAtLeast(0.0)

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top 4 KPI Cards (Urea, TSP, DAP, MOP in Bags & Tons)
    Text("লাইভ গোডাউন মজুদ (১ টন = ২০ বস্তা)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    StockKpiGrid(stocks = stocks)

    // Today's Sales / Cash / Due Summary Row
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
      SummaryMiniCard("আজকের মোট বিক্রয়", Formatters.formatTaka(todaysSales.sumOf { it.totalAmount }), EmeraldPrimary, Modifier.weight(1f))
      SummaryMiniCard("নগদ আদায়", Formatters.formatTaka(todaysSales.sumOf { it.paidAmount }), BlueText, Modifier.weight(1f))
      SummaryMiniCard("আজকের বাকি", Formatters.formatTaka(todaysSales.sumOf { it.dueAmount }), AmberText, Modifier.weight(1f))
    }

    // 5-Step Sale Flow Card
    Card(
      colors = CardDefaults.cardColors(containerColor = CardWhite),
      border = BorderStroke(1.5.dp, MintBorder),
      elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("৫-ধাপ সার বিক্রয় ফরম", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EmeraldDark)
          StatusBadge(text = "ধাপ $currentStep / ৫")
        }

        // Show 5 step tabs once buyer details are revealed (or in Steps 2-5)
        if (isBuyerDetailsExpanded || currentStep != 1) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          ) {
            listOf(
              1 to "১. ক্রেতা",
              2 to "২. সার ও পেমেন্ট",
              3 to "৩. স্বাক্ষর/টিপসই",
              4 to "৪. প্রিভিউ",
              5 to "৫. মেমো",
            ).forEach { (stepNum, stepLabel) ->
              FilterChip(
                selected = currentStep == stepNum,
                onClick = {
                  formError = null
                  val step1Error = if (buyerType == "FARMER") {
                    if (buyerName.isBlank() || mobile.isBlank() || nidOrLicense.isBlank() || fatherOrShop.isBlank() || address.isBlank() || season.isBlank() || crop.isBlank() || landArea.isBlank()) {
                      "কৃষকের কোনো তথ্য ঐচ্ছিক নয়—ধাপ ১-এ সবগুলো তথ্য পূরণ করুন।"
                    } else null
                  } else {
                    if (buyerName.isBlank() || mobile.isBlank() || address.isBlank()) {
                      "ধাপ ১-এ সাব-ডিলারের নাম, মোবাইল নম্বর ও ইউনিয়ন/বাজার দিন।"
                    } else null
                  }
                  val step3Error = when (signatureAuthMode) {
                    "SIGNATURE" -> if (!SignatureCodec.hasVectorSignature(signatureData)) "প্রথমে ধাপ ৩-এ ই-স্বাক্ষর দিন অথবা 'দরকার নাই (স্কিপ)' নির্বাচন করুন।" else null
                    "FINGERPRINT" -> if (!SignatureCodec.isFingerprintVerified(signatureData)) "প্রথমে ধাপ ৩-এ টিপসই নিন অথবা 'দরকার নাই (স্কিপ)' নির্বাচন করুন।" else null
                    else -> {
                      signatureSkipped = true
                      null
                    }
                  }
                  when {
                    stepNum <= currentStep -> currentStep = stepNum
                    stepNum >= 2 && step1Error != null -> formError = step1Error
                    stepNum >= 3 && uInt + tInt + dInt + mInt <= 0 -> formError = "প্রথমে ধাপ ২-এ কমপক্ষে ১ বস্তা সার যোগ করুন।"
                    stepNum >= 4 && step3Error != null -> formError = step3Error
                    else -> currentStep = stepNum
                  }
                },
                label = {
                  Text(
                    text = stepLabel,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                  )
                },
                modifier = Modifier.testTag("sale_step_tab_$stepNum"),
              )
            }
          }
        }

        val recentThreeCustomers = remember(sales, buyers) {
          val seenIds = mutableSetOf<Long>()
          val picked = mutableListOf<Pair<BuyerEntity, SaleEntity?>>()
          for (s in sales) {
            if (seenIds.add(s.buyerId)) {
              val b = buyers.firstOrNull { it.id == s.buyerId } ?: BuyerEntity(
                id = s.buyerId,
                dealerId = s.dealerId,
                buyerType = s.buyerType,
                name = s.buyerName,
                shopOrFatherName = s.fatherOrShopName,
                mobile = s.mobile,
                nidOrLicense = s.nidOrLicense,
                licenseNo = s.licenseNo,
                villageOrBazar = s.address,
                defaultCrop = s.crop,
              )
              picked.add(b to s)
              if (picked.size >= 3) break
            }
          }
          if (picked.size < 3) {
            for (b in buyers) {
              if (seenIds.add(b.id)) {
                picked.add(b to null)
                if (picked.size >= 3) break
              }
            }
          }
          picked
        }

        fun selectExistingBuyer(b: BuyerEntity) {
          matchedBuyerId = b.id
          buyerType = b.buyerType
          buyerName = b.name
          fatherOrShop = b.shopOrFatherName
          mobile = b.mobile
          nidOrLicense = b.nidOrLicense
          licenseNo = b.licenseNo
          address = b.villageOrBazar
          crop = b.defaultCrop.ifBlank { "ধান" }
          landArea = b.defaultLandArea
          landUnit = b.defaultLandUnit.ifBlank { "শতক" }
          isBuyerDetailsExpanded = true
          formError = null
        }

        fun executeBuyerSearch() {
          val q = searchQuery.trim()
          if (q.isBlank()) {
            viewModel.notify("খুঁজতে নাম, মোবাইল, এনআইডি বা লাইসেন্স লিখুন অথবা নিচের তালিকায় ট্যাপ করুন।")
            return
          }
          scope.launch {
            val repoExact = viewModel.repository.findBuyerByMobileOrNid(dealer.id, q)
            val exactMatch = repoExact ?: buyers.firstOrNull {
              it.mobile.equals(q, ignoreCase = true) ||
                it.nidOrLicense.equals(q, ignoreCase = true) ||
                it.licenseNo.equals(q, ignoreCase = true) ||
                it.name.equals(q, ignoreCase = true)
            }
            if (exactMatch != null) {
              selectExistingBuyer(exactMatch)
              viewModel.notify("সংরক্ষিত ক্রেতার তথ্য পাওয়া গেছে!")
              return@launch
            }
            val partialMatches = buyers.filter {
              it.name.contains(q, ignoreCase = true) ||
                it.mobile.contains(q, ignoreCase = true) ||
                it.nidOrLicense.contains(q, ignoreCase = true) ||
                it.licenseNo.contains(q, ignoreCase = true) ||
                it.villageOrBazar.contains(q, ignoreCase = true)
            }
            when {
              partialMatches.size == 1 -> {
                selectExistingBuyer(partialMatches.first())
                viewModel.notify("সংরক্ষিত ক্রেতার তথ্য পাওয়া গেছে!")
              }
              partialMatches.size > 1 -> {
                viewModel.notify("একাধিক ক্রেতা পাওয়া গেছে—নিচের তালিকা থেকে নির্বাচন করুন।")
              }
              else -> {
                matchedBuyerId = null
                isBuyerDetailsExpanded = false
                viewModel.notify("কোনো কৃষক বা ক্রেতার তথ্য পাওয়া যায়নি।")
              }
            }
          }
        }

        when (currentStep) {
          1 -> {
            if (!isBuyerDetailsExpanded) {
              // Initial Clean State: Search Bar + Last 3 Farmers / Dealers ONLY
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                  value = searchQuery,
                  onValueChange = { searchQuery = it },
                  label = { Text("নাম, মোবাইল বা এনআইডি দিয়ে খুঁজুন") },
                  singleLine = true,
                  trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                      IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Clear, contentDescription = "মুছুন")
                      }
                    }
                  },
                  keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                  keyboardActions = KeyboardActions(onSearch = { executeBuyerSearch() }),
                  modifier = Modifier.weight(1f).testTag("sale_buyer_search"),
                )
                FilledTonalButton(
                  onClick = { executeBuyerSearch() },
                  modifier = Modifier.testTag("sale_buyer_search_btn"),
                ) {
                  Icon(Icons.Filled.Search, contentDescription = "খুঁজুন")
                }
              }

              val trimmed = searchQuery.trim()
              if (trimmed.isNotBlank()) {
                val matchedList = remember(trimmed, buyers) {
                  buyers.filter {
                    it.name.contains(trimmed, ignoreCase = true) ||
                      it.mobile.contains(trimmed, ignoreCase = true) ||
                      it.nidOrLicense.contains(trimmed, ignoreCase = true) ||
                      it.licenseNo.contains(trimmed, ignoreCase = true) ||
                      it.villageOrBazar.contains(trimmed, ignoreCase = true)
                  }.take(5)
                }
                if (matchedList.isNotEmpty()) {
                  Text("খুঁজে পাওয়া ক্রেতা (${matchedList.size} জন):", style = MaterialTheme.typography.labelSmall, color = EmeraldDark, fontWeight = FontWeight.Bold)
                  matchedList.forEach { b ->
                    Surface(
                      color = SoftMint,
                      border = BorderStroke(1.dp, MintBorder),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectExistingBuyer(b) }
                        .testTag("sale_search_result_${b.id}"),
                    ) {
                      Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(b.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                          Text("${b.mobile} • ${b.villageOrBazar.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                        }
                        StatusBadge(text = if (b.buyerType == "FARMER") "কৃষক" else "সাব-ডিলার")
                      }
                    }
                  }
                } else {
                  Text(
                    text = "কোনো কৃষক বা ক্রেতার তথ্য পাওয়া যায়নি।",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                    modifier = Modifier.padding(vertical = 4.dp).testTag("sale_buyer_not_found"),
                  )
                }
              } else {
                Text("সর্বশেষ ৩টি বিক্রয়ের কৃষক / ডিলার:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = SlateInk)
                if (recentThreeCustomers.isEmpty()) {
                  Text("এখনো কোনো পূর্ববর্তী ক্রেতা নেই—উপরে সার্চ বারে তথ্য লিখে শুরু করুন।", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                } else {
                  recentThreeCustomers.forEachIndexed { idx, (b, lastSale) ->
                    Surface(
                      color = AppBackground,
                      border = BorderStroke(1.dp, SlateBorder),
                      shape = RoundedCornerShape(10.dp),
                      modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectExistingBuyer(b) }
                        .testTag("recent_customer_pick_$idx"),
                    ) {
                      Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                          Text(b.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SlateInk)
                          Text(
                            text = buildString {
                              append(b.mobile)
                              if (b.villageOrBazar.isNotBlank()) append(" • ${b.villageOrBazar}")
                              if (lastSale != null) append(" • ${lastSale.memoNo}")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMuted,
                          )
                        }
                        StatusBadge(
                          text = if (b.buyerType == "FARMER") "কৃষক" else "সাব-ডিলার",
                          containerColor = if (b.buyerType == "FARMER") SoftMint else BlueSurface,
                          contentColor = if (b.buyerType == "FARMER") EmeraldDark else BlueText,
                          borderColor = if (b.buyerType == "FARMER") MintBorder else BlueBorder,
                        )
                      }
                    }
                  }
                }
              }
            } else {
              // Expanded State: Revealed after Search or Selecting from Last 3
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("ধাপ ১: ক্রেতা, মৌসুম ও ফসলের তথ্য", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                TextButton(
                  onClick = {
                    isBuyerDetailsExpanded = false
                    formError = null
                  },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                  modifier = Modifier.testTag("sale_reset_buyer_search"),
                ) {
                  Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text("অন্য ক্রেতা খুঁজুন", style = MaterialTheme.typography.labelSmall)
                }
              }

              // Buyer Type Toggle (revealed only after search/selection)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilterChip(
                  selected = buyerType == "FARMER",
                  onClick = { buyerType = "FARMER"; matchedBuyerId = null },
                  label = { Text("কৃষক (Farmer)") },
                  leadingIcon = { if (buyerType == "FARMER") Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                  modifier = Modifier.weight(1f).testTag("sale_toggle_farmer"),
                )
                FilterChip(
                  selected = buyerType == "SUB_DEALER",
                  onClick = { buyerType = "SUB_DEALER"; matchedBuyerId = null },
                  label = { Text("সাব-ডিলার (Sub-Dealer)") },
                  leadingIcon = { if (buyerType == "SUB_DEALER") Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) },
                  modifier = Modifier.weight(1f).testTag("sale_toggle_subdealer"),
                )
              }

              OutlinedTextField(
                value = buyerName,
                onValueChange = { buyerName = it },
                label = { Text(if (buyerType == "FARMER") "কৃষকের নাম *" else "সাব-ডিলারের নাম *") },
                modifier = Modifier.fillMaxWidth().testTag("sale_buyer_name"),
              )
              if (buyerType == "FARMER") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("মোবাইল নম্বর *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f).testTag("sale_buyer_mobile"),
                  )
                  OutlinedTextField(
                    value = nidOrLicense,
                    onValueChange = { nidOrLicense = it },
                    label = { Text("এনআইডি নম্বর *") },
                    modifier = Modifier.weight(1f),
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = fatherOrShop,
                    onValueChange = { fatherOrShop = it },
                    label = { Text("পিতার নাম *") },
                    modifier = Modifier.weight(1f),
                  )
                  OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("গ্রাম / পাড়া *") },
                    modifier = Modifier.weight(1f).testTag("sale_buyer_address"),
                  )
                }
              } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("মোবাইল নম্বর *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f).testTag("sale_buyer_mobile"),
                  )
                  OutlinedTextField(
                    value = fatherOrShop,
                    onValueChange = { fatherOrShop = it },
                    label = { Text("দোকানের নাম (ঐচ্ছিক)") },
                    modifier = Modifier.weight(1f),
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(
                    value = nidOrLicense,
                    onValueChange = { nidOrLicense = it },
                    label = { Text("এনআইডি নম্বর (ঐচ্ছিক)") },
                    modifier = Modifier.weight(1f).testTag("sale_subdealer_nid"),
                  )
                  OutlinedTextField(
                    value = licenseNo,
                    onValueChange = { licenseNo = it },
                    label = { Text("লাইসেন্স নম্বর (ঐচ্ছিক)") },
                    modifier = Modifier.weight(1f).testTag("sale_subdealer_license"),
                  )
                }
                OutlinedTextField(
                  value = address,
                  onValueChange = { address = it },
                  label = { Text("ইউনিয়ন / বাজার *") },
                  modifier = Modifier.fillMaxWidth().testTag("sale_buyer_address"),
                )
              }

              // Season selector (both Farmer & Sub-Dealer)
              Text("মৌসুম নির্বাচন করুন:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("রবি", "খরিপ-১", "খরিপ-২").forEach { s ->
                  FilterChip(
                    selected = season == s,
                    onClick = { season = s },
                    label = { Text(s) },
                  )
                }
              }

              // Crop & Land only for Farmers
              if (buyerType == "FARMER") {
                Text("ফসল নির্বাচন করুন:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(
                  modifier = Modifier.horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  listOf("ধান", "গম", "ভুট্টা", "আলু", "শাকসবজি", "অন্যান্য").forEach { c ->
                    FilterChip(
                      selected = crop == c,
                      onClick = { crop = c },
                      label = { Text(c) },
                    )
                  }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                  OutlinedTextField(
                    value = landArea,
                    onValueChange = { landArea = it },
                    label = { Text("জমির পরিমাণ *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                  )
                  listOf("শতক", "একর").forEach { unit ->
                    FilterChip(
                      selected = landUnit == unit,
                      onClick = { landUnit = unit },
                      label = { Text(unit) },
                    )
                  }
                }
              }

              Button(
                onClick = {
                  if (buyerType == "FARMER") {
                    if (buyerName.isBlank() || mobile.isBlank() || nidOrLicense.isBlank() || fatherOrShop.isBlank() || address.isBlank() || season.isBlank() || crop.isBlank() || landArea.isBlank()) {
                      val msg = "কৃষকের কোনো তথ্য ঐচ্ছিক নয়—নাম, মোবাইল, এনআইডি, পিতার নাম, গ্রাম, মৌসুম, ফসল ও জমির পরিমাণ সবগুলো পূরণ করুন।"
                      formError = msg
                      viewModel.notify(msg)
                    } else {
                      formError = null
                      currentStep = 2
                    }
                  } else if (buyerName.isBlank() || mobile.isBlank() || address.isBlank()) {
                    val msg = "সাব-ডিলারের নাম, মোবাইল নম্বর ও ইউনিয়ন/বাজার দিন।"
                    formError = msg
                    viewModel.notify(msg)
                  } else {
                    formError = null
                    currentStep = 2
                  }
                },
                modifier = Modifier.fillMaxWidth().testTag("sale_next_step1"),
              ) {
                Text("পরবর্তী ধাপ (সার ও পেমেন্ট)")
              }
            }
          }

          2 -> {
            Text(
              text = if (buyerType == "FARMER") "ধাপ ২: সারের পরিমাণ (সরকারি খুচরা রেট)" else "ধাপ ২: সারের পরিমাণ (সাব-ডিলার পাইকারি রেট)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            val rateLabelU = if (buyerType == "FARMER") cfg.ureaRetailRate.toInt() else cfg.ureaWholesaleRate.toInt()
            val rateLabelT = if (buyerType == "FARMER") cfg.tspRetailRate.toInt() else cfg.tspWholesaleRate.toInt()
            val rateLabelD = if (buyerType == "FARMER") cfg.dapRetailRate.toInt() else cfg.dapWholesaleRate.toInt()
            val rateLabelM = if (buyerType == "FARMER") cfg.mopRetailRate.toInt() else cfg.mopWholesaleRate.toInt()

            val stockMap = remember(stocks) { stocks.associateBy { it.fertilizerType } }
            FertilizerQtyStepperRow(
              label = "ইউরিয়া (Urea)",
              ratePerBag = rateLabelU,
              availableBags = stockMap["UREA"]?.currentBags ?: 0,
              qtyText = ureaQty,
              onQtyChange = { ureaQty = it },
              testTagPrefix = "sale_qty_urea",
            )
            FertilizerQtyStepperRow(
              label = "টিএসপি (TSP)",
              ratePerBag = rateLabelT,
              availableBags = stockMap["TSP"]?.currentBags ?: 0,
              qtyText = tspQty,
              onQtyChange = { tspQty = it },
              testTagPrefix = "sale_qty_tsp",
            )
            FertilizerQtyStepperRow(
              label = "ডিএপি (DAP)",
              ratePerBag = rateLabelD,
              availableBags = stockMap["DAP"]?.currentBags ?: 0,
              qtyText = dapQty,
              onQtyChange = { dapQty = it },
              testTagPrefix = "sale_qty_dap",
            )
            FertilizerQtyStepperRow(
              label = "এমওপি (MOP)",
              ratePerBag = rateLabelM,
              availableBags = stockMap["MOP"]?.currentBags ?: 0,
              qtyText = mopQty,
              onQtyChange = { mopQty = it },
              testTagPrefix = "sale_qty_mop",
            )

            Surface(
              color = SoftMint,
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MintBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("মোট বস্তা: ${uInt + tInt + dInt + mInt} টি", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("মোট বিল: ${Formatters.formatTaka(calculatedTotal)}", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
              }
            }

            Text("পেমেন্ট ধরন:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              listOf("FULL_CASH" to "সম্পূর্ণ নগদ", "FULL_DUE" to "সম্পূর্ণ বাকি", "PARTIAL" to "আংশিক জমা").forEach { (mode, label) ->
                FilterChip(
                  selected = paymentMode == mode,
                  onClick = { paymentMode = mode },
                  label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                  modifier = Modifier.weight(1f),
                )
              }
            }

            if (paymentMode == "PARTIAL") {
              OutlinedTextField(
                value = partialPaidInput,
                onValueChange = { partialPaidInput = it },
                label = { Text("নগদ জমার পরিমাণ (টাকা)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
              )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(onClick = { currentStep = 1 }, modifier = Modifier.weight(1f)) {
                Text("পূর্ববর্তী (ক্রেতা)")
              }
              Button(
                onClick = {
                  if (uInt + tInt + dInt + mInt <= 0) {
                    formError = "কমপক্ষে ১ বস্তা সার যোগ করুন।"
                  } else {
                    formError = null
                    currentStep = 3
                  }
                },
                modifier = Modifier.weight(1f).testTag("sale_next_step2"),
              ) {
                Text("পরবর্তী (স্বাক্ষর/টিপসই)")
              }
            }
          }

          3 -> {
            Text(
              text = "ধাপ ৩: ক্রেতার স্বাক্ষর / টিপসই / স্কিপ",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )

            // 3 Authentication Options: E-Signature, Fingerprint, or Skip
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              val authOptions = listOf(
                Triple("SIGNATURE", "ই-স্বাক্ষর", Icons.Filled.Draw),
                Triple("FINGERPRINT", "টিপসই / ফিঙ্গার", Icons.Filled.Fingerprint),
                Triple("SKIP", "দরকার নাই (স্কিপ)", Icons.Filled.SkipNext),
              )
              authOptions.forEach { (code, label, icon) ->
                val isSelected = signatureAuthMode == code
                Surface(
                  color = if (isSelected) EmeraldPrimary else AppBackground,
                  border = BorderStroke(1.5.dp, if (isSelected) EmeraldPrimary else SlateBorder),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .clickable {
                      formError = null
                      signatureAuthMode = code
                      when (code) {
                        "SKIP" -> {
                          signatureSkipped = true
                          signatureData = ""
                        }
                        "FINGERPRINT" -> {
                          signatureSkipped = false
                          if (!SignatureCodec.isFingerprintVerified(signatureData)) {
                            signatureData = ""
                          }
                        }
                        else -> {
                          signatureSkipped = false
                          if (SignatureCodec.isFingerprintVerified(signatureData)) {
                            signatureData = ""
                          }
                        }
                      }
                    }
                    .testTag("sale_auth_mode_$code"),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = label,
                      tint = if (isSelected) CardWhite else EmeraldDark,
                      modifier = Modifier.size(20.dp),
                    )
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isSelected) CardWhite else SlateInk,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                      maxLines = 2,
                    )
                  }
                }
              }
            }

            when (signatureAuthMode) {
              "SIGNATURE" -> {
                SignaturePadCard(
                  isSkipped = signatureSkipped,
                  hasSignature = SignatureCodec.hasVectorSignature(signatureData),
                  onToggleSkip = { skip ->
                    if (skip) {
                      signatureAuthMode = "SKIP"
                      signatureSkipped = true
                      signatureData = ""
                    } else {
                      signatureSkipped = false
                    }
                  },
                  onSigned = {
                    signatureSkipped = false
                    signatureData = it
                  },
                )
              }
              "FINGERPRINT" -> {
                val fpVerified = SignatureCodec.isFingerprintVerified(signatureData)
                Surface(
                  color = if (fpVerified) SoftMint else SignaturePadBg,
                  border = BorderStroke(2.dp, EmeraldPrimary),
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text(
                      text = if (fpVerified) "টিপসই / ফিঙ্গারপ্রিন্ট যাচাই সম্পন্ন!" else "ক্রেতার আঙুলের ছাপ (টিপসই) নিন",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (fpVerified) EmeraldDark else SlateInk,
                    )
                    Surface(
                      color = if (fpVerified) EmeraldPrimary else CardWhite,
                      border = BorderStroke(2.dp, EmeraldPrimary),
                      shape = CircleShape,
                      modifier = Modifier
                        .size(84.dp)
                        .clickable {
                          formError = null
                          signatureSkipped = false
                          signatureData = SignatureCodec.FINGERPRINT_VERIFIED
                        }
                        .testTag("sale_fingerprint_tap_pad"),
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = Icons.Filled.Fingerprint,
                          contentDescription = "টিপসই স্ক্যান করুন",
                          tint = if (fpVerified) CardWhite else EmeraldPrimary,
                          modifier = Modifier.size(48.dp),
                        )
                      }
                    }
                    Text(
                      text = if (fpVerified) "টিপসই সংরক্ষিত হয়েছে — পরবর্তী ধাপে যেতে পারেন" else "উপরের ফিঙ্গারপ্রিন্ট আইকনে ট্যাপ করে টিপসই নিন",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (fpVerified) EmeraldDark else SlateMuted,
                      textAlign = TextAlign.Center,
                    )
                    if (fpVerified) {
                      TextButton(onClick = { signatureData = "" }) {
                        Text("পুনরায় টিপসই নিন")
                      }
                    }
                  }
                }
              }
              else -> {
                Surface(
                  color = SoftMint,
                  border = BorderStroke(1.dp, MintBorder),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                    Text(
                      text = "স্বাক্ষর/টিপসই দরকার নেই (স্কিপ) নির্বাচন করা হয়েছে। খাতা-৩ থেকে প্রয়োজনে পরেও স্বাক্ষর নেওয়া যাবে।",
                      style = MaterialTheme.typography.bodySmall,
                      color = EmeraldDark,
                    )
                  }
                }
              }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(onClick = { currentStep = 2 }, modifier = Modifier.weight(1f)) {
                Text("পূর্ববর্তী (সার)")
              }
              Button(
                onClick = {
                  when (signatureAuthMode) {
                    "SIGNATURE" -> {
                      if (!SignatureCodec.hasVectorSignature(signatureData)) {
                        formError = "আগে ই-স্বাক্ষর দিন অথবা 'দরকার নাই (স্কিপ)' নির্বাচন করুন।"
                        return@Button
                      }
                    }
                    "FINGERPRINT" -> {
                      if (!SignatureCodec.isFingerprintVerified(signatureData)) {
                        formError = "আগে টিপসই আইকনে ট্যাপ করে ফিঙ্গারপ্রিন্ট নিন অথবা 'দরকার নাই (স্কিপ)' নির্বাচন করুন।"
                        return@Button
                      }
                    }
                    else -> {
                      signatureSkipped = true
                    }
                  }
                  formError = null
                  currentStep = 4
                },
                modifier = Modifier.weight(1f).testTag("sale_next_step3"),
              ) {
                Text("পরবর্তী (প্রিভিউ)")
              }
            }
          }

          4 -> {
            Text(
              text = "ধাপ ৪: বিক্রয় ও তথ্যের পূর্ণ প্রিভিউ",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )

            SaleMemoPreviewCard(
              dealer = dealer,
              config = cfg,
              todayDisplay = todayDisp,
              receiptType = receiptType ?: "PREVIEW",
              memoNo = memoNo,
              buyerType = buyerType,
              buyerName = buyerName,
              fatherOrShop = fatherOrShop,
              mobile = mobile,
              nidOrLicense = nidOrLicense,
              licenseNo = licenseNo,
              address = address,
              season = season,
              crop = crop,
              landArea = landArea,
              landUnit = landUnit,
              ureaBags = uInt,
              tspBags = tInt,
              dapBags = dInt,
              mopBags = mInt,
              paymentMode = paymentMode,
              paidAmount = previewPaidAmount,
              dueAmount = previewDueAmount,
              totalAmount = calculatedTotal,
              signatureSkipped = signatureSkipped,
              signatureData = signatureData,
              handwrittenNote = handwrittenNote,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(onClick = { currentStep = 3 }, modifier = Modifier.weight(1f)) {
                Text("পূর্ববর্তী (স্বাক্ষর)")
              }
              Button(
                onClick = {
                  formError = null
                  currentStep = 5
                },
                modifier = Modifier.weight(1f).testTag("sale_next_step4"),
              ) {
                Text("পরবর্তী (মেমো অপশন)")
              }
            }
          }

          5 -> {
            Text(
              text = if (receiptType == null) "ধাপ ৫: মেমো ধরন বেছে নিন (৩টির যেকোনো ১টি)" else "ধাপ ৫: মেমো নিশ্চিত করে বিক্রয় সম্পন্ন",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )

            // 3 Separate Memo Options Side-by-Side: POS, Handwritten Memo, Mobile OTP
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
              val options = listOf(
                Triple("POS", "POS প্রিন্টার", Icons.Filled.ReceiptLong),
                Triple("HW", "হাতে লেখা মেমো", Icons.Filled.EditNote),
                Triple("DIG", "মোবাইল OTP", Icons.Filled.Sms),
              )
              options.forEach { (code, label, icon) ->
                val isSelected = receiptType == code
                Surface(
                  color = if (isSelected) EmeraldPrimary else AppBackground,
                  border = BorderStroke(1.5.dp, if (isSelected) EmeraldPrimary else SlateBorder),
                  shape = RoundedCornerShape(10.dp),
                  modifier = Modifier
                    .weight(1f)
                    .clickable {
                      formError = null
                      receiptType = code
                      if (code == "DIG" && otpCode.isBlank()) {
                        otpCode = ((1000..9999).random()).toString()
                      }
                    }
                    .testTag("sale_receipt_type_$code"),
                ) {
                  Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Icon(
                      imageVector = icon,
                      contentDescription = label,
                      tint = if (isSelected) CardWhite else EmeraldDark,
                      modifier = Modifier.size(20.dp),
                    )
                    Text(
                      text = label,
                      style = MaterialTheme.typography.labelSmall,
                      color = if (isSelected) CardWhite else SlateInk,
                      fontWeight = FontWeight.Bold,
                      textAlign = TextAlign.Center,
                      maxLines = 2,
                    )
                  }
                }
              }
            }

            val selectedType = receiptType
            if (selectedType == null) {
              Surface(
                color = SoftMint,
                border = BorderStroke(1.dp, MintBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = "উপরের POS প্রিন্টার, হাতে লেখা মেমো অথবা মোবাইল OTP—যেকোনো ১টি বেছে নিলে মেমো নম্বর ও বিক্রয় সম্পন্ন করার বাটন আসবে।",
                  style = MaterialTheme.typography.bodySmall,
                  color = EmeraldDark,
                  modifier = Modifier.padding(12.dp),
                )
              }
              OutlinedButton(onClick = { currentStep = 4 }, modifier = Modifier.fillMaxWidth()) {
                Text("পূর্ববর্তী (প্রিভিউ)")
              }
            } else {
              OutlinedTextField(
                value = memoNo,
                onValueChange = { memoNo = it },
                label = {
                  Text(if (selectedType == "HW") "কাগজের মেমো নম্বর লিখুন * (খাতায় তোলার জন্য)" else "মেমো / রিসিট নম্বর")
                },
                placeholder = {
                  if (selectedType == "HW") {
                    Text("কাগজের বইয়ের মেমো নম্বর লিখুন (যেমন: 412 বা HW-412)")
                  }
                },
                trailingIcon = {
                  if (memoNo.isNotEmpty()) {
                    IconButton(onClick = { memoNo = "" }) {
                      Icon(Icons.Filled.Clear, contentDescription = "মেমো নম্বর মুছুন")
                    }
                  }
                },
                supportingText = {
                  if (isDuplicateMemo) {
                    Text("সতর্কতা: এই মেমো নম্বরটি পূর্বে ব্যবহৃত হয়েছে!", color = CrimsonText)
                  } else if (selectedType == "HW") {
                    if (memoNo.isBlank()) {
                      Text("ডিজিটাল খাতায় রেকর্ড করতে কাগজের মেমোর নম্বরটি লিখুন", color = AmberText)
                    } else {
                      Text("ডিজিটাল খাতায় '${memoNo.trim()}' নামে সংরক্ষিত হবে", color = EmeraldDark)
                    }
                  } else if (selectedType == "DIG") {
                    Text("ক্রেতার মোবাইলে ($mobile) ডিজিটাল মেমো ও OTP কোড: $otpCode", color = EmeraldDark)
                  }
                },
                isError = isDuplicateMemo,
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("sale_memo_input"),
              )

              if (selectedType == "HW") {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  AssistChip(
                    onClick = { memoNo = "HW-${cfg.lastHwSerial + 1}" },
                    label = { Text("অটো-সিরিয়াল বসান: HW-${cfg.lastHwSerial + 1}", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("hw_serial_suggest_chip"),
                  )
                }
                OutlinedTextField(
                  value = handwrittenNote,
                  onValueChange = { handwrittenNote = it },
                  label = { Text("হাতে লেখা মেমো বই / পাতা নং বা মন্তব্য (ঐচ্ছিক)") },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("sale_hw_note_input"),
                )
              } else if (selectedType == "DIG") {
                Surface(
                  color = SoftMint,
                  border = BorderStroke(1.dp, EmeraldPrimary),
                  shape = RoundedCornerShape(8.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("ডিজিটাল মেমো OTP কোড: $otpCode", style = MaterialTheme.typography.titleSmall, color = EmeraldDark, fontWeight = FontWeight.Bold)
                      Text("মোবাইল: ${mobile.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                    }
                    TextButton(onClick = { otpCode = ((1000..9999).random()).toString() }) {
                      Text("নতুন OTP")
                    }
                  }
                }
              }

              OutlinedButton(
                onClick = { showFullMemoPreviewDialog = true },
                modifier = Modifier.fillMaxWidth().testTag("sale_pre_complete_preview_btn"),
              ) {
                Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = when (selectedType) {
                    "HW" -> "হাতে লেখা মেমো পূর্ণ প্রিভিউ ও খসড়া প্রিন্ট"
                    "DIG" -> "মোবাইল OTP মেমো পূর্ণ প্রিভিউ ও খসড়া প্রিন্ট"
                    else -> "POS মেমো পূর্ণ প্রিভিউ ও খসড়া প্রিন্ট"
                  },
                )
              }

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { currentStep = 4 }, modifier = Modifier.weight(1f)) {
                  Text("পূর্ববর্তী (প্রিভিউ)")
                }
                Button(
                  enabled = !isDuplicateMemo,
                  onClick = {
                    if (buyerType == "FARMER") {
                      if (buyerName.isBlank() || mobile.isBlank() || nidOrLicense.isBlank() || fatherOrShop.isBlank() || address.isBlank() || season.isBlank() || crop.isBlank() || landArea.isBlank()) {
                        val msg = "ধাপ ১-এ গিয়ে কৃষকের সবগুলো তথ্য (নাম, মোবাইল, এনআইডি, পিতার নাম, গ্রাম, মৌসুম, ফসল ও জমির পরিমাণ) পূরণ করুন।"
                        formError = msg
                        viewModel.notify(msg)
                        return@Button
                      }
                    } else if (buyerName.isBlank() || mobile.isBlank() || address.isBlank()) {
                      formError = "ধাপ ১-এ গিয়ে সাব-ডিলারের নাম, মোবাইল নম্বর ও ইউনিয়ন/বাজার দিন।"
                      viewModel.notify("ধাপ ১-এ সাব-ডিলারের তথ্য দিন।")
                      return@Button
                    }
                    if (uInt + tInt + dInt + mInt <= 0) {
                      formError = "ধাপ ২-এ গিয়ে কমপক্ষে ১ বস্তা সার নির্বাচন করুন।"
                      viewModel.notify("ধাপ ২-এ কমপক্ষে ১ বস্তা সার নির্বাচন করুন।")
                      return@Button
                    }
                    if (memoNo.isBlank()) {
                      formError = "ডিজিটাল খাতায় তোলার জন্য মেমো নম্বর লিখুন।"
                      viewModel.notify("মেমো নম্বর লিখুন।")
                      return@Button
                    }
                    viewModel.completeSale(
                      buyerType = buyerType,
                      existingBuyerId = matchedBuyerId,
                      buyerName = buyerName,
                      fatherOrShopName = fatherOrShop,
                      mobile = mobile,
                      nidOrLicense = nidOrLicense,
                      licenseNo = licenseNo,
                      address = address,
                      season = season,
                      crop = crop,
                      landArea = landArea,
                      landUnit = landUnit,
                      ureaBags = uInt,
                      tspBags = tInt,
                      dapBags = dInt,
                      mopBags = mInt,
                      paymentMode = paymentMode,
                      paidAmountInput = partialPaidInput.toDoubleOrNull() ?: 0.0,
                      signatureSkipped = signatureSkipped,
                      signatureData = signatureData,
                      receiptType = selectedType,
                      memoNo = memoNo,
                    ) { res ->
                      res.onSuccess {
                        // Reset wizard back to initial Search + Last 3 view
                        currentStep = 1
                        isBuyerDetailsExpanded = false
                        matchedBuyerId = null
                        searchQuery = ""
                        buyerName = ""
                        fatherOrShop = ""
                        mobile = ""
                        nidOrLicense = ""
                        licenseNo = ""
                        address = ""
                        landArea = ""
                        ureaQty = "0"
                        tspQty = "0"
                        dapQty = "0"
                        mopQty = "0"
                        partialPaidInput = "0"
                        receiptType = null
                        otpCode = ""
                        handwrittenNote = ""
                        signatureAuthMode = "SIGNATURE"
                        signatureSkipped = false
                        signatureData = ""
                        formError = null
                      }.onFailure { err ->
                        formError = err.message
                      }
                    }
                  },
                  modifier = Modifier.weight(1f).testTag("sale_complete_button"),
                ) {
                  Text("বিক্রয় সম্পন্ন করুন")
                }
              }
            }
          }
        }

        formError?.let {
          Surface(
            color = CrimsonSurface,
            border = BorderStroke(1.dp, CrimsonBorder),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = it,
              color = CrimsonText,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      }
    }
  }

  if (showFullMemoPreviewDialog && receiptType != null) {
    val activeType = receiptType!!
    val dialogExtraNote = if (activeType == "DIG") "OTP কোড: $otpCode (${mobile.ifBlank { "-" }})" else handwrittenNote
    val draftLand = if (buyerType == "SUB_DEALER" || landArea.isBlank()) "-" else "${landArea.trim()} $landUnit"
    val draftCrop = if (buyerType == "SUB_DEALER") "সাব-ডিলার বিতরণ" else crop
    val draftSale = SaleEntity(
      dealerId = dealer.id,
      serialNo = sales.size + 1,
      saleDateDisplay = todayDisp,
      memoNo = memoNo.ifBlank { "DRAFT" },
      receiptType = activeType,
      buyerId = matchedBuyerId ?: 0L,
      buyerType = buyerType,
      buyerName = buyerName.ifBlank { "-" },
      fatherOrShopName = fatherOrShop.ifBlank { "-" },
      nidOrLicense = nidOrLicense.ifBlank { "-" },
      licenseNo = if (buyerType == "SUB_DEALER") licenseNo.ifBlank { "-" } else "",
      mobile = mobile.ifBlank { "-" },
      address = address.ifBlank { "-" },
      season = season,
      crop = draftCrop,
      landDisplay = draftLand,
      ureaBags = uInt,
      tspBags = tInt,
      dapBags = dInt,
      mopBags = mInt,
      totalAmount = calculatedTotal,
      paidAmount = previewPaidAmount,
      dueAmount = previewDueAmount,
      paymentMode = paymentMode,
      signatureSkipped = signatureSkipped,
      signatureData = if (signatureSkipped) "স্কিপড" else signatureData.ifBlank { "অপেক্ষমাণ" },
    )
    AlertDialog(
      onDismissRequest = { showFullMemoPreviewDialog = false },
      title = {
        Text(
          text = when (activeType) {
            "HW" -> "হাতে লেখা মেমো (পূর্ণ প্রিভিউ)"
            "DIG" -> "মোবাইল OTP মেমো (পূর্ণ প্রিভিউ)"
            else -> "POS মেমো (পূর্ণ প্রিভিউ)"
          },
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          SaleMemoPreviewCard(
            dealer = dealer,
            config = cfg,
            todayDisplay = todayDisp,
            receiptType = activeType,
            memoNo = memoNo,
            buyerType = buyerType,
            buyerName = buyerName,
            fatherOrShop = fatherOrShop,
            mobile = mobile,
            nidOrLicense = nidOrLicense,
            licenseNo = licenseNo,
            address = address,
            season = season,
            crop = crop,
            landArea = landArea,
            landUnit = landUnit,
            ureaBags = uInt,
            tspBags = tInt,
            dapBags = dInt,
            mopBags = mInt,
            paymentMode = paymentMode,
            paidAmount = previewPaidAmount,
            dueAmount = previewDueAmount,
            totalAmount = calculatedTotal,
            signatureSkipped = signatureSkipped,
            signatureData = signatureData,
            handwrittenNote = dialogExtraNote,
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          val lines = PdfReportGenerator.buildMemoLines(dealer, cfg, draftSale)
          PdfReportGenerator.printOrSharePdf(context, "Draft_Memo_${draftSale.memoNo}", lines)
        }) {
          Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("খসড়া প্রিন্ট / PDF")
        }
      },
      dismissButton = {
        TextButton(onClick = { showFullMemoPreviewDialog = false }) { Text("বন্ধ করুন") }
      },
    )
  }
}

@Composable
private fun SummaryMiniCard(title: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
  Card(
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    border = BorderStroke(1.dp, SlateBorder),
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(title, style = MaterialTheme.typography.labelSmall, color = SlateMuted)
      Spacer(modifier = Modifier.height(2.dp))
      Text(value, style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun FertilizerQtyStepperRow(
  label: String,
  ratePerBag: Int,
  availableBags: Int,
  qtyText: String,
  onQtyChange: (String) -> Unit,
  testTagPrefix: String,
) {
  val currentQty = qtyText.toIntOrNull()?.coerceAtLeast(0) ?: 0
  val isSelected = currentQty > 0
  val overStock = currentQty > availableBags
  val lineTotal = currentQty * ratePerBag.toDouble()

  Surface(
    color = if (overStock) CrimsonSurface else if (isSelected) SoftMint else AppBackground,
    border = BorderStroke(
      width = if (isSelected) 1.5.dp else 1.dp,
      color = if (overStock) CrimsonBorder else if (isSelected) EmeraldPrimary else SlateBorder,
    ),
    shape = RoundedCornerShape(10.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(
        modifier = Modifier.weight(1f).padding(end = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = SlateInk,
        )
        Text(
          text = "৳$ratePerBag/বস্তা • মজুদ: $availableBags বস্তা",
          style = MaterialTheme.typography.labelSmall,
          color = if (overStock) CrimsonText else SlateMuted,
        )
        if (isSelected) {
          Text(
            text = if (overStock) "মজুদের চেয়ে বেশি! (মোট: ${Formatters.formatTaka(lineTotal)})" else "উপ-মোট: ${Formatters.formatTaka(lineTotal)}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (overStock) CrimsonText else EmeraldDark,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OutlinedIconButton(
          onClick = {
            val next = (currentQty - 1).coerceAtLeast(0)
            onQtyChange(next.toString())
          },
          enabled = currentQty > 0,
          border = BorderStroke(1.dp, if (currentQty > 0) EmeraldPrimary else SlateBorder),
          colors = IconButtonDefaults.outlinedIconButtonColors(
            contentColor = EmeraldDark,
            disabledContentColor = SlateMuted,
          ),
          modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_minus"),
        ) {
          Icon(
            imageVector = Icons.Filled.Remove,
            contentDescription = "$label ১ বস্তা কমান",
          )
        }

        OutlinedTextField(
          value = qtyText,
          onValueChange = { raw ->
            val filtered = raw.filter { it.isDigit() }
            onQtyChange(filtered)
          },
          singleLine = true,
          textStyle = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
          ),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.width(68.dp).testTag(testTagPrefix),
        )

        FilledTonalIconButton(
          onClick = {
            val next = currentQty + 1
            onQtyChange(next.toString())
          },
          colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = EmeraldPrimary,
            contentColor = CardWhite,
          ),
          modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_plus"),
        ) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "$label ১ বস্তা বাড়ান",
          )
        }
      }
    }
  }
}
