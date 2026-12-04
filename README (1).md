# DeKUT First-Year Registration App

An Android app that lets a newly admitted student register from their phone, even with no internet.
Built for **CCS 3211 – Mobile Systems Programming (CAT 1)**.

---

## 1. What the app does

The student goes through 4 screens:

| Screen | What the student does |
|---|---|
| 1. Details | Enters name, ID number, registration number, gender, course, department |
| 2. Library | Requests a book (ISBN, author, title, borrow and return dates) |
| 3. Hostel | Picks hostel location, room type, sharable or not |
| 4. Payment | Pays fees through an M-Pesa prompt on their phone |

A student's registration only becomes **CONFIRMED** after the payment goes through.
There is also a **Summary** screen that shows and prints the details of one student or all students.

**Works offline:** screens 1 to 3 can be filled in with no internet. The data is kept on the phone and sent to Firebase by itself when the internet comes back. (Payment needs internet.)

---

## 2. The big picture: who talks to whom

```
  Android app  ─────────────►  Firebase Realtime Database  (stores all the data)
      │                                   ▲
      │ "please start a payment"          │ writes the payment result
      ▼                                   │
  M-Pesa server (Node.js)  ──────►  Safaricom Daraja  ──►  prompt on the student's phone
      ▲                                   │
      └───────────  result comes back  ───┘
```

In plain words:
1. The app saves the student's details straight to **Firebase**.
2. For payment, the app asks our small **M-Pesa server** to start it. (The Daraja secret keys live on the server, never in the app.)
3. The server asks **Safaricom (Daraja)** to send the prompt to the student's phone.
4. The student enters their PIN. Safaricom tells our server whether it worked.
5. The server writes the result into Firebase. The app sees it there and confirms the registration.

---

## 3. What is in this repo

```
app/                  The Android app (Java)
  src/main/java/com/dekut/register/
    App.java              Turns on Firebase's offline storage
    BaseActivity.java     Shared helpers (online/offline banner, date picker, checks)
    MainActivity.java     Screen 1 - student details
    LibraryActivity.java  Screen 2 - library request
    HostelActivity.java   Screen 3 - hostel
    PaymentActivity.java  Screen 4 - M-Pesa payment
    SummaryActivity.java  View and print summaries
    Config.java           The address of the M-Pesa server  <-- you edit this
  src/main/res/layout/    The screen designs (XML)
  src/main/res/values/    Text, dropdown lists (courses, departments, hostels), theme

mpesa-server/         The M-Pesa server (Node.js)
  server.js               Starts payments and receives Safaricom's result
  .env.example            Template for the secret settings (copy to .env)

functions/            An older Firebase Functions version of the server. NOT used.
database.rules.json   Firebase security rules (open for demo only)
```

---

## 4. Data stored in Firebase

```
students/{idNo}              name, regNo, gender, course, department, status, receipt
books/{idNo}/{id}            isbn, author, title, dateBorrowed, dateReturn
hostels/{idNo}               location, roomType, sharable
payments/{idNo}              status (PENDING / SUCCESS / FAILED), receipt, amount
checkouts/{requestId}        links a Safaricom request to a student (server only)
```

`status` in `students` starts as `PENDING_PAYMENT` and becomes `CONFIRMED` after a successful payment.

---

## 5. Files that are NOT in the repo (on purpose)

Ask the project owner or create them yourself:

| File | Why it is left out | How to get it |
|---|---|---|
| `app/google-services.json` | Links the app to our Firebase project | Firebase console > Project settings > Your apps > download. Put it in `app/` |
| `mpesa-server/.env` | Holds secret Daraja keys | Copy `.env.example` to `.env` and fill it in (see below) |
| `node_modules/`, `build/` | Created automatically | `npm install` / Gradle sync |

**Never commit these files or paste your keys in chats.**

---

## 6. Setting up on your computer

You need: **Git**, **Node.js (LTS)**, **Android Studio**, **cloudflared**.

1. **Clone** the repo (the owner must add you as a collaborator first, because it is private).
   Keep it outside OneDrive on Windows (for example `C:\dev`), because OneDrive locks build files.
2. Put `google-services.json` in `app/`.
3. Open the project folder in **Android Studio** and wait for Gradle to sync (the first time is slow).
4. Set up the server:
   ```
   cd mpesa-server
   npm install
   cp .env.example .env      (Windows: copy .env.example .env)
   ```
   Open `.env` and fill in the values:
   - `MPESA_CONSUMER_KEY` and `MPESA_CONSUMER_SECRET`: from developer.safaricom.co.ke > My Apps > your sandbox app
   - `MPESA_SHORTCODE`: `174379` (sandbox)
   - `MPESA_PASSKEY`: Daraja > Test Credentials
   - `FIREBASE_DB_URL`: the `firebase_url` inside `google-services.json`
   - `MPESA_ENV`: `sandbox`

---

## 7. Running a test session

Safaricom has to reach your computer, so we use a free tunnel. **Its address changes every time**, so repeat these steps each session:

1. **Terminal 1:** `cloudflared tunnel --url http://localhost:3000`
   Copy the address it prints (ends in `.trycloudflare.com`). Leave this window open.
2. In `mpesa-server/.env` set `PUBLIC_URL=` to that address (no slash at the end).
3. In `Config.java` set `STK_PUSH_URL` to that address plus `/stkPush`.
4. **Terminal 2:** in `mpesa-server` run `npm start`. You should see `M-Pesa server listening`.
5. Open the address on your phone's browser. It should say *DeKUT M-Pesa server is running*.
6. Press **Run** in Android Studio (the address is built into the app, so rebuild after changing it).
7. Register a test student and try the payment with the Daraja test number `0708374149`, amount `1`.

Do not commit your tunnel address. Undo it before pulling with
`git restore app/src/main/java/com/dekut/register/Config.java`.

---

## 8. Test the offline feature

1. With internet: register a student. The record appears in the Firebase console.
2. Turn on airplane mode: register another student. The banner turns red and the record does **not** appear in the console.
3. Turn airplane mode off: the banner turns green and the record appears by itself.

---

## 9. Good to know

- **Sandbox only.** The M-Pesa part uses Safaricom's test environment, so no real money moves and results can vary.
  A real prompt on any phone needs a real paybill or till and Safaricom's "Go Live" approval.
- **The database rules are open** (anyone can read and write). That is fine for a class demo but not for real money or real student data.
- **Common problems**

| Problem | Usual cause |
|---|---|
| "Could not reach the payment server" | The tunnel address in `Config.java` is old or wrong, or the app was not rebuilt |
| `Daraja token error` | `.env` is missing or wrong, or the server was not restarted after editing it |
| `EADDRINUSE` on port 3000 | An old server is still running. Stop it (`pkill node` / `taskkill /F /IM node.exe`) |
| App crashes on start | `firebase_url` in `google-services.json` is wrong or the file is corrupted |

---

## 10. Working together

- Pull before you start: `git pull`
- Make small changes and commit often: `git add .` then `git commit -m "what you changed"` then `git push`
- Tell the group before changing the data structure in Firebase, because the app, the server and the summary screen all depend on it.
