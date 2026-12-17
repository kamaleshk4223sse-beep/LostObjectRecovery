LOST OBJECT RECOVERY - ANDROID + BACKEND STARTER

This is a runnable starter, not a finished production system. It has an Android Java
report form and a Node.js API with a simple text-similarity baseline matcher.
It does NOT yet include trained YOLO, LiteRT, Firebase, GPS, push notifications,
image uploads, or permanent database storage. Those are later development phases.

OPEN IN VS CODE
1. Extract this ZIP completely.
2. VS Code > File > Open Folder > choose LostObjectRecovery_AI_Project.
3. Install VS Code extensions: Extension Pack for Java and Gradle for Java.

BACKEND
1. Install Node.js LTS from https://nodejs.org/
2. Open a VS Code terminal in Backend.
3. Run: npm install
4. Run: npm start
5. Keep the terminal running. API: http://localhost:3000

ANDROID
You can edit Android files in VS Code, but Android SDK/emulator tools are still needed.
Install Android Studio once to install Android SDK and create an emulator.
Use JDK 17 (not JDK 25).
At the project root, with Gradle installed and an emulator/device running:
    gradle installDebug
Alternatively open this project folder in Android Studio and press Run.

The app targets the Android emulator backend at http://10.0.2.2:3000.
For a real phone, replace BASE_URL in MainActivity.java with your PC's LAN IP,
for example http://192.168.1.5:3000. Both devices must use the same Wi-Fi.

Reports are kept in memory and disappear when the backend restarts. Contact fields
are stored by the demo API; do not enter real personal contact details in this demo.
