package com.example.ui.screens.dealer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.data.repository.CashbookSummary
import com.example.ui.theme.*
import com.example.util.Formatters
import com.example.util.PdfReportGenerator

@Composable
fun DealerReportsScreen(
  dealer: UserAccountEntity,
  stocks: List<FertilizerStockEntity>,
  sales: List<SaleEntity>,
  liftings: List<PurchaseLiftingEntity>,
  summary: CashbookSummary,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val reportText = remember(dealer, stocks) {
    Formatters.buildDailyWhatsappReport(dealer.shopName, dealer.dealerCode, dealer.unionName, stocks)
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text("সরকারি রিপোর্ট ও ১-ক্লিক শেয়ার", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

    // Daily 5:00 PM Reminder Banner
    Surface(
      color = AmberSurface,
      border = BorderStroke(1.dp, AmberBorder),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = AmberText, modifier = Modifier.size(28.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text("দৈনিক বিকাল ৫:০০ টার রিমাইন্ডার", style = MaterialTheme.typography.titleSmall, color = AmberText, fontWeight = FontWeight.Bold)
          Text(
            "প্রতিদিন বিকাল ৫:০০ টার মধ্যে উপজেলা কৃষি অফিসে প্রারম্ভিক, উত্তোলন, বিক্রয় ও সমাপনী মজুদের রিপোর্ট পাঠান।",
            style = MaterialTheme.typography.bodySmall,
            color = SlateInk,
          )
        }
      }
    }

    // Button 1: WhatsApp Text Report
    Button(
      onClick = { Formatters.shareViaWhatsApp(context, reportText) },
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("report_whatsapp_button"),
    ) {
      Icon(Icons.Filled.Share, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("WhatsApp-এ টেক্সট রিপোর্ট পাঠান")
    }

    // Button 2: Official PDF Print / Share
    FilledTonalButton(
      onClick = {
        PdfReportGenerator.printOfficialDailyReportPdf(context, dealer, stocks, sales, liftings, summary)
      },
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("report_pdf_button"),
    ) {
      Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("সরকারি PDF রিপোর্ট প্রিন্ট / ডাউনলোড করুন")
    }

    // Report Preview Card
    Card(
      colors = CardDefaults.cardColors(containerColor = CardWhite),
      border = BorderStroke(1.dp, SlateBorder),
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("রিপোর্ট প্রিভিউ (বাংলা টেক্সট ফরম্যাট)", style = MaterialTheme.typography.titleSmall, color = EmeraldDark, fontWeight = FontWeight.Bold)
        HorizontalDivider()
        Text(reportText, style = MaterialTheme.typography.bodySmall, color = SlateInk)
      }
    }
  }
}
