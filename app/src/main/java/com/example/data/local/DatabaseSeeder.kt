package com.example.data.local

import androidx.room.withTransaction
import com.example.data.security.PasswordHasher
import com.example.util.SignatureCodec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DatabaseSeeder {
  suspend fun seedIfEmpty(db: AppDatabase) {
    val userDao = db.userAccountDao()
    if (userDao.count() > 0) return

    val now = System.currentTimeMillis()
    val todayDisplay = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(now))
    val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(now))

    db.withTransaction {
      // 1. Super Admin (Demo password: admin123, already changed)
      userDao.upsert(
        UserAccountEntity(
          id = "ADMIN-01",
          loginCode = "sysadmin",
          role = UserRole.SUPER_ADMIN.name,
          displayName = "সিস্টেম অ্যাডমিনিস্ট্রেটর",
          upazila = "কেন্দ্রীয়",
          unionName = "সকল",
          mobile = "01700000001",
          passwordHash = PasswordHasher.hashPassword("admin123"),
          mustChangePassword = false,
          subscriptionStatus = "ACTIVE",
          trialDays = 30,
          trialExpiresAt = now + 365L * 24 * 60 * 60 * 1000,
          createdBy = "SYSTEM",
          createdAt = now - 86400000L * 30,
        )
      )

      // 2. UAO
      userDao.upsert(
        UserAccountEntity(
          id = "UAO-SHIB-01",
          loginCode = "UAO-101",
          role = UserRole.UAO.name,
          displayName = "কৃষিবিদ মোঃ আল-আমিন",
          upazila = "শিবগঞ্জ",
          unionName = "সকল ইউনিয়ন",
          mobile = "01711223344",
          passwordHash = PasswordHasher.hashPassword("uao123"),
          mustChangePassword = false,
          subscriptionStatus = "ACTIVE",
          trialDays = 30,
          trialExpiresAt = now + 180L * 24 * 60 * 60 * 1000,
          createdBy = "ADMIN-01",
          createdAt = now - 86400000L * 20,
        )
      )

      // 3. SAAO (Union-Locked to মোহনপুর)
      userDao.upsert(
        UserAccountEntity(
          id = "SAAO-MOHON-01",
          loginCode = "SAAO-201",
          role = UserRole.SAAO.name,
          displayName = "মোঃ রফিকুল ইসলাম (SAAO)",
          upazila = "শিবগঞ্জ",
          unionName = "মোহনপুর",
          mobile = "01722334455",
          passwordHash = PasswordHasher.hashPassword("saao123"),
          mustChangePassword = false,
          subscriptionStatus = "ACTIVE",
          trialDays = 30,
          trialExpiresAt = now + 180L * 24 * 60 * 60 * 1000,
          createdBy = "UAO-SHIB-01",
          createdAt = now - 86400000L * 15,
        )
      )

      // 4. Primary Demo Dealer (মোহনপুর ইউনিয়ন)
      val dealerId = "DLR-BCIC-1042"
      userDao.upsert(
        UserAccountEntity(
          id = dealerId,
          loginCode = "BCIC-1042",
          role = UserRole.DEALER.name,
          displayName = "মোঃ মাহবুবুর রহমান",
          shopName = "মেসার্স সবুজ বাংলা ট্রেডার্স",
          dealerCode = "BCIC-BGD-1042",
          upazila = "শিবগঞ্জ",
          unionName = "মোহনপুর",
          shopAddress = "মোহনপুর বাজার, শিবগঞ্জ, বগুড়া",
          mobile = "01712556677",
          passwordHash = PasswordHasher.hashPassword("dealer123"),
          mustChangePassword = false,
          subscriptionStatus = "ACTIVE",
          trialDays = 15,
          trialExpiresAt = now + 14L * 24 * 60 * 60 * 1000,
          createdBy = "UAO-SHIB-01",
          createdAt = now - 86400000L * 10,
        )
      )

      // Second Dealer in a different union (পীরব) so Union-locking on SAAO is demonstrable
      val dealer2Id = "DLR-BADC-2088"
      userDao.upsert(
        UserAccountEntity(
          id = dealer2Id,
          loginCode = "BADC-2088",
          role = UserRole.DEALER.name,
          displayName = "হাজী মোঃ আব্দুল করিম",
          shopName = "করিম এন্টারপ্রাইজ (BADC)",
          dealerCode = "BADC-BGD-2088",
          upazila = "শিবগঞ্জ",
          unionName = "পীরব",
          shopAddress = "পীরব হাট, শিবগঞ্জ, বগুড়া",
          mobile = "01718990011",
          passwordHash = PasswordHasher.hashPassword("dealer123"),
          mustChangePassword = false,
          subscriptionStatus = "ACTIVE",
          trialDays = 15,
          trialExpiresAt = now + 12L * 24 * 60 * 60 * 1000,
          createdBy = "UAO-SHIB-01",
          createdAt = now - 86400000L * 8,
        )
      )

      // 5. Godown Manager linked to Dealer 1
      userDao.upsert(
        UserAccountEntity(
          id = "GDW-1042",
          loginCode = "GDW-1042",
          role = UserRole.GODOWN_MANAGER.name,
          displayName = "মোঃ সোহেল রানা",
          shopName = "মেসার্স সবুজ বাংলা ট্রেডার্স",
          dealerCode = "BCIC-BGD-1042",
          upazila = "শিবগঞ্জ",
          unionName = "মোহনপুর",
          shopAddress = "কেন্দ্রীয় গোডাউন-১, মোহনপুর বাজার",
          mobile = "01811223399",
          parentDealerId = dealerId,
          passwordHash = PasswordHasher.hashPassword("godown123"),
          mustChangePassword = false,
          subscriptionStatus = "ACTIVE",
          trialDays = 30,
          trialExpiresAt = now + 180L * 24 * 60 * 60 * 1000,
          createdBy = dealerId,
          createdAt = now - 86400000L * 7,
        )
      )

      // Configs for Dealers
      db.dealerConfigDao().upsert(
        DealerConfigEntity(
          dealerId = dealerId,
          digitalSealText = "মেসার্স সবুজ বাংলা ট্রেডার্স • বিসিআইসি কোড: BCIC-BGD-1042",
          openingCash = 24500.0,
          lastHwSerial = 412,
          lastPosSerial = 10028,
          lastDigSerial = 50015,
        )
      )
      db.dealerConfigDao().upsert(
        DealerConfigEntity(
          dealerId = dealer2Id,
          digitalSealText = "করিম এন্টারপ্রাইজ • বিএডিসি কোড: BADC-BGD-2088",
          openingCash = 18000.0,
        )
      )

      // Stocks for Dealer 1
      db.stockDao().upsertAll(
        listOf(
          FertilizerStockEntity("${dealerId}_UREA", dealerId, "UREA", 140, 60, 18, 182, true, "সঠিক"),
          FertilizerStockEntity("${dealerId}_TSP", dealerId, "TSP", 85, 20, 9, 96, true, "সঠিক"),
          FertilizerStockEntity("${dealerId}_DAP", dealerId, "DAP", 110, 40, 12, 138, true, "সঠিক"),
          FertilizerStockEntity("${dealerId}_MOP", dealerId, "MOP", 70, 20, 6, 84, true, "সঠিক"),
          FertilizerStockEntity("${dealer2Id}_UREA", dealer2Id, "UREA", 95, 0, 0, 95, true, "সঠিক"),
          FertilizerStockEntity("${dealer2Id}_TSP", dealer2Id, "TSP", 50, 0, 0, 50, true, "সঠিক"),
          FertilizerStockEntity("${dealer2Id}_DAP", dealer2Id, "DAP", 60, 0, 0, 60, true, "সঠিক"),
          FertilizerStockEntity("${dealer2Id}_MOP", dealer2Id, "MOP", 40, 0, 0, 40, true, "সঠিক"),
        )
      )

      // Monthly Quota & Lifting (Khata 1)
      db.quotaAndLiftingDao().insertQuota(
        MonthlyQuotaEntity(
          dealerId = dealerId,
          monthLabel = "ডিসেম্বর ২০২৬",
          allocationType = "BCIC",
          ureaQuotaBags = 400,
          tspQuotaBags = 160,
          dapQuotaBags = 200,
          mopQuotaBags = 140,
          allocatedByUao = "কৃষিবিদ মোঃ আল-আমিন",
        )
      )
      db.quotaAndLiftingDao().insertLifting(
        PurchaseLiftingEntity(
          dealerId = dealerId,
          serialNo = 1,
          liftingDate = todayDisplay,
          monthAndAllocationType = "ডিসেম্বর ২০২৬ (BCIC)",
          doChallanNoAndDate = "DO-8841 ($todayDisplay)",
          totalMonthlyQuotaTons = 45.0,
          ureaBags = 60,
          tspBags = 20,
          dapBags = 40,
          mopBags = 20,
          totalQuantityTons = 7.0,
          remainingQuotaTons = 38.0,
          truckNumber = "বগুড়া-ট-১১-২৪৮৯",
          verificationStatus = "UAO ভেরিফাইড",
        )
      )

      // Buyers (Farmers & Sub-Dealers)
      val b1 = db.buyerDao().insertBuyer(
        BuyerEntity(
          dealerId = dealerId,
          buyerType = "FARMER",
          name = "মোঃ আবুল কালাম",
          shopOrFatherName = "মৃত জব্বার আলী",
          mobile = "01715889900",
          nidOrLicense = "1985102948571",
          villageOrBazar = "চকপাড়া",
          unionName = "মোহনপুর",
          defaultCrop = "ধান",
          defaultLandArea = "৬০",
          defaultLandUnit = "শতক",
          totalDue = 2400.0,
        )
      )
      val b2 = db.buyerDao().insertBuyer(
        BuyerEntity(
          dealerId = dealerId,
          buyerType = "FARMER",
          name = "শ্রী নিতাই চন্দ্র বর্মন",
          shopOrFatherName = "",
          mobile = "01733445566",
          nidOrLicense = "",
          villageOrBazar = "সোনাতলা",
          unionName = "মোহনপুর",
          defaultCrop = "আলু",
          defaultLandArea = "",
          defaultLandUnit = "একর",
          totalDue = 0.0,
        )
      )
      val b3 = db.buyerDao().insertBuyer(
        BuyerEntity(
          dealerId = dealerId,
          buyerType = "SUB_DEALER",
          name = "মোঃ জাকির হোসেন",
          shopOrFatherName = "মায়ের দোয়া বীজ ও সার ঘর",
          mobile = "01819776655",
          nidOrLicense = "1979102933412",
          licenseNo = "LIC-SB-4412",
          villageOrBazar = "মোহনপুর পশ্চিম বাজার",
          unionName = "মোহনপুর",
          totalDue = 8500.0,
        )
      )

      // Sample Sales (1 older permanently locked + 2 recent within grace period)
      val sale1Id = db.saleDao().insertSale(
        SaleEntity(
          dealerId = dealerId,
          serialNo = 1,
          saleDateDisplay = todayDisplay,
          memoNo = "POS-10026",
          receiptType = "POS",
          buyerId = b1,
          buyerType = "FARMER",
          buyerName = "মোঃ আবুল কালাম",
          fatherOrShopName = "মৃত জব্বার আলী",
          nidOrLicense = "1985102948571",
          mobile = "01715889900",
          address = "চকপাড়া, মোহনপুর",
          season = "রবি",
          crop = "ধান",
          landDisplay = "৬০ শতক",
          ureaBags = 6,
          tspBags = 3,
          dapBags = 4,
          mopBags = 2,
          totalAmount = 18350.0,
          paidAmount = 15950.0,
          dueAmount = 2400.0,
          paymentMode = "PARTIAL",
          signatureSkipped = false,
          signatureData = SignatureCodec.SAMPLE_FARMER_SIG_1,
          godownStatus = "ডেলিভারি সম্পন্ন",
          isManuallyLocked = true,
          createdAt = now - 45L * 60 * 1000,
        )
      )
      db.saleDao().insertSale(
        SaleEntity(
          dealerId = dealerId,
          serialNo = 2,
          saleDateDisplay = todayDisplay,
          memoNo = "HW-411",
          receiptType = "HW",
          buyerId = b2,
          buyerType = "FARMER",
          buyerName = "শ্রী নিতাই চন্দ্র বর্মন",
          fatherOrShopName = "-",
          nidOrLicense = "-",
          mobile = "01733445566",
          address = "সোনাতলা, মোহনপুর",
          season = "রবি",
          crop = "আলু",
          landDisplay = "২ একর",
          ureaBags = 4,
          tspBags = 2,
          dapBags = 2,
          mopBags = 2,
          totalAmount = 12200.0,
          paidAmount = 12200.0,
          dueAmount = 0.0,
          paymentMode = "FULL_CASH",
          signatureSkipped = true,
          signatureData = "স্কিপড",
          godownStatus = "অপেক্ষমাণ",
          isManuallyLocked = false,
          createdAt = now - 12L * 60 * 1000,
        )
      )
      db.saleDao().insertSale(
        SaleEntity(
          dealerId = dealerId,
          serialNo = 3,
          saleDateDisplay = todayDisplay,
          memoNo = "POS-10028",
          receiptType = "POS",
          buyerId = b3,
          buyerType = "SUB_DEALER",
          buyerName = "মোঃ জাকির হোসেন",
          fatherOrShopName = "মায়ের দোয়া বীজ ও সার ঘর",
          nidOrLicense = "1979102933412",
          licenseNo = "LIC-SB-4412",
          mobile = "01819776655",
          address = "মোহনপুর পশ্চিম বাজার",
          season = "রবি",
          crop = "সাব-ডিলার বিতরণ",
          landDisplay = "-",
          ureaBags = 8,
          tspBags = 4,
          dapBags = 6,
          mopBags = 2,
          totalAmount = 23740.0,
          paidAmount = 15240.0,
          dueAmount = 8500.0,
          paymentMode = "PARTIAL",
          signatureSkipped = false,
          signatureData = SignatureCodec.SAMPLE_SUBDEALER_SIG_2,
          godownStatus = "অপেক্ষমাণ",
          isManuallyLocked = false,
          createdAt = now - 4L * 60 * 1000,
        )
      )

      // Cashbook entries for today
      db.cashbookDao().insertEntry(
        CashbookEntryEntity(
          dealerId = dealerId,
          dateKey = todayKey,
          entryType = "CASH_SALE",
          direction = "IN",
          amount = 43390.0,
          description = "আজকের নগদ বিক্রয় জমা (৩টি মেমো)",
        )
      )
      db.cashbookDao().insertEntry(
        CashbookEntryEntity(
          dealerId = dealerId,
          dateKey = todayKey,
          entryType = "DUE_COLLECTION",
          direction = "IN",
          amount = 3500.0,
          description = "পুরাতন বকেয়া আদায় (কৃষক রহিম)",
        )
      )
      db.cashbookDao().insertEntry(
        CashbookEntryEntity(
          dealerId = dealerId,
          dateKey = todayKey,
          entryType = "EXPENSE_LABOR_VAN",
          direction = "OUT",
          amount = 1450.0,
          description = "লোড-আনলোড লেবার ও ভ্যান ভাড়া",
        )
      )
      db.cashbookDao().insertEntry(
        CashbookEntryEntity(
          dealerId = dealerId,
          dateKey = todayKey,
          entryType = "BANK_DO_PAYMENT",
          direction = "OUT",
          amount = 25000.0,
          description = "সোনালী ব্যাংক ডিও পেমেন্ট জমা",
        )
      )

      // Pending edit request on locked sale1Id so UAO portal shows a real approval item immediately
      db.oversightDao().insertEditRequest(
        EditRequestEntity(
          saleId = sale1Id,
          dealerId = dealerId,
          memoNo = "POS-10026",
          reason = "কৃষকের ভুলে টিএসপি ৩ বস্তার পরিবর্তে ২ বস্তা হবে।",
          proposedUreaBags = 6,
          proposedTspBags = 2,
          proposedDapBags = 4,
          proposedMopBags = 2,
          proposedNote = "টিএসপি ১ বস্তা গোডাউনে ফেরত যুক্ত হবে",
          status = "PENDING",
        )
      )

      // Sample UAO audit stamp
      db.oversightDao().insertAuditStamp(
        AuditStampEntity(
          dealerId = dealerId,
          uaoName = "কৃষিবিদ মোঃ আল-আমিন",
          upazila = "শিবগঞ্জ",
          auditStatus = "সন্তোষজনক",
          comment = "মজুদ রেজিস্টার ও গোডাউনের সার সরেজমিনে সঠিক পাওয়া গেছে।",
          stampedAt = now - 86400000L,
        )
      )
    }
  }
}
