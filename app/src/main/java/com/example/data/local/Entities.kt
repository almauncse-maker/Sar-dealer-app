package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class UserRole(val titleBn: String) {
  SUPER_ADMIN("সুপার অ্যাডমিন"),
  UAO("উপজেলা কৃষি অফিসার (UAO)"),
  SAAO("উপ-সহকারী কৃষি অফিসার (SAAO)"),
  DEALER("সার ডিলার"),
  GODOWN_MANAGER("গোডাউন ম্যানেজার"),
}

enum class FertilizerType(val labelBn: String, val code: String) {
  UREA("ইউরিয়া", "UREA"),
  TSP("টিএসপি", "TSP"),
  DAP("ডিএপি", "DAP"),
  MOP("এমওপি", "MOP"),
}

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
  @PrimaryKey val id: String,
  val loginCode: String,
  val role: String,
  val displayName: String,
  val shopName: String = "",
  val dealerCode: String = "",
  val upazila: String = "শিবগঞ্জ",
  val unionName: String = "",
  val shopAddress: String = "",
  val mobile: String = "",
  val parentDealerId: String? = null,
  val passwordHash: String,
  val mustChangePassword: Boolean = true,
  val subscriptionStatus: String = "ACTIVE", // ACTIVE or SUSPENDED
  val trialDays: Int = 15, // 7, 15, or 30
  val trialExpiresAt: Long = System.currentTimeMillis() + 15L * 24 * 60 * 60 * 1000,
  val createdBy: String = "SYSTEM",
  val createdAt: Long = System.currentTimeMillis(),
)

/**
 * Zero-Knowledge projection for Super Admin.
 * Excludes all dealer financial, cashbook, due, and UAO audit comments.
 */
data class UserAccountSummary(
  val id: String,
  val loginCode: String,
  val role: String,
  val displayName: String,
  val shopName: String,
  val dealerCode: String,
  val upazila: String,
  val unionName: String,
  val subscriptionStatus: String,
  val trialDays: Int,
  val trialExpiresAt: Long,
  val mustChangePassword: Boolean,
)

@Entity(tableName = "dealer_configs")
data class DealerConfigEntity(
  @PrimaryKey val dealerId: String,
  val ureaRetailRate: Double = 1350.0,
  val tspRetailRate: Double = 1350.0,
  val dapRetailRate: Double = 1050.0,
  val mopRetailRate: Double = 1000.0,
  val ureaWholesaleRate: Double = 1310.0,
  val tspWholesaleRate: Double = 1310.0,
  val dapWholesaleRate: Double = 1015.0,
  val mopWholesaleRate: Double = 965.0,
  val ureaCostRate: Double = 1250.0,
  val tspCostRate: Double = 1250.0,
  val dapCostRate: Double = 950.0,
  val mopCostRate: Double = 900.0,
  val gatePassEnabled: Boolean = false,
  val digitalSealText: String = "BCIC / BADC অনুমোদিত সার ডিলার সিল",
  val digitalSignatureData: String = "",
  val openingCash: Double = 25000.0,
  val lastHwSerial: Int = 405,
  val lastPosSerial: Int = 10025,
  val lastDigSerial: Int = 50012,
)

@Entity(tableName = "fertilizer_stocks")
data class FertilizerStockEntity(
  @PrimaryKey val id: String, // "${dealerId}_${fertilizerType}"
  val dealerId: String,
  val fertilizerType: String, // UREA, TSP, DAP, MOP
  val openingBags: Int,
  val liftedTodayBags: Int,
  val soldTodayBags: Int,
  val currentBags: Int,
  val godownVerifiedMatch: Boolean = true,
  val godownRemark: String = "সঠিক",
)

@Entity(tableName = "monthly_quotas")
data class MonthlyQuotaEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dealerId: String,
  val monthLabel: String,
  val allocationType: String, // BCIC or BADC
  val ureaQuotaBags: Int,
  val tspQuotaBags: Int,
  val dapQuotaBags: Int,
  val mopQuotaBags: Int,
  val allocatedByUao: String,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "purchase_liftings")
data class PurchaseLiftingEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dealerId: String,
  val serialNo: Int,
  val liftingDate: String,
  val monthAndAllocationType: String,
  val doChallanNoAndDate: String,
  val totalMonthlyQuotaTons: Double,
  val ureaBags: Int,
  val tspBags: Int,
  val dapBags: Int,
  val mopBags: Int,
  val totalQuantityTons: Double,
  val remainingQuotaTons: Double,
  val truckNumber: String,
  val verificationStatus: String = "পেন্ডিং", // "UAO ভেরিফাইড" or "পেন্ডিং"
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "buyers")
data class BuyerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dealerId: String,
  val buyerType: String, // "FARMER" or "SUB_DEALER"
  val name: String,
  val shopOrFatherName: String = "",
  val mobile: String = "",
  val nidOrLicense: String = "",
  val licenseNo: String = "",
  val villageOrBazar: String = "",
  val unionName: String = "",
  val defaultCrop: String = "ধান",
  val defaultLandArea: String = "",
  val defaultLandUnit: String = "শতক",
  val totalDue: Double = 0.0,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  fun isIncomplete(): Boolean {
    return if (buyerType == "FARMER") {
      name.isBlank() || mobile.isBlank() || villageOrBazar.isBlank() || shopOrFatherName.isBlank() || nidOrLicense.isBlank()
    } else {
      name.isBlank() || mobile.isBlank() || villageOrBazar.isBlank()
    }
  }
}

@Entity(tableName = "buyer_edit_logs")
data class BuyerEditLogEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val buyerId: Long,
  val dealerId: String,
  val summary: String,
  val editedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sales")
data class SaleEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dealerId: String,
  val serialNo: Int,
  val saleDateDisplay: String,
  val memoNo: String,
  val receiptType: String, // "POS", "HW", "DIG"
  val buyerId: Long,
  val buyerType: String, // "FARMER", "SUB_DEALER"
  val buyerName: String,
  val fatherOrShopName: String,
  val nidOrLicense: String,
  val licenseNo: String = "",
  val mobile: String,
  val address: String,
  val season: String,
  val crop: String,
  val landDisplay: String,
  val ureaBags: Int,
  val tspBags: Int,
  val dapBags: Int,
  val mopBags: Int,
  val totalAmount: Double,
  val paidAmount: Double,
  val dueAmount: Double,
  val paymentMode: String, // "FULL_CASH", "FULL_DUE", "PARTIAL"
  val signatureSkipped: Boolean = true,
  val signatureData: String = "",
  val godownStatus: String = "অপেক্ষমাণ", // "অপেক্ষমাণ", "ডেলিভারি সম্পন্ন", "গেট পাস বন্ধ"
  val isManuallyLocked: Boolean = false,
  val uaoCorrectionTag: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "edit_requests")
data class EditRequestEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val saleId: Long,
  val dealerId: String,
  val memoNo: String,
  val reason: String,
  val proposedUreaBags: Int,
  val proposedTspBags: Int,
  val proposedDapBags: Int,
  val proposedMopBags: Int,
  val proposedNote: String,
  val status: String = "PENDING", // PENDING, APPROVED, REJECTED
  val reviewedByUao: String? = null,
  val uaoComment: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val reviewedAt: Long? = null,
)

@Entity(tableName = "cashbook_entries")
data class CashbookEntryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dealerId: String,
  val dateKey: String,
  val entryType: String, // CASH_SALE, DUE_COLLECTION, EXPENSE_LABOR_VAN, BANK_DO_PAYMENT, OWNER_WITHDRAWAL
  val direction: String, // IN or OUT
  val amount: Double,
  val description: String,
  val relatedBuyerId: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "daily_closings")
data class DailyClosingEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dealerId: String,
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
  val closedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "audit_stamps")
data class AuditStampEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dealerId: String,
  val uaoName: String,
  val upazila: String,
  val auditStatus: String,
  val comment: String,
  val stampedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "field_inspections")
data class FieldInspectionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val dealerId: String,
  val dealerName: String,
  val unionName: String,
  val saaoName: String,
  val saaoId: String,
  val note: String,
  val stockMatchObserved: Boolean,
  val photoPath: String,
  val latitude: Double,
  val longitude: Double,
  val inspectedAt: Long = System.currentTimeMillis(),
)
