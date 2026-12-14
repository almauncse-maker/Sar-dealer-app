package com.example.ui.screens.dealer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.DealerConfigEntity
import com.example.data.local.UserAccountEntity
import com.example.ui.components.SignaturePreviewBox
import com.example.ui.components.StatusBadge
import com.example.ui.theme.*
import com.example.util.Formatters
import com.example.util.SignatureCodec

private val HandwrittenMemoPaper = Color(0xFFFFFDF5)
private val HandwrittenMemoRule = Color(0xFFE7DFC6)

@Composable
fun SaleMemoPreviewCard(
  dealer: UserAccountEntity,
  config: DealerConfigEntity,
  todayDisplay: String,
  receiptType: String,
  memoNo: String,
  buyerType: String,
  buyerName: String,
  fatherOrShop: String,
  mobile: String,
  nidOrLicense: String,
  licenseNo: String = "",
  address: String,
  season: String,
  crop: String,
  landArea: String,
  landUnit: String,
  ureaBags: Int,
  tspBags: Int,
  dapBags: Int,
  mopBags: Int,
  paymentMode: String,
  paidAmount: Double,
  dueAmount: Double,
  totalAmount: Double,
  signatureSkipped: Boolean,
  signatureData: String,
  handwrittenNote: String = "",
  modifier: Modifier = Modifier,
) {
  val isHandwritten = receiptType == "HW"
  val isDigitalOtp = receiptType == "DIG"
  val isPreMemoPreview = receiptType == "PREVIEW"
  val paperColor = when {
    isHandwritten -> HandwrittenMemoPaper
    isDigitalOtp -> SoftMint
    else -> CardWhite
  }
  val borderColor = when {
    isHandwritten -> AmberBorder
    isDigitalOtp -> MintBorder
    isPreMemoPreview -> EmeraldPrimary
    else -> SlateBorder
  }
  val headerAccent = when {
    isHandwritten -> AmberText
    isDigitalOtp || isPreMemoPreview -> EmeraldDark
    else -> SlateInk
  }
  val receiptTitle = when (receiptType) {
    "HW" -> "হাতে লেখা ক্যাশ মেমো (বই প্রিভিউ)"
    "DIG" -> "ডিজিটাল মোবাইল OTP মেমো প্রিভিউ"
    "PREVIEW" -> "বিক্রয় ও তথ্য প্রিভিউ (মেমো নির্বাচন বাকি)"
    else -> "POS প্রিন্টার মেমো প্রিভিউ"
  }

  val rateU = if (buyerType == "FARMER") config.ureaRetailRate else config.ureaWholesaleRate
  val rateT = if (buyerType == "FARMER") config.tspRetailRate else config.tspWholesaleRate
  val rateD = if (buyerType == "FARMER") config.dapRetailRate else config.dapWholesaleRate
  val rateM = if (buyerType == "FARMER") config.mopRetailRate else config.mopWholesaleRate

  val totalBags = ureaBags + tspBags + dapBags + mopBags
  val cropDisplay = if (buyerType == "SUB_DEALER") "সাব-ডিলার বিতরণ" else crop.ifBlank { "-" }
  val landDisplay = if (buyerType == "SUB_DEALER" || landArea.isBlank()) "-" else "${landArea.trim()} $landUnit"
  val paymentLabel = when (paymentMode) {
    "FULL_CASH" -> "সম্পূর্ণ নগদ"
    "FULL_DUE" -> "সম্পূর্ণ বাকি"
    else -> "আংশিক জমা"
  }

  Card(
    colors = CardDefaults.cardColors(containerColor = paperColor),
    border = BorderStroke(1.5.dp, borderColor),
    shape = RoundedCornerShape(12.dp),
    modifier = modifier.fillMaxWidth().testTag("sale_memo_preview_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Memo Header Banner
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = when (receiptType) {
              "HW" -> Icons.Filled.EditNote
              "DIG" -> Icons.Filled.Sms
              "PREVIEW" -> Icons.Filled.Visibility
              else -> Icons.Filled.ReceiptLong
            },
            contentDescription = null,
            tint = headerAccent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = receiptTitle,
            style = MaterialTheme.typography.titleSmall,
            color = headerAccent,
            fontWeight = FontWeight.Bold,
          )
        }
        StatusBadge(
          text = memoNo.ifBlank {
            when {
              isHandwritten -> "কাগজের নম্বর দিন"
              isPreMemoPreview -> "ধাপ ৪ প্রিভিউ"
              else -> "-"
            }
          },
          containerColor = if (isHandwritten) AmberSurface else CardWhite,
          contentColor = headerAccent,
          borderColor = borderColor,
        )
      }

      // Shop & Dealer Info
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(
            if (isHandwritten) Color(0xFFFFF8E1) else AppBackground,
            RoundedCornerShape(8.dp),
          )
          .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = dealer.shopName.ifBlank { dealer.displayName },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = SlateInk,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "BCIC / BADC অনুমোদিত সার ডিলার • কোড: ${dealer.dealerCode}",
          style = MaterialTheme.typography.labelSmall,
          color = EmeraldDark,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "ঠিকানা: ${dealer.shopAddress.ifBlank { "${dealer.unionName}, ${dealer.upazila}" }} • তারিখ: $todayDisplay",
          style = MaterialTheme.typography.labelSmall,
          color = SlateMuted,
          textAlign = TextAlign.Center,
        )
      }

      HorizontalDivider(color = if (isHandwritten) HandwrittenMemoRule else SlateBorder)

      // Full Buyer + Season + Crop + Land Data Preview
      Text(
        text = "ক্রেতা, মৌসুম, ফসল ও জমির পূর্ণ বিবরণ:",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = EmeraldDark,
      )

      PreviewFieldRow(
        label = "ক্রেতা (${if (buyerType == "FARMER") "কৃষক" else "সাব-ডিলার"}):",
        value = buyerName.ifBlank { "দেওয়া হয়নি" },
        highlightEmpty = buyerName.isBlank(),
      )
      PreviewFieldRow(
        label = if (buyerType == "FARMER") "পিতার নাম:" else "দোকানের নাম:",
        value = fatherOrShop.ifBlank { "-" },
      )
      PreviewFieldRow(
        label = "মোবাইল নম্বর:",
        value = mobile.ifBlank { "দেওয়া হয়নি" },
        highlightEmpty = mobile.isBlank() && nidOrLicense.isBlank() && licenseNo.isBlank(),
      )
      if (buyerType == "FARMER") {
        PreviewFieldRow(
          label = "এনআইডি নম্বর:",
          value = nidOrLicense.ifBlank { "-" },
        )
      } else {
        PreviewFieldRow(
          label = "এনআইডি নম্বর:",
          value = nidOrLicense.ifBlank { "-" },
        )
        PreviewFieldRow(
          label = "লাইসেন্স নম্বর:",
          value = licenseNo.ifBlank { "-" },
        )
      }
      PreviewFieldRow(
        label = if (buyerType == "FARMER") "গ্রাম / পাড়া:" else "ইউনিয়ন / বাজার:",
        value = address.ifBlank { "-" },
      )

      // Highlighted Season / Crop / Land Strip
      Surface(
        color = if (isHandwritten) Color(0xFFFEF3C7).copy(alpha = 0.55f) else SoftMint.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, if (isHandwritten) AmberBorder else MintBorder),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("মৌসুম", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text(season.ifBlank { "-" }, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SlateInk)
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("ফসল", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text(cropDisplay, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SlateInk)
          }
          Column(modifier = Modifier.weight(1f)) {
            Text("জমির পরিমাণ", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text(landDisplay, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = SlateInk)
          }
        }
      }

      HorizontalDivider(color = if (isHandwritten) HandwrittenMemoRule else SlateBorder)

      // Itemized Fertilizer Breakdown Table
      Text(
        text = "বিক্রিত সারের হিসাব:",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = EmeraldDark,
      )
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, if (isHandwritten) HandwrittenMemoRule else SlateBorder, RoundedCornerShape(6.dp)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(if (isHandwritten) Color(0xFFFEF3C7) else SoftMint)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
          Text("সার", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
          Text("বস্তা", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
          Text("দর", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
          Text("মোট", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
        }
        val items = listOf(
          Triple("ইউরিয়া", ureaBags, rateU),
          Triple("টিএসপি", tspBags, rateT),
          Triple("ডিএপি", dapBags, rateD),
          Triple("এমওপি", mopBags, rateM),
        )
        items.forEach { (name, qty, rate) ->
          if (qty > 0) {
            HorizontalDivider(color = if (isHandwritten) HandwrittenMemoRule else SlateBorder)
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp)) {
              Text(name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.3f))
              Text("$qty", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
              Text("৳${rate.toInt()}", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
              Text(Formatters.formatTaka(qty * rate), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
            }
          }
        }
        if (totalBags == 0) {
          HorizontalDivider(color = if (isHandwritten) HandwrittenMemoRule else SlateBorder)
          Text(
            text = "এখনো কোনো সার নির্বাচন করা হয়নি (ধাপ ২-এ বস্তা দিন)",
            style = MaterialTheme.typography.bodySmall,
            color = CrimsonText,
            modifier = Modifier.padding(8.dp),
          )
        }
        HorizontalDivider(color = if (isHandwritten) HandwrittenMemoRule else SlateBorder)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(AppBackground)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
          Text("সর্বমোট:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.3f))
          Text("$totalBags বস্তা", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.8f))
          Text("", modifier = Modifier.weight(1f))
          Text(Formatters.formatTaka(totalAmount), style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1.2f))
        }
      }

      // Payment Breakdown
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(color = AppBackground, shape = RoundedCornerShape(6.dp), modifier = Modifier.weight(1f)) {
          Column(modifier = Modifier.padding(8.dp)) {
            Text("পেমেন্ট ধরন", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
            Text(paymentLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
          }
        }
        Surface(color = SoftMint, shape = RoundedCornerShape(6.dp), modifier = Modifier.weight(1f)) {
          Column(modifier = Modifier.padding(8.dp)) {
            Text("নগদ জমা", style = MaterialTheme.typography.labelSmall, color = EmeraldDark)
            Text(Formatters.formatTaka(paidAmount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
          }
        }
        Surface(color = if (dueAmount > 0) AmberSurface else AppBackground, shape = RoundedCornerShape(6.dp), modifier = Modifier.weight(1f)) {
          Column(modifier = Modifier.padding(8.dp)) {
            Text("বাকি", style = MaterialTheme.typography.labelSmall, color = if (dueAmount > 0) AmberText else SlateMuted)
            Text(Formatters.formatTaka(dueAmount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = if (dueAmount > 0) AmberText else SlateInk)
          }
        }
      }

      if (isHandwritten && handwrittenNote.isNotBlank()) {
        PreviewFieldRow(label = "হাতে লেখা বই/মন্তব্য:", value = handwrittenNote)
      } else if (isDigitalOtp && handwrittenNote.isNotBlank()) {
        PreviewFieldRow(label = "মোবাইল OTP ভেরিফিকেশন:", value = handwrittenNote)
      }

      HorizontalDivider(color = if (isHandwritten) HandwrittenMemoRule else SlateBorder)

      // Signature & Dealer Seal Footer inside the Memo Preview
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("ক্রেতা / কৃষকের স্বাক্ষর / টিপসই:", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontWeight = FontWeight.SemiBold)
          when {
            SignatureCodec.hasVectorSignature(signatureData) -> {
              SignaturePreviewBox(
                signatureData = signatureData,
                modifier = Modifier.fillMaxWidth().height(46.dp),
              )
            }
            SignatureCodec.isFingerprintVerified(signatureData) -> {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(46.dp)
                  .border(1.dp, EmeraldPrimary, RoundedCornerShape(6.dp))
                  .background(SoftMint, RoundedCornerShape(6.dp))
                  .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
              ) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "টিপসই / ফিঙ্গারপ্রিন্ট যাচাইকৃত",
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldDark,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
            else -> {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(46.dp)
                  .border(1.dp, if (isHandwritten) AmberBorder else SlateBorder, RoundedCornerShape(6.dp))
                  .background(CardWhite, RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (signatureSkipped) "স্কিপ করা হয়েছে" else "স্বাক্ষর/টিপসই নেওয়া হয়নি",
                  style = MaterialTheme.typography.labelSmall,
                  color = SlateMuted,
                )
              }
            }
          }
        }
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text("ডিলারের সিল ও স্বাক্ষর:", style = MaterialTheme.typography.labelSmall, color = SlateMuted, fontWeight = FontWeight.SemiBold)
          Surface(
            color = SoftMint,
            border = BorderStroke(1.dp, EmeraldPrimary),
            shape = RoundedCornerShape(6.dp),
          ) {
            Text(
              text = config.digitalSealText.ifBlank { dealer.shopName },
              style = MaterialTheme.typography.labelSmall,
              color = EmeraldDark,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PreviewFieldRow(
  label: String,
  value: String,
  highlightEmpty: Boolean = false,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = SlateMuted, modifier = Modifier.weight(0.44f))
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      color = if (highlightEmpty) CrimsonText else SlateInk,
      fontWeight = FontWeight.SemiBold,
      textAlign = TextAlign.End,
      modifier = Modifier.weight(0.56f),
    )
  }
}
