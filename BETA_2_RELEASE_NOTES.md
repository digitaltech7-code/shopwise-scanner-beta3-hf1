# Beta 2 — implementation increment

- Added a separate Perfex module for scanner API authentication and token lifecycle.
- Added staff email/password verification using Perfex's existing password hasher.
- Rejects inactive staff and does not bypass staff 2FA.
- Adds revocable 12-hour bearer tokens (stored hashed) and basic login throttling.
- Adds staff session introspection and logout.
- Adds permission-checked item master lookup by exact barcode or item code.
- Android client now targets the module API routes and requests server-side sign-out.
- No inventory, stock, price, or receiving mutations are enabled.
- Not yet compiled as APK or deployed/tested on a Perfex staging instance.
