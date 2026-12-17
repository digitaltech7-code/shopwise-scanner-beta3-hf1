# Implementation status – Consolidated Beta 4

## Mobile workflows included in this source
- Staff login/logout through SHOPWISE Scanner API.
- Inventory lookup by barcode or item code.
- Price Management with reason and API-side permission enforcement.
- Stock Count capture and submission.
- Receiving Voucher creation against an eligible Store Order using the existing Inventory receiving model.
- Multi-item scan queues and submission feedback.

## Audit/history placement
There is intentionally no audit-trail screen in the Android application. Scanner activity and submitted scan details are exposed in the ERP Scanner Web Lookup/dashboard.

## Important behavior
- Stock Count submission records counted quantities as pending stock-take data. It does not directly update on-hand inventory balances.
- Receiving uses the existing Inventory `add_goods_receipt()` model workflow.
- Price update changes selling price only.
- API permission checks remain authoritative; hiding a control in the app is not treated as security.

## Validation still required
- Android cloud compilation and APK installation on Zebra TC21.
- Live API login with an ordinary staff account and an administrator account.
- DataWedge barcode delivery on TC21 with DataWedge 11.3.28.
- Price update permission allow/deny cases.
- Stock count submission and Inventory-side review/approval.
- Receiving voucher creation, source Store Order relationship, accepted quantity and approval flow.
- Confirmation that scanner activity appears in ERP Web Lookup/dashboard.
