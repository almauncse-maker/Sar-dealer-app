package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.*
import com.example.data.repository.CashbookSummary
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object PdfReportGenerator {

  private data class GridCol(
    val title: String,
    val width: Float,
    val align: Layout.Alignment = Layout.Alignment.ALIGN_CENTER,
  )

  private fun getBengaliTypeface(context: Context): Typeface {
    return ResourcesCompat.getFont(context, R.font.noto_sans_bengali) ?: Typeface.DEFAULT
  }

  private fun getDisplayTypeface(context: Context): Typeface {
    return ResourcesCompat.getFont(context, R.font.hind_siliguri) ?: Typeface.DEFAULT_BOLD
  }

  fun printKhata1Pdf(
    context: Context,
    dealer: UserAccountEntity,
    liftings: List<PurchaseLiftingEntity>,
  ) {
    // 10 official columns with (6) grouped into 4 sub-columns: 13 total leaf cells summing to 778pt (fits 842pt A4 Landscape with 32pt margins)
    val leafCols = listOf(
      GridCol("(১)\nক্রম", 32f),
      GridCol("(২)\nতারিখ", 62f),
      GridCol("(৩) মাস ও\nবরাদ্দের ধরন", 84f, Layout.Alignment.ALIGN_NORMAL),
      GridCol("(৪) ডিও/চালান\nনং ও তারিখ", 98f, Layout.Alignment.ALIGN_NORMAL),
      GridCol("(৫) মাসিক\nবরাদ্দ (টন)", 58f),
      GridCol("ইউরিয়া", 44f),
      GridCol("টিএসপি", 44f),
      GridCol("ডিএপি", 44f),
      GridCol("এমওপি", 44f),
      GridCol("(৭) মোট\n(টন)", 52f),
      GridCol("(৮) অবশিষ্ট\nবরাদ্দ", 58f),
      GridCol("(৯) গাড়ি/ট্রাক\nনম্বর", 84f, Layout.Alignment.ALIGN_NORMAL),
      GridCol("(১০)\nভেরিফিকেশন", 74f),
    )

    val rows = liftings.map { l ->
      listOf(
        "${l.serialNo}",
        l.liftingDate,
        l.monthAndAllocationType,
        l.doChallanNoAndDate,
        Formatters.formatTons(l.totalMonthlyQuotaTons),
        "${l.ureaBags}",
        "${l.tspBags}",
        "${l.dapBags}",
        "${l.mopBags}",
        Formatters.formatTons(l.totalQuantityTons),
        Formatters.formatTons(l.remainingQuotaTons),
        l.truckNumber,
        l.verificationStatus,
      )
    }

    val totalsRow = listOf(
      "", "", "", "সর্বমোট:", "",
      "${liftings.sumOf { it.ureaBags }}",
      "${liftings.sumOf { it.tspBags }}",
      "${liftings.sumOf { it.dapBags }}",
      "${liftings.sumOf { it.mopBags }}",
      Formatters.formatTons(liftings.sumOf { it.totalQuantityTons }),
      "", "", "${liftings.size}টি চালান",
    )

    val file = generateGovtRegisterPdf(
      context = context,
      fileNamePrefix = "Khata_1_Govt_Format_${dealer.dealerCode}",
      registerTitle = "১ নং খাতা: ক্রয় ও সার উত্তোলন রেজিস্টার (সরকারি ফরম্যাট - ১০ কলাম)",
      dealer = dealer,
      leafCols = leafCols,
      groupHeaderRange = 5..8,
      groupHeaderTitle = "(৬) উত্তোলিত সারের বিবরণ (বস্তা)",
      rows = rows,
      totalsRow = totalsRow,
    )
    launchPrint(context, "Khata_1_${dealer.dealerCode}", file, landscape = true)
  }

  fun printKhata2Pdf(
    context: Context,
    dealer: UserAccountEntity,
    stocks: List<FertilizerStockEntity>,
  ) {
    val today = Formatters.formatDate(System.currentTimeMillis())
    val leafCols = listOf(
      GridCol("(১)\nতারিখ", 78f),
      GridCol("(২)\nসারের ধরন", 84f, Layout.Alignment.ALIGN_NORMAL),
      GridCol("(৩) প্রারম্ভিক\nমজুদ (বস্তা)", 88f),
      GridCol("(৪) আজকের\nউত্তোলন (বস্তা)", 92f),
      GridCol("(৫) মোট\nমজুদ (বস্তা)", 88f),
      GridCol("(৬) আজকের\nবিক্রয় (বস্তা)", 92f),
      GridCol("(৭) সমাপনী অবশিষ্ট\nমজুদ (বস্তা ও টন)", 138f),
      GridCol("(৮) গোডাউন মিল\nও মন্তব্য", 118f, Layout.Alignment.ALIGN_NORMAL),
    )

    val rows = stocks.map { s ->
      val label = FertilizerType.entries.firstOrNull { it.code == s.fertilizerType }?.labelBn ?: s.fertilizerType
      val total = s.openingBags + s.liftedTodayBags
      listOf(
        today,
        label,
        "${s.openingBags} বস্তা",
        "${s.liftedTodayBags} বস্তা",
        "$total বস্তা",
        "${s.soldTodayBags} বস্তা",
        Formatters.formatBagsAndTons(s.currentBags),
        if (s.godownVerifiedMatch) "সঠিক (${s.godownRemark})" else "গরমিল (${s.godownRemark})",
      )
    }

    val totalOpening = stocks.sumOf { it.openingBags }
    val totalLifted = stocks.sumOf { it.liftedTodayBags }
    val totalAll = totalOpening + totalLifted
    val totalSold = stocks.sumOf { it.soldTodayBags }
    val totalCurrent = stocks.sumOf { it.currentBags }
    val totalsRow = listOf(
      "", "সর্বমোট:",
      "$totalOpening বস্তা",
      "$totalLifted বস্তা",
      "$totalAll বস্তা",
      "$totalSold বস্তা",
      Formatters.formatBagsAndTons(totalCurrent),
      "মজুদ যাচাইকৃত",
    )

    val file = generateGovtRegisterPdf(
      context = context,
      fileNamePrefix = "Khata_2_Govt_Format_${dealer.dealerCode}",
      registerTitle = "২ নং খাতা: সার মজুদ ও মোট বিক্রয়-অবশিষ্ট রেজিস্টার (সরকারি ফরম্যাট - ৮ কলাম)",
      dealer = dealer,
      leafCols = leafCols,
      groupHeaderRange = null,
      groupHeaderTitle = null,
      rows = rows,
      totalsRow = totalsRow,
    )
    launchPrint(context, "Khata_2_${dealer.dealerCode}", file, landscape = true)
  }

  fun printKhata3Pdf(
    context: Context,
    dealer: UserAccountEntity,
    sales: List<SaleEntity>,
  ) {
    // 12 official columns with (11) grouped into 4 sub-columns & (12) split into Price/Status + Buyer Signature: 16 leaf cells summing to 778pt
    val leafCols = listOf(
      GridCol("(১)\nক্রম", 24f),
      GridCol("(২)\nতারিখ", 50f),
      GridCol("(৩) মেমো/\nরিসিট নং", 56f),
      GridCol("(৪) ক্রেতার নাম\nও ধরন", 70f, Layout.Alignment.ALIGN_NORMAL),
      GridCol("(৫) পিতার\nনাম", 54f, Layout.Alignment.ALIGN_NORMAL),
      GridCol("(৬) এনআইডি/\nলাইসেন্স", 62f),
      GridCol("(৭) মোবাইল\nনম্বর", 60f),
      GridCol("(৮) গ্রাম/\nঠিকানা", 60f, Layout.Alignment.ALIGN_NORMAL),
      GridCol("(৯) মৌসুম\nও ফসল", 58f, Layout.Alignment.ALIGN_NORMAL),
      GridCol("(১০) জমির\nপরিমাণ", 42f),
      GridCol("ইউরিয়া", 32f),
      GridCol("টিএসপি", 32f),
      GridCol("ডিএপি", 32f),
      GridCol("এমওপি", 32f),
      GridCol("(১২-ক) মূল্য\nও অবস্থা", 52f, Layout.Alignment.ALIGN_NORMAL),
      GridCol("(১২-খ) ক্রেতার\nস্বাক্ষর", 62f),
    )

    val rows = sales.map { s ->
      val buyerLabel = "${s.buyerName}\n(${if (s.buyerType == "FARMER") "কৃষক" else "সাব-ডিলার"})"
      val status = buildString {
        append(Formatters.formatTaka(s.totalAmount))
        append("\n")
        append(if (s.isManuallyLocked) "লকড" else "রেজিস্টার্ড")
        if (!s.uaoCorrectionTag.isNullOrBlank()) append("\n${s.uaoCorrectionTag}")
      }
      listOf(
        "${s.serialNo}",
        s.saleDateDisplay,
        s.memoNo,
        buyerLabel,
        s.fatherOrShopName,
        if (s.buyerType == "SUB_DEALER" && s.licenseNo.isNotBlank() && s.licenseNo != "-") {
          "NID: ${s.nidOrLicense}\nLic: ${s.licenseNo}"
        } else {
          s.nidOrLicense
        },
        s.mobile,
        s.address,
        "${s.season}\n${s.crop}",
        s.landDisplay,
        "${s.ureaBags}",
        "${s.tspBags}",
        "${s.dapBags}",
        "${s.mopBags}",
        status,
        "",
      )
    }

    val signedCount = sales.count { SignatureCodec.hasVectorSignature(it.signatureData) || SignatureCodec.isFingerprintVerified(it.signatureData) }
    val totalsRow = listOf(
      "", "", "", "সর্বমোট:", "", "", "", "", "", "",
      "${sales.sumOf { it.ureaBags }}",
      "${sales.sumOf { it.tspBags }}",
      "${sales.sumOf { it.dapBags }}",
      "${sales.sumOf { it.mopBags }}",
      Formatters.formatTaka(sales.sumOf { it.totalAmount }),
      "$signedCount/${sales.size} স্বাক্ষর",
    )

    val file = generateGovtRegisterPdf(
      context = context,
      fileNamePrefix = "Khata_3_Govt_Format_${dealer.dealerCode}",
      registerTitle = "৩ নং খাতা: সার বিক্রয় ও কৃষক রেজিস্টার (সরকারি ফরম্যাট - ১২ কলাম, বাকি/নগদ বিবরণ বর্জিত)",
      dealer = dealer,
      leafCols = leafCols,
      groupHeaderRange = 10..13,
      groupHeaderTitle = "(১১) বিক্রিত সারের বিবরণ (বস্তা)",
      rows = rows,
      totalsRow = totalsRow,
      signatureColIndex = 15,
      rowSignatures = sales.map { it.signatureData },
    )
    launchPrint(context, "Khata_3_${dealer.dealerCode}", file, landscape = true)
  }

  fun printOfficialDailyReportPdf(
    context: Context,
    dealer: UserAccountEntity,
    stocks: List<FertilizerStockEntity>,
    sales: List<SaleEntity>,
    liftings: List<PurchaseLiftingEntity>,
    summary: CashbookSummary,
  ) {
    val lines = listOf(
      "গণপ্রজাতন্ত্রী বাংলাদেশ সরকার • দৈনিক সার মজুদ ও বিক্রয় প্রতিবেদন",
      "প্রতিষ্ঠান: ${dealer.shopName} | ডিলার কোড: ${dealer.dealerCode}",
      "ইউনিয়ন: ${dealer.unionName} | উপজেলা: ${dealer.upazila} | তারিখ: ${Formatters.formatDate(System.currentTimeMillis())}",
      "==================================================================",
      "১) মজুদ ও বিক্রয় সারসংক্ষেপ (খাতা ২ অনুযায়ী):",
    ) + stocks.map { s ->
      val label = FertilizerType.entries.firstOrNull { it.code == s.fertilizerType }?.labelBn ?: s.fertilizerType
      val total = s.openingBags + s.liftedTodayBags
      "• $label: প্রারম্ভিক ${s.openingBags} | উত্তোলন ${s.liftedTodayBags} | মোট $total | বিক্রয় ${s.soldTodayBags} | সমাপনী ${Formatters.formatBagsAndTons(s.currentBags)}"
    } + listOf("------------------------------------------------------------------") +
      buildClosingLines(dealer, summary) +
      listOf(
        "------------------------------------------------------------------",
        "মোট বিক্রিত মেমো: ${sales.size}টি | মোট উত্তোলিত ডিও চালান: ${liftings.size}টি",
        "",
        "ডিলারের স্বাক্ষর ও সিল: ___________________        উপজেলা কৃষি অফিসার (UAO): ___________________",
      )
    printOrSharePdf(context, "Govt_Daily_Report_${dealer.dealerCode}", lines, landscape = true)
  }

  private fun generateGovtRegisterPdf(
    context: Context,
    fileNamePrefix: String,
    registerTitle: String,
    dealer: UserAccountEntity,
    leafCols: List<GridCol>,
    groupHeaderRange: IntRange?,
    groupHeaderTitle: String?,
    rows: List<List<String>>,
    totalsRow: List<String>,
    signatureColIndex: Int? = null,
    rowSignatures: List<String> = emptyList(),
  ): File {
    val pageWidth = 842
    val pageHeight = 595
    val marginX = 32f
    val document = PdfDocument()
    val bengaliTypeface = getBengaliTypeface(context)
    val displayTypeface = getDisplayTypeface(context)

    val govtPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = displayTypeface
      color = Color.parseColor("#0F172A")
      textSize = 13f
      isFakeBoldText = true
    }
    val subTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = displayTypeface
      color = Color.parseColor("#15803D")
      textSize = 11.5f
      isFakeBoldText = true
    }
    val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = bengaliTypeface
      color = Color.parseColor("#334155")
      textSize = 9f
    }
    val headerTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = bengaliTypeface
      color = Color.parseColor("#0F172A")
      textSize = 8f
      isFakeBoldText = true
    }
    val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = bengaliTypeface
      color = Color.parseColor("#0F172A")
      textSize = 8f
    }
    val borderPaint = Paint().apply {
      color = Color.parseColor("#334155")
      style = Paint.Style.STROKE
      strokeWidth = 0.8f
    }
    val headerFillPaint = Paint().apply {
      color = Color.parseColor("#ECFDF5")
      style = Paint.Style.FILL
    }
    val totalFillPaint = Paint().apply {
      color = Color.parseColor("#F1F5F9")
      style = Paint.Style.FILL
    }
    val signatureStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#0F172A")
      style = Paint.Style.STROKE
      strokeWidth = 1.3f
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
    }

    var pageNum = 1
    var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
    var canvas = page.canvas

    fun drawPageBanner(): Float {
      var y = 26f
      val center = pageWidth / 2f
      govtPaint.textAlign = Paint.Align.CENTER
      canvas.drawText("গণপ্রজাতন্ত্রী বাংলাদেশ সরকার • কৃষি সম্প্রসারণ অধিদপ্তর (DAE) ও BCIC/BADC", center, y, govtPaint)
      y += 15f
      subTitlePaint.textAlign = Paint.Align.CENTER
      canvas.drawText(registerTitle, center, y, subTitlePaint)
      y += 14f
      val today = Formatters.formatDate(System.currentTimeMillis())
      metaPaint.textAlign = Paint.Align.LEFT
      canvas.drawText(
        "প্রতিষ্ঠান: ${dealer.shopName}   |   ডিলার কোড: ${dealer.dealerCode}   |   ইউনিয়ন: ${dealer.unionName}   |   উপজেলা: ${dealer.upazila}   |   তারিখ: $today",
        marginX,
        y,
        metaPaint,
      )
      return y + 10f
    }

    fun drawTableHeader(startY: Float): Float {
      var x = marginX
      val hasGroup = groupHeaderRange != null && groupHeaderTitle != null
      val topRowH = if (hasGroup) 18f else 0f
      val colHeaderH = 34f
      val totalHeaderH = topRowH + colHeaderH

      if (!hasGroup) {
        leafCols.forEach { col ->
          canvas.drawRect(x, startY, x + col.width, startY + colHeaderH, headerFillPaint)
          canvas.drawRect(x, startY, x + col.width, startY + colHeaderH, borderPaint)
          drawWrappedCellText(canvas, col.title, headerTextPaint, x, startY, col.width, colHeaderH, Layout.Alignment.ALIGN_CENTER)
          x += col.width
        }
        return startY + colHeaderH
      } else {
        val grpRange = groupHeaderRange!!
        var idx = 0
        while (idx < leafCols.size) {
          if (idx == grpRange.first) {
            val grpWidth = grpRange.sumOf { leafCols[it].width.toDouble() }.toFloat()
            canvas.drawRect(x, startY, x + grpWidth, startY + topRowH, headerFillPaint)
            canvas.drawRect(x, startY, x + grpWidth, startY + topRowH, borderPaint)
            drawWrappedCellText(canvas, groupHeaderTitle!!, headerTextPaint, x, startY, grpWidth, topRowH, Layout.Alignment.ALIGN_CENTER)

            var subX = x
            for (subIdx in grpRange) {
              val subCol = leafCols[subIdx]
              val subY = startY + topRowH
              canvas.drawRect(subX, subY, subX + subCol.width, subY + colHeaderH, headerFillPaint)
              canvas.drawRect(subX, subY, subX + subCol.width, subY + colHeaderH, borderPaint)
              drawWrappedCellText(canvas, subCol.title, headerTextPaint, subX, subY, subCol.width, colHeaderH, Layout.Alignment.ALIGN_CENTER)
              subX += subCol.width
            }
            x += grpWidth
            idx = grpRange.last + 1
          } else {
            val col = leafCols[idx]
            canvas.drawRect(x, startY, x + col.width, startY + totalHeaderH, headerFillPaint)
            canvas.drawRect(x, startY, x + col.width, startY + totalHeaderH, borderPaint)
            drawWrappedCellText(canvas, col.title, headerTextPaint, x, startY, col.width, totalHeaderH, Layout.Alignment.ALIGN_CENTER)
            x += col.width
            idx++
          }
        }
        return startY + totalHeaderH
      }
    }

    fun measureRowHeight(values: List<String>, paint: TextPaint, isDataRow: Boolean): Float {
      var maxH = if (isDataRow && signatureColIndex != null) 34f else 22f
      leafCols.forEachIndexed { idx, col ->
        val txt = values.getOrElse(idx) { "" }
        val innerW = (col.width - 6f).toInt().coerceAtLeast(10)
        val layout = StaticLayout.Builder.obtain(txt, 0, txt.length, paint, innerW)
          .setAlignment(col.align)
          .setIncludePad(false)
          .build()
        maxH = maxOf(maxH, layout.height + 8f)
      }
      return maxH
    }

    fun drawSignatureInCell(sigData: String, cellX: Float, cellY: Float, cellW: Float, cellH: Float) {
      if (SignatureCodec.isFingerprintVerified(sigData)) {
        drawWrappedCellText(canvas, "টিপসই\nযাচাইকৃত", cellTextPaint, cellX, cellY, cellW, cellH, Layout.Alignment.ALIGN_CENTER)
        return
      }
      val strokes = SignatureCodec.decodeNormalizedStrokes(sigData)
      if (strokes.isEmpty()) return
      val padX = 5f
      val padY = 4f
      val drawW = (cellW - padX * 2).coerceAtLeast(8f)
      val drawH = (cellH - padY * 2).coerceAtLeast(8f)
      strokes.forEach { pts ->
        if (pts.size > 1) {
          val path = Path().apply {
            moveTo(cellX + padX + pts.first().first * drawW, cellY + padY + pts.first().second * drawH)
            pts.drop(1).forEach { (nx, ny) ->
              lineTo(cellX + padX + nx * drawW, cellY + padY + ny * drawH)
            }
          }
          canvas.drawPath(path, signatureStrokePaint)
        }
      }
    }

    fun drawRow(values: List<String>, startY: Float, rowH: Float, isTotals: Boolean, rowIndex: Int) {
      var x = marginX
      val paint = if (isTotals) headerTextPaint else cellTextPaint
      leafCols.forEachIndexed { idx, col ->
        if (isTotals) {
          canvas.drawRect(x, startY, x + col.width, startY + rowH, totalFillPaint)
        }
        canvas.drawRect(x, startY, x + col.width, startY + rowH, borderPaint)
        if (!isTotals && signatureColIndex == idx) {
          val sigData = rowSignatures.getOrNull(rowIndex) ?: ""
          drawSignatureInCell(sigData, x, startY, col.width, rowH)
        } else {
          val txt = values.getOrElse(idx) { "" }
          drawWrappedCellText(canvas, txt, paint, x, startY, col.width, rowH, col.align)
        }
        x += col.width
      }
    }

    fun drawSignatureFooter(yBottom: Float) {
      val sigY = maxOf(yBottom + 28f, pageHeight - 42f)
      metaPaint.textAlign = Paint.Align.LEFT
      canvas.drawText("________________________________________", marginX, sigY - 12f, metaPaint)
      canvas.drawText("সার ডিলারের স্বাক্ষর ও সিল (${dealer.dealerCode})", marginX, sigY, metaPaint)

      metaPaint.textAlign = Paint.Align.RIGHT
      canvas.drawText("________________________________________", pageWidth - marginX, sigY - 12f, metaPaint)
      canvas.drawText("উপজেলা কৃষি অফিসার (UAO) / পরিদর্শকের স্বাক্ষর ও সিল", pageWidth - marginX, sigY, metaPaint)
    }

    var y = drawTableHeader(drawPageBanner())
    val maxTableY = pageHeight - 65f

    if (rows.isEmpty()) {
      val emptyH = 28f
      val totalW = leafCols.sumOf { it.width.toDouble() }.toFloat()
      canvas.drawRect(marginX, y, marginX + totalW, y + emptyH, borderPaint)
      drawWrappedCellText(canvas, "কোনো রেকর্ড পাওয়া যায়নি", cellTextPaint, marginX, y, totalW, emptyH, Layout.Alignment.ALIGN_CENTER)
      y += emptyH
    } else {
      rows.forEachIndexed { rowIdx, row ->
        val h = measureRowHeight(row, cellTextPaint, isDataRow = true)
        if (y + h > maxTableY) {
          document.finishPage(page)
          pageNum++
          page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
          canvas = page.canvas
          y = drawTableHeader(drawPageBanner())
        }
        drawRow(row, y, h, isTotals = false, rowIndex = rowIdx)
        y += h
      }
    }

    val totH = measureRowHeight(totalsRow, headerTextPaint, isDataRow = false)
    if (y + totH > maxTableY) {
      document.finishPage(page)
      pageNum++
      page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
      canvas = page.canvas
      y = drawTableHeader(drawPageBanner())
    }
    drawRow(totalsRow, y, totH, isTotals = true, rowIndex = -1)
    y += totH
    drawSignatureFooter(y)

    document.finishPage(page)

    val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
    val safeName = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "register" }
    val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.pdf")
    FileOutputStream(outFile).use { document.writeTo(it) }
    document.close()
    return outFile
  }

  private fun drawWrappedCellText(
    canvas: Canvas,
    text: String,
    paint: TextPaint,
    cellX: Float,
    cellY: Float,
    cellW: Float,
    cellH: Float,
    alignment: Layout.Alignment,
  ) {
    if (text.isEmpty()) return
    val innerW = (cellW - 6f).toInt().coerceAtLeast(8)
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, innerW)
      .setAlignment(alignment)
      .setIncludePad(false)
      .build()
    val dy = ((cellH - layout.height) / 2f).coerceAtLeast(2f)
    canvas.save()
    canvas.translate(cellX + 3f, cellY + dy)
    layout.draw(canvas)
    canvas.restore()
  }

  fun printOrSharePdf(context: Context, title: String, lines: List<String>, landscape: Boolean = false) {
    val pdfFile = generatePdfFile(context, title, lines, landscape)
    launchPrint(context, title, pdfFile, landscape)
  }

  private fun launchPrint(context: Context, title: String, pdfFile: File, landscape: Boolean) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
    if (printManager != null) {
      val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
          oldAttributes: PrintAttributes?,
          newAttributes: PrintAttributes?,
          cancellationSignal: CancellationSignal?,
          callback: LayoutResultCallback?,
          extras: android.os.Bundle?,
        ) {
          if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
          }
          val info = PrintDocumentInfo.Builder("$title.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .build()
          callback?.onLayoutFinished(info, true)
        }

        override fun onWrite(
          pages: Array<out PageRange>?,
          destination: ParcelFileDescriptor?,
          cancellationSignal: CancellationSignal?,
          callback: WriteResultCallback?,
        ) {
          try {
            FileInputStream(pdfFile).use { input ->
              FileOutputStream(destination?.fileDescriptor).use { output ->
                input.copyTo(output)
              }
            }
            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          } catch (e: Exception) {
            callback?.onWriteFailed(e.message)
          }
        }
      }
      val attrs = PrintAttributes.Builder()
        .setMediaSize(if (landscape) PrintAttributes.MediaSize.ISO_A4.asLandscape() else PrintAttributes.MediaSize.ISO_A4)
        .build()
      printManager.print(title, adapter, attrs)
    } else {
      sharePdfFile(context, pdfFile, title)
    }
  }

  fun sharePdfFile(context: Context, pdfFile: File, title: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, title)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, "PDF শেয়ার করুন").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
  }

  fun generatePdfFile(context: Context, title: String, lines: List<String>, landscape: Boolean): File {
    val pageWidth = if (landscape) 842 else 595
    val pageHeight = if (landscape) 595 else 842
    val document = PdfDocument()
    val bengaliTypeface = getBengaliTypeface(context)
    val displayTypeface = getDisplayTypeface(context)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = displayTypeface
      color = Color.parseColor("#15803D")
      textSize = 14f
      isFakeBoldText = true
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = bengaliTypeface
      color = Color.parseColor("#0F172A")
      textSize = 10f
    }
    val linePaint = Paint().apply {
      color = Color.parseColor("#CBD5E1")
      strokeWidth = 1f
    }

    var pageNumber = 1
    var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
    var canvas: Canvas = page.canvas
    var y = 40f

    canvas.drawText(title, 32f, y, titlePaint)
    y += 14f
    canvas.drawLine(32f, y, pageWidth - 32f, y, linePaint)
    y += 18f

    for (line in lines) {
      if (y > pageHeight - 40f) {
        document.finishPage(page)
        pageNumber++
        page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        canvas = page.canvas
        y = 40f
      }
      canvas.drawText(line, 32f, y, bodyPaint)
      y += 16f
    }
    document.finishPage(page)

    val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
    val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "report" }
    val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.pdf")
    FileOutputStream(outFile).use { document.writeTo(it) }
    document.close()
    return outFile
  }

  fun buildMemoLines(dealer: UserAccountEntity, config: DealerConfigEntity?, sale: SaleEntity): List<String> {
    val receiptTypeLabel = when (sale.receiptType) {
      "HW" -> "হাতে লেখা মেমো (HW)"
      "DIG" -> "ডিজিটাল মোবাইল OTP (DIG)"
      else -> "POS প্রিন্টার (POS)"
    }
    return listOf(
      "প্রতিষ্ঠান: ${dealer.shopName} (কোড: ${dealer.dealerCode})",
      "ঠিকানা: ${dealer.shopAddress}, ইউনিয়ন: ${dealer.unionName}, উপজেলা: ${dealer.upazila}",
      "------------------------------------------------------------------",
      "মেমো নং: ${sale.memoNo}   |   তারিখ: ${sale.saleDateDisplay}   |   ধরন: $receiptTypeLabel",
      "ক্রেতা: ${sale.buyerName} (${if (sale.buyerType == "FARMER") "কৃষক" else "সাব-ডিলার"})",
      if (sale.buyerType == "SUB_DEALER") {
        "প্রতিষ্ঠান: ${sale.fatherOrShopName}   |   এনআইডি: ${sale.nidOrLicense}   |   লাইসেন্স: ${sale.licenseNo.ifBlank { "-" }}"
      } else {
        "পিতা: ${sale.fatherOrShopName}   |   এনআইডি: ${sale.nidOrLicense}"
      },
      "মোবাইল: ${sale.mobile}   |   গ্রাম/বাজার: ${sale.address}",
      "মৌসুম: ${sale.season}   |   ফসল: ${sale.crop}   |   জমি: ${sale.landDisplay}",
      "------------------------------------------------------------------",
      "বিক্রিত সার: ইউরিয়া=${sale.ureaBags} বস্তা, টিএসপি=${sale.tspBags} বস্তা, ডিএপি=${sale.dapBags} বস্তা, এমওপি=${sale.mopBags} বস্তা",
      "মোট মূল্য: ${Formatters.formatTaka(sale.totalAmount)}",
      "নগদ জমা: ${Formatters.formatTaka(sale.paidAmount)}   |   বাকি: ${Formatters.formatTaka(sale.dueAmount)}",
      "ক্রেতার স্বাক্ষর/টিপসই: ${
        when {
          SignatureCodec.hasVectorSignature(sale.signatureData) -> "ডিজিটাল স্বাক্ষর সংরক্ষিত"
          SignatureCodec.isFingerprintVerified(sale.signatureData) -> "টিপসই / ফিঙ্গারপ্রিন্ট যাচাইকৃত"
          else -> sale.signatureData
        }
      }",
      "ডিজিটাল সিল: ${config?.digitalSealText ?: dealer.shopName}",
      sale.uaoCorrectionTag ?: "",
    ).filter { it.isNotBlank() }
  }

  fun buildClosingLines(dealer: UserAccountEntity, summary: CashbookSummary): List<String> = listOf(
    "দৈনিক ক্যাশবুক ও হিসাব ক্লোজিং রিসিট",
    "প্রতিষ্ঠান: ${dealer.shopName} (${dealer.dealerCode}) | তারিখ: ${summary.dateKey}",
    "------------------------------------------------------------------",
    "প্রারম্ভিক ক্যাশ: ${Formatters.formatTaka(summary.openingCash)}",
    "আজকের নগদ বিক্রয়: ${Formatters.formatTaka(summary.cashSales)}",
    "পুরাতন বকেয়া আদায়: ${Formatters.formatTaka(summary.dueCollected)}",
    "মোট ক্যাশ ইন (+): ${Formatters.formatTaka(summary.totalCashIn)}",
    "------------------------------------------------------------------",
    "দৈনিক খরচ (লেবার/ভ্যান/গোডাউন): ${Formatters.formatTaka(summary.dailyExpenses)}",
    "ব্যাংক জমা / ডিও পেমেন্ট: ${Formatters.formatTaka(summary.bankDepositDo)}",
    "মালিক উত্তোলন: ${Formatters.formatTaka(summary.ownerWithdrawal)}",
    "মোট ক্যাশ আউট (-): ${Formatters.formatTaka(summary.totalCashOut)}",
    "------------------------------------------------------------------",
    "হাতে নগদ (Closing Cash / আগামীকালের Opening): ${Formatters.formatTaka(summary.closingCash)}",
    "আজকের মোট বিক্রয় মূল্য: ${Formatters.formatTaka(summary.totalSalesValue)}",
    "সারের ক্রয়মূল্য: ${Formatters.formatTaka(summary.purchaseCost)}",
    "আজকের নিট লাভ: ${Formatters.formatTaka(summary.netProfit)}",
  )
}
