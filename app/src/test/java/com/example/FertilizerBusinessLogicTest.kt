package com.example

import com.example.data.local.*
import com.example.data.repository.DomainCalculators
import com.example.data.security.PasswordHasher
import com.example.util.Formatters
import com.example.util.SignatureCodec
import org.junit.Assert.*
import org.junit.Test

class FertilizerBusinessLogicTest {

  @Test
  fun signatureCodec_encodesDecodesAndRejectsPlainText() {
    val strokes = listOf(
      listOf(0.1f to 0.2f, 0.5f to 0.8f, 0.9f to 0.3f),
      listOf(0.2f to 0.9f, 0.8f to 0.9f),
    )
    val encoded = SignatureCodec.encodeNormalizedStrokes(strokes)
    assertTrue(SignatureCodec.hasVectorSignature(encoded))
    val decoded = SignatureCodec.decodeNormalizedStrokes(encoded)
    assertEquals(2, decoded.size)
    assertEquals(3, decoded[0].size)
    assertEquals(0.1f, decoded[0][0].first, 0.005f)
    assertFalse(SignatureCodec.hasVectorSignature("স্কিপ করা হয়েছে"))
    assertFalse(SignatureCodec.hasVectorSignature(""))
  }

  @Test
  fun passwordHasher_verifiesCorrectAndRejectsWrongPassword() {
    val hash = PasswordHasher.hashPassword("SecretPass123")
    assertTrue(hash.contains(":"))
    assertTrue(PasswordHasher.verifyPassword("SecretPass123", hash))
    assertFalse(PasswordHasher.verifyPassword("WrongPass", hash))
  }

  @Test
  fun bagsToTons_convertsUsing20BagsPerTon() {
    assertEquals(1.0, Formatters.bagsToTons(20), 0.0001)
    assertEquals(2.5, Formatters.bagsToTons(50), 0.0001)
  }

  @Test
  fun evaluateSaleLock_enforces30MinAnd3NewerSalesRule() {
    val now = 1_000_000_000L
    val freshSale = SaleEntity(
      dealerId = "D1", serialNo = 1, saleDateDisplay = "13/12/2026", memoNo = "POS-1",
      receiptType = "POS", buyerId = 1, buyerType = "FARMER", buyerName = "Test",
      fatherOrShopName = "-", nidOrLicense = "-", mobile = "01700000000", address = "Village",
      season = "রবি", crop = "ধান", landDisplay = "50 শতক", ureaBags = 2, tspBags = 0,
      dapBags = 0, mopBags = 0, totalAmount = 2700.0, paidAmount = 2700.0, dueAmount = 0.0,
      paymentMode = "FULL_CASH", createdAt = now - 5 * 60 * 1000L,
    )

    val lockEditable = DomainCalculators.evaluateSaleLock(freshSale, indexInNewestFirstList = 1, nowMs = now)
    assertTrue(lockEditable.isEditable)
    assertTrue(lockEditable.remainingSeconds > 0)

    val lockFourthSale = DomainCalculators.evaluateSaleLock(freshSale, indexInNewestFirstList = 3, nowMs = now)
    assertFalse(lockFourthSale.isEditable)

    val lockExpired = DomainCalculators.evaluateSaleLock(freshSale, indexInNewestFirstList = 0, nowMs = now + 31 * 60 * 1000L)
    assertFalse(lockExpired.isEditable)
  }

  @Test
  fun cashbookSummary_calculatesExactClosingCashAndNetProfit() {
    val cfg = DealerConfigEntity(
      dealerId = "D1",
      openingCash = 10000.0,
      ureaCostRate = 1200.0,
    )
    val entries = listOf(
      CashbookEntryEntity(dealerId = "D1", dateKey = "2026-12-13", entryType = "CASH_SALE", direction = "IN", amount = 5000.0, description = "Sale"),
      CashbookEntryEntity(dealerId = "D1", dateKey = "2026-12-13", entryType = "DUE_COLLECTION", direction = "IN", amount = 2000.0, description = "Due"),
      CashbookEntryEntity(dealerId = "D1", dateKey = "2026-12-13", entryType = "EXPENSE_LABOR_VAN", direction = "OUT", amount = 500.0, description = "Labor"),
      CashbookEntryEntity(dealerId = "D1", dateKey = "2026-12-13", entryType = "BANK_DO_PAYMENT", direction = "OUT", amount = 3000.0, description = "Bank"),
      CashbookEntryEntity(dealerId = "D1", dateKey = "2026-12-13", entryType = "OWNER_WITHDRAWAL", direction = "OUT", amount = 1000.0, description = "Owner"),
    )
    val todayDisp = Formatters.formatDate(System.currentTimeMillis())
    val sales = listOf(
      SaleEntity(
        dealerId = "D1", serialNo = 1, saleDateDisplay = todayDisp, memoNo = "POS-1",
        receiptType = "POS", buyerId = 1, buyerType = "FARMER", buyerName = "Farmer",
        fatherOrShopName = "-", nidOrLicense = "-", mobile = "017", address = "V",
        season = "রবি", crop = "ধান", landDisplay = "1 একর", ureaBags = 5, tspBags = 0,
        dapBags = 0, mopBags = 0, totalAmount = 6750.0, paidAmount = 5000.0, dueAmount = 1750.0,
        paymentMode = "PARTIAL",
      )
    )

    val summary = DomainCalculators.computeCashbookSummary(cfg, entries, sales, todayDisplay = todayDisp)
    assertEquals(17000.0, summary.totalCashIn, 0.01)
    assertEquals(4500.0, summary.totalCashOut, 0.01)
    assertEquals(12500.0, summary.closingCash, 0.01)
    assertEquals(250.0, summary.netProfit, 0.01)
  }
}
