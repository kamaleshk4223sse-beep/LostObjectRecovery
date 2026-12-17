# LostObjectRecovery AI Project — Tech Stack, Workflow & Architecture Report

> **Note:** This project is a runnable starter/prototype. It provides an Android Java client and a Node.js/Express REST API with an in-memory store and a baseline text-similarity matcher. Features such as trained YOLO/LiteRT models, Firebase, GPS, push notifications, image uploads, and persistent database storage are not yet implemented.

---

## 1. Tech Stack

### Mobile Client (Android)
* **Language:** Java (JDK 17)
* **Build System:** Gradle (`com.android.application` v8.6.1)
* **SDK Targets:** `compileSdk 35`, `minSdk 23`, `targetSdk 28`
* **UI Framework:** Native Android `Activity` and `android.widget.*` views (`LinearLayout`, `Spinner`, `EditText`, `Button`, `TextView`) constructed programmatically in [`MainActivity.java`](app/src/main/java/com/example/lostobjectrecovery/MainActivity.java)
* **Networking & Concurrency:** `java.net.HttpURLConnection`, `org.json` (`JSONObject`, `JSONArray`), and `java.util.concurrent.ExecutorService` (single-thread executor)

### Backend API
* **Runtime:** Node.js
* **Web Framework:** Express (`^4.21.2`)
* **Middleware:** `cors` (`^2.8.5`), `express.json` (1 MB payload limit)
* **Utilities:** Node.js built-in `crypto` (`crypto.randomUUID()`)
* **Storage:** In-memory JavaScript array (`reports = []`) in [`Backend/server.js`](Backend/server.js) — data resets when the server restarts

---

## 2. Project Workflow

```
[Android App Startup]
        │
        ▼  GET /health
[Backend Server] ──► Updates status ("Backend connected." / "Backend not connected.")
        │
        ▼  User fills form (Type: Lost/Found, Title, Description, Location) & taps Submit
        │
        ▼  POST /api/reports
[Create Report] ──► Validates fields, assigns UUID & timestamp, stores in memory
        │
        ▼  GET /api/reports/:id/matches
[Match Engine]  ──► Filters opposite type (lost vs. found), computes similarity score
        │
        ▼  Returns top 10 matches (score >= 10%)
[Android UI]    ──► Displays matched items, locations, and similarity percentages
```

---

## 3. How It Works

### A. Android Client ([`MainActivity.java`](app/src/main/java/com/example/lostobjectrecovery/MainActivity.java))
1. **Initialization & Health Check:**
   - Builds the form UI programmatically with a report type `Spinner` (`Lost item` / `Found item`), `EditText` fields for item name, description, and location, a submit `Button`, and `TextView`s for status and matches.
   - On startup, runs a background task via `ExecutorService` calling `GET /health` against `BASE_URL` (`http://10.0.2.2:3000` for the Android emulator).
2. **Submitting a Report:**
   - Validates that `title`, `description`, and `location` are non-empty.
   - Sends a `POST /api/reports` request with JSON payload `{ type, title, description, location }`.
3. **Fetching Matches:**
   - Extracts the returned `id` from the created report and immediately calls `GET /api/reports/{id}/matches`.
   - Parses the `matches` JSON array and renders each match's `title`, `location`, and `score` (`%`) on the UI thread.

### B. Backend API ([`Backend/server.js`](Backend/server.js))
The Express server listens on `0.0.0.0:3000` (or `process.env.PORT`) and exposes four endpoints:
- `GET /` — Basic status message.
- `GET /health` — Returns `{ status: 'ok', service: 'LostObjectRecovery API' }`.
- `POST /api/reports` — Validates `type` (`'lost'` or `'found'`), `title`, `description`, and `location`; creates a report with `crypto.randomUUID()` and `createdAt` ISO timestamp; appends it to `reports`.
- `GET /api/reports` — Returns all stored reports.
- `GET /api/reports/:id/matches` — Finds the source report by `id`, filters for reports of the **opposite** `type` (`lost` ↔ `found`), scores each candidate, keeps those with `score >= 10`, sorts descending, and returns the top 10.

### C. Similarity Matching Algorithm (`similarity(a, b)`)
1. **Tokenization:** Combines `title + ' ' + description`, lowercases it, strips non-alphanumeric characters, splits on whitespace, and keeps words longer than 2 characters in a `Set`.
2. **Text Overlap (up to 85 points):** Computes Dice-like word overlap:
   $$\text{textScore} = \text{round}\left(\frac{2 \times \text{commonWords}}{|X| + |Y|} \times 85\right)$$
3. **Location Bonus (15 points):** Adds `15` if `a.location.toLowerCase() === b.location.toLowerCase()`.
4. **Final Score:** Capped at `100`.
