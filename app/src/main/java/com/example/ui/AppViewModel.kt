package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.preferences.SessionPreferences
import com.example.data.repository.AuthResult
import com.example.data.repository.CashbookSummary
import com.example.data.repository.FertilizerRepository
import com.example.util.Formatters
import com.example.util.PdfReportGenerator
import com.example.util.PhotoWatermarkHelper
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {
  private val db = AppDatabase.getInstance(application)
  private val prefs = SessionPreferences(application)
  val repository = FertilizerRepository(application, db, prefs)

  private val _uiMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

  private val _tickerNowMs = MutableStateFlow(System.currentTimeMillis())
  val tickerNowMs: StateFlow<Long> = _tickerNowMs.asStateFlow()

  // Hidden route state when opening /sys-control-admin directly without logging in yet
  private val _openSysAdminLogin = MutableStateFlow(false)
  val openSysAdminLogin: StateFlow<Boolean> = _openSysAdminLogin.asStateFlow()

  val defaultTrialDays: StateFlow<Int> = repository.defaultTrialDays
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 15)

  val activeAccount: StateFlow<UserAccountEntity?> = repository.activeUserId
    .flatMapLatest { id ->
      if (id == null) flowOf(null) else repository.observeAccount(id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  private val activeDealerId: Flow<String?> = activeAccount.map { acc ->
    when (acc?.role) {
      UserRole.DEALER.name -> acc.id
      UserRole.GODOWN_MANAGER.name -> acc.parentDealerId
      else -> null
    }
  }

  val dealerConfig: StateFlow<DealerConfigEntity?> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeDealerConfig(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val dealerStocks: StateFlow<List<FertilizerStockEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeStocks(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dealerQuotas: StateFlow<List<MonthlyQuotaEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeQuotas(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dealerLiftings: StateFlow<List<PurchaseLiftingEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeLiftings(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dealerBuyers: StateFlow<List<BuyerEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeBuyers(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dealerSales: StateFlow<List<SaleEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeSales(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dealerCashbookToday: StateFlow<List<CashbookEntryEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeCashbookForToday(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dealerClosings: StateFlow<List<DailyClosingEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeDailyClosings(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dealerEditRequests: StateFlow<List<EditRequestEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeEditRequestsForDealer(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dealerAudits: StateFlow<List<AuditStampEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeAuditsForDealer(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val dealerInspections: StateFlow<List<FieldInspectionEntity>> = activeDealerId
    .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeInspectionsForDealer(id) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val cashbookSummary: StateFlow<CashbookSummary> = combine(
    dealerConfig,
    dealerCashbookToday,
    dealerSales,
  ) { config, entries, sales ->
    repository.computeCashbookSummary(config, entries, sales)
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    CashbookSummary("", 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0),
  )

  // Super Admin Zero-Knowledge list
  val allUserSummaries: StateFlow<List<UserAccountSummary>> = repository.observeUserSummaries()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // UAO / SAAO oversight streams
  val allDealers: StateFlow<List<UserAccountEntity>> = repository.observeAllDealers()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allQuotas: StateFlow<List<MonthlyQuotaEntity>> = repository.observeAllQuotas()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allEditRequests: StateFlow<List<EditRequestEntity>> = repository.observeAllEditRequests()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allAudits: StateFlow<List<AuditStampEntity>> = repository.observeAllAudits()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allInspections: StateFlow<List<FieldInspectionEntity>> = repository.observeAllInspections()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  init {
    viewModelScope.launch {
      repository.ensureSeeded()
    }
    viewModelScope.launch {
      while (true) {
        delay(1000L)
        _tickerNowMs.value = System.currentTimeMillis()
      }
    }
  }

  fun notify(msg: String) {
    _uiMessage.tryEmit(msg)
  }

  fun setOpenSysAdminLogin(open: Boolean) {
    _openSysAdminLogin.value = open
  }

  fun login(loginCode: String, password: String, allowedRoles: Set<UserRole>, onResult: (AuthResult) -> Unit) {
    viewModelScope.launch {
      val res = repository.login(loginCode, password, allowedRoles)
      if (res is AuthResult.Success) {
        _openSysAdminLogin.value = false
      }
      onResult(res)
    }
  }

  fun quickSwitchRole(role: UserRole) {
    viewModelScope.launch {
      when (val res = repository.quickLoginRole(role)) {
        is AuthResult.Success -> {
          _openSysAdminLogin.value = false
          notify("${role.titleBn} হিসেবে ডেমো লগইন সম্পন্ন")
        }
        is AuthResult.Error -> notify(res.message)
      }
    }
  }

  fun logout() {
    viewModelScope.launch {
      repository.logout()
      _openSysAdminLogin.value = false
    }
  }

  fun changeOwnPassword(newPassword: String, onDone: (Boolean, String?) -> Unit) {
    val uid = activeAccount.value?.id ?: return
    viewModelScope.launch {
      val res = repository.changeOwnPassword(uid, newPassword)
      if (res.isSuccess) {
        notify("নতুন পাসওয়ার্ড সংরক্ষিত হয়েছে।")
        onDone(true, null)
      } else {
        onDone(false, res.exceptionOrNull()?.message ?: "ত্রুটি হয়েছে")
      }
    }
  }

  fun setDefaultTrialDays(days: Int) {
    viewModelScope.launch {
      repository.setDefaultTrialDays(days)
      notify("ডিফল্ট ফ্রি ট্রায়াল $days দিন নির্ধারণ করা হয়েছে।")
    }
  }

  fun createAccount(
    role: UserRole,
    loginCode: String,
    displayName: String,
    shopName: String,
    dealerCode: String,
    upazila: String,
    unionName: String,
    shopAddress: String,
    mobile: String,
    parentDealerId: String? = null,
    onCreated: (Result<String>) -> Unit,
  ) {
    val creator = activeAccount.value?.id ?: "SYSTEM"
    viewModelScope.launch {
      val res = repository.createAccountWithTempPassword(
        role = role,
        loginCode = loginCode,
        displayName = displayName,
        shopName = shopName,
        dealerCode = dealerCode,
        upazila = upazila,
        unionName = unionName,
        shopAddress = shopAddress,
        mobile = mobile,
        createdBy = creator,
        parentDealerId = parentDealerId,
      )
      onCreated(res)
    }
  }

  fun resetPasswordToTemp(userId: String, onDone: (Result<String>) -> Unit) {
    viewModelScope.launch {
      onDone(repository.resetPasswordToTemp(userId))
    }
  }

  fun toggleSubscription(userId: String) {
    viewModelScope.launch {
      repository.toggleSubscriptionStatus(userId)
      notify("সাবস্ক্রিপশন স্ট্যাটাস হালনাগাদ হয়েছে।")
    }
  }

  fun updateDealerSettings(shopAddress: String, config: DealerConfigEntity) {
    val dealerId = activeAccount.value?.id ?: return
    viewModelScope.launch {
      repository.updateDealerSettings(dealerId, shopAddress, config)
      notify("ডিলার সেটিংস সংরক্ষিত হয়েছে।")
    }
  }

  fun saveOrUpdateBuyer(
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
    onDone: (Result<Long>) -> Unit,
  ) {
    val dealerId = activeAccount.value?.id ?: return
    viewModelScope.launch {
      val res = repository.saveOrUpdateBuyer(
        dealerId, existingId, buyerType, name, shopOrFatherName, mobile, nidOrLicense, licenseNo,
        villageOrBazar, unionName, defaultCrop, defaultLandArea, defaultLandUnit,
      )
      if (res.isSuccess) notify("ক্রেতার তথ্য সংরক্ষিত হয়েছে।")
      onDone(res)
    }
  }

  fun completeSale(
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
    onResult: (Result<SaleEntity>) -> Unit,
  ) {
    val dealerId = activeAccount.value?.id ?: return
    viewModelScope.launch {
      val res = repository.completeSale(
        dealerId, buyerType, existingBuyerId, buyerName, fatherOrShopName, mobile, nidOrLicense, licenseNo,
        address, season, crop, landArea, landUnit, ureaBags, tspBags, dapBags, mopBags,
        paymentMode, paidAmountInput, signatureSkipped, signatureData, receiptType, memoNo,
      )
      if (res.isSuccess) notify("বিক্রয় সম্পন্ন! সব খাতা ও স্টক আপডেট হয়েছে।")
      onResult(res)
    }
  }

  fun editRecentSale(
    saleId: Long,
    urea: Int,
    tsp: Int,
    dap: Int,
    mop: Int,
    season: String,
    crop: String,
    landDisplay: String,
    onResult: (Result<Unit>) -> Unit,
  ) {
    viewModelScope.launch {
      val res = repository.editRecentSale(saleId, urea, tsp, dap, mop, season, crop, landDisplay)
      if (res.isSuccess) notify("বিক্রয় তথ্য সংশোধন ও স্টক আপডেট হয়েছে।")
      onResult(res)
    }
  }

  fun updateSaleSignature(saleId: Long, signatureData: String, onDone: (Result<Unit>) -> Unit) {
    viewModelScope.launch {
      val res = repository.updateSaleSignature(saleId, signatureData)
      if (res.isSuccess) notify("কৃষক রেজিস্টার খাতায় স্বাক্ষর সংরক্ষিত হয়েছে।")
      onDone(res)
    }
  }

  fun addPurchaseLifting(
    monthLabel: String,
    allocationType: String,
    doChallan: String,
    quotaTons: Double,
    urea: Int,
    tsp: Int,
    dap: Int,
    mop: Int,
    truck: String,
    onResult: (Result<Unit>) -> Unit,
  ) {
    val dealerId = activeAccount.value?.id ?: return
    viewModelScope.launch {
      val res = repository.addPurchaseLifting(
        dealerId, monthLabel, allocationType, doChallan, quotaTons, urea, tsp, dap, mop, truck,
      )
      if (res.isSuccess) notify("নতুন উত্তোলন ১ নং খাতা ও স্টকে যুক্ত হয়েছে।")
      onResult(res)
    }
  }

  fun submitEditRequest(
    saleId: Long,
    memoNo: String,
    reason: String,
    propUrea: Int,
    propTsp: Int,
    propDap: Int,
    propMop: Int,
    propNote: String,
    onDone: (Result<Unit>) -> Unit,
  ) {
    val dealerId = activeAccount.value?.id ?: return
    viewModelScope.launch {
      val res = repository.submitEditRequest(saleId, dealerId, memoNo, reason, propUrea, propTsp, propDap, propMop, propNote)
      if (res.isSuccess) notify("সংশোধনের আবেদন UAO পোর্টালে পাঠানো হয়েছে।")
      onDone(res)
    }
  }

  fun reviewEditRequest(requestId: Long, approve: Boolean, comment: String) {
    val uaoName = activeAccount.value?.displayName ?: "UAO"
    viewModelScope.launch {
      val res = repository.reviewEditRequestByUao(requestId, approve, uaoName, comment)
      if (res.isSuccess) {
        notify(if (approve) "আবেদন অনুমোদিত ও খাতা আপডেট হয়েছে।" else "আবেদন প্রত্যাখ্যান করা হয়েছে।")
      } else {
        notify(res.exceptionOrNull()?.message ?: "ত্রুটি হয়েছে")
      }
    }
  }

  fun collectDue(buyerId: Long, amount: Double, note: String, onDone: (Result<Unit>) -> Unit) {
    val dealerId = activeAccount.value?.id ?: return
    viewModelScope.launch {
      val res = repository.collectDue(dealerId, buyerId, amount, note)
      if (res.isSuccess) notify("বকেয়া টাকা জমা হয়েছে এবং ক্যাশবুকে যুক্ত হয়েছে।")
      onDone(res)
    }
  }

  fun addCashbookOut(entryType: String, amount: Double, description: String, onDone: (Result<Unit>) -> Unit) {
    val dealerId = activeAccount.value?.id ?: return
    viewModelScope.launch {
      val res = repository.addCashbookExpenseOrTransfer(dealerId, entryType, amount, description)
      if (res.isSuccess) notify("ক্যাশ আউট এন্ট্রি সংরক্ষিত হয়েছে।")
      onDone(res)
    }
  }

  fun closeDayAndPrint() {
    val dealer = activeAccount.value ?: return
    val summary = cashbookSummary.value
    viewModelScope.launch {
      repository.closeTodayAndRollover(dealer.id, summary)
      notify("আজকের হিসাব ক্লোজ সম্পন্ন! আগামীকালের প্রারম্ভিক ক্যাশ ${Formatters.formatTaka(summary.closingCash)}")
      val lines = PdfReportGenerator.buildClosingLines(dealer, summary)
      PdfReportGenerator.printOrSharePdf(getApplication(), "Daily_Closing_${summary.dateKey}", lines, landscape = false)
    }
  }

  fun verifyGatePass(saleId: Long) {
    viewModelScope.launch {
      repository.verifyGatePassByGodown(saleId)
      notify("গেট পাস ভেরিফাইড: ডেলিভারি সম্পন্ন।")
    }
  }

  fun updateStockMatch(stockId: String, match: Boolean, remark: String) {
    viewModelScope.launch {
      repository.updateStockMatchStatus(stockId, match, remark)
      notify("গোডাউন মিল স্ট্যাটাস হালনাগাদ হয়েছে।")
    }
  }

  fun verifyLiftingByUao(liftingId: Long) {
    viewModelScope.launch {
      repository.verifyLiftingByUao(liftingId)
      notify("উত্তোলন চালান UAO ভেরিফাইড হয়েছে।")
    }
  }

  fun allocateMonthlyQuota(
    dealerId: String,
    monthLabel: String,
    allocationType: String,
    urea: Int,
    tsp: Int,
    dap: Int,
    mop: Int,
  ) {
    val uaoName = activeAccount.value?.displayName ?: "UAO"
    viewModelScope.launch {
      repository.allocateMonthlyQuotaByUao(dealerId, monthLabel, allocationType, urea, tsp, dap, mop, uaoName)
      notify("মাসিক সার বরাদ্দ সফলভাবে নির্ধারণ করা হয়েছে।")
    }
  }

  fun addAuditStamp(dealerId: String, auditStatus: String, comment: String) {
    val uao = activeAccount.value ?: return
    viewModelScope.launch {
      repository.addUaoAuditStamp(dealerId, uao.displayName, uao.upazila, auditStatus, comment)
      notify("ডিজিটাল অডিট সিল সংরক্ষিত হয়েছে।")
    }
  }

  fun submitSaaoInspection(
    dealerId: String,
    dealerName: String,
    unionName: String,
    note: String,
    stockMatchObserved: Boolean,
    photoUri: Uri?,
    latitude: Double,
    longitude: Double,
    onDone: () -> Unit,
  ) {
    val saao = activeAccount.value ?: return
    viewModelScope.launch {
      val path = PhotoWatermarkHelper.createWatermarkedInspectionPhoto(
        getApplication(),
        photoUri,
        dealerName,
        unionName,
        latitude,
        longitude,
      )
      repository.submitSaaoInspection(
        dealerId = dealerId,
        dealerName = dealerName,
        unionName = unionName,
        saaoName = saao.displayName,
        saaoId = saao.id,
        note = note,
        stockMatchObserved = stockMatchObserved,
        photoPath = path,
        latitude = latitude,
        longitude = longitude,
      )
      notify("GPS ও সময় ওয়াটারমার্কসহ মাঠ পরিদর্শন রিপোর্ট (~100KB) সংরক্ষিত হয়েছে।")
      onDone()
    }
  }

  fun exportBackupJson(onExported: (String) -> Unit) {
    val dealerId = activeAccount.value?.id ?: return
    viewModelScope.launch {
      val file = repository.exportOfflineBackupJson(dealerId)
      notify("অফলাইন ব্যাকআপ সংরক্ষিত: ${file.name}")
      onExported(file.absolutePath)
    }
  }

  // Direct inspection streams for UAO / SAAO viewing a specific dealer
  fun observeDealerStocksById(dealerId: String): Flow<List<FertilizerStockEntity>> = repository.observeStocks(dealerId)
  fun observeDealerLiftingsById(dealerId: String): Flow<List<PurchaseLiftingEntity>> = repository.observeLiftings(dealerId)
  fun observeDealerSalesById(dealerId: String): Flow<List<SaleEntity>> = repository.observeSales(dealerId)
  fun observeBuyerSales(buyerId: Long): Flow<List<SaleEntity>> = repository.observeSalesByBuyer(buyerId)
  fun observeBuyerEditLogs(buyerId: Long): Flow<List<BuyerEditLogEntity>> = repository.observeBuyerEditLogs(buyerId)
  fun observeSaaoList(): Flow<List<UserAccountEntity>> =
    repository.observeSaaoByUpazila(activeAccount.value?.upazila ?: "শিবগঞ্জ")
}
