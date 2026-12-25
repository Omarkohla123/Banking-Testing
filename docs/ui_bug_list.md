# Browser findings and verification

Original screenshots were captured against 4c8398a. Revised images come from the passing Selenium suite. The report lists inputs and outcomes for 15 login, 20 dashboard and 11 admin cases.

- **UI-01 · Critical · Login**. [Enter ACC-9999](ui/before/login-input.png) with abcd and client. It [opened ACC-1001](ui/before/login-output.png). The new [credential error](ui/after/login.png) keeps the user on login. LG14 also rejects incorrect passwords, role mismatches and direct admin access.
- **UI-02 · High · Admin**. [The old controls](ui/before/admin.png) let a suspended account use Verify, and starting from admin omitted the pending account. [The revised controls](ui/after/admin.png) separate Appeal and Verify, include Reject and remove the inconsistent operational reset. A10 checks every state and event and persists the rejection log. D15 checks cross-tab lockout.
- **UI-03 · High · Statement**. Transfer 100 from ACC-1001 to ACC-2001. The recipient showed 600 but [its entry showed 900](ui/before/receiver.png). The [corrected statement](ui/after/statement.png) shows 600 and the sender even after a denied high-value request. D16 checks all three denial paths.
- **UI-04 · Medium · Storage**. A damaged record could silently return demo defaults. D20 injects truncated JSON and a snapshot without accounts. Each now produces a visible error and preserves the stored value. D19 checks separate identities in two tabs.
