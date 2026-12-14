package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.local.FertilizerStockEntity
import com.example.data.local.SaleEntity
import java.net.URLEncoder
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
  private val takaFormat = DecimalFormat("#,##0")
  private val tonFormat = DecimalFormat("0.00")

  fun formatTaka(amount: Double): String = "৳${takaFormat.format(amount)}"

  fun bagsToTons(bags: Int): Double = bags / 20.0

  fun formatBagsAndTons(bags: Int): String = "$bags বস্তা (${tonFormat.format(bags / 20.0)} টন)"

  fun formatTons(tons: Double): String = "${tonFormat.format(tons)} টন"

  fun formatCountdown(seconds: Long): String {
    val mins = (seconds / 60).coerceAtLeast(0)
    val secs = (seconds % 60).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", mins, secs)
  }

  fun formatDateTime(ts: Long): String =
    SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(Date(ts))

  fun formatDate(ts: Long): String =
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(ts))

  fun buildSaleMemoText(shopName: String, dealerCode: String, sale: SaleEntity): String {
    return buildString {
      appendLine("🌾 *$shopName*")
      appendLine("ডিলার কোড: $dealerCode")
      appendLine("মেমো নং: ${sale.memoNo} | তারিখ: ${sale.saleDateDisplay}")
      appendLine("ক্রেতা: ${sale.buyerName} (${if (sale.buyerType == "FARMER") "কৃষক" else "সাব-ডিলার"})")
      appendLine("মোবাইল: ${sale.mobile} | ঠিকানা: ${sale.address}")
      appendLine("-------------------------")
      if (sale.ureaBags > 0) appendLine("• ইউরিয়া: ${sale.ureaBags} বস্তা")
      if (sale.tspBags > 0) appendLine("• টিএসপি: ${sale.tspBags} বস্তা")
      if (sale.dapBags > 0) appendLine("• ডিএপি: ${sale.dapBags} বস্তা")
      if (sale.mopBags > 0) appendLine("• এমওপি: ${sale.mopBags} বস্তা")
      appendLine("-------------------------")
      appendLine("মোট বিল: ${formatTaka(sale.totalAmount)}")
      appendLine("জমা: ${formatTaka(sale.paidAmount)} | বাকি: ${formatTaka(sale.dueAmount)}")
      appendLine("গোডাউন স্ট্যাটাস: ${sale.godownStatus}")
      append("ধন্যবাদ! স্মার্ট সার ডিলার")
    }
  }

  fun buildDailyWhatsappReport(
    shopName: String,
    dealerCode: String,
    unionName: String,
    stocks: List<FertilizerStockEntity>,
  ): String {
    val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
    val map = stocks.associateBy { it.fertilizerType }
    fun line(code: String, label: String): String {
      val s = map[code]
      val op = s?.openingBags ?: 0
      val lift = s?.liftedTodayBags ?: 0
      val sold = s?.soldTodayBags ?: 0
      val close = s?.currentBags ?: 0
      return "▪ $label: প্রারম্ভিক $op | উত্তোলন $lift | বিক্রয় $sold | সমাপনী $close বস্তা (${tonFormat.format(close / 20.0)} টন)"
    }
    return buildString {
      appendLine("📋 *দৈনিক সরকারি সার রিপোর্ট*")
      appendLine("প্রতিষ্ঠান: $shopName ($dealerCode)")
      appendLine("ইউনিয়ন: $unionName | তারিখ: $today")
      appendLine("=========================")
      appendLine(line("UREA", "ইউরিয়া"))
      appendLine(line("TSP", "টিএসপি"))
      appendLine(line("DAP", "ডিএপি"))
      appendLine(line("MOP", "এমওপি"))
      appendLine("=========================")
      append("প্রস্তুতকৃত: স্মার্ট সার ডিলার অ্যাপ")
    }
  }

  fun shareViaWhatsApp(context: Context, message: String) {
    try {
      val encoded = URLEncoder.encode(message, "UTF-8")
      val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded"))
      waIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      context.startActivity(waIntent)
    } catch (_: Exception) {
      val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      try {
        context.startActivity(Intent.createChooser(sendIntent, "রিপোর্ট শেয়ার করুন").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      } catch (_: Exception) {
        Toast.makeText(context, "শেয়ার করার জন্য উপযুক্ত অ্যাপ পাওয়া যায়নি।", Toast.LENGTH_SHORT).show()
      }
    }
  }
}

data class NidScanResult(
  val name: String,
  val fatherName: String,
  val nidNumber: String,
  val village: String,
)

object NidOcrSimulator {
  private val samples = listOf(
    NidScanResult("মোঃ শহিদুল ইসলাম", "মোঃ মজিবর রহমান", "1988102945612", "আটমূল"),
    NidScanResult("মোছাঃ রেহেনা বেগম", "মৃত আজিজার রহমান", "1991104478231", "মোকামতলা"),
    NidScanResult("মোঃ ফারুক আহমেদ", "হাজী আব্দুল গফুর", "1983109934120", "মোহনপুর উত্তরপাড়া"),
  )

  fun simulateScanFromCapturedPhoto(seed: Int): NidScanResult {
    return samples[(seed.coerceAtLeast(0)) % samples.size]
  }
}

object SignatureCodec {
  const val SAMPLE_FARMER_SIG_1 =
    "0.10,0.72;0.16,0.34;0.23,0.66;0.31,0.32;0.40,0.62;0.52,0.44;0.66,0.56;0.82,0.40|0.14,0.78;0.86,0.74"
  const val SAMPLE_SUBDEALER_SIG_2 =
    "0.12,0.65;0.24,0.28;0.34,0.60;0.46,0.36;0.58,0.58;0.74,0.34;0.88,0.52|0.20,0.76;0.78,0.72"

  fun encodeNormalizedStrokes(strokes: List<List<Pair<Float, Float>>>): String {
    return strokes
      .filter { it.size >= 2 }
      .joinToString("|") { stroke ->
        stroke.joinToString(";") { (x, y) ->
          String.format(Locale.US, "%.3f,%.3f", x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
        }
      }
  }

  fun decodeNormalizedStrokes(data: String): List<List<Pair<Float, Float>>> {
    if (data.isBlank() || !data.contains(",") || !data.contains(";")) return emptyList()
    return data.split("|").mapNotNull { strokeStr ->
      val pts = strokeStr.split(";").mapNotNull { ptStr ->
        val xy = ptStr.split(",")
        if (xy.size != 2) null
        else {
          val x = xy[0].toFloatOrNull()
          val y = xy[1].toFloatOrNull()
          if (x != null && y != null) x.coerceIn(0f, 1f) to y.coerceIn(0f, 1f) else null
        }
      }
      if (pts.size >= 2) pts else null
    }
  }

  const val FINGERPRINT_VERIFIED = "FINGERPRINT:টিপসই যাচাইকৃত"

  fun hasVectorSignature(data: String): Boolean = decodeNormalizedStrokes(data).isNotEmpty()

  fun isFingerprintVerified(data: String): Boolean = data.startsWith("FINGERPRINT")
}
