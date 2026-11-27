# Cash / Bank (payment leg of vouchers)

Cash/Bank is not a separate module in the automation. It is the counter-leg of GV, AP and AR vouchers, captured in the Payment Information popup (`PaymentInformationPopup` template, subclasses `ApPaymentInformationPopup`, `ArPaymentInformationPopup`, `GvPaymentInformationPopup`, `GvReceiptPaymentInformationPopup`, `ChequeRegisterPaymentInformationPopup`).

## Rules
- API: `cashBankGL` is mandatory (server refuses `'cashBankGL' cannot be null`). `sourceType` B or C; `paymentMode` `"H"` cash, `"C"` bank per the schema draft.
- Cash: no post-dated entries.
- Bank: future date allowed in the same accounting year.
- Payment variants: Cheque, NEFT/RTGS, None; Cash additionally for GV (`CashBankType`, `PaymentSelectionType`, `PaymentMethod`).
- NEFT/RTGS: instrument date must not exceed entry date ("Instrument date cannot be greater than entry date"). Cheque may be post-dated.
- Labels on the popup are enum-driven: `PaymentInfoLabel` (`PAYMENT_MODE`, `INSTRUMENT_NO`, `INSTRUMENT_DATE`, `REFERENCE`). The "Drawn On"/"Cheque" label varies by domain via `VoucherDomain#getPaymentDrawnOnLabel()`.

## Cheque books
`ChequeBookApiClient` (duplicate check and create), `ApiChequeResolver`, `ChequeBookService`, `ChequeBookValidator`. A voucher-held leaf counts as in use. Config keys `backfill.chequebook.*`. Claims use `DataClaims` namespace `CHQ`. Cheque number strategy: `ChequeNumberStrategy`; country rotation `cheque.country=ROTATE`.

## Payment per row (GV)
GV multi-row payment: payment per grid row with Bank header and config-weighted cheque/neft/none. Compiled, not run live (2026-10-03). Header-sum and cheque-book glcode fixes need live confirmation: Needs Review.

## Tests
`PaymentReferenceTest` (under `Finance/Operations/Vouchers`), GV payment edits (`FIN-GV-EDIT-PAYMENT`, `PaymentInfoDateScenario`), AP `FIN-AP-EDIT-PAYMENT-INFO`, `NEG_CASH_POST_DATED`.

## Known pitfalls
- Payment-Info popup OK-button locator collided with another OK button; scope it to the popup.
- Cash scenarios are kept out of GV MANDATORY because of the post-dating rule.
- A staging DB trigger bug on `payment_method` broke later GV edit runs (2026-10-12).

## Source of Truth
`PaymentInformationPopup` and subclasses, `PaymentInfoLabel`, `ChequeBookApiClient`, `CashBankType`, `GeneralVoucherCombinations`.

## Status
Partially Verified (multi-row payment: Needs Review)

See also: [EDIT_RULES.md](EDIT_RULES.md) - these Cash/Bank date rules are implemented once, in the central layered edit-rule catalogue.

## Last Reviewed
2026-11-19

## Known Gaps
`paymentMode` codes come from a schema draft; confirm against live traffic.
