# Inventory / Procurement Overview (thin)

Automation here is much smaller than Finance and older in style. Finance is the reference for new work.

## UI tests
- `com.tests.Inventory.Product_Definition`: `CreateGroup` (division, section, department), `CreateItem`, `CreateCategory`, `CreateGroupTest`.
- `com.tests.Procurement.Operations`: `Receipts`, `ReceiptsDataTest`.
- `VerifyDcReceiptInWmsAfterApiCreation` (DC receipt verification after API creation).

## Pages and enums
`ItemAdd` with tab components (`ItemAddGeneral`, `ItemAddPricing`, `ItemAddInventoryTracking`), `CategoryListPage`, `ItemListPage`, `GroupPage`, `GoodsReceiveChallanAdd`, `SelectItemPage`, `ScanItemPage`. Menu enums: `Inventory/MainMenuType`, `Product_DefintionMenuType`, `Procurement/Operations/OperationsMenuType`. Label enums `ItemInformationDetailsFormLabel`, `BatchDetailsFormLabel` (with `XpathUtils.LabelEnum`).

## Data
`Inventory/Item.xlsx` (sheets General, Category&Description, Others, Pricing, Inventory Tracking, POS Behaviour, Store Wise Multiple Price), `Inventory/ItemGroup.xlsx` (CreateGroup, EditSequence, EditProperties), `Procurement/GRC.xlsx`, `Procurement/Receipts.xlsx`. Suppliers `MergedInvItemDataSupplier`, `MergedInvGroupDataSupplier`, `MergedReceiptDataSupplier`. `NavigationUtils.navigateToInventorySideMenu` / `navigateToProcurementSideMenu`.

## API (backfill only)
Item, GRC, DC, Transfer Out, Service Invoice Adhoc flows mirror k6 (`ItemApiClient`, `GrcApiClient`, `DcApiClient`, `TransferOutApiClient`, `ServiceInvoiceAdhocApiClient`) and are exercised by `com.tests.API.*ApiTest` and used by backfill strategies. Status notes: stage-ideal worked through DC; Transfer Out paused pending GST logic (k6 side).

## POS / WMS
No POS tests. "POS Behaviour" appears only as an Excel sheet and a `UsersList` API key usage. WMS mobile is a placeholder (`MobileTest`, `mobile.*`).

## Source of Truth
Test classes above, `src/test/resources/env/<env>/data/Inventory|Procurement`.

## Status
Partially Verified

## Last Reviewed
2026-11-19

## Known Gaps
Business rules for items, GRC and receipts were not extracted.
