# RCS Verification & Deactivation Guide

## Why "Direct VPS Mode" Shows an Error
When **Direct VPS Mode** runs from the cloud server, Google's verification portal (`messages.google.com/disable-chat`) checks the server's IP address and blocks datacenter/VPS IPs with:
> *"Check the phone number and try again"*

This is a restriction on Google's side against cloud/datacenter IPs, not a bug in the panel or the phone number.

---

## Option 1: Open Google Portal (Recommended — Ready Now, No Extra Cost)

This uses your own browser and internet connection (residential/mobile IP), so Google accepts the request normally while the panel still captures the OTP automatically.

### Steps
1. Open an **ONLINE** device in the panel (with SMS permission active).
2. Click the **RCS** button.
3. Select the **SIM Profile** (`SIM 1` / `SIM 2`) and confirm the **Phone Number** (with country code, e.g. `+91xxxxxxxxxx`).
4. Click **Open Google Portal**:
   - The phone number is copied to your clipboard automatically.
   - The panel enters **LISTENING** mode for the incoming OTP.
   - Google's verification page opens in a popup window.
5. In the Google popup:
   - Select your country (`+91` India), paste the number (`Ctrl+V`), complete any CAPTCHA if asked, and click **Send code**.
6. Wait a few seconds — when the SMS arrives on the phone, the **OTP** appears automatically in the panel (and is also forwarded to Telegram).
7. Click **Copy Code**, paste it into the Google popup, click **Deactivate**, and then click **Save & Close** in the panel.

---

## Option 2: Enabling "Direct VPS Mode" (Optional)

If you want the server itself to run **Direct VPS Mode**, the server's browser traffic must be routed through a **clean Indian Residential or ISP Proxy** (free or datacenter proxies are also blocked by Google).

### Estimated Cost
- **Pay-as-you-go Residential Proxy:** ~**$3 – $10 per GB** (~₹250 – ₹850 / GB). Each verification uses only a few MB, so 1 GB covers hundreds of runs.
- **Dedicated Static Indian ISP Proxy:** ~**$5 – $15 per month** (~₹400 – ₹1,250 / month).

### Note
- Even with a residential proxy, if Google occasionally displays an interactive CAPTCHA, it will appear in the panel preview for manual completion before the OTP step proceeds.
- Once a proxy (`host:port` + username/password) is provided, it can be plugged directly into the server worker.
