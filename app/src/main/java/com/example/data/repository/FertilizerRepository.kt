package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.*
import com.example.data.preferences.SessionPreferences
import com.example.data.security.PasswordHasher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class AuthResult {
  data class Success(val account: UserAccountEntity) : AuthResult()
  data class Error(val message: String) : AuthResult()
}

class FertilizerRepository(
  private val context: Context,
  private val db: AppDatabase,
  private val prefs: SessionPreferences,
) {
  val activeUserId: Flow<String?> = prefs.activeUserId
  val defaultTrialDays: Flow<Int> = prefs.defaultTrialDays

  suspend fun ensureSeeded() {
    DatabaseSeeder.seedIfEmpty(db)
  }

  fun observeAccount(userId: String): Flow<UserAccountEntity?> = db.userAccountDao().observeById(userId)

  // Zero-Knowledge summary list for Super Admin only
  fun observeUserSummaries(): Flow<List<UserAccountSummary>> = db.userAccountDao().observeAllSummaries()

  fun observeAllDealers(): Flow<List<UserAccountEntity>> = db.userAccountDao().observeAllDealers()

  fun observeDealersByUnion(unionName: String): Flow<List<UserAccountEntity>> =
    db.userAccountDao().observeDealersByUnion(unionName)

  fun observeSaaoByUpazila(upazila: String): Flow<List<UserAccountEntity>> =
    db.userAccountDao().observeSaaoByUpazila(upazila)

  fun observeDealerConfig(dealerId: String): Flow<DealerConfigEntity?> =
    db.dealerConfigDao().observeConfig(dealerId)

  fun observeStocks(dealerId: String): Flow<List<FertilizerStockEntity>> = db.stockDao().observeStocks(dealerId)

  fun observeQuotas(dealerId: String): Flow<List<MonthlyQuotaEntity>> =
    db.quotaAndLiftingDao().observeQuotas(dealerId)

  fun observeAllQuotas(): Flow<List<MonthlyQuotaEntity>> = db.quotaAndLiftingDao().observeAllQuotas()

  fun observeLiftings(dealerId: String): Flow<List<PurchaseLiftingEntity>> =
    db.quotaAndLiftingDao().observeLiftings(dealerId)

  fun observeBuyers(dealerId: String): Flow<List<BuyerEntity>> = db.buyerDao().observeBuyers(dealerId)

  fun observeBuyerEditLogs(buyerId: Long): Flow<List<BuyerEditLogEntity>> =
    db.buyerDao().observeEditLogs(buyerId)

  fun observeSales(dealerId: String): Flow<List<SaleEntity>> = db.saleDao().observeSales(dealerId)

  fun observeSalesByBuyer(buyerId: Long): Flow<List<SaleEntity>> = db.saleDao().observeSalesByBuyer(buyerId)

  fun observeCashbookForToday(dealerId: String): Flow<List<CashbookEntryEntity>> =
    db.cashbookDao().observeEntriesForDate(dealerId, todayKey())

  fun observeDailyClosings(dealerId: String): Flow<List<DailyClosingEntity>> =
    db.cashbookDao().observeClosings(dealerId)

  fun observeEditRequestsForDealer(dealerId: String): Flow<List<EditRequestEntity>> =
    db.oversightDao().observeEditRequestsForDealer(dealerId)

  fun observeAllEditRequests(): Flow<List<EditRequestEntity>> = db.oversightDao().observeAllEditRequests()

  fun observeAuditsForDealer(dealerId: String): Flow<List<AuditStampEntity>> =
    db.oversightDao().observeAuditsForDealer(dealerId)

  fun observeAllAudits(): Flow<List<AuditStampEntity>> = db.oversightDao().observeAllAudits()

  fun observeInspectionsForDealer(dealerId: String): Flow<List<FieldInspectionEntity>> =
    db.oversightDao().observeInspectionsForDealer(dealerId)

  fun observeInspectionsForUnion(unionName: String): Flow<List<FieldInspectionEntity>> =
    db.oversightDao().observeInspectionsForUnion(unionName)

  fun observeAllInspections(): Flow<List<FieldInspectionEntity>> =
    db.oversightDao().observeAllInspections()

  suspend fun login(loginCode: String, password: String, allowedRoles: Set<UserRole>): AuthResult {
    val account = db.userAccountDao().getByLoginCode(loginCode.trim())
      ?: return AuthResult.Error("ইউজার আইডি পাওয়া যায়নি।")

    val role = runCatching { UserRole.valueOf(account.role) }.getOrNull()
      ?: return AuthResult.Error("অবৈধ ইউজার রোল।")

    if (role !in allowedRoles) {
      return AuthResult.Error("এই পোর্টালে আপনার আইডি দিয়ে লগইন অনুমোদিত নয়।")
    }
    if (account.subscriptionStatus == "SUSPENDED") {
      return AuthResult.Error("আপনার সাবস্ক্রিপশন স্থগিত (Suspended) করা হয়েছে। অ্যাডমিনের সাথে যোগাযোগ করুন।")
    }
    if (!PasswordHasher.verifyPassword(password, account.passwordHash)) {
      return AuthResult.Error("ভুল পাসওয়ার্ড। অনুগ্রহ করে সঠিক পাসওয়ার্ড দিন।")
    }
    prefs.setActiveUserId(account.id)
    return AuthResult.Success(account)
  }

  suspend fun quickLoginRole(role: UserRole): AuthResult {
    val account = db.userAccountDao().getFirstByRole(role.name)
      ?: return AuthResult.Error("এই রোলের জন্য কোনো অ্যাকাউন্ট পাওয়া যায়নি।")
    if (account.subscriptionStatus == "SUSPENDED") {
      return AuthResult.Error("এই অ্যাকাউন্টটি বর্তমানে স্থগিত রয়েছে।")
    }
    prefs.setActiveUserId(account.id)
    return AuthResult.Success(account)
  }

  suspend fun logout() {
    prefs.setActiveUserId(null)
  }

  suspend fun changeOwnPassword(userId: String, newPassword: String): Result<Unit> {
    if (newPassword.length < 6) {
      return Result.failure(IllegalArgumentException("পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"))
    }
    val acc = db.userAccountDao().getById(userId)
      ?: return Result.failure(IllegalStateException("অ্যাকাউন্ট পাওয়া যায়নি।"))
    db.userAccountDao().update(
      acc.copy(
        passwordHash = PasswordHasher.hashPassword(newPassword),
        mustChangePassword = false,
      )
    )
    return Result.success(Unit)
  }

  suspend fun setDefaultTrialDays(days: Int) {
    prefs.setDefaultTrialDays(days)
  }

  suspend fun createAccountWithTempPassword(
    role: UserRole,
    loginCode: String,
    displayName: String,
    shopName: String,
    dealerCode: String,
    upazila: String,
    unionName: String,
    shopAddress: String,
    mobile: String,
    createdBy: String,
    parentDealerId: String? = null,
  ): Result<String> {
    val trimmedCode = loginCode.trim()
    if (trimmedCode.isBlank() || displayName.isBlank()) {
      return Result.failure(IllegalArgumentException("ইউজার আইডি ও নাম অবশ্যই পূরণ করুন।"))
    }
    if (db.userAccountDao().getByLoginCode(trimmedCode) != null) {
      return Result.failure(IllegalArgumentException("এই লগইন আইডি ইতোমধ্যে ব্যবহৃত হয়েছে।"))
    }
    val trialDays = prefs.defaultTrialDays.first()
    val tempPassword = PasswordHasher.generateTemporaryPassword()
    val now = System.currentTimeMillis()
    val id = "${role.name.take(3)}-${trimmedCode.uppercase()}-${now % 10000}"

    db.withTransaction {
      db.userAccountDao().upsert(
        UserAccountEntity(
          id = id,
          loginCode = trimmedCode,
          role = role.name,
          displayName = displayName.trim(),
          shopName = shopName.trim(),
          dealerCode = dealerCode.trim(),
          upazila = upazila.trim().ifBlank { "শিবগঞ্জ" },
          unionName = unionName.trim(),
          shopAddress = shopAddress.trim(),
          mobile = mobile.trim(),
          parentDealerId = parentDealerId,
          passwordHash = PasswordHasher.hashPassword(tempPassword),
          mustChangePassword = true,
          subscriptionStatus = "ACTIVE",
          trialDays = trialDays,
          trialExpiresAt = now + trialDays.toLong() * 24 * 60 * 60 * 1000L,
          createdBy = createdBy,
          createdAt = now,
        )
      )

      if (role == UserRole.DEALER) {
        db.dealerConfigDao().upsert(
          DealerConfigEntity(
            dealerId = id,
            digitalSealText = "${shopName.trim()} • কোড: ${dealerCode.trim()}",
          )
        )
        db.stockDao().upsertAll(
          FertilizerType.entries.map { type ->
            FertilizerStockEntity(
              id = "${id}_${type.code}",
              dealerId = id,
              fertilizerType = type.code,
              openingBags = 0,
              liftedTodayBags = 0,
              soldTodayBags = 0,
              currentBags = 0,
            )
          }
        )
      }
    }
    return Result.success(tempPassword)
  }

  suspend fun resetPasswordToTemp(userId: String): Result<String> {
    val acc = db.userAccountDao().getById(userId)
      ?: return Result.failure(IllegalStateException("ইউজার পাওয়া যায়নি।"))
    val temp = PasswordHasher.generateTemporaryPassword()
    db.userAccountDao().update(
      acc.copy(
        passwordHash = PasswordHasher.hashPassword(temp),
        mustChangePassword = true,
      )
    )
    return Result.success(temp)
  }

  suspend fun toggleSubscriptionStatus(userId: String) {
    val acc = db.userAccountDao().getById(userId) ?: return
    val next = if (acc.subscriptionStatus == "ACTIVE") "SUSPENDED" else "ACTIVE"
    db.userAccountDao().update(acc.copy(subscriptionStatus = next))
  }

  suspend fun updateDealerSettings(
    dealerId: String,
    shopAddress: String,
    config: DealerConfigEntity,
  ) {
    db.withTransaction {
      val acc = db.userAccountDao().getById(dealerId)
      if (acc != null) {
        // Dealer Code and Union remain strictly read-only for dealer
        db.userAccountDao().update(acc.copy(shopAddress = shopAddress.trim()))
      }
      db.dealerConfigDao().upsert(config)
    }
  }

  suspend fun findBuyerByMobileOrNid(dealerId: String, query: String): BuyerEntity? {
    val clean = query.trim()
    if (clean.isBlank()) return null
    return db.buyerDao().findByMobileOrNid(dealerId, clean)
  }

  suspend fun saveOrUpdateBuyer(
    dealerId: String,
    existingId: Long?,
    buyerType: String,
    name: String,
    shopOrFatherName: String,
    mobile: String,
    nidOrLicense: String,
    licenseNo: String = "",
    villageOrBazar: String,
    unionName: String,
    defaultCrop: String,
    defaultLandArea: String,
    defaultLandUnit: String,
  ): Result<Long> {
    if (buyerType == "FARMER") {
      if (name.isBlank() || mobile.isBlank() || villageOrBazar.isBlank() || shopOrFatherName.isBlank() || nidOrLicense.isBlank()) {
        return Result.failure(IllegalArgumentException("কৃষকের কোনো তথ্য ঐচ্ছিক নয়—নাম, মোবাইল, গ্রাম, পিতার নাম ও এনআইডি সবগুলো পূরণ করুন।"))
      }
    } else if (name.isBlank() || mobile.isBlank() || villageOrBazar.isBlank()) {
      return Result.failure(IllegalArgumentException("সাব-ডিলারের নাম, মোবাইল নম্বর এবং ইউনিয়ন/বাজার অবশ্যই দিন।"))
    }
    return db.withTransaction {
      val now = System.currentTimeMillis()
      if (existingId == null || existingId == 0L) {
        val id = db.buyerDao().insertBuyer(
          BuyerEntity(
            dealerId = dealerId,
            buyerType = buyerType,
            name = name.trim(),
            shopOrFatherName = shopOrFatherName.trim(),
            mobile = mobile.trim(),
            nidOrLicense = nidOrLicense.trim(),
            licenseNo = if (buyerType == "SUB_DEALER") licenseNo.trim() else "",
            villageOrBazar = villageOrBazar.trim(),
            unionName = unionName.trim(),
            defaultCrop = defaultCrop.ifBlank { "ধান" },
            defaultLandArea = defaultLandArea.trim(),
            defaultLandUnit = defaultLandUnit.ifBlank { "শতক" },
            createdAt = now,
            updatedAt = now,
          )
        )
        Result.success(id)
      } else {
        val old = db.buyerDao().getBuyerById(existingId)
          ?: return@withTransaction Result.failure(IllegalStateException("ক্রেতার তথ্য পাওয়া যায়নি।"))
        val changes = mutableListOf<String>()
        if (old.name != name.trim()) changes.add("নাম: ${old.name} -> ${name.trim()}")
        if (old.mobile != mobile.trim()) changes.add("মোবাইল: ${old.mobile} -> ${mobile.trim()}")
        if (old.nidOrLicense != nidOrLicense.trim()) changes.add("এনআইডি হালনাগাদ")
        if (old.licenseNo != licenseNo.trim()) changes.add("লাইসেন্স নং হালনাগাদ")
        if (old.villageOrBazar != villageOrBazar.trim()) changes.add("ঠিকানা: ${old.villageOrBazar} -> ${villageOrBazar.trim()}")
        if (old.shopOrFatherName != shopOrFatherName.trim()) changes.add("পিতা/দোকান হালনাগাদ")

        db.buyerDao().updateBuyer(
          old.copy(
            name = name.trim(),
            shopOrFatherName = shopOrFatherName.trim(),
            mobile = mobile.trim(),
            nidOrLicense = nidOrLicense.trim(),
            licenseNo = if (old.buyerType == "SUB_DEALER") licenseNo.trim() else "",
            villageOrBazar = villageOrBazar.trim(),
            unionName = unionName.trim(),
            defaultCrop = defaultCrop.ifBlank { old.defaultCrop },
            defaultLandArea = defaultLandArea.trim(),
            defaultLandUnit = defaultLandUnit.ifBlank { old.defaultLandUnit },
            updatedAt = now,
          )
        )
        if (changes.isNotEmpty()) {
          db.buyerDao().insertEditLog(
            BuyerEditLogEntity(
              buyerId = old.id,
              dealerId = dealerId,
              summary = changes.joinToString(", "),
              editedAt = now,
            )
          )
        }
        Result.success(old.id)
      }
    }
  }

  suspend fun checkDuplicateMemo(dealerId: String, memoNo: String): Boolean {
    return db.saleDao().findByMemoNo(dealerId, memoNo.trim()) != null
  }

  suspend fun completeSale(
    dealerId: String,
    buyerType: String,
    existingBuyerId: Long?,
    buyerName: String,
    fatherOrShopName: String,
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
    paidAmountInput: Double,
    signatureSkipped: Boolean,
    signatureData: String,
    receiptType: String,
    memoNo: String,
  ): Result<SaleEntity> {
    val totalBags = ureaBags + tspBags + dapBags + mopBags
    if (totalBags <= 0) {
      return Result.failure(IllegalArgumentException("কমপক্ষে ১ বস্তা সার নির্বাচন করুন।"))
    }
    if (buyerType == "FARMER") {
      if (buyerName.isBlank() || mobile.isBlank() || nidOrLicense.isBlank() || fatherOrShopName.isBlank() || address.isBlank() || season.isBlank() || crop.isBlank() || landArea.isBlank()) {
        return Result.failure(IllegalArgumentException("কৃষকের কোনো তথ্য ঐচ্ছিক নয়—নাম, মোবাইল, এনআইডি, পিতার নাম, গ্রাম, মৌসুম, ফসল ও জমির পরিমাণ সবগুলো পূরণ করুন।"))
      }
    } else if (buyerName.isBlank() || mobile.isBlank()) {
      return Result.failure(IllegalArgumentException("সাব-ডিলারের নাম ও মোবাইল নম্বর দিন।"))
    }
    val cleanMemo = memoNo.trim()
    if (cleanMemo.isBlank()) {
      return Result.failure(IllegalArgumentException("মেমো নম্বর দিন।"))
    }

    return db.withTransaction {
      if (db.saleDao().findByMemoNo(dealerId, cleanMemo) != null) {
        return@withTransaction Result.failure(IllegalArgumentException("এই মেমো নম্বর ($cleanMemo) পূর্বে ব্যবহৃত হয়েছে!"))
      }

      val config = db.dealerConfigDao().getConfig(dealerId) ?: DealerConfigEntity(dealerId = dealerId)
      val stocks = db.stockDao().getStocks(dealerId).associateBy { it.fertilizerType }

      fun checkStock(code: String, needed: Int, label: String): String? {
        val avail = stocks[code]?.currentBags ?: 0
        return if (needed > avail) "$label পর্যাপ্ত মজুদ নেই (মজুদ: $avail বস্তা)" else null
      }
      checkStock("UREA", ureaBags, "ইউরিয়া")?.let { return@withTransaction Result.failure(IllegalStateException(it)) }
      checkStock("TSP", tspBags, "টিএসপি")?.let { return@withTransaction Result.failure(IllegalStateException(it)) }
      checkStock("DAP", dapBags, "ডিএপি")?.let { return@withTransaction Result.failure(IllegalStateException(it)) }
      checkStock("MOP", mopBags, "এমওপি")?.let { return@withTransaction Result.failure(IllegalStateException(it)) }

      val totalAmount = if (buyerType == "FARMER") {
        ureaBags * config.ureaRetailRate +
          tspBags * config.tspRetailRate +
          dapBags * config.dapRetailRate +
          mopBags * config.mopRetailRate
      } else {
        ureaBags * config.ureaWholesaleRate +
          tspBags * config.tspWholesaleRate +
          dapBags * config.dapWholesaleRate +
          mopBags * config.mopWholesaleRate
      }

      val paidAmount = when (paymentMode) {
        "FULL_CASH" -> totalAmount
        "FULL_DUE" -> 0.0
        else -> paidAmountInput.coerceIn(0.0, totalAmount)
      }
      val dueAmount = (totalAmount - paidAmount).coerceAtLeast(0.0)
      val now = System.currentTimeMillis()

      // Upsert Buyer
      val buyerId = if (existingBuyerId != null && existingBuyerId > 0L) {
        val oldBuyer = db.buyerDao().getBuyerById(existingBuyerId)
        if (oldBuyer != null) {
          db.buyerDao().updateBuyer(
            oldBuyer.copy(
              totalDue = oldBuyer.totalDue + dueAmount,
              updatedAt = now,
            )
          )
          oldBuyer.id
        } else {
          db.buyerDao().insertBuyer(
            BuyerEntity(
              dealerId = dealerId,
              buyerType = buyerType,
              name = buyerName.trim(),
              shopOrFatherName = fatherOrShopName.trim(),
              mobile = mobile.trim(),
              nidOrLicense = nidOrLicense.trim(),
              licenseNo = if (buyerType == "SUB_DEALER") licenseNo.trim() else "",
              villageOrBazar = address.trim(),
              defaultCrop = crop,
              defaultLandArea = landArea,
              defaultLandUnit = landUnit,
              totalDue = dueAmount,
              createdAt = now,
              updatedAt = now,
            )
          )
        }
      } else {
        val found = if (mobile.isNotBlank()) db.buyerDao().findByMobileOrNid(dealerId, mobile.trim()) else null
        if (found != null) {
          db.buyerDao().updateBuyer(found.copy(totalDue = found.totalDue + dueAmount, updatedAt = now))
          found.id
        } else {
          db.buyerDao().insertBuyer(
            BuyerEntity(
              dealerId = dealerId,
              buyerType = buyerType,
              name = buyerName.trim(),
              shopOrFatherName = fatherOrShopName.trim(),
              mobile = mobile.trim(),
              nidOrLicense = nidOrLicense.trim(),
              licenseNo = if (buyerType == "SUB_DEALER") licenseNo.trim() else "",
              villageOrBazar = address.trim(),
              defaultCrop = crop,
              defaultLandArea = landArea,
              defaultLandUnit = landUnit,
              totalDue = dueAmount,
              createdAt = now,
              updatedAt = now,
            )
          )
        }
      }

      // Deduct Stocks
      val deductions = mapOf("UREA" to ureaBags, "TSP" to tspBags, "DAP" to dapBags, "MOP" to mopBags)
      for ((code, qty) in deductions) {
        if (qty > 0) {
          val st = stocks[code]!!
          db.stockDao().upsert(
            st.copy(
              soldTodayBags = st.soldTodayBags + qty,
              currentBags = (st.currentBags - qty).coerceAtLeast(0),
            )
          )
        }
      }

      val existingSales = db.saleDao().getSales(dealerId)
      val nextSerial = (existingSales.maxOfOrNull { it.serialNo } ?: 0) + 1
      val dateDisp = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(now))
      val landDisplay = if (buyerType == "SUB_DEALER" || landArea.isBlank()) "-" else "${landArea.trim()} $landUnit"
      val cropDisplay = if (buyerType == "SUB_DEALER") "সাব-ডিলার বিতরণ" else crop

      val sale = SaleEntity(
        dealerId = dealerId,
        serialNo = nextSerial,
        saleDateDisplay = dateDisp,
        memoNo = cleanMemo,
        receiptType = receiptType,
        buyerId = buyerId,
        buyerType = buyerType,
        buyerName = buyerName.trim(),
        fatherOrShopName = fatherOrShopName.trim().ifBlank { "-" },
        nidOrLicense = nidOrLicense.trim().ifBlank { "-" },
        licenseNo = if (buyerType == "SUB_DEALER") licenseNo.trim().ifBlank { "-" } else "",
        mobile = mobile.trim(),
        address = address.trim(),
        season = season,
        crop = cropDisplay,
        landDisplay = landDisplay,
        ureaBags = ureaBags,
        tspBags = tspBags,
        dapBags = dapBags,
        mopBags = mopBags,
        totalAmount = totalAmount,
        paidAmount = paidAmount,
        dueAmount = dueAmount,
        paymentMode = paymentMode,
        signatureSkipped = signatureSkipped,
        signatureData = if (signatureSkipped) "স্কিপড" else signatureData.ifBlank { "স্বাক্ষরিত" },
        godownStatus = if (config.gatePassEnabled) "অপেক্ষমাণ" else "গেট পাস বন্ধ",
        isManuallyLocked = false,
        createdAt = now,
      )
      val insertedId = db.saleDao().insertSale(sale)

      // Update Cashbook
      if (paidAmount > 0) {
        db.cashbookDao().insertEntry(
          CashbookEntryEntity(
            dealerId = dealerId,
            dateKey = todayKey(),
            entryType = "CASH_SALE",
            direction = "IN",
            amount = paidAmount,
            description = "বিক্রয় মেমো $cleanMemo (${buyerName.trim()})",
            relatedBuyerId = buyerId,
            createdAt = now,
          )
        )
      }

      // Update serial suggestions
      val updatedConfig = when (receiptType) {
        "POS" -> config.copy(lastPosSerial = config.lastPosSerial + 1)
        "HW" -> {
          val num = Regex("\\d+$").find(cleanMemo)?.value?.toIntOrNull()
          config.copy(lastHwSerial = maxOf(config.lastHwSerial, num ?: config.lastHwSerial))
        }
        "DIG" -> config.copy(lastDigSerial = config.lastDigSerial + 1)
        else -> config
      }
      db.dealerConfigDao().upsert(updatedConfig)

      Result.success(sale.copy(id = insertedId))
    }
  }

  fun evaluateSaleLock(sale: SaleEntity, indexInNewestFirstList: Int, nowMs: Long = System.currentTimeMillis()): SaleLockInfo =
    DomainCalculators.evaluateSaleLock(sale, indexInNewestFirstList, nowMs)

  suspend fun updateSaleSignature(saleId: Long, signatureData: String): Result<Unit> {
    if (signatureData.isBlank()) {
      return Result.failure(IllegalArgumentException("অনুগ্রহ করে স্বাক্ষর করুন।"))
    }
    val sale = db.saleDao().getSaleById(saleId)
      ?: return Result.failure(IllegalStateException("বিক্রয় রেকর্ড পাওয়া যায়নি।"))
    db.saleDao().updateSale(
      sale.copy(
        signatureSkipped = false,
        signatureData = signatureData,
      )
    )
    return Result.success(Unit)
  }

  suspend fun editRecentSale(
    saleId: Long,
    newUrea: Int,
    newTsp: Int,
    newDap: Int,
    newMop: Int,
    newSeason: String,
    newCrop: String,
    newLandDisplay: String,
  ): Result<Unit> {
    if (newUrea + newTsp + newDap + newMop <= 0) {
      return Result.failure(IllegalArgumentException("কমপক্ষে ১ বস্তা সার থাকতে হবে।"))
    }
    return db.withTransaction {
      val sale = db.saleDao().getSaleById(saleId)
        ?: return@withTransaction Result.failure(IllegalStateException("বিক্রয় রেকর্ড পাওয়া যায়নি।"))
      val allSales = db.saleDao().getSales(sale.dealerId)
      val idx = allSales.indexOfFirst { it.id == saleId }
      val lock = evaluateSaleLock(sale, if (idx == -1) 99 else idx)
      if (!lock.isEditable) {
        return@withTransaction Result.failure(IllegalStateException("এই মেমোটি ইতোমধ্যে লক হয়ে গেছে। UAO অনুমোদনের জন্য আবেদন করুন।"))
      }

      val config = db.dealerConfigDao().getConfig(sale.dealerId) ?: DealerConfigEntity(dealerId = sale.dealerId)
      val stocks = db.stockDao().getStocks(sale.dealerId).associateBy { it.fertilizerType }

      val deltas = mapOf(
        "UREA" to (newUrea - sale.ureaBags),
        "TSP" to (newTsp - sale.tspBags),
        "DAP" to (newDap - sale.dapBags),
        "MOP" to (newMop - sale.mopBags),
      )
      for ((code, delta) in deltas) {
        val st = stocks[code]!!
        if (delta > st.currentBags) {
          return@withTransaction Result.failure(IllegalStateException("$code গোডাউনে পর্যাপ্ত মজুদ নেই।"))
        }
      }
      for ((code, delta) in deltas) {
        if (delta != 0) {
          val st = stocks[code]!!
          db.stockDao().upsert(
            st.copy(
              soldTodayBags = (st.soldTodayBags + delta).coerceAtLeast(0),
              currentBags = (st.currentBags - delta).coerceAtLeast(0),
            )
          )
        }
      }

      val newTotal = if (sale.buyerType == "FARMER") {
        newUrea * config.ureaRetailRate + newTsp * config.tspRetailRate + newDap * config.dapRetailRate + newMop * config.mopRetailRate
      } else {
        newUrea * config.ureaWholesaleRate + newTsp * config.tspWholesaleRate + newDap * config.dapWholesaleRate + newMop * config.mopWholesaleRate
      }
      val newPaid = sale.paidAmount.coerceAtMost(newTotal)
      val newDue = (newTotal - newPaid).coerceAtLeast(0.0)
      val dueDiff = newDue - sale.dueAmount

      val buyer = db.buyerDao().getBuyerById(sale.buyerId)
      if (buyer != null && dueDiff != 0.0) {
        db.buyerDao().updateBuyer(buyer.copy(totalDue = (buyer.totalDue + dueDiff).coerceAtLeast(0.0)))
      }

      db.saleDao().updateSale(
        sale.copy(
          ureaBags = newUrea,
          tspBags = newTsp,
          dapBags = newDap,
          mopBags = newMop,
          season = newSeason,
          crop = if (sale.buyerType == "SUB_DEALER") "সাব-ডিলার বিতরণ" else newCrop,
          landDisplay = newLandDisplay,
          totalAmount = newTotal,
          paidAmount = newPaid,
          dueAmount = newDue,
        )
      )
      Result.success(Unit)
    }
  }

  suspend fun addPurchaseLifting(
    dealerId: String,
    monthLabel: String,
    allocationType: String,
    doChallanNoAndDate: String,
    totalMonthlyQuotaTons: Double,
    ureaBags: Int,
    tspBags: Int,
    dapBags: Int,
    mopBags: Int,
    truckNumber: String,
  ): Result<Unit> {
    val totalBags = ureaBags + tspBags + dapBags + mopBags
    if (totalBags <= 0 || doChallanNoAndDate.isBlank()) {
      return Result.failure(IllegalArgumentException("ডিও/চালান নম্বর ও কমপক্ষে ১ বস্তা সারের পরিমাণ দিন।"))
    }
    return db.withTransaction {
      val existing = db.quotaAndLiftingDao().getLiftings(dealerId)
      val nextSerial = (existing.maxOfOrNull { it.serialNo } ?: 0) + 1
      val qtyTons = totalBags / 20.0
      val prevLiftedTons = existing.sumOf { it.totalQuantityTons }
      val remainingTons = (totalMonthlyQuotaTons - prevLiftedTons - qtyTons).coerceAtLeast(0.0)
      val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

      db.quotaAndLiftingDao().insertLifting(
        PurchaseLiftingEntity(
          dealerId = dealerId,
          serialNo = nextSerial,
          liftingDate = today,
          monthAndAllocationType = "$monthLabel ($allocationType)",
          doChallanNoAndDate = doChallanNoAndDate.trim(),
          totalMonthlyQuotaTons = totalMonthlyQuotaTons,
          ureaBags = ureaBags,
          tspBags = tspBags,
          dapBags = dapBags,
          mopBags = mopBags,
          totalQuantityTons = qtyTons,
          remainingQuotaTons = remainingTons,
          truckNumber = truckNumber.trim().ifBlank { "অনির্ধারিত" },
          verificationStatus = "পেন্ডিং",
        )
      )

      val stocks = db.stockDao().getStocks(dealerId).associateBy { it.fertilizerType }
      val additions = mapOf("UREA" to ureaBags, "TSP" to tspBags, "DAP" to dapBags, "MOP" to mopBags)
      for ((code, qty) in additions) {
        if (qty > 0) {
          val st = stocks[code] ?: FertilizerStockEntity("${dealerId}_$code", dealerId, code, 0, 0, 0, 0)
          db.stockDao().upsert(
            st.copy(
              liftedTodayBags = st.liftedTodayBags + qty,
              currentBags = st.currentBags + qty,
            )
          )
        }
      }
      Result.success(Unit)
    }
  }

  suspend fun verifyLiftingByUao(liftingId: Long) {
    val l = db.quotaAndLiftingDao().getLiftingById(liftingId) ?: return
    db.quotaAndLiftingDao().updateLifting(l.copy(verificationStatus = "UAO ভেরিফাইড"))
  }

  suspend fun allocateMonthlyQuotaByUao(
    dealerId: String,
    monthLabel: String,
    allocationType: String,
    ureaBags: Int,
    tspBags: Int,
    dapBags: Int,
    mopBags: Int,
    uaoName: String,
  ) {
    db.quotaAndLiftingDao().insertQuota(
      MonthlyQuotaEntity(
        dealerId = dealerId,
        monthLabel = monthLabel,
        allocationType = allocationType,
        ureaQuotaBags = ureaBags,
        tspQuotaBags = tspBags,
        dapQuotaBags = dapBags,
        mopQuotaBags = mopBags,
        allocatedByUao = uaoName,
      )
    )
  }

  suspend fun submitEditRequest(
    saleId: Long,
    dealerId: String,
    memoNo: String,
    reason: String,
    proposedUreaBags: Int,
    proposedTspBags: Int,
    proposedDapBags: Int,
    proposedMopBags: Int,
    proposedNote: String,
  ): Result<Unit> {
    if (reason.isBlank()) {
      return Result.failure(IllegalArgumentException("সংশোধনের কারণ উল্লেখ করুন।"))
    }
    db.oversightDao().insertEditRequest(
      EditRequestEntity(
        saleId = saleId,
        dealerId = dealerId,
        memoNo = memoNo,
        reason = reason.trim(),
        proposedUreaBags = proposedUreaBags,
        proposedTspBags = proposedTspBags,
        proposedDapBags = proposedDapBags,
        proposedMopBags = proposedMopBags,
        proposedNote = proposedNote.trim(),
        status = "PENDING",
      )
    )
    return Result.success(Unit)
  }

  suspend fun reviewEditRequestByUao(
    requestId: Long,
    approve: Boolean,
    uaoName: String,
    comment: String,
  ): Result<Unit> {
    return db.withTransaction {
      val req = db.oversightDao().getEditRequestById(requestId)
        ?: return@withTransaction Result.failure(IllegalStateException("আবেদনটি পাওয়া যায়নি।"))
      if (req.status != "PENDING") {
        return@withTransaction Result.failure(IllegalStateException("এই আবেদনটি ইতোমধ্যে পর্যালোচিত হয়েছে।"))
      }

      if (approve) {
        val sale = db.saleDao().getSaleById(req.saleId)
          ?: return@withTransaction Result.failure(IllegalStateException("মূল বিক্রয় রেকর্ড পাওয়া যায়নি।"))
        val config = db.dealerConfigDao().getConfig(sale.dealerId) ?: DealerConfigEntity(dealerId = sale.dealerId)
        val stocks = db.stockDao().getStocks(sale.dealerId).associateBy { it.fertilizerType }

        val deltas = mapOf(
          "UREA" to (req.proposedUreaBags - sale.ureaBags),
          "TSP" to (req.proposedTspBags - sale.tspBags),
          "DAP" to (req.proposedDapBags - sale.dapBags),
          "MOP" to (req.proposedMopBags - sale.mopBags),
        )
        for ((code, delta) in deltas) {
          if (delta != 0) {
            val st = stocks[code]!!
            db.stockDao().upsert(
              st.copy(
                soldTodayBags = (st.soldTodayBags + delta).coerceAtLeast(0),
                currentBags = (st.currentBags - delta).coerceAtLeast(0),
              )
            )
          }
        }

        val newTotal = if (sale.buyerType == "FARMER") {
          req.proposedUreaBags * config.ureaRetailRate +
            req.proposedTspBags * config.tspRetailRate +
            req.proposedDapBags * config.dapRetailRate +
            req.proposedMopBags * config.mopRetailRate
        } else {
          req.proposedUreaBags * config.ureaWholesaleRate +
            req.proposedTspBags * config.tspWholesaleRate +
            req.proposedDapBags * config.dapWholesaleRate +
            req.proposedMopBags * config.mopWholesaleRate
        }
        val newPaid = sale.paidAmount.coerceAtMost(newTotal)
        val newDue = (newTotal - newPaid).coerceAtLeast(0.0)

        db.saleDao().updateSale(
          sale.copy(
            ureaBags = req.proposedUreaBags,
            tspBags = req.proposedTspBags,
            dapBags = req.proposedDapBags,
            mopBags = req.proposedMopBags,
            totalAmount = newTotal,
            paidAmount = newPaid,
            dueAmount = newDue,
            isManuallyLocked = true,
            uaoCorrectionTag = "[সংশোধিত – UAO কর্তৃক অনুমোদিত]",
          )
        )
      }

      db.oversightDao().updateEditRequest(
        req.copy(
          status = if (approve) "APPROVED" else "REJECTED",
          reviewedByUao = uaoName,
          uaoComment = comment.trim(),
          reviewedAt = System.currentTimeMillis(),
        )
      )
      Result.success(Unit)
    }
  }

  suspend fun collectDue(dealerId: String, buyerId: Long, amount: Double, note: String): Result<Unit> {
    if (amount <= 0) {
      return Result.failure(IllegalArgumentException("সঠিক টাকার পরিমাণ দিন।"))
    }
    return db.withTransaction {
      val buyer = db.buyerDao().getBuyerById(buyerId)
        ?: return@withTransaction Result.failure(IllegalStateException("ক্রেতা পাওয়া যায়নি।"))
      val applied = amount.coerceAtMost(buyer.totalDue)
      db.buyerDao().updateBuyer(buyer.copy(totalDue = (buyer.totalDue - applied).coerceAtLeast(0.0), updatedAt = System.currentTimeMillis()))
      db.cashbookDao().insertEntry(
        CashbookEntryEntity(
          dealerId = dealerId,
          dateKey = todayKey(),
          entryType = "DUE_COLLECTION",
          direction = "IN",
          amount = applied,
          description = "বকেয়া আদায়: ${buyer.name}${if (note.isNotBlank()) " ($note)" else ""}",
          relatedBuyerId = buyerId,
        )
      )
      Result.success(Unit)
    }
  }

  suspend fun addCashbookExpenseOrTransfer(
    dealerId: String,
    entryType: String,
    amount: Double,
    description: String,
  ): Result<Unit> {
    if (amount <= 0 || description.isBlank()) {
      return Result.failure(IllegalArgumentException("টাকার পরিমাণ ও বিবরণ দিন।"))
    }
    db.cashbookDao().insertEntry(
      CashbookEntryEntity(
        dealerId = dealerId,
        dateKey = todayKey(),
        entryType = entryType,
        direction = "OUT",
        amount = amount,
        description = description.trim(),
      )
    )
    return Result.success(Unit)
  }

  fun computeCashbookSummary(
    config: DealerConfigEntity?,
    entries: List<CashbookEntryEntity>,
    sales: List<SaleEntity>,
  ): CashbookSummary = DomainCalculators.computeCashbookSummary(config, entries, sales)

  suspend fun closeTodayAndRollover(dealerId: String, summary: CashbookSummary): DailyClosingEntity {
    return db.withTransaction {
      val closing = DailyClosingEntity(
        dealerId = dealerId,
        dateKey = summary.dateKey,
        openingCash = summary.openingCash,
        cashSales = summary.cashSales,
        dueCollected = summary.dueCollected,
        totalCashIn = summary.totalCashIn,
        dailyExpenses = summary.dailyExpenses,
        bankDepositDo = summary.bankDepositDo,
        ownerWithdrawal = summary.ownerWithdrawal,
        totalCashOut = summary.totalCashOut,
        closingCash = summary.closingCash,
        totalSalesValue = summary.totalSalesValue,
        purchaseCost = summary.purchaseCost,
        netProfit = summary.netProfit,
      )
      val id = db.cashbookDao().insertClosing(closing)

      // Set tomorrow's opening cash
      val cfg = db.dealerConfigDao().getConfig(dealerId) ?: DealerConfigEntity(dealerId = dealerId)
      db.dealerConfigDao().upsert(cfg.copy(openingCash = summary.closingCash))

      closing.copy(id = id)
    }
  }

  suspend fun verifyGatePassByGodown(saleId: Long) {
    val sale = db.saleDao().getSaleById(saleId) ?: return
    db.saleDao().updateSale(sale.copy(godownStatus = "ডেলিভারি সম্পন্ন"))
  }

  suspend fun updateStockMatchStatus(stockId: String, match: Boolean, remark: String) {
    val st = db.stockDao().getStock(stockId) ?: return
    db.stockDao().upsert(
      st.copy(
        godownVerifiedMatch = match,
        godownRemark = remark.ifBlank { if (match) "সঠিক" else "গরমিল" },
      )
    )
  }

  suspend fun addUaoAuditStamp(
    dealerId: String,
    uaoName: String,
    upazila: String,
    auditStatus: String,
    comment: String,
  ) {
    db.oversightDao().insertAuditStamp(
      AuditStampEntity(
        dealerId = dealerId,
        uaoName = uaoName,
        upazila = upazila,
        auditStatus = auditStatus,
        comment = comment.trim(),
      )
    )
  }

  suspend fun submitSaaoInspection(
    dealerId: String,
    dealerName: String,
    unionName: String,
    saaoName: String,
    saaoId: String,
    note: String,
    stockMatchObserved: Boolean,
    photoPath: String,
    latitude: Double,
    longitude: Double,
  ) {
    db.oversightDao().insertInspection(
      FieldInspectionEntity(
        dealerId = dealerId,
        dealerName = dealerName,
        unionName = unionName,
        saaoName = saaoName,
        saaoId = saaoId,
        note = note.trim(),
        stockMatchObserved = stockMatchObserved,
        photoPath = photoPath,
        latitude = latitude,
        longitude = longitude,
      )
    )
  }

  suspend fun exportOfflineBackupJson(dealerId: String): File {
    val dealer = db.userAccountDao().getById(dealerId)
    val config = db.dealerConfigDao().getConfig(dealerId)
    val stocks = db.stockDao().getStocks(dealerId)
    val buyers = db.buyerDao().getBuyers(dealerId)
    val liftings = db.quotaAndLiftingDao().getLiftings(dealerId)
    val sales = db.saleDao().getSales(dealerId)
    val cashbook = db.cashbookDao().getAllEntries(dealerId)

    val root = JSONObject().apply {
      put("exportedAt", System.currentTimeMillis())
      put("dealerCode", dealer?.dealerCode ?: "")
      put("shopName", dealer?.shopName ?: "")
      put("unionName", dealer?.unionName ?: "")
      put("openingCash", config?.openingCash ?: 0.0)
      put("gatePassEnabled", config?.gatePassEnabled ?: true)
      put("stocks", JSONArray().apply {
        stocks.forEach {
          put(JSONObject().apply {
            put("type", it.fertilizerType)
            put("currentBags", it.currentBags)
            put("openingBags", it.openingBags)
            put("liftedTodayBags", it.liftedTodayBags)
            put("soldTodayBags", it.soldTodayBags)
          })
        }
      })
      put("buyersCount", buyers.size)
      put("liftingsCount", liftings.size)
      put("salesCount", sales.size)
      put("cashbookEntriesCount", cashbook.size)
      put("sales", JSONArray().apply {
        sales.forEach {
          put(JSONObject().apply {
            put("memoNo", it.memoNo)
            put("date", it.saleDateDisplay)
            put("buyer", it.buyerName)
            put("urea", it.ureaBags)
            put("tsp", it.tspBags)
            put("dap", it.dapBags)
            put("mop", it.mopBags)
            put("totalAmount", it.totalAmount)
          })
        }
      })
    }

    val dir = File(context.filesDir, "backups").apply { mkdirs() }
    val file = File(dir, "fertilizer_backup_${dealerId}_${System.currentTimeMillis()}.json")
    file.writeText(root.toString(2))
    return file
  }

  private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
}
