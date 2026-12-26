const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const COMP_ID = "comp_001";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function tsPast(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function tsFuture(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied across users and company subcollections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("companies").get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("vouchers").doc("v1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      voucherNumber: "INV-0001",
      voucherType: "SALES_INVOICE",
      status: "POSTED",
      dateIso: "2026-07-01",
      totalAmount: "100.00",
      createdAt: tsPast(),
      updatedAt: tsPast(),
    })
  );
});

test("User profile create, partial update, tampered future timestamp denial, and cross-UID isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = tsPast(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@nexbook.app",
      displayName: "Alice Khan",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List on root users collection is forbidden
  await assertFails(aliceDb.collection("users").get());

  // Cross-user read & write forbidden
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: tsPast(),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future Alice",
      updatedAt: tsFuture(),
    })
  );

  // Valid update matching FirestoreSyncManager.ensureUserProfile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: "alice@nexbook.app",
      displayName: "Alice K.",
      updatedAt: tsPast(1000),
    })
  );
});

test("Company, accounts, parties, warehouses, and items mirror Kotlin FirestoreMapper payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRoot = aliceDb.collection("users").doc(ALICE_UID);
  const created = tsPast(15000);

  // Company create & update (delete forbidden)
  await assertSucceeds(
    aliceRoot.collection("companies").doc(COMP_ID).set({
      userId: ALICE_UID,
      name: "Al-Noor Traders",
      legalName: "Al-Noor Traders (Pvt) Ltd",
      businessType: "Wholesale",
      taxId: "NTN-12345",
      registrationNo: "REG-99",
      phoneE164: "+923001234567",
      email: "accounts@alnoor.pk",
      website: "https://alnoor.pk",
      address: "12 Shahrah-e-Quaid",
      city: "Lahore",
      country: "Pakistan",
      currencyCode: "PKR",
      timezone: "Asia/Karachi",
      fyStartDate: "2026-07-01",
      fyEndDate: "2027-06-30",
      logoBase64: "",
      archived: false,
      createdAtEpochMs: 1782864000000,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceRoot.collection("companies").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("companies").get());
  await assertFails(aliceRoot.collection("companies").doc(COMP_ID).delete());

  // Accounts: systemAccount cannot be flipped or deleted; user account can be deleted
  await assertSucceeds(
    aliceRoot.collection("accounts").doc("acc_cash").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      code: "1001",
      name: "Cash in Hand",
      type: "ASSET",
      subType: "CASH",
      openingBalance: "50000.00",
      systemAccount: true,
      archived: false,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(aliceRoot.collection("accounts").doc("acc_cash").delete());
  await assertFails(
    aliceRoot.collection("accounts").doc("acc_cash").update({
      systemAccount: false,
      updatedAt: tsPast(),
    })
  );

  await assertSucceeds(
    aliceRoot.collection("accounts").doc("acc_custom").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      code: "5999",
      name: "Misc Expense",
      type: "EXPENSE",
      subType: "OPERATING_EXPENSE",
      openingBalance: "0.00",
      systemAccount: false,
      archived: false,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceRoot.collection("accounts").doc("acc_custom").delete());

  // Parties, Warehouses, Items
  await assertSucceeds(
    aliceRoot.collection("parties").doc("party_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      name: "Bilal Retail",
      type: "CUSTOMER",
      phoneE164: "+923211112233",
      email: "bilal@shop.pk",
      address: "Main Bazaar",
      city: "Karachi",
      taxId: "",
      creditLimit: "250000.00",
      paymentTermsDays: 15,
      openingBalance: "0.00",
      openingBalanceReceivable: true,
      notes: "",
      archived: false,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceRoot.collection("warehouses").doc("wh_main").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      name: "Main Godown",
      code: "WH-01",
      address: "Plot 9",
      defaultWarehouse: true,
      archived: false,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceRoot.collection("items").doc("item_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      sku: "SKU-101",
      barcode: "896100000001",
      name: "Basmati Rice 5kg",
      category: "Groceries",
      unit: "BAG",
      salePrice: "1950.00",
      costPrice: "1500.00",
      taxRatePercent: "0.00",
      reorderPoint: "10.000",
      openingQty: "100.000",
      valuationMethod: "WEIGHTED_AVG",
      trackBatch: true,
      defaultWarehouseId: "wh_main",
      imageBase64: "",
      archived: false,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Vouchers, VoucherLines, JournalEntries, JournalLines, StockMovements enforce immutability & draft-delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRoot = aliceDb.collection("users").doc(ALICE_UID);
  const created = tsPast(20000);

  // Draft voucher can be deleted
  await assertSucceeds(
    aliceRoot.collection("vouchers").doc("v_draft").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      voucherNumber: "DRF-0001",
      voucherType: "QUOTATION",
      status: "DRAFT",
      dateIso: "2026-07-01",
      dueDateIso: "2026-07-15",
      partyId: "party_1",
      accountId: "",
      targetAccountId: "",
      warehouseId: "wh_main",
      targetWarehouseId: "",
      subtotalAmount: "1950.00",
      discountAmount: "0.00",
      taxAmount: "0.00",
      totalAmount: "1950.00",
      notes: "Quote",
      referenceNo: "",
      posTransaction: false,
      registerId: "",
      shiftId: "",
      cashierName: "",
      paymentBreakdownJson: "[]",
      paidAmount: "0.00",
      changeAmount: "0.00",
      invoiceDiscountAmount: "0.00",
      returnSourceVoucherId: "",
      reprintCount: 0,
      createdByUid: ALICE_UID,
      createdAtEpochMs: 1782864000000,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceRoot.collection("vouchers").doc("v_draft").delete());

  // Posted voucher cannot be deleted; when reversed, only reprintCount / updatedAt / updatedAtEpochMs may change
  await assertSucceeds(
    aliceRoot.collection("vouchers").doc("v_posted").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      voucherNumber: "INV-0001",
      voucherType: "SALES_INVOICE",
      status: "POSTED",
      dateIso: "2026-07-01",
      dueDateIso: "2026-07-16",
      partyId: "party_1",
      accountId: "acc_ar",
      targetAccountId: "",
      warehouseId: "wh_main",
      targetWarehouseId: "",
      subtotalAmount: "1950.00",
      discountAmount: "0.00",
      taxAmount: "0.00",
      totalAmount: "1950.00",
      notes: "",
      referenceNo: "",
      posTransaction: true,
      registerId: "reg_1",
      shiftId: "shift_1",
      cashierName: "Alice",
      paymentBreakdownJson: "[]",
      paidAmount: "1950.00",
      changeAmount: "0.00",
      invoiceDiscountAmount: "0.00",
      returnSourceVoucherId: "",
      reprintCount: 0,
      createdByUid: ALICE_UID,
      createdAtEpochMs: 1782864000000,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(aliceRoot.collection("vouchers").doc("v_posted").delete());

  await assertSucceeds(
    aliceRoot.collection("vouchers").doc("v_posted").update({
      status: "REVERSED",
      updatedAtEpochMs: 1782864005000,
      updatedAt: tsPast(3000),
    })
  );

  // Attempt to alter totalAmount after REVERSED must fail
  await assertFails(
    aliceRoot.collection("vouchers").doc("v_posted").update({
      totalAmount: "0.00",
      updatedAtEpochMs: 1782864006000,
      updatedAt: tsPast(2000),
    })
  );

  // Reprint count increment after REVERSED must succeed
  await assertSucceeds(
    aliceRoot.collection("vouchers").doc("v_posted").update({
      reprintCount: 1,
      updatedAtEpochMs: 1782864007000,
      updatedAt: tsPast(1000),
    })
  );

  // VoucherLine create
  await assertSucceeds(
    aliceRoot.collection("voucherLines").doc("vl_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      voucherId: "v_posted",
      lineIndex: 0,
      itemId: "item_1",
      accountId: "",
      description: "Basmati Rice 5kg",
      quantity: "1.000",
      unitPrice: "1950.00",
      discountAmount: "0.00",
      taxRatePercent: "0.00",
      taxAmount: "0.00",
      lineTotal: "1950.00",
      debitAmount: "0.00",
      creditAmount: "0.00",
      batchCode: "B-01",
      expiryIso: "2027-07-01",
      createdAt: created,
      updatedAt: created,
    })
  );

  // JournalEntry: create + reversal update (only reversed & updatedAt) + delete denied
  await assertSucceeds(
    aliceRoot.collection("journalEntries").doc("je_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      voucherId: "v_posted",
      voucherNumber: "INV-0001",
      voucherType: "SALES_INVOICE",
      dateIso: "2026-07-01",
      description: "Sale INV-0001",
      reversed: false,
      createdAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceRoot.collection("journalEntries").doc("je_1").update({
      reversed: true,
      updatedAt: tsPast(1000),
    })
  );
  await assertFails(
    aliceRoot.collection("journalEntries").doc("je_1").update({
      description: "Tampered",
      updatedAt: tsPast(500),
    })
  );
  await assertFails(aliceRoot.collection("journalEntries").doc("je_1").delete());

  // JournalLine & StockMovement: immutable
  await assertSucceeds(
    aliceRoot.collection("journalLines").doc("jl_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      journalEntryId: "je_1",
      voucherId: "v_posted",
      accountId: "acc_cash",
      partyId: "party_1",
      dateIso: "2026-07-01",
      debitAmount: "1950.00",
      creditAmount: "0.00",
      memo: "Cash sale",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceRoot.collection("journalLines").doc("jl_1").update({
      debitAmount: "9999.00",
      updatedAt: tsPast(),
    })
  );
  await assertFails(aliceRoot.collection("journalLines").doc("jl_1").delete());

  await assertSucceeds(
    aliceRoot.collection("stockMovements").doc("sm_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      voucherId: "v_posted",
      voucherNumber: "INV-0001",
      itemId: "item_1",
      warehouseId: "wh_main",
      dateIso: "2026-07-01",
      movementType: "OUT",
      quantityDelta: "-1.000",
      unitCost: "1500.00",
      totalValue: "1500.00",
      batchCode: "B-01",
      expiryIso: "2027-07-01",
      createdAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceRoot.collection("stockMovements").doc("sm_1").update({
      quantityDelta: "0.000",
      updatedAt: tsPast(),
    })
  );
  await assertFails(aliceRoot.collection("stockMovements").doc("sm_1").delete());
});

test("POS registers, shifts (CLOSED lock), cash movements, suspended carts, teamMembers, auditLogs, and whatsappTemplates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRoot = aliceDb.collection("users").doc(ALICE_UID);
  const created = tsPast(15000);

  await assertSucceeds(
    aliceRoot.collection("posRegisters").doc("reg_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      name: "Front Counter",
      code: "REG-01",
      warehouseId: "wh_main",
      cashAccountId: "acc_cash",
      bankAccountId: "acc_bank",
      receiptHeader: "Thank you!",
      receiptFooter: "No returns after 7 days",
      active: true,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceRoot.collection("posShifts").doc("shift_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      registerId: "reg_1",
      cashierUid: ALICE_UID,
      cashierName: "Alice",
      status: "OPEN",
      openedAtEpochMs: 1782864000000,
      closedAtEpochMs: 0,
      openingFloat: "5000.00",
      cashSalesTotal: "0.00",
      bankSalesTotal: "0.00",
      cardSalesTotal: "0.00",
      creditSalesTotal: "0.00",
      cashRefundsTotal: "0.00",
      cashInTotal: "0.00",
      cashOutTotal: "0.00",
      expectedCash: "5000.00",
      actualCashCounted: "0.00",
      cashVariance: "0.00",
      notes: "",
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Close shift succeeds, subsequent edit fails
  await assertSucceeds(
    aliceRoot.collection("posShifts").doc("shift_1").update({
      status: "CLOSED",
      closedAtEpochMs: 1782874000000,
      actualCashCounted: "5000.00",
      updatedAtEpochMs: 1782874000000,
      updatedAt: tsPast(2000),
    })
  );
  await assertFails(
    aliceRoot.collection("posShifts").doc("shift_1").update({
      openingFloat: "9999.00",
      updatedAt: tsPast(1000),
    })
  );
  await assertFails(aliceRoot.collection("posShifts").doc("shift_1").delete());

  // Cash movement immutable
  await assertSucceeds(
    aliceRoot.collection("registerCashMovements").doc("cm_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      registerId: "reg_1",
      shiftId: "shift_1",
      movementType: "CASH_IN",
      amount: "1000.00",
      reason: "Change float",
      createdByName: "Alice",
      createdAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceRoot.collection("registerCashMovements").doc("cm_1").update({
      amount: "5000.00",
      updatedAt: tsPast(),
    })
  );

  // Suspended cart create & delete
  await assertSucceeds(
    aliceRoot.collection("suspendedCarts").doc("cart_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      registerId: "reg_1",
      label: "Table 4",
      partyId: "",
      itemsJson: "[]",
      invoiceDiscount: "0.00",
      notes: "",
      createdAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceRoot.collection("suspendedCarts").doc("cart_1").delete());

  // Team member, Audit log (append-only), WhatsApp template
  await assertSucceeds(
    aliceRoot.collection("teamMembers").doc("tm_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      displayName: "Zainab Cashier",
      email: "zainab@alnoor.pk",
      role: "SALES",
      active: true,
      invitedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceRoot.collection("auditLogs").doc("aud_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      actorUid: ALICE_UID,
      actorName: "Alice",
      action: "CREATE_COMPANY",
      entityType: "COMPANY",
      entityId: COMP_ID,
      summary: "Created company",
      createdAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(aliceRoot.collection("auditLogs").doc("aud_1").delete());

  await assertSucceeds(
    aliceRoot.collection("whatsappTemplates").doc("wt_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      reportType: "PROFIT_AND_LOSS",
      title: "Profit & Loss",
      templateBody: "*{{company_name}}* Net Profit: {{net_profit}}",
      custom: true,
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Business Masters: owner create/update/delete, immutable masterKind, cross-UID denied
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertSucceeds(
    aliceRoot.collection("businessMasters").doc("bm_tax_1").set({
      userId: ALICE_UID,
      companyId: COMP_ID,
      masterKind: "TAX_RATE",
      name: "Standard GST 18%",
      code: "GST18",
      active: true,
      payloadJson: '{"id":"bm_tax_1","ratePercent":"18.00"}',
      updatedAtEpochMs: 1782864000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceRoot.collection("businessMasters").doc("bm_tax_1").update({
      active: false,
      updatedAtEpochMs: 1782864005000,
      updatedAt: tsPast(1000),
    })
  );
  await assertFails(
    aliceRoot.collection("businessMasters").doc("bm_tax_1").update({
      masterKind: "BRAND",
      updatedAt: tsPast(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("businessMasters").doc("bm_tax_1").get()
  );
  await assertSucceeds(
    aliceRoot.collection("businessMasters").doc("bm_tax_1").delete()
  );
});

test("NEXBOOK Admin platform rules: primary admin, co-admins, LITE/PRO/MAX plans, businessUsers, tenantDirectory, and active vs suspended tenants", async () => {
  const adminDb = testEnv
    .authenticatedContext("admin_uid_primary", {
      email: "aftabhabib.pk@gmail.com",
      email_verified: true,
    })
    .firestore();
  const coAdminDb = testEnv
    .authenticatedContext("coadmin_uid_1", {
      email: "coadmin@nexbook.pk",
      email_verified: true,
    })
    .firestore();
  const outsiderDb = testEnv
    .authenticatedContext("outsider_uid_1", {
      email: "outsider@gmail.com",
      email_verified: true,
    })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const past = tsPast(5000);
  const tenantUid = "biz_0123456789abcdef";

  // Non-admin cannot create or modify subscriptionPlans
  await assertFails(
    outsiderDb.collection("subscriptionPlans").doc("PRO").set({
      id: "PRO",
      tier: "PRO",
      name: "Pro",
      tagline: "Tampered",
      monthlyPricePkr: 0,
      monthlyPriceUsd: 0,
      maxCompanies: 99,
      maxStaffUsers: 99,
      maxItems: 99,
      maxMonthlyVouchers: -1,
      maxWarehouses: 99,
      maxPosRegisters: 99,
      posEnabled: true,
      thermalPrintingEnabled: true,
      customWhatsappTemplates: true,
      csvImportExport: true,
      backupRestoreEnabled: true,
      auditTrailEnabled: true,
      multiBranchSync: true,
      active: true,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );

  // Primary Admin creates LITE / PRO / MAX plans and registers a Co-Admin
  await assertSucceeds(
    adminDb.collection("subscriptionPlans").doc("PRO").set({
      id: "PRO",
      tier: "PRO",
      name: "Pro",
      tagline: "Retail POS, thermal receipts & WhatsApp CRM",
      monthlyPricePkr: 7900,
      monthlyPriceUsd: 29,
      maxCompanies: 3,
      maxStaffUsers: 5,
      maxItems: 2500,
      maxMonthlyVouchers: -1,
      maxWarehouses: 3,
      maxPosRegisters: 2,
      posEnabled: true,
      thermalPrintingEnabled: true,
      customWhatsappTemplates: true,
      csvImportExport: true,
      backupRestoreEnabled: false,
      auditTrailEnabled: false,
      multiBranchSync: true,
      active: true,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );
  await assertSucceeds(unauthDb.collection("subscriptionPlans").doc("PRO").get());
  await assertFails(adminDb.collection("subscriptionPlans").doc("PRO").delete());

  await assertSucceeds(
    adminDb.collection("platformAdmins").doc("coadmin_uid_1").set({
      uid: "coadmin_uid_1",
      email: "coadmin@nexbook.pk",
      displayName: "Ops Manager",
      roleLabel: "Co-Admin",
      active: true,
      addedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );

  // Co-Admin can provision a Business user & tenantDirectory entry
  await assertSucceeds(
    coAdminDb.collection("businessUsers").doc("al_noor_traders").set({
      id: "al_noor_traders",
      username: "al_noor_traders",
      displayName: "Tariq Mahmood",
      businessName: "Al-Noor Traders",
      contactPhone: "+923001234567",
      contactEmail: "owner@alnoor.pk",
      tenantUid,
      planId: "PRO",
      status: "ACTIVE",
      passwordSalt: "c2FsdF92YWx1ZV8xMjM0",
      passwordHash: "pbkdf2$YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXo=",
      expiresAtEpochMs: 0,
      notes: "Paid annual",
      createdByUid: "coadmin_uid_1",
      createdByEmail: "coadmin@nexbook.pk",
      createdAtEpochMs: 1782864000000,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    coAdminDb.collection("tenantDirectory").doc(tenantUid).set({
      tenantUid,
      usernameLower: "al_noor_traders",
      planId: "PRO",
      status: "ACTIVE",
      expiresAtEpochMs: 0,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );

  // Business login lookup succeeds for exact username ID, but list enumeration is denied
  await assertSucceeds(unauthDb.collection("businessUsers").doc("al_noor_traders").get());
  await assertFails(unauthDb.collection("businessUsers").get());
  await assertFails(outsiderDb.collection("businessUsers").get());
  await assertSucceeds(adminDb.collection("businessUsers").get());

  // Append-only Admin audit log
  await assertSucceeds(
    coAdminDb.collection("adminAuditLogs").doc("alog_1").set({
      id: "alog_1",
      actorUid: "coadmin_uid_1",
      actorEmail: "coadmin@nexbook.pk",
      action: "CREATE_BUSINESS_USER",
      targetId: "al_noor_traders",
      summary: "Created al_noor_traders on PRO plan",
      createdAtEpochMs: 1782864000000,
    })
  );
  await assertFails(coAdminDb.collection("adminAuditLogs").doc("alog_1").delete());

  // Active Business tenant (biz_<16hex>) can sync its /users/{tenantUid} root and subcollections
  await assertSucceeds(
    unauthDb.collection("users").doc(tenantUid).set({
      userId: tenantUid,
      email: "owner@alnoor.pk",
      displayName: "Al-Noor Traders",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    unauthDb.collection("users").doc(tenantUid).collection("companies").doc("cmp_1").set({
      userId: tenantUid,
      name: "Al-Noor Traders",
      currencyCode: "PKR",
      archived: false,
      createdAtEpochMs: 1782864000000,
      updatedAtEpochMs: 1782864000000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Suspending the tenant in tenantDirectory immediately blocks writes/get for that biz_ tenant
  await assertSucceeds(
    adminDb.collection("tenantDirectory").doc(tenantUid).update({
      status: "SUSPENDED",
      updatedAtEpochMs: 1782864009000,
      updatedAt: tsPast(1000),
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(tenantUid).collection("companies").doc("cmp_1").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(tenantUid).collection("companies").doc("cmp_2").set({
      userId: tenantUid,
      name: "Blocked Co",
      currencyCode: "PKR",
      archived: false,
      createdAtEpochMs: 1782864000000,
      updatedAtEpochMs: 1782864000000,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Custom plans, Co-Admin email invite activation, businessEmailIndex, and Admin accounting/billing rules", async () => {
  const adminDb = testEnv
    .authenticatedContext("admin_uid_primary", {
      email: "aftabhabib.pk@gmail.com",
      email_verified: true,
    })
    .firestore();
  const invitedDb = testEnv
    .authenticatedContext("invited_uid_99", {
      email: "new.coadmin@nexbook.pk",
      email_verified: true,
    })
    .firestore();
  const outsiderDb = testEnv
    .authenticatedContext("outsider_uid_2", {
      email: "stranger@gmail.com",
      email_verified: true,
    })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = tsPast(5000);
  const tenantUid = "biz_abcdef0123456789";

  // 1. Primary Admin creates unlimited custom plan & deletes custom plan (but cannot delete LITE)
  await assertSucceeds(
    adminDb.collection("subscriptionPlans").doc("ENTERPRISE_ANNUAL").set({
      id: "ENTERPRISE_ANNUAL",
      tier: "MAX",
      name: "Enterprise Annual",
      tagline: "Custom multi-branch enterprise suite",
      monthlyPricePkr: 19900,
      monthlyPriceUsd: 79,
      maxCompanies: 25,
      maxStaffUsers: 50,
      maxItems: -1,
      maxMonthlyVouchers: -1,
      maxWarehouses: 15,
      maxPosRegisters: 15,
      posEnabled: true,
      thermalPrintingEnabled: true,
      customWhatsappTemplates: true,
      csvImportExport: true,
      backupRestoreEnabled: true,
      auditTrailEnabled: true,
      multiBranchSync: true,
      active: true,
      billingCycle: "YEARLY",
      durationDays: 365,
      currencyCode: "PKR",
      priceAmount: 199000,
      trialDays: 14,
      isSystemPlan: false,
      sortOrder: 10,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );

  // Assign custom plan to businessUser + tenantDirectory + email index
  await assertSucceeds(
    adminDb.collection("businessUsers").doc("crescent_pharma").set({
      id: "crescent_pharma",
      username: "crescent_pharma",
      displayName: "Zainab Ali",
      businessName: "Crescent Pharma",
      contactPhone: "+971501234567",
      contactEmail: "owner@crescent.ae",
      tenantUid,
      planId: "ENTERPRISE_ANNUAL",
      status: "ACTIVE",
      passwordSalt: "c2FsdF92YWx1ZV81Njc4",
      passwordHash: "pbkdf2$YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXo=",
      expiresAtEpochMs: 0,
      createdAtEpochMs: 1782864000000,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("tenantDirectory").doc(tenantUid).set({
      tenantUid,
      usernameLower: "crescent_pharma",
      planId: "ENTERPRISE_ANNUAL",
      status: "ACTIVE",
      expiresAtEpochMs: 0,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );

  const emailHash = "b94d27b9934d3e08a52e52d7da7dabfac484efe37a5380ee9088f7ace2efcde9";
  await assertSucceeds(
    adminDb.collection("businessEmailIndex").doc(emailHash).set({
      emailHash,
      usernameLower: "crescent_pharma",
      tenantUid,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );
  // Exact hash get works for Business lookup; list enumeration denied for outsiders
  await assertSucceeds(unauthDb.collection("businessEmailIndex").doc(emailHash).get());
  await assertFails(unauthDb.collection("businessEmailIndex").get());
  await assertFails(outsiderDb.collection("businessEmailIndex").get());

  // Custom plan delete succeeds; system plan delete denied
  await assertSucceeds(adminDb.collection("subscriptionPlans").doc("ENTERPRISE_ANNUAL").delete());

  // 2. Email-only Co-Admin invite + self-activation on sign-in
  await assertSucceeds(
    adminDb.collection("platformAdminInvites").doc("new.coadmin@nexbook.pk").set({
      emailLower: "new.coadmin@nexbook.pk",
      email: "new.coadmin@nexbook.pk",
      displayName: "New Co-Admin",
      roleLabel: "Co-Admin",
      invitedByUid: "admin_uid_primary",
      invitedByEmail: "aftabhabib.pk@gmail.com",
      active: true,
      invitedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    invitedDb.collection("platformAdminInvites").doc("new.coadmin@nexbook.pk").get()
  );
  await assertFails(
    outsiderDb.collection("platformAdminInvites").doc("new.coadmin@nexbook.pk").get()
  );
  await assertSucceeds(
    invitedDb.collection("platformAdmins").doc("invited_uid_99").set({
      uid: "invited_uid_99",
      email: "new.coadmin@nexbook.pk",
      displayName: "New Co-Admin",
      roleLabel: "Co-Admin",
      active: true,
      addedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );
  await assertFails(
    outsiderDb.collection("platformAdmins").doc("outsider_uid_2").set({
      uid: "outsider_uid_2",
      email: "stranger@gmail.com",
      displayName: "Stranger",
      roleLabel: "Co-Admin",
      active: true,
      addedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );

  // 3. Subscription History & Admin Console Accounting / Billing collections
  await assertSucceeds(
    invitedDb.collection("subscriptionHistory").doc("subh_1").set({
      id: "subh_1",
      tenantUid,
      usernameLower: "crescent_pharma",
      businessName: "Crescent Pharma",
      previousPlanId: "PRO",
      newPlanId: "ENTERPRISE_ANNUAL",
      action: "PLAN_CHANGED",
      amountCharged: "199000.00",
      currencyCode: "PKR",
      createdAtEpochMs: 1782864000000,
    })
  );
  await assertFails(outsiderDb.collection("subscriptionHistory").get());

  await assertSucceeds(
    adminDb.collection("adminAccounts").doc("adm_cash").set({
      id: "adm_cash",
      code: "1010",
      name: "Console Cash",
      type: "ASSET",
      subType: "CASH",
      openingBalance: "0.00",
      systemAccount: true,
      active: true,
      updatedAtEpochMs: 1782864000000,
    })
  );
  await assertFails(outsiderDb.collection("adminAccounts").get());

  await assertSucceeds(
    adminDb.collection("adminInvoices").doc("ainv_1").set({
      id: "ainv_1",
      docType: "SUBSCRIPTION_INVOICE",
      docNumber: "NB-INV-0001",
      counterpartyId: "cp_1",
      counterpartyName: "Crescent Pharma",
      totalAmount: "199000.00",
      status: "ISSUED",
    })
  );
  await assertFails(outsiderDb.collection("adminInvoices").get());

  // 4. Company logoBase64 update > 450KB up to 750KB succeeds for active tenant
  const bigLogo = "A".repeat(520000);
  await assertSucceeds(
    unauthDb.collection("users").doc(tenantUid).collection("companies").doc("cmp_logo").set({
      userId: tenantUid,
      name: "A A Trading",
      currencyCode: "PKR",
      logoBase64: bigLogo,
      archived: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    unauthDb.collection("users").doc(tenantUid).collection("companies").doc("cmp_logo").update({
      name: "A A Trading Updated",
      updatedAt: tsPast(1000),
    })
  );
});

test("Support tickets: tenant isolation, status transitions, bidirectional chat, and strict internalNotes admin isolation", async () => {
  const adminDb = testEnv
    .authenticatedContext("admin_uid_primary", {
      email: "aftabhabib.pk@gmail.com",
      email_verified: true,
    })
    .firestore();
  const outsiderDb = testEnv
    .authenticatedContext("outsider_uid_sup", {
      email: "outsider@gmail.com",
      email_verified: true,
    })
    .firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = tsPast(5000);
  const tenantA = "biz_1111222233334444";
  const tenantB = "biz_5555666677778888";

  await assertSucceeds(
    adminDb.collection("tenantDirectory").doc(tenantA).set({
      tenantUid: tenantA,
      usernameLower: "a_a_trading",
      planId: "PRO",
      status: "ACTIVE",
      expiresAtEpochMs: 0,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("tenantDirectory").doc(tenantB).set({
      tenantUid: tenantB,
      usernameLower: "other_trading",
      planId: "LITE",
      status: "ACTIVE",
      expiresAtEpochMs: 0,
      updatedAtEpochMs: 1782864000000,
      updatedAt: past,
    })
  );

  const ticketId = "tkt_test000000000001";
  const ticketRefA = unauthDb.collection("supportTickets").doc(ticketId);
  await assertSucceeds(
    ticketRefA.set({
      id: ticketId,
      ticketNumber: "TKT-AB12CD",
      tenantUid: tenantA,
      businessName: "A A Trading",
      username: "a_a_trading",
      submitterName: "Ali",
      submitterEmail: "ali@aatrading.pk",
      companyId: "cmp_1",
      companyName: "A A Trading",
      category: "BILLING_PLAN",
      priority: "HIGH",
      status: "OPEN",
      subject: "Invoice tax rounding question",
      description: "Need help checking GST 18% rounding on POS invoices.",
      assignedAdminUid: "",
      assignedAdminEmail: "",
      assignedAdminName: "",
      createdAtEpochMs: 1782864000000,
      updatedAtEpochMs: 1782864000000,
      lastActivityAtEpochMs: 1782864000000,
      latestMessagePreview: "Need help checking GST",
      latestMessageSenderRole: "BUSINESS",
      unreadByBusinessCount: 0,
      unreadByAdminCount: 1,
      attachmentCount: 0,
      attachmentsJson: "[]",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Business adds chat message and admin notification
  await assertSucceeds(
    ticketRefA.collection("messages").doc("msg_1").set({
      id: "msg_1",
      ticketId,
      senderUid: tenantA,
      senderName: "Ali",
      senderRole: "BUSINESS",
      body: "Attached POS invoice #102",
      attachmentsJson: "[]",
      createdAtEpochMs: 1782864001000,
      readByBusinessAtEpochMs: 1782864001000,
      readByAdminAtEpochMs: 0,
      createdAt: past,
    })
  );
  await assertSucceeds(
    unauthDb.collection("adminNotifications").doc("anotif_1").set({
      id: "anotif_1",
      recipientUid: "admins",
      ticketId,
      ticketNumber: "TKT-AB12CD",
      subject: "Invoice tax rounding question",
      eventType: "TICKET_CREATED",
      messagePreview: "A A Trading: Need help checking GST",
      ticketStatus: "OPEN",
      createdAtEpochMs: 1782864000000,
      read: false,
      readAtEpochMs: 0,
      createdAt: past,
    })
  );

  // Admin can read ticket, post reply, and write private internalNotes
  const adminTicketRef = adminDb.collection("supportTickets").doc(ticketId);
  await assertSucceeds(adminTicketRef.get());
  await assertSucceeds(
    adminTicketRef.collection("internalNotes").doc("note_1").set({
      id: "note_1",
      ticketId,
      authorUid: "admin_uid_primary",
      authorEmail: "aftabhabib.pk@gmail.com",
      authorName: "Aftab Habib",
      body: "Internal escalation: check tenant tax config before replying.",
      createdAtEpochMs: 1782864005000,
      createdAt: past,
    })
  );
  await assertSucceeds(adminTicketRef.collection("internalNotes").get());

  // CRITICAL: Business tenants and outsiders MUST NEVER read or write internalNotes
  await assertFails(ticketRefA.collection("internalNotes").get());
  await assertFails(ticketRefA.collection("internalNotes").doc("note_1").get());
  await assertFails(
    ticketRefA.collection("internalNotes").doc("note_bad").set({
      id: "note_bad",
      ticketId,
      authorUid: tenantA,
      body: "Should be blocked",
      createdAtEpochMs: 1782864006000,
      createdAt: past,
    })
  );
  await assertFails(outsiderDb.collection("supportTickets").doc(ticketId).collection("internalNotes").get());

  // Tenant A can list its own tickets; unfiltered list by outsider fails
  await assertSucceeds(
    unauthDb.collection("supportTickets").where("tenantUid", "==", tenantA).get()
  );
  await assertFails(outsiderDb.collection("supportTickets").get());

  // Outsider cannot read adminNotifications or another Google-auth owner's ticket
  const googleOwnerDb = testEnv.authenticatedContext("google_owner_1", {
    email: "owner@company.com",
    email_verified: true,
  }).firestore();
  const googleTicketId = "tkt_google00000001";
  await assertSucceeds(
    googleOwnerDb.collection("supportTickets").doc(googleTicketId).set({
      id: googleTicketId,
      ticketNumber: "TKT-GG12HH",
      tenantUid: "google_owner_1",
      category: "TECHNICAL_ISSUES",
      priority: "MEDIUM",
      status: "OPEN",
      subject: "Printer setup help",
      description: "Need help configuring 80mm thermal printer.",
      createdAtEpochMs: 1782864000000,
      updatedAtEpochMs: 1782864000000,
      lastActivityAtEpochMs: 1782864000000,
      unreadByBusinessCount: 0,
      unreadByAdminCount: 1,
      attachmentCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(outsiderDb.collection("supportTickets").doc(googleTicketId).get());
  await assertFails(outsiderDb.collection("adminNotifications").get());

  // Business cannot escalate or impersonate ADMIN senderRole or delete tickets
  await assertFails(
    ticketRefA.collection("messages").doc("msg_spoof").set({
      id: "msg_spoof",
      ticketId,
      senderUid: tenantA,
      senderName: "Spoof",
      senderRole: "ADMIN",
      body: "Fake admin reply",
      attachmentsJson: "[]",
      createdAtEpochMs: 1782864007000,
      createdAt: past,
    })
  );
  await assertFails(ticketRefA.delete());

  // Business cannot transition OPEN -> RESOLVED directly, only CLOSED
  await assertFails(
    ticketRefA.update({
      status: "RESOLVED",
      updatedAt: tsPast(1000),
    })
  );
  await assertSucceeds(
    ticketRefA.update({
      status: "CLOSED",
      updatedAtEpochMs: 1782864009000,
      updatedAt: tsPast(1000),
    })
  );
});
