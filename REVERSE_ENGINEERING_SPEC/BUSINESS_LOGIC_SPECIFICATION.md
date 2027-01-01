# 8. BUSINESS_LOGIC_SPECIFICATION.md — Accounting, Inventory & Validation Rules

All rules and formulas extracted from `Money.kt`, `AccountingEngine.kt`, `ReportCalculator.kt`, `SkuGenerator.kt`, `AdminAccountingEngine.kt`, and `PasswordSecurity.kt`.

## 8.1 Monetary & Quantity Arithmetic (`Money.kt`)
- **Scale & Rounding:**
  - Money: `MONEY_SCALE = 2`, `RoundingMode.HALF_UP`. Example: `10.005` -> `10.01`.
  - Quantities: `QUANTITY_SCALE = 3`, `RoundingMode.HALF_UP`.
- **Supported Currencies (10):** `PKR` (`Rs.`), `USD` (`$`), `AED`, `SAR`, `GBP` (`£`), `EUR` (`€`), `CAD` (`C$`), `AUD` (`A$`), `JPY` (`¥`, formatted `#,##0`), `INR` (`₹`).
- **Parsing:** Strips commas/whitespace; invalid or blank strings safely default to `0.00` / `0.000`.

## 8.2 Double-Entry Accounting Engine (`AccountingEngine.kt`)

### Default Seeded Chart of Accounts (10 System Accounts)
| Code | Account Name | `AccountType` | `AccountSubType` |
|---|---|---|---|
| `1010` | Cash in Hand | `ASSET` | `CASH` |
| `1020` | Main Bank Account | `ASSET` | `BANK` |
| `1100` | Accounts Receivable | `ASSET` | `RECEIVABLE` |
| `1200` | Inventory Stock | `ASSET` | `INVENTORY` |
| `2010` | Accounts Payable | `LIABILITY` | `PAYABLE` |
| `2100` | Sales Tax / GST Payable | `LIABILITY` | `TAX` |
| `3010` | Owner's Capital | `EQUITY` | `GENERAL` |
| `4010` | Sales Revenue | `INCOME` | `SALES` |
| `5010` | Cost of Goods Sold | `EXPENSE` | `PURCHASE` |
| `5100` | Operating Expenses | `EXPENSE` | `GENERAL` |

### Voucher Posting Formulas (`buildPosting`)
- Only vouchers with `voucherType.postsToLedger == true` and `status == POSTED` generate journal entries & stock movements (`QUOTATION` does not post).
- `netBeforeTax = max(0, scale(total - tax))`.
- Zero-amount legs (`debit == 0 && credit == 0`) are omitted.
- **`SALES_INVOICE` (total > 0):**
  - If POS `paymentSplits` provided: Debit each split's account (`CASH` -> cashAcc, `BANK`/`CARD` -> bankAcc, `CREDIT` -> AR); if `total - settled > 0`, Debit remaining balance to AR (`1100`). Else Debit `voucher.accountId` (fallback AR `1100`).
  - Credit `Sales Revenue (4010)` = `netBeforeTax`; if `tax > 0`, Credit `Sales Tax Payable (2100)` = `tax`.
  - For each `GOODS` line: `lineCogs = scale(qty * item.costPrice)`, emit `StockMovement(OUT, -qty)`, sum `totalCogs`; if `totalCogs > 0`, Debit `COGS (5010)` / Credit `Inventory (1200)`.
- **`SALES_RETURN` (total > 0):** Exact inverse of `SALES_INVOICE` (Debit Sales `4010` + Tax `2100`, Credit refund split/AR `1100`, emit `StockMovement(IN, +qty)`, Debit Inventory `1200` / Credit COGS `5010`).
- **`PURCHASE_INVOICE` (total > 0):** Separates `GOODS` (`itemNetTotal` -> Inventory `1200`, `StockMovement(IN, +qty)`, `unitCost = lineNet / qty`) vs non-goods (`expenseNetTotal` -> Operating Expenses `5100`), Credit AP `2010` / selected payment account.
- **Reversals (`buildReversal`):** Flips every debit and credit leg and marks original `JournalEntry.reversed = true` (immutable audit trail; `journalEntries` and `journalLines` are never deleted).

## 8.3 Deterministic SKU Generation (`SkuGenerator.kt`)
- Format: `<CAT>-<BRAND>-<NAME>-<SEQ3>` (all uppercase, non-alphanumeric stripped, tokens truncated to 3 chars).
- `CAT` defaults to `"GEN"` for goods or `"SRV"` for services. `BRAND` omitted if blank. `NAME` defaults to `"ITM"` or `"JOB"`.
- Sequence increments `001`..`9999` skipping existing SKUs (case-insensitive); fallback appends 5-digit timestamp suffix.
- Example: `category="Electronics", brand="Sony", name="Wireless Headphones"` -> **`ELE-SON-WIR-001`**.

## 8.4 Security & Password Rules (`PasswordSecurity.kt` & `BusinessPasswordVerifier`)
- **Tenant UID:** `"biz_" + 8 random bytes hex` -> regex `^biz_[a-f0-9]{16}$`.
- **Username:** normalized lowercase `^[a-z0-9_\-]{3,40}$`.
- **Password:** minimum `6` chars; hashed with `PBKDF2WithHmacSHA256` (`10,000` iterations, `256`-bit key, `16`-byte random salt, stored as `pbkdf2$<base64>`); fallback `sha256$<base64>` if JCA provider unavailable. Verified with constant-time `MessageDigest.isEqual`.
- **Temporary Password Generator:** `10` chars from unambiguous alphabet (`ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789@#$`) via `SecureRandom`.

## 8.5 `:admin` SaaS Accounting Engine (`AdminAccountingEngine.kt`)
- Provides `computeInvoiceLine`, `isEntryBalanced`, `computeAccountNetBalance`, `computeGeneralLedger`, `computeTrialBalance`, `computeProfitAndLoss`, `computeBalanceSheet`, `computeCashFlow`, and `computeBusinessRevenueReport`.
- All journal entries enforce balanced debits == credits before persisting.

## 8.6 Subscription Plan Enforcement & Limits
- Quotas use `-1` for **unlimited**, `>= 0` for strict caps (`maxCompanies`, `maxStaffUsers`, `maxItems`, `maxMonthlyVouchers`, `maxWarehouses`, `maxPosRegisters`, `maxBranches`).
- Boolean feature toggles gate POS, thermal printing, custom WhatsApp templates, CSV import/export, backup/restore, audit trail, multi-branch sync, CRM, procurement, manufacturing, HR/payroll, projects, advanced finance, BI analytics, and automation.
- Business sessions are denied access when `status == SUSPENDED` or `expiresAtEpochMs > 0 && now > expiresAtEpochMs`.
