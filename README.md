# CoCo — Cloud Tasks (Task 4 & 5)

Android app (Kotlin / Jetpack Compose) + Firebase Hosting web dashboard connected to the shared Firebase project **`cocoproject-58e99`**.

- **Firebase Project ID:** `cocoproject-58e99`
- **Realtime Database URL:** `https://cocoproject-58e99-default-rtdb.europe-west1.firebasedatabase.app`
- **Storage Bucket:** `cocoproject-58e99.firebasestorage.app`

---

## Current Status

### Part (b) — Firebase Hosting Webpage (Done)
Located in `public/` and configured via `firebase.json` and `.firebaserc`:
- `public/index.html` & `public/styles.css` — Responsive UI displaying `/links` dynamically in a table with live status indicator, search filter, and optional Firebase Auth sign-in.
- `public/firebase-config.js` — Connects to `cocoproject-58e99` (auto-loads `/__/firebase/init.json` on Firebase Hosting and falls back locally).
- `public/app.js` — Subscribes to Realtime Database node `links` with `onValue()` and deletes individual records with `remove()` when clicking **Delete**.
  - Works with either **plain URL strings** (`links/<id>: "https://..."`) or **objects** (e.g. `{ fileName, downloadUrl, mimeType, uploadedAt }` / `{ name, url }`).

### Part (a) — Android Any-File Upload to Storage + `"links"` Node (Remaining)
- Firebase Storage SDK (`firebase-storage-ktx`) and Realtime Database SDK (`firebase-database-ktx`) are already integrated in `app/build.gradle` and `FirebaseConfig.kt`.
- **To finish Part (a):**
  1. Add a general file picker (`"*/*"` via `ActivityResultContracts.GetContent()` or `OpenDocument`) so users can upload **any file type** (not only `"image/*"`).
  2. Upload the selected file to Firebase Storage and retrieve `downloadUrl`.
  3. Store the download link in Realtime Database under the **`links`** node (`FirebaseConfig.getDatabase().getReference("links").push().setValue(...)`).
  4. Note: `FirebaseConfig.USE_STORAGE_EMULATOR` is currently `true` (pointing to local Storage Emulator `10.0.2.2:9199`); set it to `false` when uploading to cloud Firebase Storage so the hosted webpage can open the download links.

---

## Deploying Part (b) to Firebase Hosting

Run from the project root:

```bash
npx firebase-tools login
npx firebase-tools apps:create WEB "CoCo Web" --project cocoproject-58e99
npx firebase-tools deploy --only hosting
```

*(Skip `apps:create` if a Web App is already registered under `cocoproject-58e99` in Firebase Console.)*

### Realtime Database Rules for `/links`
If unauthenticated writes are blocked in Firebase Console → Realtime Database → Rules, either:
- Click **Sign In** on the webpage using any CoCo Firebase Auth account, **or**
- Allow read/write on the `links` node in RTDB Rules:
  ```json
  "links": {
    ".read": true,
    ".write": true
  }
  ```
