package com.nexbook.business.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CompanyDao {
    @Query("SELECT * FROM companies WHERE userId = :userId ORDER BY createdAtEpochMs ASC")
    fun observeCompanies(userId: String): Flow<List<CompanyEntity>>

    @Query("SELECT * FROM companies WHERE userId = :userId")
    suspend fun getCompanies(userId: String): List<CompanyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CompanyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CompanyEntity>)

    @Query("DELETE FROM companies WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts WHERE userId = :userId AND companyId = :companyId ORDER BY code ASC")
    fun observeAccounts(userId: String, companyId: String): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE userId = :userId AND companyId = :companyId ORDER BY code ASC")
    suspend fun getAccounts(userId: String, companyId: String): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<AccountEntity>)

    @Query("DELETE FROM accounts WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM accounts WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface PartyDao {
    @Query("SELECT * FROM parties WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    fun observeParties(userId: String, companyId: String): Flow<List<PartyEntity>>

    @Query("SELECT * FROM parties WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    suspend fun getParties(userId: String, companyId: String): List<PartyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PartyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PartyEntity>)

    @Query("DELETE FROM parties WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM parties WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface WarehouseDao {
    @Query("SELECT * FROM warehouses WHERE userId = :userId AND companyId = :companyId ORDER BY defaultWarehouse DESC, name ASC")
    fun observeWarehouses(userId: String, companyId: String): Flow<List<WarehouseEntity>>

    @Query("SELECT * FROM warehouses WHERE userId = :userId AND companyId = :companyId")
    suspend fun getWarehouses(userId: String, companyId: String): List<WarehouseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WarehouseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<WarehouseEntity>)

    @Query("DELETE FROM warehouses WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM warehouses WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface ItemDao {
    @Query("SELECT * FROM items WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    fun observeItems(userId: String, companyId: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE userId = :userId AND companyId = :companyId")
    suspend fun getItems(userId: String, companyId: String): List<ItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ItemEntity>)

    @Query("DELETE FROM items WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM items WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface VoucherDao {
    @Query("SELECT * FROM vouchers WHERE userId = :userId AND companyId = :companyId ORDER BY dateIso DESC, createdAtEpochMs DESC")
    fun observeVouchers(userId: String, companyId: String): Flow<List<VoucherEntity>>

    @Query("SELECT * FROM vouchers WHERE userId = :userId AND companyId = :companyId")
    suspend fun getVouchers(userId: String, companyId: String): List<VoucherEntity>

    @Query("SELECT * FROM vouchers WHERE id = :voucherId AND userId = :userId LIMIT 1")
    suspend fun getVoucherById(voucherId: String, userId: String): VoucherEntity?

    @Query("SELECT * FROM voucher_lines WHERE userId = :userId AND companyId = :companyId ORDER BY lineIndex ASC")
    fun observeVoucherLines(userId: String, companyId: String): Flow<List<VoucherLineEntity>>

    @Query("SELECT * FROM voucher_lines WHERE userId = :userId AND companyId = :companyId")
    suspend fun getVoucherLines(userId: String, companyId: String): List<VoucherLineEntity>

    @Query("SELECT * FROM voucher_lines WHERE voucherId = :voucherId AND userId = :userId ORDER BY lineIndex ASC")
    suspend fun getLinesForVoucher(voucherId: String, userId: String): List<VoucherLineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVoucher(entity: VoucherEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVouchers(entities: List<VoucherEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLines(entities: List<VoucherLineEntity>)

    @Query("DELETE FROM voucher_lines WHERE voucherId = :voucherId AND userId = :userId")
    suspend fun deleteLinesForVoucher(voucherId: String, userId: String)

    @Query("DELETE FROM voucher_lines WHERE id = :id AND userId = :userId")
    suspend fun deleteLineById(id: String, userId: String)

    @Query("DELETE FROM vouchers WHERE id = :voucherId AND userId = :userId")
    suspend fun deleteVoucher(voucherId: String, userId: String)

    @Query("DELETE FROM voucher_lines WHERE userId = :userId")
    suspend fun deleteAllLinesForUser(userId: String)

    @Query("DELETE FROM vouchers WHERE userId = :userId")
    suspend fun deleteAllVouchersForUser(userId: String)
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM journal_entries WHERE userId = :userId AND companyId = :companyId ORDER BY dateIso DESC, createdAtEpochMs DESC")
    fun observeJournalEntries(userId: String, companyId: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE userId = :userId AND companyId = :companyId")
    suspend fun getJournalEntries(userId: String, companyId: String): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_lines WHERE userId = :userId AND companyId = :companyId ORDER BY dateIso ASC")
    fun observeJournalLines(userId: String, companyId: String): Flow<List<JournalLineEntity>>

    @Query("SELECT * FROM journal_lines WHERE userId = :userId AND companyId = :companyId")
    suspend fun getJournalLines(userId: String, companyId: String): List<JournalLineEntity>

    @Query("SELECT * FROM journal_lines WHERE voucherId = :voucherId AND userId = :userId")
    suspend fun getJournalLinesForVoucher(voucherId: String, userId: String): List<JournalLineEntity>

    @Query("SELECT * FROM stock_movements WHERE userId = :userId AND companyId = :companyId ORDER BY dateIso DESC, createdAtEpochMs DESC")
    fun observeStockMovements(userId: String, companyId: String): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE userId = :userId AND companyId = :companyId")
    suspend fun getStockMovements(userId: String, companyId: String): List<StockMovementEntity>

    @Query("SELECT * FROM stock_movements WHERE voucherId = :voucherId AND userId = :userId")
    suspend fun getStockMovementsForVoucher(voucherId: String, userId: String): List<StockMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntry(entity: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalEntries(entities: List<JournalEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJournalLines(entities: List<JournalLineEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStockMovements(entities: List<StockMovementEntity>)

    @Query("DELETE FROM journal_lines WHERE voucherId = :voucherId AND userId = :userId")
    suspend fun deleteJournalLinesForVoucher(voucherId: String, userId: String)

    @Query("DELETE FROM journal_entries WHERE voucherId = :voucherId AND userId = :userId")
    suspend fun deleteJournalEntriesForVoucher(voucherId: String, userId: String)

    @Query("DELETE FROM stock_movements WHERE voucherId = :voucherId AND userId = :userId")
    suspend fun deleteStockMovementsForVoucher(voucherId: String, userId: String)

    @Query("DELETE FROM journal_lines WHERE userId = :userId")
    suspend fun deleteAllJournalLinesForUser(userId: String)

    @Query("DELETE FROM journal_entries WHERE userId = :userId")
    suspend fun deleteAllJournalEntriesForUser(userId: String)

    @Query("DELETE FROM stock_movements WHERE userId = :userId")
    suspend fun deleteAllStockMovementsForUser(userId: String)
}

@Dao
interface AdminDao {
    @Query("SELECT * FROM team_members WHERE userId = :userId AND companyId = :companyId ORDER BY invitedAtEpochMs ASC")
    fun observeTeamMembers(userId: String, companyId: String): Flow<List<TeamMemberEntity>>

    @Query("SELECT * FROM team_members WHERE userId = :userId AND companyId = :companyId")
    suspend fun getTeamMembers(userId: String, companyId: String): List<TeamMemberEntity>

    @Query("SELECT * FROM audit_events WHERE userId = :userId AND companyId = :companyId ORDER BY createdAtEpochMs DESC LIMIT 250")
    fun observeAuditEvents(userId: String, companyId: String): Flow<List<AuditEventEntity>>

    @Query("SELECT * FROM audit_events WHERE userId = :userId AND companyId = :companyId")
    suspend fun getAuditEvents(userId: String, companyId: String): List<AuditEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeamMember(entity: TeamMemberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTeamMembers(entities: List<TeamMemberEntity>)

    @Query("DELETE FROM team_members WHERE id = :id AND userId = :userId")
    suspend fun deleteTeamMember(id: String, userId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAuditEvent(entity: AuditEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAuditEvents(entities: List<AuditEventEntity>)

    @Query("DELETE FROM team_members WHERE userId = :userId")
    suspend fun deleteAllTeamMembersForUser(userId: String)

    @Query("DELETE FROM audit_events WHERE userId = :userId")
    suspend fun deleteAllAuditEventsForUser(userId: String)
}

@Dao
interface PosDao {
    @Query("SELECT * FROM pos_registers WHERE userId = :userId AND companyId = :companyId ORDER BY code ASC")
    fun observeRegisters(userId: String, companyId: String): Flow<List<PosRegisterEntity>>

    @Query("SELECT * FROM pos_registers WHERE userId = :userId AND companyId = :companyId")
    suspend fun getRegisters(userId: String, companyId: String): List<PosRegisterEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRegister(entity: PosRegisterEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRegisters(entities: List<PosRegisterEntity>)

    @Query("DELETE FROM pos_registers WHERE id = :id AND userId = :userId")
    suspend fun deleteRegisterById(id: String, userId: String)

    @Query("SELECT * FROM pos_shifts WHERE userId = :userId AND companyId = :companyId ORDER BY openedAtEpochMs DESC")
    fun observeShifts(userId: String, companyId: String): Flow<List<PosShiftEntity>>

    @Query("SELECT * FROM pos_shifts WHERE userId = :userId AND companyId = :companyId")
    suspend fun getShifts(userId: String, companyId: String): List<PosShiftEntity>

    @Query("SELECT * FROM pos_shifts WHERE id = :shiftId AND userId = :userId LIMIT 1")
    suspend fun getShiftById(shiftId: String, userId: String): PosShiftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShift(entity: PosShiftEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShifts(entities: List<PosShiftEntity>)

    @Query("SELECT * FROM register_cash_movements WHERE userId = :userId AND companyId = :companyId ORDER BY createdAtEpochMs DESC")
    fun observeCashMovements(userId: String, companyId: String): Flow<List<RegisterCashMovementEntity>>

    @Query("SELECT * FROM register_cash_movements WHERE userId = :userId AND companyId = :companyId")
    suspend fun getCashMovements(userId: String, companyId: String): List<RegisterCashMovementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashMovement(entity: RegisterCashMovementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCashMovements(entities: List<RegisterCashMovementEntity>)

    @Query("SELECT * FROM suspended_carts WHERE userId = :userId AND companyId = :companyId ORDER BY createdAtEpochMs DESC")
    fun observeSuspendedCarts(userId: String, companyId: String): Flow<List<SuspendedCartEntity>>

    @Query("SELECT * FROM suspended_carts WHERE userId = :userId AND companyId = :companyId")
    suspend fun getSuspendedCarts(userId: String, companyId: String): List<SuspendedCartEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSuspendedCart(entity: SuspendedCartEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSuspendedCarts(entities: List<SuspendedCartEntity>)

    @Query("DELETE FROM suspended_carts WHERE id = :id AND userId = :userId")
    suspend fun deleteSuspendedCart(id: String, userId: String)

    @Query("DELETE FROM register_cash_movements WHERE userId = :userId")
    suspend fun deleteAllCashMovementsForUser(userId: String)

    @Query("DELETE FROM pos_shifts WHERE userId = :userId")
    suspend fun deleteAllShiftsForUser(userId: String)

    @Query("DELETE FROM pos_registers WHERE userId = :userId")
    suspend fun deleteAllRegistersForUser(userId: String)

    @Query("DELETE FROM suspended_carts WHERE userId = :userId")
    suspend fun deleteAllSuspendedCartsForUser(userId: String)
}

@Dao
interface WhatsAppTemplateDao {
    @Query("SELECT * FROM whatsapp_templates WHERE userId = :userId AND companyId = :companyId ORDER BY reportType ASC")
    fun observeTemplates(userId: String, companyId: String): Flow<List<WhatsAppTemplateEntity>>

    @Query("SELECT * FROM whatsapp_templates WHERE userId = :userId AND companyId = :companyId")
    suspend fun getTemplates(userId: String, companyId: String): List<WhatsAppTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WhatsAppTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<WhatsAppTemplateEntity>)

    @Query("DELETE FROM whatsapp_templates WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM whatsapp_templates WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface SyncOperationDao {
    @Query("SELECT * FROM sync_operations WHERE userId = :userId ORDER BY createdAtEpochMs ASC")
    fun observeForUser(userId: String): Flow<List<SyncOperationEntity>>

    @Query("SELECT * FROM sync_operations WHERE userId = :userId AND status != 'SYNCED' ORDER BY createdAtEpochMs ASC")
    suspend fun getPendingForUser(userId: String): List<SyncOperationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SyncOperationEntity)

    @Query("DELETE FROM sync_operations WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM sync_operations WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}

@Dao
interface MasterDao {
    // Party Groups
    @Query("SELECT * FROM party_groups WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    fun observePartyGroups(userId: String, companyId: String): Flow<List<PartyGroupEntity>>

    @Query("SELECT * FROM party_groups WHERE userId = :userId AND companyId = :companyId")
    suspend fun getPartyGroups(userId: String, companyId: String): List<PartyGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPartyGroup(entity: PartyGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPartyGroups(entities: List<PartyGroupEntity>)

    @Query("DELETE FROM party_groups WHERE id = :id AND userId = :userId")
    suspend fun deletePartyGroup(id: String, userId: String)

    @Query("DELETE FROM party_groups WHERE userId = :userId")
    suspend fun deleteAllPartyGroupsForUser(userId: String)

    // Item Categories
    @Query("SELECT * FROM item_categories WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    fun observeItemCategories(userId: String, companyId: String): Flow<List<ItemCategoryEntity>>

    @Query("SELECT * FROM item_categories WHERE userId = :userId AND companyId = :companyId")
    suspend fun getItemCategories(userId: String, companyId: String): List<ItemCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItemCategory(entity: ItemCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItemCategories(entities: List<ItemCategoryEntity>)

    @Query("DELETE FROM item_categories WHERE id = :id AND userId = :userId")
    suspend fun deleteItemCategory(id: String, userId: String)

    @Query("DELETE FROM item_categories WHERE userId = :userId")
    suspend fun deleteAllItemCategoriesForUser(userId: String)

    // Units of Measure
    @Query("SELECT * FROM units_of_measure WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    fun observeUnits(userId: String, companyId: String): Flow<List<UnitOfMeasureEntity>>

    @Query("SELECT * FROM units_of_measure WHERE userId = :userId AND companyId = :companyId")
    suspend fun getUnits(userId: String, companyId: String): List<UnitOfMeasureEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnit(entity: UnitOfMeasureEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnits(entities: List<UnitOfMeasureEntity>)

    @Query("DELETE FROM units_of_measure WHERE id = :id AND userId = :userId")
    suspend fun deleteUnit(id: String, userId: String)

    @Query("DELETE FROM units_of_measure WHERE userId = :userId")
    suspend fun deleteAllUnitsForUser(userId: String)

    // Brands
    @Query("SELECT * FROM brands WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    fun observeBrands(userId: String, companyId: String): Flow<List<BrandEntity>>

    @Query("SELECT * FROM brands WHERE userId = :userId AND companyId = :companyId")
    suspend fun getBrands(userId: String, companyId: String): List<BrandEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBrand(entity: BrandEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBrands(entities: List<BrandEntity>)

    @Query("DELETE FROM brands WHERE id = :id AND userId = :userId")
    suspend fun deleteBrand(id: String, userId: String)

    @Query("DELETE FROM brands WHERE userId = :userId")
    suspend fun deleteAllBrandsForUser(userId: String)

    // Tax Rates
    @Query("SELECT * FROM tax_rates WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    fun observeTaxRates(userId: String, companyId: String): Flow<List<TaxRateEntity>>

    @Query("SELECT * FROM tax_rates WHERE userId = :userId AND companyId = :companyId")
    suspend fun getTaxRates(userId: String, companyId: String): List<TaxRateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaxRate(entity: TaxRateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTaxRates(entities: List<TaxRateEntity>)

    @Query("DELETE FROM tax_rates WHERE id = :id AND userId = :userId")
    suspend fun deleteTaxRate(id: String, userId: String)

    @Query("DELETE FROM tax_rates WHERE userId = :userId")
    suspend fun deleteAllTaxRatesForUser(userId: String)

    // Price Lists
    @Query("SELECT * FROM price_lists WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    fun observePriceLists(userId: String, companyId: String): Flow<List<PriceListEntity>>

    @Query("SELECT * FROM price_lists WHERE userId = :userId AND companyId = :companyId")
    suspend fun getPriceLists(userId: String, companyId: String): List<PriceListEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPriceList(entity: PriceListEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPriceLists(entities: List<PriceListEntity>)

    @Query("DELETE FROM price_lists WHERE id = :id AND userId = :userId")
    suspend fun deletePriceList(id: String, userId: String)

    @Query("DELETE FROM price_lists WHERE userId = :userId")
    suspend fun deleteAllPriceListsForUser(userId: String)

    // Payment Modes
    @Query("SELECT * FROM payment_modes WHERE userId = :userId AND companyId = :companyId ORDER BY name ASC")
    fun observePaymentModes(userId: String, companyId: String): Flow<List<PaymentModeEntity>>

    @Query("SELECT * FROM payment_modes WHERE userId = :userId AND companyId = :companyId")
    suspend fun getPaymentModes(userId: String, companyId: String): List<PaymentModeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaymentMode(entity: PaymentModeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPaymentModes(entities: List<PaymentModeEntity>)

    @Query("DELETE FROM payment_modes WHERE id = :id AND userId = :userId")
    suspend fun deletePaymentMode(id: String, userId: String)

    @Query("DELETE FROM payment_modes WHERE userId = :userId")
    suspend fun deleteAllPaymentModesForUser(userId: String)

    // Voucher Series
    @Query("SELECT * FROM voucher_series WHERE userId = :userId AND companyId = :companyId ORDER BY voucherType ASC, name ASC")
    fun observeVoucherSeries(userId: String, companyId: String): Flow<List<VoucherSeriesEntity>>

    @Query("SELECT * FROM voucher_series WHERE userId = :userId AND companyId = :companyId")
    suspend fun getVoucherSeries(userId: String, companyId: String): List<VoucherSeriesEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVoucherSeries(entity: VoucherSeriesEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVoucherSeriesList(entities: List<VoucherSeriesEntity>)

    @Query("DELETE FROM voucher_series WHERE id = :id AND userId = :userId")
    suspend fun deleteVoucherSeries(id: String, userId: String)

    @Query("DELETE FROM voucher_series WHERE userId = :userId")
    suspend fun deleteAllVoucherSeriesForUser(userId: String)

    // Regional Locations
    @Query("SELECT * FROM regional_locations WHERE userId = :userId AND companyId = :companyId ORDER BY countryName ASC, stateName ASC")
    fun observeRegionalLocations(userId: String, companyId: String): Flow<List<RegionalLocationEntity>>

    @Query("SELECT * FROM regional_locations WHERE userId = :userId AND companyId = :companyId")
    suspend fun getRegionalLocations(userId: String, companyId: String): List<RegionalLocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRegionalLocation(entity: RegionalLocationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRegionalLocations(entities: List<RegionalLocationEntity>)

    @Query("DELETE FROM regional_locations WHERE id = :id AND userId = :userId")
    suspend fun deleteRegionalLocation(id: String, userId: String)

    @Query("DELETE FROM regional_locations WHERE userId = :userId")
    suspend fun deleteAllRegionalLocationsForUser(userId: String)
}

@Dao
interface BusinessAuthCacheDao {
    @Query("SELECT * FROM cached_business_users WHERE id = :usernameLower LIMIT 1")
    suspend fun getBusinessUser(usernameLower: String): CachedBusinessUserEntity?

    @Query("SELECT * FROM cached_business_users WHERE LOWER(contactEmail) = LOWER(:emailLower) LIMIT 1")
    suspend fun getBusinessUserByEmail(emailLower: String): CachedBusinessUserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBusinessUser(user: CachedBusinessUserEntity)

    @Query("SELECT * FROM cached_subscription_plans WHERE id = :planId LIMIT 1")
    fun observePlan(planId: String): Flow<CachedPlanEntity?>

    @Query("SELECT * FROM cached_subscription_plans WHERE id = :planId LIMIT 1")
    suspend fun getPlan(planId: String): CachedPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: CachedPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlans(plans: List<CachedPlanEntity>)
}

@Dao
interface SupportDao {
    @Query("SELECT * FROM support_tickets WHERE tenantUid = :tenantUid ORDER BY lastActivityAtEpochMs DESC")
    fun observeTickets(tenantUid: String): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE tenantUid = :tenantUid ORDER BY lastActivityAtEpochMs DESC")
    suspend fun getTickets(tenantUid: String): List<SupportTicketEntity>

    @Query("SELECT * FROM support_tickets WHERE id = :ticketId AND tenantUid = :tenantUid LIMIT 1")
    suspend fun getTicketById(ticketId: String, tenantUid: String): SupportTicketEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTicket(ticket: SupportTicketEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTickets(tickets: List<SupportTicketEntity>)

    @Query("SELECT * FROM support_messages WHERE ticketId = :ticketId ORDER BY createdAtEpochMs ASC")
    fun observeMessages(ticketId: String): Flow<List<SupportMessageEntity>>

    @Query("SELECT * FROM support_messages WHERE ticketId = :ticketId ORDER BY createdAtEpochMs ASC")
    suspend fun getMessages(ticketId: String): List<SupportMessageEntity>

    @Query("SELECT * FROM support_messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): SupportMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: SupportMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<SupportMessageEntity>)

    @Query("SELECT * FROM support_history WHERE ticketId = :ticketId ORDER BY createdAtEpochMs DESC")
    fun observeHistory(ticketId: String): Flow<List<SupportHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(item: SupportHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistoryList(items: List<SupportHistoryEntity>)

    @Query("SELECT * FROM support_notifications WHERE recipientUid = :recipientUid ORDER BY createdAtEpochMs DESC LIMIT 100")
    fun observeNotifications(recipientUid: String): Flow<List<SupportNotificationEntity>>

    @Query("SELECT * FROM support_notifications WHERE recipientUid = :recipientUid")
    suspend fun getNotifications(recipientUid: String): List<SupportNotificationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(notification: SupportNotificationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotifications(notifications: List<SupportNotificationEntity>)

    @Query("UPDATE support_notifications SET isRead = 1, readAtEpochMs = :readAt WHERE id = :id AND recipientUid = :recipientUid")
    suspend fun markNotificationRead(id: String, recipientUid: String, readAt: Long)

    @Query("UPDATE support_notifications SET isRead = 1, readAtEpochMs = :readAt WHERE recipientUid = :recipientUid AND isRead = 0")
    suspend fun markAllNotificationsRead(recipientUid: String, readAt: Long)
}

@Dao
interface ErpRecordDao {
    @Query("SELECT * FROM erp_records WHERE userId = :uid AND companyId = :companyId ORDER BY updatedAtEpochMs DESC")
    fun observeRecords(uid: String, companyId: String): Flow<List<ErpRecordEntity>>

    @Query("SELECT * FROM erp_records WHERE userId = :uid AND companyId = :companyId ORDER BY updatedAtEpochMs DESC")
    suspend fun getRecords(uid: String, companyId: String): List<ErpRecordEntity>

    @Query("SELECT * FROM erp_records WHERE userId = :uid AND companyId = :companyId AND recordKind = :kind ORDER BY updatedAtEpochMs DESC")
    suspend fun getRecordsByKind(uid: String, companyId: String, kind: String): List<ErpRecordEntity>

    @Query("SELECT * FROM erp_records WHERE id = :id AND userId = :uid LIMIT 1")
    suspend fun getById(id: String, uid: String): ErpRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: ErpRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(records: List<ErpRecordEntity>)

    @Query("DELETE FROM erp_records WHERE id = :id AND userId = :uid")
    suspend fun deleteById(id: String, uid: String)

    @Query("DELETE FROM erp_records WHERE userId = :uid")
    suspend fun deleteAllForUser(uid: String)
}
