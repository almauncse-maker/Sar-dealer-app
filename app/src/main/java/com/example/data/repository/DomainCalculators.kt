package com.example.data.repository

import com.example.data.local.CashbookEntryEntity
import com.example.data.local.DealerConfigEntity
import com.example.data.local.SaleEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SaleLockInfo(
  val isEditable: Boolean,
  val remainingSeconds: Long,
  val lockReason: String,
)

data class CashbookSummary(
  val dateKey: String,
  val openingCash: Double,
  val cashSales: Double,
  val dueCollected: Double,
  val totalCashIn: Double,
  val dailyExpenses: Double,
  val bankDepositDo: Double,
  val ownerWithdrawal: Double,
  val totalCashOut: Double,
  val closingCash: Double,
  val totalSalesValue: Double,
  val purchaseCost: Double,
  val netProfit: Double,
)

object DomainCalculators {
  fun evaluateSaleLock(
    sale: SaleEntity,
    indexInNewestFirstList: Int,
    nowMs: Long = System.currentTimeMillis(),
  ): SaleLockInfo {
    if (sale.isManuallyLocked) {
      return SaleLockInfo(false, 0L, "স্থায়ী লক")
    }
    if (indexInNewestFirstList >= 3) {
      return SaleLockInfo(false, 0L, "৩+ নতুন বিক্রয়ের পর লকড")
    }
    val elapsedMs = nowMs - sale.createdAt
    val graceMs = 30L * 60L * 1000L
    return if (elapsedMs >= graceMs) {
      SaleLockInfo(false, 0L, "৩০ মিনিট অতিক্রান্ত (লকড)")
    } else {
      SaleLockInfo(true, (graceMs - elapsedMs) / 1000L, "সংশোধনযোগ্য")
    }
  }

  fun computeCashbookSummary(
    config: DealerConfigEntity?,
    entries: List<CashbookEntryEntity>,
    sales: List<SaleEntity>,
    todayKey: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
    todayDisplay: String = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date()),
  ): CashbookSummary {
    val opening = config?.openingCash ?: 0.0
    val cashSales = entries.filter { it.entryType == "CASH_SALE" }.sumOf { it.amount }
    val dueCollected = entries.filter { it.entryType == "DUE_COLLECTION" }.sumOf { it.amount }
    val totalCashIn = opening + cashSales + dueCollected

    val dailyExpenses = entries.filter { it.entryType == "EXPENSE_LABOR_VAN" }.sumOf { it.amount }
    val bankDeposit = entries.filter { it.entryType == "BANK_DO_PAYMENT" }.sumOf { it.amount }
    val ownerWithdrawal = entries.filter { it.entryType == "OWNER_WITHDRAWAL" }.sumOf { it.amount }
    val totalCashOut = dailyExpenses + bankDeposit + ownerWithdrawal
    val closingCash = totalCashIn - totalCashOut

    val todaysSales = sales.filter { it.saleDateDisplay == todayDisplay }
    val totalSalesValue = todaysSales.sumOf { it.totalAmount }
    val cfg = config ?: DealerConfigEntity(dealerId = "")
    val purchaseCost = todaysSales.sumOf { s ->
      s.ureaBags * cfg.ureaCostRate +
        s.tspBags * cfg.tspCostRate +
        s.dapBags * cfg.dapCostRate +
        s.mopBags * cfg.mopCostRate
    }
    val netProfit = totalSalesValue - purchaseCost - dailyExpenses

    return CashbookSummary(
      dateKey = todayKey,
      openingCash = opening,
      cashSales = cashSales,
      dueCollected = dueCollected,
      totalCashIn = totalCashIn,
      dailyExpenses = dailyExpenses,
      bankDepositDo = bankDeposit,
      ownerWithdrawal = ownerWithdrawal,
      totalCashOut = totalCashOut,
      closingCash = closingCash,
      totalSalesValue = totalSalesValue,
      purchaseCost = purchaseCost,
      netProfit = netProfit,
    )
  }
}
