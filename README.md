# Svitlo

An Android app with home screen widgets that show the electricity outage schedule for your address, so you don't need to open a browser. The data comes from [energy.uz.gov.ua](https://energy.uz.gov.ua/outages), so only addresses listed there work. The app's interface is in Ukrainian.

You can download a ready APK or build it yourself. Both are the **debug** version; a release version needs a signing key, which is not set up.

## Download the APK

1. On the phone, open the [latest release](https://github.com/dftyy/svitlo/releases/latest) and download `svitlo-<version>.apk`.
2. Open the file and follow [By copying the file](#by-copying-the-file) from step 2.

Then continue with [Choose your address](#3-choose-your-address). The rest of this guide is for building the app yourself.

## What you need

- A phone with **Android 7.0** or newer
- A computer with [Android Studio](https://developer.android.com/studio), or the Android command line tools and a JDK (17 or newer)
- A USB cable that transfers data (not needed if you copy the file instead)
- An internet connection: the first build downloads Gradle, a JDK 25 for the build, and the libraries

## 1. Build the app

Get the project folder onto your computer, for example with `git clone`.

### Option A: Android Studio

1. Choose **File > Open** and select the project folder.
2. Wait for the Gradle sync to finish. If Android Studio offers to install a missing SDK platform (Android 37), accept.
3. Choose **Build > Generate App Bundles or APKs > Generate APKs**. The menu name differs slightly between Android Studio versions.

### Option B: command line

1. Tell the build where the Android SDK is: set `ANDROID_HOME`, or create `local.properties` in the project folder with one line, `sdk.dir=/path/to/Android/sdk`. Do not commit this file.
2. In the project folder, run:

   ```sh
   ./gradlew assembleDebug      # on Windows: gradlew.bat assembleDebug
   ```

Either way, the app file is `app/build/outputs/apk/debug/svitlo-1.0.apk`. The number in the name is the app version.

## 2. Install it on the phone

Choose one of the two ways.

### Over USB

Menu names and layouts differ between phone makers. The pictures come from an Android 17 emulator.

1. On the phone, open **Settings > About phone** and tap **Build number** seven times, until it says you are a developer. On some phones it is under **Software information**.

   <img src="docs/images/build-number.png" width="360" alt="The Build number row at the bottom of About phone">

2. Open **Settings > System > Developer options** and turn on **USB debugging**.

   <img src="docs/images/usb-debugging.png" width="360" alt="The USB debugging switch in Developer options">

3. Connect the phone to the computer and, on the phone, allow USB debugging for this computer.
4. Install the app in one of these ways:
   - In Android Studio, select your phone in the device list and press **Run**.
   - On the command line, in the project folder (`adb` is in the SDK's `platform-tools` folder):

     ```sh
     adb devices                                                  # your phone should be listed as "device"
     adb install -r app/build/outputs/apk/debug/svitlo-1.0.apk
     ```

You can turn **USB debugging** off afterwards.

### By copying the file

1. Copy `svitlo-1.0.apk` to the phone (cable, cloud drive or a message to yourself).
2. Open it on the phone.
3. When asked, allow the app you opened it from to **install unknown apps**, then tap **Install**. Google Play Protect may warn about an unknown developer.

## 3. Choose your address

Open **Svitlo**. Fill in the fields in order: region (**Область**), locality (**Населений пункт**), street (**Вулиця**) and house (**Будинок**). Then tap **Зберегти адресу**.

<img src="docs/images/address.png" width="270" alt="The new address form, filled in">

The main screen shows whether the power is on, today's and tomorrow's outages, and when the data was fetched. Tap the address card to add, switch or delete addresses.

<img src="docs/images/main.png" width="270" alt="The main screen">

## 4. Add a widget

1. On the main screen, tap **Додати віджет**.
2. Tap the large (4×2) or small (2×2) widget, then confirm in the system dialog.

<img src="docs/images/panel.png" width="270" alt="The panel with both widgets">

If there is no **Додати віджет** button (Android 7, or a home screen app that does not support it), long press an empty place on the home screen, choose **Widgets** and find **Svitlo**.

<img src="docs/images/home.png" width="270" alt="Both widgets on the home screen">

## 5. Turn on notifications

On the main screen, tap **Сповіщення** and turn them on. You can choose how many minutes before an outage to be warned, a notification when power returns, and quiet hours. If the screen shows a yellow warning, tap **Відкрити налаштування** and allow what it asks for.

## 6. Choose a theme

On the main screen, tap the gear and choose **Світла**, **Темна** or **Як у системі**. The widgets stay light.

## Updating the app

Get the new code, build again and install over the old app. Your saved addresses stay.

## Troubleshooting

| Problem | What to do |
| --- | --- |
| `adb devices` shows nothing | Try another cable or USB port, and check that USB debugging is on. On Windows you may need the phone maker's USB driver. |
| `adb devices` shows `unauthorized` | Unlock the phone and allow USB debugging in the dialog. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` or «App not installed» | The installed app was built on another computer than the new file. Uninstall it, then install again. This removes the saved addresses. |
| The build cannot find the SDK | See step 1 of option B. |
| The widget updates late | Android delays background work to save battery. In the phone's settings for Svitlo, set battery use to **Unrestricted**, if your phone has that option. |
| «Не вдалося завантажити» or old data | Check the internet connection. The site may also be unavailable. |
