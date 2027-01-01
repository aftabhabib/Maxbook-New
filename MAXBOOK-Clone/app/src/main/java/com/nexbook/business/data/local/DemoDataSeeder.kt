package com.nexbook.business.data.local

import androidx.room.withTransaction
import com.nexbook.business.data.prefs.AppPreferencesStore
import com.nexbook.business.domain.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DemoDataSeeder {

    suspend fun seedIfEmpty(db: NexbookDatabase, prefs: AppPreferencesStore) {
        withContext(Dispatchers.IO) {
            val uid = DemoConstants.DEMO_TENANT_UID
            val cid = DemoConstants.DEMO_COMPANY_ID
            val existing = db.companyDao().getCompanies(uid)
            if (existing.isEmpty()) {
                db.withTransaction {
                    populateDemoData(db)
                }
            }
            prefs.setActiveCompanyId(uid, cid)
        }
    }

    suspend fun resetDemoDatabase(db: NexbookDatabase, prefs: AppPreferencesStore) {
        withContext(Dispatchers.IO) {
            val uid = DemoConstants.DEMO_TENANT_UID
            val cid = DemoConstants.DEMO_COMPANY_ID
            db.withTransaction {
                clearDemoUserTables(db, uid)
                populateDemoData(db)
            }
            prefs.setActiveCompanyId(uid, cid)
        }
    }

    private suspend fun clearDemoUserTables(db: NexbookDatabase, uid: String) {
        db.syncOperationDao().deleteAllForUser(uid)
        db.ledgerDao().deleteAllJournalLinesForUser(uid)
        db.ledgerDao().deleteAllJournalEntriesForUser(uid)
        db.ledgerDao().deleteAllStockMovementsForUser(uid)
        db.voucherDao().deleteAllLinesForUser(uid)
        db.voucherDao().deleteAllVouchersForUser(uid)
        db.posDao().deleteAllCashMovementsForUser(uid)
        db.posDao().deleteAllShiftsForUser(uid)
        db.posDao().deleteAllRegistersForUser(uid)
        db.posDao().deleteAllSuspendedCartsForUser(uid)
        db.adminDao().deleteAllAuditEventsForUser(uid)
        db.adminDao().deleteAllTeamMembersForUser(uid)
        db.whatsAppTemplateDao().deleteAllForUser(uid)
        db.masterDao().deleteAllPartyGroupsForUser(uid)
        db.masterDao().deleteAllItemCategoriesForUser(uid)
        db.masterDao().deleteAllUnitsForUser(uid)
        db.masterDao().deleteAllBrandsForUser(uid)
        db.masterDao().deleteAllTaxRatesForUser(uid)
        db.masterDao().deleteAllPriceListsForUser(uid)
        db.masterDao().deleteAllPaymentModesForUser(uid)
        db.masterDao().deleteAllVoucherSeriesForUser(uid)
        db.masterDao().deleteAllRegionalLocationsForUser(uid)
        db.itemDao().deleteAllForUser(uid)
        db.warehouseDao().deleteAllForUser(uid)
        db.partyDao().deleteAllForUser(uid)
        db.accountDao().deleteAllForUser(uid)
        db.companyDao().deleteAllForUser(uid)
    }

    private suspend fun populateDemoData(db: NexbookDatabase) {
        val uid = DemoConstants.DEMO_TENANT_UID
        val cid = DemoConstants.DEMO_COMPANY_ID
        val now = System.currentTimeMillis()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayIso = fmt.format(Date(now))
        val cal = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, -2) }
        val twoDaysAgoIso = fmt.format(cal.time)
        val calPrev = Calendar.getInstance().apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, -5) }
        val fiveDaysAgoIso = fmt.format(calPrev.time)

        val company = Company(
            id = cid,
            userId = uid,
            name = "MAXBOOK DEMO",
            legalName = "MAXBOOK Demo Enterprise (Pvt) Ltd.",
            businessType = "Wholesale & Retail Distribution",
            taxId = "NTN-4490128-3",
            registrationNo = "SECP-008291",
            phoneE164 = "+923008411220",
            email = "demo@maxbook.app",
            website = "https://maxbook.app",
            address = "Suite 14, Gulberg Business Center",
            city = "Lahore",
            country = "Pakistan",
            currencyCode = "PKR",
            timezone = "Asia/Karachi",
            fyStartDate = "2026-07-01",
            fyEndDate = "2027-06-30",
            archived = false,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        db.companyDao().upsert(company.toEntity())

        val accounts = AccountingEngine.defaultAccounts(uid, cid)
        db.accountDao().upsertAll(accounts.map { it.toEntity() })

        val cashAcc = accounts.first { it.code == AccountingEngine.CODE_CASH }
        val bankAcc = accounts.first { it.code == AccountingEngine.CODE_BANK }
        val capitalAcc = accounts.first { it.code == AccountingEngine.CODE_CAPITAL }
        val expenseAcc = accounts.first { it.code == AccountingEngine.CODE_OPERATING_EXPENSE }

        val mainWh = Warehouse(
            id = "${cid}_wh_main",
            userId = uid,
            companyId = cid,
            name = "Main Lahore Warehouse",
            code = "WH-01",
            address = "Plot 12, Kot Lakhpat Industrial Area, Lahore",
            defaultWarehouse = true,
            updatedAtEpochMs = now
        )
        val branchWh = Warehouse(
            id = "${cid}_wh_khi",
            userId = uid,
            companyId = cid,
            name = "Karachi Transit Hub",
            code = "WH-02",
            address = "SITE Area Block C, Karachi",
            defaultWarehouse = false,
            updatedAtEpochMs = now
        )
        db.warehouseDao().upsertAll(listOf(mainWh.toEntity(), branchWh.toEntity()))

        val partyGroups = BusinessMasterDefaults.defaultPartyGroups(uid, cid)
        val categories = BusinessMasterDefaults.defaultCategories(uid, cid)
        val units = BusinessMasterDefaults.defaultUnits(uid, cid)
        val brands = BusinessMasterDefaults.defaultBrands(uid, cid)
        val taxRates = BusinessMasterDefaults.defaultTaxRates(uid, cid)
        val priceLists = BusinessMasterDefaults.defaultPriceLists(uid, cid, company.currencyCode)
        val paymentModes = BusinessMasterDefaults.defaultPaymentModes(uid, cid, cashAcc.id, bankAcc.id)
        val voucherSeries = BusinessMasterDefaults.defaultVoucherSeries(uid, cid)
        val regions = BusinessMasterDefaults.defaultRegions(uid, cid, company.country, company.currencyCode)

        db.masterDao().upsertPartyGroups(partyGroups.map { it.toEntity() })
        db.masterDao().upsertItemCategories(categories.map { it.toEntity() })
        db.masterDao().upsertUnits(units.map { it.toEntity() })
        db.masterDao().upsertBrands(brands.map { it.toEntity() })
        db.masterDao().upsertTaxRates(taxRates.map { it.toEntity() })
        db.masterDao().upsertPriceLists(priceLists.map { it.toEntity() })
        db.masterDao().upsertPaymentModes(paymentModes.map { it.toEntity() })
        db.masterDao().upsertVoucherSeriesList(voucherSeries.map { it.toEntity() })
        db.masterDao().upsertRegionalLocations(regions.map { it.toEntity() })

        db.whatsAppTemplateDao().upsertAll(
            WhatsAppTemplateRegistry.defaultTemplates(uid, cid).map { it.toEntity() }
        )

        val parties = listOf(
            Party(
                id = "${cid}_pty_al_fatah",
                userId = uid,
                companyId = cid,
                name = "Al-Fatah Supermart",
                type = PartyType.CUSTOMER,
                phoneE164 = "+923004112233",
                email = "accounts@alfatah-demo.pk",
                address = "MM Alam Road, Gulberg III",
                city = "Lahore",
                creditLimit = "350000.00",
                paymentTermsDays = 15,
                groupId = partyGroups[1].id,
                contactPerson = "Bilal Ahmed",
                whatsappE164 = "+923004112233",
                country = "Pakistan"
            ),
            Party(
                id = "${cid}_pty_crescent_mart",
                userId = uid,
                companyId = cid,
                name = "Crescent Retail Store",
                type = PartyType.CUSTOMER,
                phoneE164 = "+923214556677",
                email = "orders@crescent-demo.pk",
                address = "DHA Phase 5 Commercial",
                city = "Lahore",
                creditLimit = "150000.00",
                paymentTermsDays = 7,
                groupId = partyGroups[0].id,
                contactPerson = "Hamza Tariq",
                whatsappE164 = "+923214556677",
                country = "Pakistan"
            ),
            Party(
                id = "${cid}_pty_metro_grocers",
                userId = uid,
                companyId = cid,
                name = "Metro Cash & Carry Demo",
                type = PartyType.CUSTOMER,
                phoneE164 = "+923338899001",
                email = "procurement@metro-demo.pk",
                address = "Thokar Niaz Baig",
                city = "Lahore",
                creditLimit = "500000.00",
                paymentTermsDays = 30,
                groupId = partyGroups[1].id,
                contactPerson = "Usman Raza",
                whatsappE164 = "+923338899001",
                country = "Pakistan"
            ),
            Party(
                id = "${cid}_pty_walkin",
                userId = uid,
                companyId = cid,
                name = "Walk-in POS Customer",
                type = PartyType.CUSTOMER,
                phoneE164 = "+923000000000",
                city = "Lahore",
                creditLimit = "0.00",
                groupId = partyGroups[0].id,
                country = "Pakistan"
            ),
            Party(
                id = "${cid}_pty_pak_foods",
                userId = uid,
                companyId = cid,
                name = "Pak Foods Wholesale Mills",
                type = PartyType.SUPPLIER,
                phoneE164 = "+923017766554",
                email = "billing@pakfoods-demo.pk",
                address = "Sundar Industrial Estate",
                city = "Lahore",
                creditLimit = "1000000.00",
                paymentTermsDays = 30,
                groupId = partyGroups[2].id,
                contactPerson = "Kamran Siddiqui",
                whatsappE164 = "+923017766554",
                country = "Pakistan"
            ),
            Party(
                id = "${cid}_pty_tech_dist",
                userId = uid,
                companyId = cid,
                name = "Horizon Electronics Distributors",
                type = PartyType.SUPPLIER,
                phoneE164 = "+923452233445",
                email = "sales@horizondist-demo.pk",
                address = "Hall Road Tech Market",
                city = "Lahore",
                creditLimit = "800000.00",
                paymentTermsDays = 20,
                groupId = partyGroups[2].id,
                contactPerson = "Faisal Mahmood",
                whatsappE164 = "+923452233445",
                country = "Pakistan"
            )
        )
        db.partyDao().upsertAll(parties.map { it.toEntity() })

        val itemTea = Item(
            id = "${cid}_itm_tea",
            userId = uid,
            companyId = cid,
            sku = "FMCG-101",
            barcode = "896100101001",
            name = "Tapal Danedar Tea 900g",
            category = "Groceries & FMCG",
            unit = "PCS",
            salePrice = "1480.00",
            costPrice = "1240.00",
            taxRatePercent = "0.00",
            reorderPoint = "15.000",
            openingQty = "45.000",
            defaultWarehouseId = mainWh.id,
            itemType = ItemType.GOODS,
            brandId = brands.first().id,
            brandName = brands.first().name,
            wholesalePrice = "1390.00"
        )
        val itemRice = Item(
            id = "${cid}_itm_rice",
            userId = uid,
            companyId = cid,
            sku = "FMCG-102",
            barcode = "896100101002",
            name = "Super Basmati Rice 5kg",
            category = "Groceries & FMCG",
            unit = "PCS",
            salePrice = "1950.00",
            costPrice = "1620.00",
            taxRatePercent = "0.00",
            reorderPoint = "10.000",
            openingQty = "32.000",
            defaultWarehouseId = mainWh.id,
            itemType = ItemType.GOODS,
            wholesalePrice = "1820.00"
        )
        val itemOil = Item(
            id = "${cid}_itm_oil",
            userId = uid,
            companyId = cid,
            sku = "FMCG-103",
            barcode = "896100101003",
            name = "Cooking Oil Carton 5L",
            category = "Groceries & FMCG",
            unit = "BOX",
            salePrice = "2750.00",
            costPrice = "2380.00",
            taxRatePercent = "0.00",
            reorderPoint = "12.000",
            openingQty = "9.000", // Low stock alert
            defaultWarehouseId = mainWh.id,
            itemType = ItemType.GOODS,
            wholesalePrice = "2600.00"
        )
        val itemScanner = Item(
            id = "${cid}_itm_scanner",
            userId = uid,
            companyId = cid,
            sku = "TECH-201",
            barcode = "896200202001",
            name = "Wireless 2D Barcode Scanner",
            category = "Electronics",
            unit = "PCS",
            salePrice = "8500.00",
            costPrice = "6200.00",
            taxRatePercent = "18.00",
            reorderPoint = "6.000",
            openingQty = "4.000", // Low stock alert
            defaultWarehouseId = mainWh.id,
            itemType = ItemType.GOODS,
            wholesalePrice = "7800.00"
        )
        val itemPrinter = Item(
            id = "${cid}_itm_printer",
            userId = uid,
            companyId = cid,
            sku = "TECH-202",
            barcode = "896200202002",
            name = "80mm Thermal POS Printer",
            category = "Electronics",
            unit = "PCS",
            salePrice = "14500.00",
            costPrice = "10800.00",
            taxRatePercent = "18.00",
            reorderPoint = "5.000",
            openingQty = "14.000",
            defaultWarehouseId = mainWh.id,
            itemType = ItemType.GOODS,
            wholesalePrice = "13200.00"
        )
        val itemPaper = Item(
            id = "${cid}_itm_paper",
            userId = uid,
            companyId = cid,
            sku = "SUP-301",
            barcode = "896300303001",
            name = "Thermal Paper Rolls (Pack of 10)",
            category = "General",
            unit = "BOX",
            salePrice = "1650.00",
            costPrice = "1250.00",
            taxRatePercent = "0.00",
            reorderPoint = "20.000",
            openingQty = "12.000", // Low stock alert
            defaultWarehouseId = mainWh.id,
            itemType = ItemType.GOODS
        )
        val itemSetupService = Item(
            id = "${cid}_itm_service",
            userId = uid,
            companyId = cid,
            sku = "SRV-401",
            name = "POS Hardware Installation & Setup",
            category = "Services",
            unit = "HR",
            salePrice = "3500.00",
            costPrice = "0.00",
            taxRatePercent = "0.00",
            reorderPoint = "0.000",
            openingQty = "0.000",
            defaultWarehouseId = mainWh.id,
            itemType = ItemType.SERVICE
        )
        val items = listOf(itemTea, itemRice, itemOil, itemScanner, itemPrinter, itemPaper, itemSetupService)
        db.itemDao().upsertAll(items.map { it.toEntity() })

        val register = PosRegister(
            id = "${cid}_reg_01",
            userId = uid,
            companyId = cid,
            name = "Front Counter Register 1",
            code = "REG-01",
            warehouseId = mainWh.id,
            cashAccountId = cashAcc.id,
            bankAccountId = bankAcc.id,
            receiptHeader = "MAXBOOK DEMO • Gulberg III, Lahore",
            receiptFooter = "Thank you for shopping with MAXBOOK DEMO!",
            active = true,
            updatedAtEpochMs = now
        )
        db.posDao().upsertRegister(register.toEntity())

        val shift = PosShift(
            id = "${cid}_shift_01",
            userId = uid,
            companyId = cid,
            registerId = register.id,
            cashierUid = uid,
            cashierName = "Demo Cashier",
            status = PosShiftStatus.OPEN,
            openedAtEpochMs = now - 3600_000L,
            openingFloat = "25000.00",
            cashSalesTotal = "14800.00",
            expectedCash = "39800.00",
            updatedAtEpochMs = now
        )
        db.posDao().upsertShift(shift.toEntity())

        val vouchers = mutableListOf<Voucher>()
        val voucherLines = mutableListOf<VoucherLine>()
        val journalEntries = mutableListOf<JournalEntry>()
        val journalLines = mutableListOf<JournalLine>()
        val stockMovements = mutableListOf<StockMovement>()

        fun postVoucher(
            voucher: Voucher,
            lines: List<VoucherLine>,
            splits: List<PosPaymentSplit> = emptyList()
        ) {
            vouchers += voucher
            voucherLines += lines
            val posting = AccountingEngine.buildPosting(voucher, lines, accounts, items, splits)
            posting.journalEntry?.let { journalEntries += it }
            journalLines += posting.journalLines
            stockMovements += posting.stockMovements
        }

        // 1. Capital Funding Journal Voucher
        val vCapitalId = "${cid}_v_cap"
        val vCapital = Voucher(
            id = vCapitalId,
            userId = uid,
            companyId = cid,
            voucherNumber = "JRNL-0001",
            voucherType = VoucherType.JOURNAL,
            status = VoucherStatus.POSTED,
            dateIso = fiveDaysAgoIso,
            totalAmount = "650000.00",
            notes = "Initial owner capital funding for MAXBOOK DEMO",
            createdByUid = uid,
            createdAtEpochMs = now - 5 * 86400_000L
        )
        postVoucher(
            vCapital,
            listOf(
                VoucherLine("${vCapitalId}_1", uid, cid, vCapitalId, 0, accountId = bankAcc.id, description = "Capital deposit in bank", debitAmount = "500000.00"),
                VoucherLine("${vCapitalId}_2", uid, cid, vCapitalId, 1, accountId = cashAcc.id, description = "Opening cash drawer & petty cash", debitAmount = "150000.00"),
                VoucherLine("${vCapitalId}_3", uid, cid, vCapitalId, 2, accountId = capitalAcc.id, description = "Owner's equity capital", creditAmount = "650000.00")
            )
        )

        // 2. Credit Purchase Invoice from Pak Foods
        val vPurId = "${cid}_v_pur1"
        val vPur = Voucher(
            id = vPurId,
            userId = uid,
            companyId = cid,
            voucherNumber = "PINV-0001",
            voucherType = VoucherType.PURCHASE_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = fiveDaysAgoIso,
            partyId = parties[4].id,
            warehouseId = mainWh.id,
            subtotalAmount = "56400.00",
            totalAmount = "56400.00",
            notes = "Restock FMCG wholesale batch",
            createdByUid = uid,
            createdAtEpochMs = now - 5 * 86400_000L
        )
        postVoucher(
            vPur,
            listOf(
                VoucherLine("${vPurId}_1", uid, cid, vPurId, 0, itemId = itemTea.id, description = itemTea.name, quantity = "20.000", unitPrice = "1240.00", lineTotal = "24800.00"),
                VoucherLine("${vPurId}_2", uid, cid, vPurId, 1, itemId = itemRice.id, description = itemRice.name, quantity = "10.000", unitPrice = "1620.00", lineTotal = "16200.00"),
                VoucherLine("${vPurId}_3", uid, cid, vPurId, 2, itemId = itemOil.id, description = itemOil.name, quantity = "5.000", unitPrice = "2380.00", lineTotal = "11900.00"),
                VoucherLine("${vPurId}_4", uid, cid, vPurId, 3, itemId = itemSetupService.id, description = "Freight & unloading charges", quantity = "1.000", unitPrice = "3500.00", lineTotal = "3500.00")
            )
        )

        // 3. B2B Credit Sales Invoice to Al-Fatah Supermart
        val vSaleId = "${cid}_v_sale1"
        val vSale = Voucher(
            id = vSaleId,
            userId = uid,
            companyId = cid,
            voucherNumber = "SINV-0001",
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = twoDaysAgoIso,
            partyId = parties[0].id,
            warehouseId = mainWh.id,
            subtotalAmount = "59300.00",
            totalAmount = "59300.00",
            notes = "B2B wholesale dispatch to Al-Fatah Supermart",
            createdByUid = uid,
            createdAtEpochMs = now - 2 * 86400_000L
        )
        postVoucher(
            vSale,
            listOf(
                VoucherLine("${vSaleId}_1", uid, cid, vSaleId, 0, itemId = itemTea.id, description = itemTea.name, quantity = "15.000", unitPrice = "1480.00", lineTotal = "22200.00"),
                VoucherLine("${vSaleId}_2", uid, cid, vSaleId, 1, itemId = itemRice.id, description = itemRice.name, quantity = "10.000", unitPrice = "1950.00", lineTotal = "19500.00"),
                VoucherLine("${vSaleId}_3", uid, cid, vSaleId, 2, itemId = itemOil.id, description = itemOil.name, quantity = "6.000", unitPrice = "2750.00", lineTotal = "16500.00"),
                VoucherLine("${vSaleId}_4", uid, cid, vSaleId, 3, itemId = itemPaper.id, description = itemPaper.name, quantity = "2.000", unitPrice = "550.00", lineTotal = "1100.00")
            )
        )

        // 4. Customer Partial Receipt from Al-Fatah Supermart
        val vRcptId = "${cid}_v_rcpt1"
        val vRcpt = Voucher(
            id = vRcptId,
            userId = uid,
            companyId = cid,
            voucherNumber = "RCPT-0001",
            voucherType = VoucherType.RECEIPT,
            status = VoucherStatus.POSTED,
            dateIso = twoDaysAgoIso,
            partyId = parties[0].id,
            accountId = bankAcc.id,
            totalAmount = "30000.00",
            notes = "IBFT partial settlement from Al-Fatah Supermart",
            createdByUid = uid,
            createdAtEpochMs = now - 2 * 86400_000L
        )
        postVoucher(vRcpt, emptyList())

        // 5. Today's POS Cash Sale
        val vPosId = "${cid}_v_pos1"
        val vPos = Voucher(
            id = vPosId,
            userId = uid,
            companyId = cid,
            voucherNumber = "SINV-0002",
            voucherType = VoucherType.SALES_INVOICE,
            status = VoucherStatus.POSTED,
            dateIso = todayIso,
            partyId = parties[3].id,
            accountId = cashAcc.id,
            warehouseId = mainWh.id,
            subtotalAmount = "14800.00",
            totalAmount = "14800.00",
            paidAmount = "15000.00",
            changeAmount = "200.00",
            posTransaction = true,
            registerId = register.id,
            shiftId = shift.id,
            cashierName = "Demo Cashier",
            notes = "Walk-in POS counter sale",
            createdByUid = uid,
            createdAtEpochMs = now - 1800_000L
        )
        postVoucher(
            vPos,
            listOf(
                VoucherLine("${vPosId}_1", uid, cid, vPosId, 0, itemId = itemTea.id, description = itemTea.name, quantity = "10.000", unitPrice = "1480.00", lineTotal = "14800.00")
            ),
            splits = listOf(PosPaymentSplit(PosPaymentMethod.CASH, "14800.00", cashAcc.id))
        )

        // 6. Operating Expense Payment
        val vPayId = "${cid}_v_pay1"
        val vPay = Voucher(
            id = vPayId,
            userId = uid,
            companyId = cid,
            voucherNumber = "PYMT-0001",
            voucherType = VoucherType.PAYMENT,
            status = VoucherStatus.POSTED,
            dateIso = todayIso,
            accountId = cashAcc.id,
            targetAccountId = expenseAcc.id,
            totalAmount = "12500.00",
            notes = "Monthly utilities & store upkeep",
            createdByUid = uid,
            createdAtEpochMs = now - 900_000L
        )
        postVoucher(vPay, emptyList())

        // 7. Sample Draft Quotation
        val vDraftId = "${cid}_v_quot1"
        val vDraft = Voucher(
            id = vDraftId,
            userId = uid,
            companyId = cid,
            voucherNumber = "QUOT-0001",
            voucherType = VoucherType.QUOTATION,
            status = VoucherStatus.DRAFT,
            dateIso = todayIso,
            partyId = parties[2].id,
            warehouseId = mainWh.id,
            subtotalAmount = "23000.00",
            totalAmount = "23000.00",
            notes = "Pending hardware quotation for Metro Cash & Carry",
            createdByUid = uid,
            createdAtEpochMs = now - 300_000L
        )
        postVoucher(
            vDraft,
            listOf(
                VoucherLine("${vDraftId}_1", uid, cid, vDraftId, 0, itemId = itemPrinter.id, description = itemPrinter.name, quantity = "1.000", unitPrice = "14500.00", lineTotal = "14500.00"),
                VoucherLine("${vDraftId}_2", uid, cid, vDraftId, 1, itemId = itemScanner.id, description = itemScanner.name, quantity = "1.000", unitPrice = "8500.00", lineTotal = "8500.00")
            )
        )

        db.voucherDao().upsertVouchers(vouchers.map { it.toEntity() })
        db.voucherDao().upsertLines(voucherLines.map { it.toEntity() })
        db.ledgerDao().upsertJournalEntries(journalEntries.map { it.toEntity() })
        db.ledgerDao().upsertJournalLines(journalLines.map { it.toEntity() })
        db.ledgerDao().upsertStockMovements(stockMovements.map { it.toEntity() })

        db.adminDao().upsertTeamMember(
            TeamMember(
                id = "${cid}_tm_owner",
                userId = uid,
                companyId = cid,
                displayName = "Demo Explorer",
                email = "demo@maxbook.app",
                role = UserRole.OWNER,
                active = true,
                invitedAtEpochMs = now
            ).toEntity()
        )
        db.adminDao().upsertAuditEvent(
            AuditEvent(
                id = "${cid}_aud_init",
                userId = uid,
                companyId = cid,
                actorUid = uid,
                actorName = "MAXBOOK Sandbox",
                action = "DEMO_INITIALIZED",
                entityType = "COMPANY",
                entityId = cid,
                summary = "Initialized MAXBOOK DEMO sandbox with balanced accounting, POS shift, and low-stock sample items.",
                createdAtEpochMs = now
            ).toEntity()
        )
    }
}
