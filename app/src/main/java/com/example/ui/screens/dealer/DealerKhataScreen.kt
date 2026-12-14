package com.example.ui.screens.dealer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.ui.AppViewModel
import com.example.ui.components.SignaturePadCard
import com.example.ui.components.SignaturePreviewBox
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.util.Formatters
import com.example.util.PdfReportGenerator
import com.example.util.SignatureCodec

private val GovtGridBorderColor = Color(0xFF64748B)

@Composable
fun DealerKhataScreen(
  dealer: UserAccountEntity,
  liftings: List<PurchaseLiftingEntity>,
  quotas: List<MonthlyQuotaEntity>,
  stocks: List<FertilizerStockEntity>,
  sales: List<SaleEntity>,
  editRequests: List<EditRequestEntity>,
  viewModel: AppViewModel,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedKhata by remember { mutableIntStateOf(1) } // 1, 2, 3
  var showAddLiftingDialog by remember { mutableStateOf(false) }
  var editRequestSale by remember { mutableStateOf<SaleEntity?>(null) }
  var signBuyerSale by remember { mutableStateOf<SaleEntity?>(null) }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("সরকারি রেজিস্টার খাতা", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
      FilledTonalButton(
        onClick = {
          when (selectedKhata) {
            1 -> PdfReportGenerator.printKhata1Pdf(context, dealer, liftings)
            2 -> PdfReportGenerator.printKhata2Pdf(context, dealer, stocks)
            else -> PdfReportGenerator.printKhata3Pdf(context, dealer, sales)
          }
        },
        modifier = Modifier.testTag("khata_print_button"),
      ) {
        Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("প্রিন্ট (সরকারি ফরম্যাট)")
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
      listOf(
        1 to "১. ক্রয়-উত্তোলন",
        2 to "২. মজুদ খাতা",
        3 to "৩. বিক্রয়-কৃষক",
      ).forEach { (num, title) ->
        FilterChip(
          selected = selectedKhata == num,
          onClick = { selectedKhata = num },
          label = { Text(title, style = MaterialTheme.typography.labelSmall) },
          modifier = Modifier.weight(1f).testTag("khata_tab_$num"),
        )
      }
    }

    // Official Bangladesh Government Register Masthead
    GovtRegisterMasthead(
      registerTitle = when (selectedKhata) {
        1 -> "১ নং খাতা: ক্রয় ও সার উত্তোলন রেজিস্টার (১০ কলাম)"
        2 -> "২ নং খাতা: সার মজুদ ও মোট বিক্রয়-অবশিষ্ট রেজিস্টার (৮ কলাম)"
        else -> "৩ নং খাতা: সার বিক্রয় ও কৃষক রেজিস্টার (১২ কলাম)"
      },
      dealer = dealer,
    )

    when (selectedKhata) {
      1 -> {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          Button(
            onClick = { showAddLiftingDialog = true },
            modifier = Modifier.testTag("add_lifting_button"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("+ নতুন উত্তোলন যোগ করুন")
          }
        }
        Khata1GovtGrid(dealer = dealer, liftings = liftings, modifier = Modifier.weight(1f))
      }

      2 -> {
        Khata2GovtGrid(dealer = dealer, stocks = stocks, modifier = Modifier.weight(1f))
      }

      3 -> {
        Khata3GovtGrid(
          dealer = dealer,
          sales = sales,
          editRequests = editRequests,
          viewModel = viewModel,
          onRequestEdit = { editRequestSale = it },
          onSignBuyer = { signBuyerSale = it },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }

  if (showAddLiftingDialog) {
    val latestQuotaTons = quotas.firstOrNull()?.let {
      (it.ureaQuotaBags + it.tspQuotaBags + it.dapQuotaBags + it.mopQuotaBags) / 20.0
    } ?: 45.0
    AddPurchaseLiftingDialog(
      defaultQuotaTons = latestQuotaTons,
      onDismiss = { showAddLiftingDialog = false },
      onSave = { month, allocType, doChallan, quotaTons, u, t, d, m, truck ->
        viewModel.addPurchaseLifting(month, allocType, doChallan, quotaTons, u, t, d, m, truck) { res ->
          if (res.isSuccess) showAddLiftingDialog = false else viewModel.notify(res.exceptionOrNull()?.message ?: "ত্রুটি")
        }
      },
    )
  }

  editRequestSale?.let { sale ->
    SubmitEditRequestDialog(
      sale = sale,
      onDismiss = { editRequestSale = null },
      onSubmit = { reason, u, t, d, m, note ->
        viewModel.submitEditRequest(sale.id, sale.memoNo, reason, u, t, d, m, note) { res ->
          if (res.isSuccess) editRequestSale = null else viewModel.notify(res.exceptionOrNull()?.message ?: "ত্রুটি")
        }
      },
    )
  }

  signBuyerSale?.let { sale ->
    CaptureBuyerSignatureDialog(
      sale = sale,
      onDismiss = { signBuyerSale = null },
      onSave = { sigData ->
        viewModel.updateSaleSignature(sale.id, sigData) { res ->
          if (res.isSuccess) signBuyerSale = null else viewModel.notify(res.exceptionOrNull()?.message ?: "ত্রুটি")
        }
      },
    )
  }
}

@Composable
private fun GovtRegisterMasthead(
  registerTitle: String,
  dealer: UserAccountEntity,
) {
  Surface(
    color = SoftMint,
    border = BorderStroke(1.dp, EmeraldPrimary),
    shape = RoundedCornerShape(8.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = "গণপ্রজাতন্ত্রী বাংলাদেশ সরকার • কৃষি সম্প্রসারণ অধিদপ্তর ও BCIC/BADC",
        style = MaterialTheme.typography.labelSmall,
        color = SlateMuted,
        textAlign = TextAlign.Center,
      )
      Text(
        text = registerTitle,
        style = MaterialTheme.typography.titleSmall,
        color = EmeraldDark,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "ডিলার: ${dealer.shopName} | কোড: ${dealer.dealerCode} | ইউনিয়ন: ${dealer.unionName} | উপজেলা: ${dealer.upazila}",
        style = MaterialTheme.typography.labelSmall,
        color = SlateInk,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun Khata1GovtGrid(
  dealer: UserAccountEntity,
  liftings: List<PurchaseLiftingEntity>,
  modifier: Modifier = Modifier,
) {
  val hScroll = rememberScrollState()
  Card(
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    border = BorderStroke(1.dp, GovtGridBorderColor),
    shape = RoundedCornerShape(6.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
      Column(modifier = Modifier.horizontalScroll(hScroll)) {
        // 2-Row Grouped Official Header
        Row(
          modifier = Modifier
            .height(IntrinsicSize.Max)
            .background(SoftMint)
            .border(0.5.dp, GovtGridBorderColor),
        ) {
          HeaderCell("(১)\nক্রমিক নং", 54.dp, fillHeight = true)
          HeaderCell("(২)\nউত্তোলনের তারিখ", 92.dp, fillHeight = true)
          HeaderCell("(৩) মাস ও\nবরাদ্দের ধরন", 130.dp, fillHeight = true)
          HeaderCell("(৪) ডিও/চালান\nনং ও তারিখ", 140.dp, fillHeight = true)
          HeaderCell("(৫) মোট মাসিক\nবরাদ্দ (টন)", 95.dp, fillHeight = true)

          Column(modifier = Modifier.width(248.dp)) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, GovtGridBorderColor)
                .padding(vertical = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text("(৬) উত্তোলিত সারের বিবরণ (বস্তা)", style = MaterialTheme.typography.labelSmall, color = EmeraldDark, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth()) {
              HeaderCell("ইউরিয়া", 62.dp)
              HeaderCell("টিএসপি", 62.dp)
              HeaderCell("ডিএপি", 62.dp)
              HeaderCell("এমওপি", 62.dp)
            }
          }

          HeaderCell("(৭) মোট\nপরিমাণ (টন)", 85.dp, fillHeight = true)
          HeaderCell("(৮) অবশিষ্ট\nবরাদ্দ", 88.dp, fillHeight = true)
          HeaderCell("(৯) গাড়ি/\nট্রাক নম্বর", 118.dp, fillHeight = true)
          HeaderCell("(১০) ভেরিফিকেশন\nস্ট্যাটাস", 115.dp, fillHeight = true)
        }

        liftings.forEach { l ->
          Row(modifier = Modifier.height(IntrinsicSize.Max)) {
            DataCell("${l.serialNo}", 54.dp, TextAlign.Center)
            DataCell(l.liftingDate, 92.dp, TextAlign.Center)
            DataCell(l.monthAndAllocationType, 130.dp)
            DataCell(l.doChallanNoAndDate, 140.dp)
            DataCell(Formatters.formatTons(l.totalMonthlyQuotaTons), 95.dp, TextAlign.Center)
            DataCell("${l.ureaBags}", 62.dp, TextAlign.Center)
            DataCell("${l.tspBags}", 62.dp, TextAlign.Center)
            DataCell("${l.dapBags}", 62.dp, TextAlign.Center)
            DataCell("${l.mopBags}", 62.dp, TextAlign.Center)
            DataCell(Formatters.formatTons(l.totalQuantityTons), 85.dp, TextAlign.Center)
            DataCell(Formatters.formatTons(l.remainingQuotaTons), 88.dp, TextAlign.Center)
            DataCell(l.truckNumber, 118.dp)
            DataCell(l.verificationStatus, 115.dp, TextAlign.Center)
          }
        }

        // Totals Row
        Row(modifier = Modifier.height(IntrinsicSize.Max).background(AppBackground)) {
          DataCell("", 54.dp, bold = true)
          DataCell("", 92.dp, bold = true)
          DataCell("", 130.dp, bold = true)
          DataCell("সর্বমোট:", 140.dp, TextAlign.End, bold = true)
          DataCell("", 95.dp, bold = true)
          DataCell("${liftings.sumOf { it.ureaBags }}", 62.dp, TextAlign.Center, bold = true)
          DataCell("${liftings.sumOf { it.tspBags }}", 62.dp, TextAlign.Center, bold = true)
          DataCell("${liftings.sumOf { it.dapBags }}", 62.dp, TextAlign.Center, bold = true)
          DataCell("${liftings.sumOf { it.mopBags }}", 62.dp, TextAlign.Center, bold = true)
          DataCell(Formatters.formatTons(liftings.sumOf { it.totalQuantityTons }), 85.dp, TextAlign.Center, bold = true)
          DataCell("", 88.dp, bold = true)
          DataCell("", 118.dp, bold = true)
          DataCell("${liftings.size}টি চালান", 115.dp, TextAlign.Center, bold = true)
        }
      }
      GovtSignatureFooter(dealerCode = dealer.dealerCode)
    }
  }
}

@Composable
private fun Khata2GovtGrid(
  dealer: UserAccountEntity,
  stocks: List<FertilizerStockEntity>,
  modifier: Modifier = Modifier,
) {
  val hScroll = rememberScrollState()
  val today = remember { Formatters.formatDate(System.currentTimeMillis()) }
  Card(
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    border = BorderStroke(1.dp, GovtGridBorderColor),
    shape = RoundedCornerShape(6.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
      Column(modifier = Modifier.horizontalScroll(hScroll)) {
        Row(modifier = Modifier.height(IntrinsicSize.Max).background(SoftMint)) {
          HeaderCell("(১)\nতারিখ", 90.dp, fillHeight = true)
          HeaderCell("(২)\nসারের ধরন", 90.dp, fillHeight = true)
          HeaderCell("(৩) প্রারম্ভিক\nমজুদ (বস্তা)", 95.dp, fillHeight = true)
          HeaderCell("(৪) আজকের\nউত্তোলন (বস্তা)", 100.dp, fillHeight = true)
          HeaderCell("(৫) মোট\nমজুদ (বস্তা)", 95.dp, fillHeight = true)
          HeaderCell("(৬) আজকের\nবিক্রয় (বস্তা)", 100.dp, fillHeight = true)
          HeaderCell("(৭) সমাপনী অবশিষ্ট\nমজুদ (বস্তা ও টন)", 155.dp, fillHeight = true)
          HeaderCell("(৮) গোডাউন মিল\nও মন্তব্য", 130.dp, fillHeight = true)
        }

        stocks.forEach { s ->
          val label = FertilizerType.entries.firstOrNull { it.code == s.fertilizerType }?.labelBn ?: s.fertilizerType
          val total = s.openingBags + s.liftedTodayBags
          Row(modifier = Modifier.height(IntrinsicSize.Max)) {
            DataCell(today, 90.dp, TextAlign.Center)
            DataCell(label, 90.dp, bold = true)
            DataCell("${s.openingBags} বস্তা", 95.dp, TextAlign.Center)
            DataCell("${s.liftedTodayBags} বস্তা", 100.dp, TextAlign.Center)
            DataCell("$total বস্তা", 95.dp, TextAlign.Center)
            DataCell("${s.soldTodayBags} বস্তা", 100.dp, TextAlign.Center)
            DataCell(Formatters.formatBagsAndTons(s.currentBags), 155.dp, TextAlign.Center, bold = true)
            DataCell(if (s.godownVerifiedMatch) "সঠিক (${s.godownRemark})" else "গরমিল (${s.godownRemark})", 130.dp)
          }
        }

        val totOpen = stocks.sumOf { it.openingBags }
        val totLift = stocks.sumOf { it.liftedTodayBags }
        val totSold = stocks.sumOf { it.soldTodayBags }
        val totCur = stocks.sumOf { it.currentBags }
        Row(modifier = Modifier.height(IntrinsicSize.Max).background(AppBackground)) {
          DataCell("", 90.dp, bold = true)
          DataCell("সর্বমোট:", 90.dp, bold = true)
          DataCell("$totOpen বস্তা", 95.dp, TextAlign.Center, bold = true)
          DataCell("$totLift বস্তা", 100.dp, TextAlign.Center, bold = true)
          DataCell("${totOpen + totLift} বস্তা", 95.dp, TextAlign.Center, bold = true)
          DataCell("$totSold বস্তা", 100.dp, TextAlign.Center, bold = true)
          DataCell(Formatters.formatBagsAndTons(totCur), 155.dp, TextAlign.Center, bold = true)
          DataCell("সঠিক", 130.dp, TextAlign.Center, bold = true)
        }
      }
      GovtSignatureFooter(dealerCode = dealer.dealerCode)
    }
  }
}

@Composable
private fun Khata3GovtGrid(
  dealer: UserAccountEntity,
  sales: List<SaleEntity>,
  editRequests: List<EditRequestEntity>,
  viewModel: AppViewModel,
  onRequestEdit: (SaleEntity) -> Unit,
  onSignBuyer: (SaleEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val hScroll = rememberScrollState()
  Card(
    colors = CardDefaults.cardColors(containerColor = CardWhite),
    border = BorderStroke(1.dp, GovtGridBorderColor),
    shape = RoundedCornerShape(6.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
      Column(modifier = Modifier.horizontalScroll(hScroll)) {
        // 12 Official Columns (with Col 11 grouped into 4 sub-columns) - Strictly excludes Due/Cash columns
        Row(modifier = Modifier.height(IntrinsicSize.Max).background(SoftMint)) {
          HeaderCell("(১)\nক্রম", 48.dp, fillHeight = true)
          HeaderCell("(২)\nতারিখ", 88.dp, fillHeight = true)
          HeaderCell("(৩) মেমো/\nরিসিট নং", 96.dp, fillHeight = true)
          HeaderCell("(৪) ক্রেতার\nনাম ও ধরন", 135.dp, fillHeight = true)
          HeaderCell("(৫) পিতার\nনাম", 110.dp, fillHeight = true)
          HeaderCell("(৬) এনআইডি/\nলাইসেন্স নং", 120.dp, fillHeight = true)
          HeaderCell("(৭) মোবাইল\nনম্বর", 100.dp, fillHeight = true)
          HeaderCell("(৮) গ্রাম/\nইউনিয়ন/ঠিকানা", 125.dp, fillHeight = true)
          HeaderCell("(৯) মৌসুম\nও ফসল", 120.dp, fillHeight = true)
          HeaderCell("(১০) জমির\nপরিমাণ", 76.dp, fillHeight = true)

          Column(modifier = Modifier.width(232.dp)) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, GovtGridBorderColor)
                .padding(vertical = 4.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text("(১১) বিক্রিত সারের বিবরণ (বস্তা)", style = MaterialTheme.typography.labelSmall, color = EmeraldDark, fontWeight = FontWeight.Bold)
            }
            Row(modifier = Modifier.fillMaxWidth()) {
              HeaderCell("ইউরিয়া", 58.dp)
              HeaderCell("টিএসপি", 58.dp)
              HeaderCell("ডিএপি", 58.dp)
              HeaderCell("এমওপি", 58.dp)
            }
          }

          HeaderCell("(১২) মোট মূল্য (৳),\nক্রেতার স্বাক্ষর ও অবস্থা", 220.dp, fillHeight = true)
        }

        sales.forEachIndexed { idx, s ->
          val lock = viewModel.repository.evaluateSaleLock(s, idx)
          val pendingReq = editRequests.any { it.saleId == s.id && it.status == "PENDING" }
          val hasVectorSig = SignatureCodec.hasVectorSignature(s.signatureData)
          val statusLabel = buildString {
            append(Formatters.formatTaka(s.totalAmount))
            append(" • ")
            append(if (lock.isEditable) "খসড়া" else "লকড")
            if (!s.uaoCorrectionTag.isNullOrBlank()) append("\n${s.uaoCorrectionTag}")
          }
          Row(modifier = Modifier.height(IntrinsicSize.Max)) {
            DataCell("${s.serialNo}", 48.dp, TextAlign.Center)
            DataCell(s.saleDateDisplay, 88.dp, TextAlign.Center)
            DataCell(s.memoNo, 96.dp, TextAlign.Center)
            DataCell("${s.buyerName}\n(${if (s.buyerType == "FARMER") "কৃষক" else "সাব-ডিলার"})", 135.dp)
            DataCell(s.fatherOrShopName, 110.dp)
            DataCell(
              text = if (s.buyerType == "SUB_DEALER" && s.licenseNo.isNotBlank() && s.licenseNo != "-") {
                "NID: ${s.nidOrLicense}\nলাইসেন্স: ${s.licenseNo}"
              } else {
                s.nidOrLicense
              },
              width = 120.dp,
            )
            DataCell(s.mobile, 100.dp)
            DataCell(s.address, 125.dp)
            DataCell("${s.season} / ${s.crop}", 120.dp)
            DataCell(s.landDisplay, 76.dp, TextAlign.Center)
            DataCell("${s.ureaBags}", 58.dp, TextAlign.Center)
            DataCell("${s.tspBags}", 58.dp, TextAlign.Center)
            DataCell("${s.dapBags}", 58.dp, TextAlign.Center)
            DataCell("${s.mopBags}", 58.dp, TextAlign.Center)
            Column(
              modifier = Modifier
                .width(220.dp)
                .fillMaxHeight()
                .border(0.5.dp, GovtGridBorderColor)
                .padding(6.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            ) {
              Text(statusLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)

              if (hasVectorSig) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("ক্রেতার স্বাক্ষর:", style = MaterialTheme.typography.labelSmall, color = EmeraldDark, fontWeight = FontWeight.SemiBold)
                  Text(
                    text = "পুনরায় নিন",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                    modifier = Modifier
                      .clickable { onSignBuyer(s) }
                      .padding(horizontal = 4.dp, vertical = 2.dp)
                      .testTag("resign_khata3_sale_${s.id}"),
                  )
                }
                SignaturePreviewBox(
                  signatureData = s.signatureData,
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clickable { onSignBuyer(s) },
                )
              } else if (SignatureCodec.isFingerprintVerified(s.signatureData)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("টিপসই যাচাইকৃত", style = MaterialTheme.typography.labelSmall, color = EmeraldDark, fontWeight = FontWeight.Bold)
                  Text(
                    text = "পুনরায় নিন",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                    modifier = Modifier
                      .clickable { onSignBuyer(s) }
                      .padding(horizontal = 4.dp, vertical = 2.dp)
                      .testTag("resign_khata3_sale_${s.id}"),
                  )
                }
              } else {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("স্বাক্ষর নেই", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                  OutlinedButton(
                    onClick = { onSignBuyer(s) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp).testTag("sign_khata3_sale_${s.id}"),
                  ) {
                    Icon(Icons.Filled.Draw, contentDescription = "স্বাক্ষর নিন", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("স্বাক্ষর নিন", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }

              if (!lock.isEditable) {
                if (pendingReq) {
                  StatusBadge(text = "UAO অনুমোদন অপেক্ষমাণ", containerColor = AmberSurface, contentColor = AmberText, borderColor = AmberBorder)
                } else {
                  TextButton(
                    onClick = { onRequestEdit(s) },
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.testTag("request_edit_sale_${s.id}"),
                  ) {
                    Icon(Icons.Filled.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("সংশোধনের আবেদন", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }
            }
          }
        }

        // Totals Row
        val signedCount = sales.count { SignatureCodec.hasVectorSignature(it.signatureData) }
        Row(modifier = Modifier.height(IntrinsicSize.Max).background(AppBackground)) {
          DataCell("", 48.dp, bold = true)
          DataCell("", 88.dp, bold = true)
          DataCell("", 96.dp, bold = true)
          DataCell("সর্বমোট:", 135.dp, TextAlign.End, bold = true)
          DataCell("", 110.dp, bold = true)
          DataCell("", 120.dp, bold = true)
          DataCell("", 100.dp, bold = true)
          DataCell("", 125.dp, bold = true)
          DataCell("", 120.dp, bold = true)
          DataCell("", 76.dp, bold = true)
          DataCell("${sales.sumOf { it.ureaBags }}", 58.dp, TextAlign.Center, bold = true)
          DataCell("${sales.sumOf { it.tspBags }}", 58.dp, TextAlign.Center, bold = true)
          DataCell("${sales.sumOf { it.dapBags }}", 58.dp, TextAlign.Center, bold = true)
          DataCell("${sales.sumOf { it.mopBags }}", 58.dp, TextAlign.Center, bold = true)
          DataCell(
            text = "${Formatters.formatTaka(sales.sumOf { it.totalAmount })}\nস্বাক্ষরিত: $signedCount/${sales.size} জন",
            width = 220.dp,
            bold = true,
          )
        }
      }
      GovtSignatureFooter(dealerCode = dealer.dealerCode)
    }
  }
}

@Composable
private fun HeaderCell(
  text: String,
  width: Dp,
  fillHeight: Boolean = false,
) {
  Box(
    modifier = Modifier
      .width(width)
      .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
      .border(0.5.dp, GovtGridBorderColor)
      .padding(horizontal = 4.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = EmeraldDark,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
    )
  }
}

@Composable
private fun DataCell(
  text: String,
  width: Dp,
  align: TextAlign = TextAlign.Start,
  bold: Boolean = false,
) {
  Box(
    modifier = Modifier
      .width(width)
      .fillMaxHeight()
      .border(0.5.dp, GovtGridBorderColor)
      .padding(horizontal = 6.dp, vertical = 8.dp),
    contentAlignment = if (align == TextAlign.Center) Alignment.Center else if (align == TextAlign.End) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      color = SlateInk,
      fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
      textAlign = align,
    )
  }
}

@Composable
private fun GovtSignatureFooter(dealerCode: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(AppBackground)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column {
      Text("_______________________", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
      Text("ডিলারের স্বাক্ষর ও সিল ($dealerCode)", style = MaterialTheme.typography.labelSmall, color = SlateInk, fontWeight = FontWeight.SemiBold)
    }
    Column(horizontalAlignment = Alignment.End) {
      Text("_______________________", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
      Text("উপজেলা কৃষি অফিসার (UAO) / পরিদর্শক", style = MaterialTheme.typography.labelSmall, color = SlateInk, fontWeight = FontWeight.SemiBold)
    }
  }
}

@Composable
private fun AddPurchaseLiftingDialog(
  defaultQuotaTons: Double,
  onDismiss: () -> Unit,
  onSave: (String, String, String, Double, Int, Int, Int, Int, String) -> Unit,
) {
  var monthLabel by remember { mutableStateOf("ডিসেম্বর ২০২৬") }
  var allocType by remember { mutableStateOf("BCIC") }
  var doChallan by remember { mutableStateOf("") }
  var quotaTons by remember { mutableStateOf(defaultQuotaTons.toString()) }
  var u by remember { mutableStateOf("0") }
  var t by remember { mutableStateOf("0") }
  var d by remember { mutableStateOf("0") }
  var m by remember { mutableStateOf("0") }
  var truck by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("নতুন উত্তোলন যোগ করুন (ডিও)", fontWeight = FontWeight.Bold) },
    text = {
      Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = allocType == "BCIC", onClick = { allocType = "BCIC" }, label = { Text("BCIC") })
          FilterChip(selected = allocType == "BADC", onClick = { allocType = "BADC" }, label = { Text("BADC") })
        }
        OutlinedTextField(value = monthLabel, onValueChange = { monthLabel = it }, label = { Text("মাস") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = doChallan, onValueChange = { doChallan = it }, label = { Text("ডিও / চালান নং ও তারিখ *") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = quotaTons, onValueChange = { quotaTons = it }, label = { Text("মোট মাসিক বরাদ্দ (টন)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = u, onValueChange = { u = it }, label = { Text("ইউরিয়া (বস্তা)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
          OutlinedTextField(value = t, onValueChange = { t = it }, label = { Text("টিএসপি (বস্তা)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = d, onValueChange = { d = it }, label = { Text("ডিএপি (বস্তা)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
          OutlinedTextField(value = m, onValueChange = { m = it }, label = { Text("এমওপি (বস্তা)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = truck, onValueChange = { truck = it }, label = { Text("গাড়ি / ট্রাক নম্বর") }, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(onClick = {
        onSave(
          monthLabel,
          allocType,
          doChallan,
          quotaTons.toDoubleOrNull() ?: defaultQuotaTons,
          u.toIntOrNull() ?: 0,
          t.toIntOrNull() ?: 0,
          d.toIntOrNull() ?: 0,
          m.toIntOrNull() ?: 0,
          truck,
        )
      }) {
        Text("খাতা ও স্টকে যোগ করুন")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
  )
}

@Composable
private fun SubmitEditRequestDialog(
  sale: SaleEntity,
  onDismiss: () -> Unit,
  onSubmit: (String, Int, Int, Int, Int, String) -> Unit,
) {
  var reason by remember { mutableStateOf("") }
  var u by remember { mutableStateOf(sale.ureaBags.toString()) }
  var t by remember { mutableStateOf(sale.tspBags.toString()) }
  var d by remember { mutableStateOf(sale.dapBags.toString()) }
  var m by remember { mutableStateOf(sale.mopBags.toString()) }
  var note by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("সংশোধনের আবেদন (${sale.memoNo})", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("লকড এন্ট্রি সংশোধনের জন্য UAO অনুমোদন প্রয়োজন।", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("সংশোধনের কারণ *") }, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = u, onValueChange = { u = it }, label = { Text("ইউরিয়া") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
          OutlinedTextField(value = t, onValueChange = { t = it }, label = { Text("টিএসপি") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = d, onValueChange = { d = it }, label = { Text("ডিএপি") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
          OutlinedTextField(value = m, onValueChange = { m = it }, label = { Text("এমওপি") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("অতিরিক্ত মন্তব্য") }, modifier = Modifier.fillMaxWidth())
      }
    },
    confirmButton = {
      Button(onClick = {
        onSubmit(reason, u.toIntOrNull() ?: 0, t.toIntOrNull() ?: 0, d.toIntOrNull() ?: 0, m.toIntOrNull() ?: 0, note)
      }) {
        Text("আবেদন পাঠান")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল") } },
  )
}

@Composable
private fun CaptureBuyerSignatureDialog(
  sale: SaleEntity,
  onDismiss: () -> Unit,
  onSave: (String) -> Unit,
) {
  var sigData by remember { mutableStateOf("") }
  var isSkipped by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("কৃষক / ক্রেতার স্বাক্ষর গ্রহণ", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("মেমো: ${sale.memoNo} • ক্রেতা: ${sale.buyerName}", style = MaterialTheme.typography.bodySmall, color = SlateInk)
        SignaturePadCard(
          isSkipped = isSkipped,
          hasSignature = SignatureCodec.hasVectorSignature(sigData),
          onToggleSkip = { skipped ->
            isSkipped = skipped
            if (skipped) sigData = ""
          },
          onSigned = { sigData = it },
        )
      }
    },
    confirmButton = {
      Button(
        enabled = SignatureCodec.hasVectorSignature(sigData),
        onClick = { onSave(sigData) },
        modifier = Modifier.testTag("save_khata3_signature_btn"),
      ) {
        Text("স্বাক্ষর সংরক্ষণ করুন")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}
