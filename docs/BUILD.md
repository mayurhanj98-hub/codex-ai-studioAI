# APK build — jo commands actually chale

Ye notes us machine se hain jahan APK build hua (Linux, 2 vCPU, 2 GB RAM, proxy network).
Normal laptop par Android Studio seedha kaam karega — ye sirf headless/CI ke liye hai.

## Toolchain

| Cheez | Version |
|---|---|
| JDK | Temurin 17.0.21 |
| Gradle | 8.7 |
| Android SDK platform | android-35 |
| Build tools | 35.0.0 (`buildToolsVersion` pinned) |
| AGP | 8.5.2 |
| Kotlin | 2.0.20 |

## Commands

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
echo "sdk.dir=$ANDROID_HOME" > android/local.properties

cd android
gradle :app:assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

## Teen cheezein jo build todti hain

1. **`ulimit -v`** — agar virtual memory 1.5 GB par capped ho to Kotlin
   compiler `OutOfMemoryError: Map failed` deta hai. `ulimit -v unlimited` karo.
2. **Build tools version** — AGP 8.5.2 default 34.0.0 maangta hai. Humne
   `buildToolsVersion = "35.0.0"` pin kiya hai.
3. **`material-icons-extended`** — bahut bada artifact hai, kam RAM par compile
   fail karta hai. Humne hata diya; icons core set se aa rahe hain
   (`CodeXRoot.kt` me `Icons.Filled.*`).

## Proxy network par

Java apna truststore use karta hai, system CA bundle nahi. Mitm proxy ke peeche
ho to JDK ke `cacerts` ki copy me proxy CA import karo aur Gradle ko do:

```
systemProp.javax.net.ssl.trustStore=/path/to/jssecacerts
systemProp.javax.net.ssl.trustStorePassword=changeit
systemProp.https.proxyHost=...
```

## Release build

Debug APK `CN=Android Debug` se signed hai — sirf testing ke liye. Play Store ke liye:

```bash
keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 4096 \
        -validity 10000 -alias codex
```

phir `signingConfigs` + `assembleRelease`. Keystore kabhi repo me commit na karo.
