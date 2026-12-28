# ღრუბლოვანი ანგარიშის გამართვა

სანამ ეს არ გაკეთდება, აპი მუშაობს მხოლოდ ლოკალურად და ანგარიშში შესვლა გამორთულია.

1. [Firebase Console](https://console.firebase.google.com) → **Add project** (ან თქვენი არსებული პროექტი).
2. **Authentication** → **Sign-in method** → ჩართეთ **Email/Password**.
3. **Realtime Database** → **Create Database** → locked mode.
4. **Realtime Database** → **Rules** → ჩასვით `database.rules.json`-ის შიგთავსი → **Publish**.
5. **Project settings** → **General** → დააკოპირეთ **Web API Key**.
6. PowerShell-ში, რეპოზიტორის საქაღალდიდან (თითოეული მოგთხოვთ მნიშვნელობის ჩასმას):

```powershell
gh secret set FIREBASE_WEB_API_KEY
```

```powershell
gh secret set FIREBASE_DB_URL
```

`FIREBASE_DB_URL` არის ბაზის მისამართი Realtime Database გვერდის თავიდან (`https://...`).

7. ახალი APK-ის ასაწყობად:

```powershell
gh workflow run android.yml
```

## ძველი მონაცემები

თუ ადრე გამოიყენეთ ბაზა `my-pwa-hub-default-rtdb` და ის თქვენია, წაშალეთ მასში `accounts_v2` (იქ პაროლები ღია ტექსტით ეწერა) და `users`, შემდეგ კი შეცვალეთ წესები. ძველი ანგარიშები არ გადმოდის: თავიდან უნდა დარეგისტრირდეთ.
