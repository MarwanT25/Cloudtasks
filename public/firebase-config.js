/**
 * Firebase Web App configuration for project "cocoproject-58e99"
 * (the same Firebase project configured in app/google-services.json).
 *
 * When deployed on Firebase Hosting, loadFirebaseConfig() automatically reads
 * /__/firebase/init.json (served by Firebase Hosting for the linked Web App)
 * and falls back to these defaults when running locally.
 *
 * You can also paste your registered Web App's appId below from:
 * Firebase Console -> Project Settings -> Your apps -> Web app.
 */
export const DEFAULT_FIREBASE_CONFIG = {
  apiKey: "AIzaSyBjUhPd7Yoo7Umq9zffZGtSayI0Pxpw3e0",
  authDomain: "cocoproject-58e99.firebaseapp.com",
  databaseURL: "https://cocoproject-58e99-default-rtdb.europe-west1.firebasedatabase.app",
  projectId: "cocoproject-58e99",
  storageBucket: "cocoproject-58e99.firebasestorage.app",
  messagingSenderId: "307392392434",
  appId: ""
};

export async function loadFirebaseConfig() {
  try {
    const response = await fetch("/__/firebase/init.json", { cache: "no-store" });
    if (response.ok) {
      const hostingConfig = await response.json();
      return {
        ...DEFAULT_FIREBASE_CONFIG,
        ...hostingConfig,
        databaseURL: hostingConfig.databaseURL || DEFAULT_FIREBASE_CONFIG.databaseURL
      };
    }
  } catch {
    // Expected outside Firebase Hosting; use DEFAULT_FIREBASE_CONFIG.
  }

  const config = { ...DEFAULT_FIREBASE_CONFIG };
  if (!config.appId) {
    delete config.appId;
  }
  return config;
}
