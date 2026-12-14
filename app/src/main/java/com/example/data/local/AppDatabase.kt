package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [
    UserAccountEntity::class,
    DealerConfigEntity::class,
    FertilizerStockEntity::class,
    MonthlyQuotaEntity::class,
    PurchaseLiftingEntity::class,
    BuyerEntity::class,
    BuyerEditLogEntity::class,
    SaleEntity::class,
    EditRequestEntity::class,
    CashbookEntryEntity::class,
    DailyClosingEntity::class,
    AuditStampEntity::class,
    FieldInspectionEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun userAccountDao(): UserAccountDao
  abstract fun dealerConfigDao(): DealerConfigDao
  abstract fun stockDao(): StockDao
  abstract fun quotaAndLiftingDao(): QuotaAndLiftingDao
  abstract fun buyerDao(): BuyerDao
  abstract fun saleDao(): SaleDao
  abstract fun cashbookDao(): CashbookDao
  abstract fun oversightDao(): OversightDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    private val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE buyers ADD COLUMN licenseNo TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE sales ADD COLUMN licenseNo TEXT NOT NULL DEFAULT ''")
      }
    }

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "smart_fertilizer_dealer.db",
        ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
      }
    }
  }
}
