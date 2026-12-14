package com.example.ui.screens.dealer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.*
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.util.Formatters
import java.io.File

@Composable
fun DealerQuotaAuditScreen(
  dealer: UserAccountEntity,
  quotas: List<MonthlyQuotaEntity>,
  liftings: List<PurchaseLiftingEntity>,
  editRequests: List<EditRequestEntity>,
  audits: List<AuditStampEntity>,
  inspections: List<FieldInspectionEntity>,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text("মাসিক বরাদ্দ, অডিট ও পরিদর্শন", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

    // Monthly Quota Breakdown
    val latestQuota = quotas.firstOrNull()
    if (latestQuota != null) {
      val liftedU = liftings.sumOf { it.ureaBags }
      val liftedT = liftings.sumOf { it.tspBags }
      val liftedD = liftings.sumOf { it.dapBags }
      val liftedM = liftings.sumOf { it.mopBags }
      val totalQuotaBags = latestQuota.ureaQuotaBags + latestQuota.tspQuotaBags + latestQuota.dapQuotaBags + latestQuota.mopQuotaBags
      val totalLiftedBags = liftedU + liftedT + liftedD + liftedM

      Card(
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, MintBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("মাসিক সরকারি বরাদ্দ (${latestQuota.monthLabel})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            StatusBadge(text = latestQuota.allocationType)
          }
          Text(
            "মোট বরাদ্দ: ${Formatters.formatBagsAndTons(totalQuotaBags)} | উত্তোলিত: ${Formatters.formatBagsAndTons(totalLiftedBags)}",
            style = MaterialTheme.typography.bodySmall,
            color = EmeraldDark,
            fontWeight = FontWeight.SemiBold,
          )
          LinearProgressIndicator(
            progress = { if (totalQuotaBags > 0) (totalLiftedBags.toFloat() / totalQuotaBags).coerceIn(0f, 1f) else 0f },
            color = EmeraldPrimary,
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
          )
          HorizontalDivider()
          QuotaItemRow("ইউরিয়া", liftedU, latestQuota.ureaQuotaBags)
          QuotaItemRow("টিএসপি", liftedT, latestQuota.tspQuotaBags)
          QuotaItemRow("ডিএপি", liftedD, latestQuota.dapQuotaBags)
          QuotaItemRow("এমওপি", liftedM, latestQuota.mopQuotaBags)
        }
      }
    }

    // Khata 3 Edit Requests Status
    Text("খাতা সংশোধনের আবেদনের অবস্থা (${editRequests.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    if (editRequests.isEmpty()) {
      Text("কোনো সংশোধনের আবেদন পাঠানো হয়নি।", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
    } else {
      editRequests.forEach { req ->
        Card(
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, SlateBorder),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AssignmentTurnedIn, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                Text("মেমো: ${req.memoNo}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              }
              StatusBadge(
                text = when (req.status) {
                  "APPROVED" -> "UAO অনুমোদিত"
                  "REJECTED" -> "প্রত্যাখ্যাত"
                  else -> "অপেক্ষমাণ"
                },
                containerColor = if (req.status == "APPROVED") SoftMint else if (req.status == "REJECTED") CrimsonSurface else AmberSurface,
                contentColor = if (req.status == "APPROVED") EmeraldDark else if (req.status == "REJECTED") CrimsonText else AmberText,
                borderColor = if (req.status == "APPROVED") MintBorder else if (req.status == "REJECTED") CrimsonBorder else AmberBorder,
              )
            }
            Text("কারণ: ${req.reason}", style = MaterialTheme.typography.bodySmall)
            if (!req.uaoComment.isNullOrBlank()) {
              Text("UAO মন্তব্য: ${req.uaoComment}", style = MaterialTheme.typography.labelSmall, color = BlueText)
            }
          }
        }
      }
    }

    // UAO Audit Stamps
    Text("UAO ডিজিটাল অডিট স্ট্যাম্প (${audits.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    if (audits.isEmpty()) {
      Text("এখনো কোনো অডিট স্ট্যাম্প যুক্ত হয়নি।", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
    } else {
      audits.forEach { a ->
        Card(
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, MintBorder),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              Icon(Icons.Filled.Verified, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
              Text("${a.uaoName} (${a.upazila})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              StatusBadge(text = a.auditStatus)
            }
            Text(a.comment, style = MaterialTheme.typography.bodySmall)
            Text(Formatters.formatDateTime(a.stampedAt), style = MaterialTheme.typography.labelSmall, color = SlateMuted)
          }
        }
      }
    }

    // SAAO Field Inspections
    Text("SAAO মাঠ পরিদর্শন রিপোর্ট (${inspections.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    if (inspections.isEmpty()) {
      Surface(color = CardWhite, border = BorderStroke(1.dp, SlateBorder), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Filled.FactCheck, contentDescription = null, tint = SlateMuted)
          Text("ইউনিয়ন পর্যায়ের (${dealer.unionName}) নতুন কোনো মাঠ পরিদর্শন রিপোর্ট নেই।", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
        }
      }
    } else {
      inspections.forEach { r ->
        Card(
          colors = CardDefaults.cardColors(containerColor = CardWhite),
          border = BorderStroke(1.dp, SlateBorder),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${r.saaoName} • ${Formatters.formatDateTime(r.inspectedAt)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(r.note, style = MaterialTheme.typography.bodySmall)
            Text("GPS: ${r.latitude}, ${r.longitude}", style = MaterialTheme.typography.labelSmall, color = EmeraldDark)
            if (r.photoPath.isNotBlank() && File(r.photoPath).exists()) {
              AsyncImage(
                model = File(r.photoPath),
                contentDescription = "মাঠ পরিদর্শন ছবি",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(8.dp)),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuotaItemRow(label: String, liftedBags: Int, quotaBags: Int) {
  val rem = (quotaBags - liftedBags).coerceAtLeast(0)
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    Text("উত্তোলিত: $liftedBags / বরাদ্দ: $quotaBags বস্তা (অবশিষ্ট: $rem)", style = MaterialTheme.typography.bodySmall, color = SlateMuted)
  }
}
