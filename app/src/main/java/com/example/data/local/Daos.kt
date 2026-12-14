package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserAccountDao {
  @Query(
    "SELECT id, loginCode, role, displayName, shopName, dealerCode, upazila, unionName, subscriptionStatus, trialDays, trialExpiresAt, mustChangePassword FROM user_accounts ORDER BY createdAt DESC"
  )
  fun observeAllSummaries(): Flow<List<UserAccountSummary>>

  @Query("SELECT * FROM user_accounts ORDER BY createdAt DESC")
  fun observeAllAccounts(): Flow<List<UserAccountEntity>>

  @Query("SELECT * FROM user_accounts WHERE role = 'DEALER' ORDER BY shopName ASC")
  fun observeAllDealers(): Flow<List<UserAccountEntity>>

  @Query("SELECT * FROM user_accounts WHERE role = 'DEALER' AND unionName = :unionName ORDER BY shopName ASC")
  fun observeDealersByUnion(unionName: String): Flow<List<UserAccountEntity>>

  @Query("SELECT * FROM user_accounts WHERE role = 'SAAO' AND upazila = :upazila ORDER BY createdAt DESC")
  fun observeSaaoByUpazila(upazila: String): Flow<List<UserAccountEntity>>

  @Query("SELECT * FROM user_accounts WHERE id = :id LIMIT 1")
  fun observeById(id: String): Flow<UserAccountEntity?>

  @Query("SELECT * FROM user_accounts WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): UserAccountEntity?

  @Query("SELECT * FROM user_accounts WHERE LOWER(loginCode) = LOWER(:loginCode) LIMIT 1")
  suspend fun getByLoginCode(loginCode: String): UserAccountEntity?

  @Query("SELECT * FROM user_accounts WHERE role = :role LIMIT 1")
  suspend fun getFirstByRole(role: String): UserAccountEntity?

  @Query("SELECT COUNT(*) FROM user_accounts")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(account: UserAccountEntity)

  @Update
  suspend fun update(account: UserAccountEntity)
}

@Dao
interface DealerConfigDao {
  @Query("SELECT * FROM dealer_configs WHERE dealerId = :dealerId LIMIT 1")
  fun observeConfig(dealerId: String): Flow<DealerConfigEntity?>

  @Query("SELECT * FROM dealer_configs WHERE dealerId = :dealerId LIMIT 1")
  suspend fun getConfig(dealerId: String): DealerConfigEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(config: DealerConfigEntity)
}

@Dao
interface StockDao {
  @Query("SELECT * FROM fertilizer_stocks WHERE dealerId = :dealerId")
  fun observeStocks(dealerId: String): Flow<List<FertilizerStockEntity>>

  @Query("SELECT * FROM fertilizer_stocks WHERE dealerId = :dealerId")
  suspend fun getStocks(dealerId: String): List<FertilizerStockEntity>

  @Query("SELECT * FROM fertilizer_stocks WHERE id = :id LIMIT 1")
  suspend fun getStock(id: String): FertilizerStockEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(stocks: List<FertilizerStockEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(stock: FertilizerStockEntity)
}

@Dao
interface QuotaAndLiftingDao {
  @Query("SELECT * FROM monthly_quotas WHERE dealerId = :dealerId ORDER BY createdAt DESC")
  fun observeQuotas(dealerId: String): Flow<List<MonthlyQuotaEntity>>

  @Query("SELECT * FROM monthly_quotas ORDER BY createdAt DESC")
  fun observeAllQuotas(): Flow<List<MonthlyQuotaEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertQuota(quota: MonthlyQuotaEntity): Long

  @Query("SELECT * FROM purchase_liftings WHERE dealerId = :dealerId ORDER BY serialNo DESC")
  fun observeLiftings(dealerId: String): Flow<List<PurchaseLiftingEntity>>

  @Query("SELECT * FROM purchase_liftings WHERE dealerId = :dealerId ORDER BY serialNo DESC")
  suspend fun getLiftings(dealerId: String): List<PurchaseLiftingEntity>

  @Query("SELECT * FROM purchase_liftings WHERE id = :id LIMIT 1")
  suspend fun getLiftingById(id: Long): PurchaseLiftingEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLifting(lifting: PurchaseLiftingEntity): Long

  @Update
  suspend fun updateLifting(lifting: PurchaseLiftingEntity)
}

@Dao
interface BuyerDao {
  @Query("SELECT * FROM buyers WHERE dealerId = :dealerId ORDER BY updatedAt DESC")
  fun observeBuyers(dealerId: String): Flow<List<BuyerEntity>>

  @Query("SELECT * FROM buyers WHERE dealerId = :dealerId")
  suspend fun getBuyers(dealerId: String): List<BuyerEntity>

  @Query("SELECT * FROM buyers WHERE id = :buyerId LIMIT 1")
  suspend fun getBuyerById(buyerId: Long): BuyerEntity?

  @Query("SELECT * FROM buyers WHERE dealerId = :dealerId AND (mobile = :query OR nidOrLicense = :query OR licenseNo = :query) LIMIT 1")
  suspend fun findByMobileOrNid(dealerId: String, query: String): BuyerEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBuyer(buyer: BuyerEntity): Long

  @Update
  suspend fun updateBuyer(buyer: BuyerEntity)

  @Query("SELECT * FROM buyer_edit_logs WHERE buyerId = :buyerId ORDER BY editedAt DESC")
  fun observeEditLogs(buyerId: Long): Flow<List<BuyerEditLogEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEditLog(log: BuyerEditLogEntity)
}

@Dao
interface SaleDao {
  @Query("SELECT * FROM sales WHERE dealerId = :dealerId ORDER BY createdAt DESC, id DESC")
  fun observeSales(dealerId: String): Flow<List<SaleEntity>>

  @Query("SELECT * FROM sales WHERE dealerId = :dealerId ORDER BY createdAt DESC, id DESC")
  suspend fun getSales(dealerId: String): List<SaleEntity>

  @Query("SELECT * FROM sales WHERE buyerId = :buyerId ORDER BY createdAt DESC")
  fun observeSalesByBuyer(buyerId: Long): Flow<List<SaleEntity>>

  @Query("SELECT * FROM sales WHERE id = :saleId LIMIT 1")
  suspend fun getSaleById(saleId: Long): SaleEntity?

  @Query("SELECT * FROM sales WHERE dealerId = :dealerId AND LOWER(memoNo) = LOWER(:memoNo) LIMIT 1")
  suspend fun findByMemoNo(dealerId: String, memoNo: String): SaleEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSale(sale: SaleEntity): Long

  @Update
  suspend fun updateSale(sale: SaleEntity)
}

@Dao
interface CashbookDao {
  @Query("SELECT * FROM cashbook_entries WHERE dealerId = :dealerId AND dateKey = :dateKey ORDER BY createdAt DESC")
  fun observeEntriesForDate(dealerId: String, dateKey: String): Flow<List<CashbookEntryEntity>>

  @Query("SELECT * FROM cashbook_entries WHERE dealerId = :dealerId ORDER BY createdAt DESC")
  suspend fun getAllEntries(dealerId: String): List<CashbookEntryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEntry(entry: CashbookEntryEntity): Long

  @Query("SELECT * FROM daily_closings WHERE dealerId = :dealerId ORDER BY closedAt DESC")
  fun observeClosings(dealerId: String): Flow<List<DailyClosingEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertClosing(closing: DailyClosingEntity): Long
}

@Dao
interface OversightDao {
  @Query("SELECT * FROM edit_requests WHERE dealerId = :dealerId ORDER BY createdAt DESC")
  fun observeEditRequestsForDealer(dealerId: String): Flow<List<EditRequestEntity>>

  @Query("SELECT * FROM edit_requests ORDER BY createdAt DESC")
  fun observeAllEditRequests(): Flow<List<EditRequestEntity>>

  @Query("SELECT * FROM edit_requests WHERE id = :id LIMIT 1")
  suspend fun getEditRequestById(id: Long): EditRequestEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertEditRequest(req: EditRequestEntity): Long

  @Update
  suspend fun updateEditRequest(req: EditRequestEntity)

  @Query("SELECT * FROM audit_stamps WHERE dealerId = :dealerId ORDER BY stampedAt DESC")
  fun observeAuditsForDealer(dealerId: String): Flow<List<AuditStampEntity>>

  @Query("SELECT * FROM audit_stamps ORDER BY stampedAt DESC")
  fun observeAllAudits(): Flow<List<AuditStampEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAuditStamp(stamp: AuditStampEntity): Long

  @Query("SELECT * FROM field_inspections WHERE dealerId = :dealerId ORDER BY inspectedAt DESC")
  fun observeInspectionsForDealer(dealerId: String): Flow<List<FieldInspectionEntity>>

  @Query("SELECT * FROM field_inspections WHERE unionName = :unionName ORDER BY inspectedAt DESC")
  fun observeInspectionsForUnion(unionName: String): Flow<List<FieldInspectionEntity>>

  @Query("SELECT * FROM field_inspections ORDER BY inspectedAt DESC")
  fun observeAllInspections(): Flow<List<FieldInspectionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertInspection(inspection: FieldInspectionEntity): Long
}
