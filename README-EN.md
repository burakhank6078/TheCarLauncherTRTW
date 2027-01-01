# TheCarLauncher TR (MibDroid)

[Türkçe](README.md) · **English**

**A launcher with the VW MIB 2 look, in Turkish, for the VW Golf 7 (MQB) and TW-platform head units.**

This repository is a fork of [LazarC11/TheCarLauncher](https://github.com/LazarC11/TheCarLauncher), developed with its
owner's permission. The original is a home screen that looks like a factory infotainment system; this fork adapts it to an
**Android head unit on the TW (TopWay) platform** and to the **Golf 7 Canbus data**, and maintains the **Turkish translation**.
On the unit the app is called **MibDroid**, as in the original project, whose README is in
[README-upstream.md](README-upstream.md).

It is a personal, non-commercial hobby project with no connection to any car or head unit maker
([Artwork and licences](#artwork-and-licences)).

## Contents
- [Version changes](#version-changes)
- [Tested hardware](#tested-hardware)
- [What this fork adds](#what-this-fork-adds)
- [Status](#status)
- [Failed attempts, to be tried again](#failed-attempts-to-be-tried-again)
- [Installation](#installation)
- [First settings](#first-settings)
- [Safety: sending commands to the car](#safety-sending-commands-to-the-car)
- [If something goes wrong](#if-something-goes-wrong)
- [Building](#building)
- [Merging upstream and translating](#merging-upstream-and-translating)
- [Screenshots](#screenshots)
- [Artwork and licences](#artwork-and-licences)

## Version changes

The fork has its own version numbers from v2 on. Full history (in Turkish): [CHANGELOG-TR.md](CHANGELOG-TR.md).

| Version | Date | State |
| --- | --- | --- |
| v2.13 | 1 January 2027 | Instrument display check: active source and song text support; to be tried in the car |
| [v2.12 (build 84)](../../releases/tag/build-84) | 1 January 2027 | **On `main`**: Brightness by the headlights adjustable: on/off, waiting times, gradual change; to be tried in the car |
| [v2.11 (build 81)](../../releases/tag/build-81) | 26 December 2026 | "Don't forget your phone" with the trip summary when the ignition goes off; to be tried in the car |
| [v2.10 (build 78)](../../releases/tag/build-78) | 26 December 2026 | Battery and timing belt records; full test on the emulator |
| [v2.9 (build 76)](../../releases/tag/build-76) | 26 December 2026 | Ambient strip back to build 60; ELM327 OBD-II and DPF laid aside |
| [v2.8 (build 75)](../../releases/tag/build-75) | 26 December 2026 | Ambient strip: flash on a new colour, following the headlights; taken back in v2.9 |
| [v2.7 (build 74)](../../releases/tag/build-74) | 26 December 2026 | Song time of Bluetooth music, cover lookup; the result is still to be seen in the car |
| [v2.6 (build 73)](../../releases/tag/build-73) | 25 December 2026 | Engine page, fault codes and DPF query test (with the OBD-II adapter); no result in the car, switched off in v2.9 |
| [v2.5 (build 72)](../../releases/tag/build-72) | 25 December 2026 | The unit's own sound processor (off by default); works in the car |
| [v2.4 (build 71)](../../releases/tag/build-71) | 25 December 2026 | The stability from before v2: music keys and radio kept apart; works in the car |
| [v2.3 (build 70)](../../releases/tag/build-70) | 25 December 2026 | The unit's own backlight, Bluetooth channel; to be tried in the car |
| [v2.2 (build 69)](../../releases/tag/build-69) | 25 December 2026 | Fixes for what the car test found; to be tried in the car |
| [v2.1 (build 68)](../../releases/tag/build-68) | 23 December 2026 | Tried in the car; its faults are addressed in v2.2 |
| [v2 (build 67)](../../releases/tag/build-67) | 23 December 2026 | Tried in the car; its faults are addressed in v2.2 |
| 4.5.0 and earlier | October – November 2026 | Old base |

**v2.13**
- **Instrument display check** page (read only).

**v2.12**
- **Brightness by the headlights** can be switched off; waiting times and a gradual change can be set (Setup → Screen).

**v2.11**
- **"Don't forget your phone"** when the ignition goes off, in one pop-up with the trip summary.

**v2.10**
- **Battery replacement date** and **timing belt change (km)** on the Service page.

**v2.9**
- The ambient strip works as **before v2 (build 60)** again.
- The ELM327 OBD-II adapter, engine pages and DPF test are **switched off**.

**v2.8 (both taken back in v2.9)**
- The ambient strip no longer **flashes** on a new colour; without OBD data it follows the **headlights** through the unit's night mode.
- OBD fault codes and DPF test: better connection check; the adapter's replies are shown when it fails.

**v2.7**
- The **song time** of Bluetooth music is counted by the launcher when the unit reports it badly; the **cover** lookup tries again once there is internet, and covers USB songs too.

**v2.6 (switched off in v2.9)**
- **Engine page** and **reading the fault codes** (Vehicle screen, with the OBD-II adapter on); fuel type setting; a **DPF query test** for diesels. Read only.

**v2.5**
- **The unit's sound processor** (Setup → Media, off by default): bass / mid / treble, presets, balance, fader and loudness on the unit's own chip, for every source.

**v2.4**
- Previous / next no longer start a **station search** unless the radio was switched on in the launcher; less is done to the unit at start-up.

**v2.3**
- **Screen brightness** through the unit's own day and night values; without an answer from the unit the picture is darkened.
- The unit's Bluetooth channel is left to the factory Bluetooth app when that is there; phones are paired in it again.

**v2.2**
- Fixed (to be tried in the car): Bluetooth and USB music going silent, the brightness of the strip's zones, screen brightness.
- **Separate screen brightness** for the headlights on and off; choose which **strip zones** follow the headlights.
- Setup is one plain list; no album name in Media. **Start-stop and the concert hall effect were removed.**

**v2.1 (experimental; removed in v2.2)**
- **Start-stop page**: shows the state the car reports and switches it from the screen.
- **Turn off at every engine start** (off by default): asks the car first and sends a single "off" only if start-stop is on.

**v2**
- The app is now based on version **4.21.2** of the original project, with this fork's car features moved on top of it.
- With commands allowed, **radio and Bluetooth** work from the launcher without opening the factory apps; phones are paired here.
- **Internet radio**, music videos, repeat and shuffle, skins, a boot screen and start-up connections.
- Adjustable **service intervals** with reminders, unlimited MENU favourites, a setup assistant, 26 languages.
- Fixed: playing music stopped when Bluetooth was chosen, a long Vehicle status list ran behind the buttons, and Turkish texts
  said "km/s" for km/h.
- Software update looks at this repository; device reports are not sent to anyone.

## Tested hardware

| | |
| --- | --- |
| Car | VW Golf 7 (MQB) |
| Head unit | Allwinner A133 (`ceres-b6`), Android 10, TW platform (`com.tw.*`) |
| Canbus | Hiworld Golf 7 box (factory app: `com.tw.car`) |
| Ambient strip | Raise LAMP&FRGN (Bluetooth LE) |

Other head units with the same TW software should work too, but have not been tried.

## What this fork adds

**Car and Canbus**
- **Vehicle status**: doors, trunk, driver belt, battery voltage and lights, live; with **Service**, **Live data** and **Ambient** keys.
- **Dashboard** (Vehicle → Live data): speed, rpm, battery voltage, distance of this trip, driving score, average resting voltage.
- **Trip pages (Canbus)**: *Since start*, *Since refuelling*, *Long-term*, with the car's own distance, time, average speed,
  consumption and range.
- **Trip history**: the last trips with totals, consumption, cost and driving score; recorded by GPS also in the background; CSV export.
- **Battery history**: the resting voltage measured after the ignition comes on, with its state and trend.
- **Trip summary** when the ignition goes off, with a **driving score** (hard braking and hard acceleration).
- **Warnings** in the MIB pop-up style: open door or trunk and unfastened driver belt while driving, weak battery, charging fault.
- **Standby clock**: a big clock on a black screen a few seconds after the ignition goes off.
- **Screen brightness**: one value for the headlights on, one for off; through the unit's own backlight if it allows that, else by darkening the picture.
- **Car's own settings** (Setup, near the bottom of the list): the **Lights**, **Opening and closing** and **Mirrors and wipers**
  pages of the factory app, read and (with commands allowed, after a question) changed from the launcher.
- **Service** page: odometer, oil and service intervals, registration date, **battery replacement date** and **timing belt odometer**.
- **Tyre pressure** page with a reset (asks first).
- **Automatic night map** that follows the headlights.

**Media, radio, light**
- **Radio**: controls the factory tuner: frequency, RDS name, presets, band, station list, manual tuning and station logos. With
  commands allowed the launcher starts the radio itself; otherwise the sound comes from the factory radio app.
- **Bluetooth music**: song details, next / previous / play-pause, and a cover found on the internet (can be switched off).
- **Ambient strip**: a Raise LAMP&FRGN strip controlled over Bluetooth LE in **two zones**, optionally following the ignition and lights.

**General**
- **Turkish interface** with the MIB 2 look unchanged, voice guidance included.
- **Settings backup** to one file on a USB stick, and restore.
- **Diagnostic recorder** and **screenshots** from inside the app.

Protocol notes (in Turkish): [docs/](docs/).

## Status

"Works" means it was seen working in the car.

| Feature | State |
| --- | --- |
| Turkish interface, MIB 2 look | Works |
| Media (USB / Bluetooth), music keys | Works (seen in the car after v2.4) |
| Song time and cover of Bluetooth music | Fixed in v2.7, the result is still to be seen in the car |
| Trip pages, trip history, tyre pressure | Works |
| Radio (factory tuner) | Works; the factory radio's logo database is not read yet |
| Screen brightness by the headlights | **New** (v2.2), to be tried in the car |
| Radio without the factory app | Works (seen in the car after v2.4) |
| Ambient strip (BLE) | As in build 60 (v2.9), to be tried again in the car; the phone's Bluetooth has to be off |
| Battery and timing belt records | **New** (v2.10), to be tried in the car |
| Phone reminder when the ignition goes off | **New** (v2.11), to be tried in the car |
| Door / belt warning | Works |
| Trip summary, battery warnings, standby clock, dashboard | **New**, to be tried in the car |
| Car's own settings: reading (Lights) | Works |
| Car's own settings: changing; Opening and closing, Mirrors and wipers | **New**, to be tried in the car |
| Units, Parking, Multifunction display, Driver assistance pages | **Planned**: needs the factory `com.tw.car` APK |
| Driving mode / ESC settings | **Planned**: needs a recording from the car |
| Navigation (OpenStreetMap) | From upstream, online and offline maps |
| Call screen (contacts, call log) | **Planned** |
| DPF, OBD-II fault codes, coolant / oil / outside temperature | Off: [Failed attempts](#failed-attempts-to-be-tried-again) |

## Failed attempts, to be tried again

What gave no result in the car and was switched off, taken back or removed. The code is in the git history; the OBD-II code is also still in the
app, switched off (`Elm327Link.AVAILABLE`).

| Subject | What happened | Now | Needed to try again |
| --- | --- | --- | --- |
| **DPF values** (soot, ash, regeneration) | The request numbers of another VAG diesel (Golf 7 GTD) were tried; no reading on the 1.6 TDI CLHB (v2.6 – v2.8) | Off (v2.9) | The adapter's raw replies; what a phone app that shows these values gets with the same adapter; the right numbers for the CLHB |
| **OBD-II fault codes** (ELM327) | "The car did not answer". Rpm and coolant temperature were read through the same adapter, so the link was up | Off (v2.9) | The "Adapter's reply" lines or a diagnostic record from the car |
| **Engine page; coolant, oil, outside temperature** (ELM327) | Coolant arrived, oil and outside temperature did not | Off (v2.9) | When OBD-II is taken up again: what the car lists as standard values |
| **Ambient strip: separate brightness of the two zones** | v2.2 sent both brightness commands together, which flashed when the colour changed | As in build 60 (v2.9). Known fault: Zone 2 may not be adjustable by hand while the levels differ | Seeing in the car how the strip reacts to each command alone |
| **Ambient strip: which zone follows the headlights** | With Zone 2 chosen the strip did not follow; the v2.8 fix was taken back before it was tried in the car | Removed (v2.9). In build 60 the headlight automation changed Zone 2 only | A record showing whether the headlight flag reaches the launcher |
| **Switching start-stop off from the launcher** | Tried in v2.1, not wanted after the car test | Removed (v2.2) | Not planned for now |
| **Concert hall effect** | Not wanted | Removed (v2.2) | Not planned; the unit's sound processor is there instead |

Not in the launcher's hands: the unit **losing its clock** after standing for long, and the long **"android" screen** at power-up. Both happen before the
launcher starts. Worth checking: the permanent 12 V (B+) supply, Android's time zone, the unit's sleep setting.

## Installation

1. Download **TheCarLauncher_tw.apk** of the version you want from [Releases](../../releases) (those marked *Pre-release* are
   test versions). Releases are built automatically (`build-N`).
2. Open it on the unit from a USB stick and allow *installing unknown apps* if asked. It installs over the old version and keeps
   the settings. Going back to an older version means uninstalling, which deletes the settings: use **Setup → Settings backup** first.
3. Press Home and choose **MibDroid** → *Always*.

The *Software update* page only offers versions from the `main` branch; test versions are installed by hand. Android 5.0 or newer.

## First settings

| Setting | Where | What for |
| --- | --- | --- |
| Language | Setup → Language | Interface language |
| Take trip data from OBD | Setup → Vehicle | Reads the car's data for trips, status, warnings and ignition events |
| Allow sending commands to the unit | Setup → Vehicle | Tyre reset, Bluetooth / radio control and the car's own settings |
| Car notices, Clock screen when the ignition is off | Setup → Vehicle | Trip summary, battery warnings and standby clock (both on by default) |
| Notification access | Media → Source | Bluetooth song details |
| Bluetooth (nearby devices) / Location | Asked at the first start | Finding the ambient strip |
| Ambient strip (Bluetooth LE) | Setup | Switch the phone's Bluetooth off and search for the strip |

## Safety: sending commands to the car

By default the launcher sends **nothing** to the car or the unit; it only listens. Everything that sends something is behind the
**"Allow sending commands to the unit"** switch and uses the same messages as the factory apps. Before the first change to a car
setting in each run the launcher asks. Only values from the factory app's own lists are sent; settings whose values are not
confirmed stay read only.

Set the launcher up while parked, and do not operate it while driving.

## If something goes wrong

*Setup → Diagnostic recording*:

- **Diagnostic recording** keeps system details, errors, Canbus frames and Bluetooth events, without positions. *Export the record
  to USB* gives you the file.
- **Screenshot in 10 seconds** saves a picture of the launcher to the USB stick or the Downloads folder. The street name is hidden
  by default; maps and videos are not in the picture.

## Building

```
./gradlew assembleTwRelease
```

Needs JDK 17 and the Android SDK (API 34). On every push GitHub Actions runs the unit tests, builds the APK and publishes it as a
release. The emulator test with a pretend TW unit (`tools/emulator-test`) only runs on request.

**Signing key:** CI signs with the key in the GitHub secrets (`SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`,
`SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`), or with the one in `keystore/` when there are none. A version signed with another key
does not install over the old one: make a settings backup and uninstall first.

## Merging upstream and translating

The Turkish texts are only in `Tr.java`, keyed by the English text; upstream's `s("Serbian", "English")` calls are left alone so
merges stay clean. After each upstream version:

```
powershell -ExecutionPolicy Bypass -File tools/check-translations.ps1
```

lists what is missing; the news goes into `CHANGELOG-TR.md`. Details: [CLAUDE.md](CLAUDE.md).

## Screenshots

v2 on a 1024×600 emulator, in Turkish. The values are test data, not from a car; the Android keys at the bottom belong to the emulator.

| | |
| --- | --- |
| ![MENU](docs/screenshots/tr/menu.png) | ![Vehicle status](docs/screenshots/tr/arac-durumu.png) |
| ![Dashboard](docs/screenshots/tr/gosterge-paneli.png) | ![Trip summary](docs/screenshots/tr/yolculuk-ozeti.png) |
| ![Standby clock](docs/screenshots/tr/bekleme-saati.png) | ![Car's own settings: Lights](docs/screenshots/tr/arac-ayarlari.png) |

The original project's screenshots in English are in [README-upstream.md](README-upstream.md).

## Artwork and licences

Icons, textures and car pictures were provided by the project owner for this personal, non-commercial launcher and belong to
their owners. All trademarks belong to their owners. The typeface is Source Sans 3 (SIL OFL). For the map and data sources and the
other licences see [README-upstream.md](README-upstream.md#artwork-and-licences), `NOTICE` and the `licenses/` folder.
