# MockGps

An Android app that sets your phone's GPS location to any point on a map. Find a place, press
**Start mocking**, and apps on the phone see you there until you stop.

This is a fork of [lilstiffy/MockGps](https://github.com/lilstiffy/MockGps). It adds a free
OpenStreetMap map, business search with photos, mocking that keeps running in the background, and
a Quick Settings tile.

<p>
  <img src="docs/screenshots/map-dark.jpg" width="24%" alt="Dark map at the National Monument, with the place's photo in the footer">
  <img src="docs/screenshots/search-results.jpg" width="24%" alt="Search results for museum as cards with photo, rating, distance and category">
  <img src="docs/screenshots/mocking.jpg" width="24%" alt="Mocking in progress, with the red Stop mocking button">
  <img src="docs/screenshots/map-light.jpg" width="24%" alt="The same place on the light map">
</p>
<p>
  <img src="docs/screenshots/notification.png" width="48%" alt="The mocking notification, with the place and coordinates">
  <img src="docs/screenshots/quick-settings-tile.png" width="24%" alt="The Mock GPS Quick Settings tile, switched on">
</p>

## Features

### Map
- OpenStreetMap data from OpenFreeMap, drawn with MapLibre. No API key and no billing.
- Dark and light styles that follow the phone's theme, with the app's own place icons.
- A blue dot shows where you really are, even while mocking.
- Opens at your real location (unless you're mocking), and a button jumps back to it.
- Tap anywhere on the map to move the marker there.

### Search
- Finds businesses and places the way Google Maps does (shops, clinics, cafés), not only street
  addresses.
- Looks near the marker first, so a street name finds the one in your area before others.
- When several places match, they show as cards with a photo, rating and review count, the
  distance from the marker, and the kind of place.
- The place you pick keeps its name and photo in the footer, next to the coordinates.
- Plain addresses fall back to Android's built-in geocoder.

### Mocking
- One button starts and stops it.
- Keeps running in the background, with a notification that names the place and has a Stop
  button.
- Holds a wake lock and asks once to be left out of battery optimisation, so the location keeps
  updating with the screen off.
- If Android stops the app, mocking starts again by itself within about a minute (longer
  while the phone is asleep). It also comes back after the phone restarts or the app updates.
- If your location stops being faked (MockGps is no longer the mock location app, or another
  app is faking a different place), the notification and the map say so, with a **Fix** button
  where you can fix it, and mocking carries on by itself once it's sorted.
- If developer options or the mock location app aren't set up yet, a dialog says what to turn on
  and opens that setting.

### Quick Settings tile
- The **Mock GPS** tile starts mocking at the last point and stops it, without opening the app.

### Favourites
- Star a point to save it. The list button shows your saved points; tap one to go back there.

## Getting started

You need a phone with Android 9 or newer.

1. Download `MockGps-<version>.apk` from [Releases](https://github.com/radiaku/MockGps/releases)
   and open it on your phone (allow installing from your browser or files app if asked), or
   build it yourself (see [Building](#building)). It installs as its own app
   (`com.radiaku.mockgps`), next to the original MockGps if you have that.
2. Turn on developer options: **Settings → About phone**, tap **Build number** seven times.
3. Choose the app: **Settings → Developer options → Select mock location app → MockGps**.
4. Open MockGps and allow location and notifications. The first time you start mocking, allow
   it to run in the background.
5. Optional: edit your Quick Settings and drag the **Mock GPS** tile in.

## Building

You need JDK 17 and the Android SDK; Android Studio comes with both.

```bash
git clone https://github.com/radiaku/MockGps.git
cd MockGps
./gradlew build          # compiles, runs lint and the unit tests (what CI runs)
./gradlew installDebug   # installs on a phone connected with USB debugging
```

The debug build installs as **MockGps Debug** (`com.radiaku.mockgps.debug`), so it can sit next
to a release build. No API keys or extra config files are needed.

## Releasing

Releases are built and signed by GitHub Actions (`.github/workflows/release.yml`):

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts` and write the release notes
   in `docs/releases/v<version>.md`.
2. Commit, push `master`, then push a tag: `git tag v1.2.0 && git push origin v1.2.0`.

Pushing `master` starts no workflow; only the tag does, so a release is a single run. That run
builds, runs lint and the unit tests, signs the APK with the release key from the repository
secrets `RELEASE_KEYSTORE_BASE64` and `RELEASE_KEYSTORE_PASSWORD`, checks the signing
certificate and that the version matches the tag, and publishes the release with the APK
attached.

To sign on your own machine, put a `keystore.properties` file (never committed) in the project
root with `storeFile`, `passwordFile` (a file holding only the password) and `keyAlias`;
`./gradlew assembleRelease` then gives a signed `app-release.apk`. Without it, release builds
are unsigned.

## Good to know

- Business search sends the same request the Google Maps website does, the way
  [Vela Maps](https://github.com/PimpinPumpkin/Vela) does. Google doesn't publish this request,
  so it can stop working whenever Google changes it, and using it goes against Google's terms.
  If it fails, search falls back to Android's geocoder, which finds addresses but not businesses.
- What you search for, and roughly where the marker is, goes to Google. Place photos load from
  Google's image servers.
- The map needs an internet connection.
- Only one app can fake the location at a time. Stop mocking in other apps (including another
  copy of MockGps) before you start.
- Coming back by itself needs the background permission MockGps asks for the first time you
  start mocking. If you force-stop the app, it stays stopped until you open it or tap the tile.

## Credits

- The original app is by [lilstiffy](https://github.com/lilstiffy). You can support them at
  https://buymeacoffee.com/lilstiffy.
- The Google Maps search request and the result card layout follow
  [Vela Maps](https://github.com/PimpinPumpkin/Vela) (GPL-3.0).
- Map data © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors. Map tiles by
  [OpenFreeMap](https://openfreemap.org), drawn with [MapLibre Native](https://maplibre.org).
- Photos are loaded with [Coil](https://coil-kt.github.io/coil/).

## Licence

GPL-3.0. See [LICENSE](LICENSE).
