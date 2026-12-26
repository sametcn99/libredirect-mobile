# LibRedirect Mobile

LibRedirect Mobile is an Android app that routes links from large online services to privacy-friendly frontends. It can redirect links from services such as YouTube, Reddit, and X/Twitter to compatible Invidious, Redlib, or alternative instances, and open them either in your preferred external browser or in the app's built-in multi-tab browser.

Routing rules live in a declarative manifest. This design lets the service catalog evolve without adding service-specific routing code to the Android client.

## Using the browser

The launcher resumes your last normal session or displays a local new tab. No search engine page is requested for an empty tab. Open **⋮ → Customize browser** to start on a new tab or the routing dashboard instead, move the toolbar to the top, switch between one and two rows, select a shortcut or turn off gestures. The same controls are in Settings.

- Type a domain such as `x.com` to open it over HTTPS using your routing rules. Use **Search** to look up the same text instead, or **Inspect before opening** to preview a link.
- Address suggestions match services, open tabs, bookmarks and history on your device. Tap the diagonal arrow to edit an address, or the sliders to change a service rule. A private tab only suggests other private tabs.
- Edit pinned sites from the start page. The wallpaper, shortcuts, recent tabs, saved bookmarks, frequent sites and privacy summary can each be hidden. The routing controls stay available.
- Tap the site icon to check the actual host, HTTPS status and routing details. On a redirected page you can change instances or open the original once. **⋮ → Page tools** contains reader mode, find, appearance, printing and other actions.
- Tap the tab counter or swipe the toolbar toward the center of the screen. Swipe horizontally to move between tabs in the same profile. Search, group or close tabs from the full-screen tray. Long-press a link to save it to a group without loading it.
- **⋮ → Routing** opens the management dashboard. **⋮ → Services** opens the service catalog. Android link handling and the destination used after rewriting a link are independent settings.

## Screenshots

LibRedirect Mobile **v1.4.3** (build 30) on Android 12. Select any screenshot to view it at full size.

<table>
  <tr>
    <td align="center">
      <a href="docs/screenshots/home-dark.png"><img src="docs/screenshots/home-dark.png" alt="Dark start page with pinned sites, recent tabs and routing status" width="212" /></a><br />
      New tab in dark mode
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-address.png"><img src="docs/screenshots/browser-address.png" alt="Typing wiki matches a service, a bookmark, a history entry and an open tab" width="212" /></a><br />
      Address suggestions
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-site-settings.png"><img src="docs/screenshots/browser-site-settings.png" alt="Site panel with the original YouTube link, the CloudTube address and actions to switch instances or open the original once" width="212" /></a><br />
      Site and routing
    </td>
  </tr>
</table>

<details>
<summary><strong>Start page &amp; navigation</strong> (6 screenshots)</summary>

<table>
  <tr>
    <td align="center">
      <a href="docs/screenshots/home.png"><img src="docs/screenshots/home.png" alt="Light start page with shortcuts and recent tabs" width="212" /></a><br />
      New tab in light mode
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-menu.png"><img src="docs/screenshots/browser-menu.png" alt="Browser menu with shortcuts to services, history, downloads and settings" width="212" /></a><br />
      Browser menu
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-customize.png"><img src="docs/screenshots/browser-customize.png" alt="Toolbar position, layout and start page settings" width="212" /></a><br />
      Customize the browser
    </td>
  </tr>
  <tr>
    <td align="center">
      <a href="docs/screenshots/browser-domain.png"><img src="docs/screenshots/browser-domain.png" alt="Typing x.com offers HTTPS navigation, link inspection and search" width="212" /></a><br />
      Open a domain directly
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-tabs.png"><img src="docs/screenshots/browser-tabs.png" alt="Four open tabs with page previews and a private tab selector" width="212" /></a><br />
      Tab overview
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-tabs-close-dialog.png"><img src="docs/screenshots/browser-tabs-close-dialog.png" alt="Confirmation before closing all normal tabs" width="212" /></a><br />
      Close tabs
    </td>
  </tr>
</table>

</details>

<details>
<summary><strong>Routing setup &amp; services</strong> (6 screenshots)</summary>

<table>
  <tr>
    <td align="center">
      <a href="docs/screenshots/home-services.png"><img src="docs/screenshots/home-services.png" alt="Routing status, quick link test and privacy activity" width="212" /></a><br />
      Routing dashboard
    </td>
    <td align="center">
      <a href="docs/screenshots/routing-setup.png"><img src="docs/screenshots/routing-setup.png" alt="Supported links, target browser and service filters" width="212" /></a><br />
      Routing setup
    </td>
    <td align="center">
      <a href="docs/screenshots/routing-domains.png"><img src="docs/screenshots/routing-domains.png" alt="YouTube addresses selected for Android link handling" width="212" /></a><br />
      Supported domains
    </td>
  </tr>
  <tr>
    <td align="center">
      <a href="docs/screenshots/services.png"><img src="docs/screenshots/services.png" alt="Search and filter services and toggle their routing rules" width="212" /></a><br />
      Service catalog
    </td>
    <td align="center">
      <a href="docs/screenshots/service-detail.png"><img src="docs/screenshots/service-detail.png" alt="YouTube redirect mode, destination app, fallback and frontend" width="212" /></a><br />
      YouTube routing
    </td>
    <td align="center">
      <a href="docs/screenshots/service-detail-health.png"><img src="docs/screenshots/service-detail-health.png" alt="CloudTube instance selection, custom server and health checks" width="212" /></a><br />
      Instance settings
    </td>
  </tr>
</table>

</details>

<details>
<summary><strong>Link handling &amp; page tools</strong> (6 screenshots)</summary>

<table>
  <tr>
    <td align="center">
      <a href="docs/screenshots/browser-picker.png"><img src="docs/screenshots/browser-picker.png" alt="Choose the built-in browser, system default or another installed browser" width="212" /></a><br />
      Target browser
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-routed.png"><img src="docs/screenshots/browser-routed.png" alt="CloudTube open in the browser with a YouTube redirect notice" width="212" /></a><br />
      Redirected page
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-instance-picker.png"><img src="docs/screenshots/browser-instance-picker.png" alt="Choose another CloudTube server for the current page" width="212" /></a><br />
      Switch instances
    </td>
  </tr>
  <tr>
    <td align="center">
      <a href="docs/screenshots/browser-inspect.png"><img src="docs/screenshots/browser-inspect.png" alt="Reddit link preview showing the original, cleaned and alternative addresses and the removed tracking parameter" width="212" /></a><br />
      Inspect another link
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-link-menu.png"><img src="docs/screenshots/browser-link-menu.png" alt="Long-press menu for downloading, opening, grouping, copying or sharing a link" width="212" /></a><br />
      Link actions
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-tools.png"><img src="docs/screenshots/browser-tools.png" alt="Find in page, reader mode, sharing and appearance controls" width="212" /></a><br />
      Page tools
    </td>
  </tr>
</table>

</details>

<details>
<summary><strong>Browsing &amp; downloads</strong> (6 screenshots)</summary>

<table>
  <tr>
    <td align="center">
      <a href="docs/screenshots/browser-reader.png"><img src="docs/screenshots/browser-reader.png" alt="Example Domains article in reader mode" width="212" /></a><br />
      Reader mode
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-find.png"><img src="docs/screenshots/browser-find.png" alt="Search matches highlighted in the article" width="212" /></a><br />
      Find in page
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-bookmarks.png"><img src="docs/screenshots/browser-bookmarks.png" alt="Saved pages with bookmark import and export actions" width="212" /></a><br />
      Bookmarks
    </td>
  </tr>
  <tr>
    <td align="center">
      <a href="docs/screenshots/browser-history.png"><img src="docs/screenshots/browser-history.png" alt="Searchable history of recently visited pages" width="212" /></a><br />
      Browsing history
    </td>
    <td align="center">
      <a href="docs/screenshots/download-pre-prompt.png"><img src="docs/screenshots/download-pre-prompt.png" alt="File name, type, size, source and Wi-Fi preference before downloading" width="212" /></a><br />
      Confirm a download
    </td>
    <td align="center">
      <a href="docs/screenshots/downloads-sheet.png"><img src="docs/screenshots/downloads-sheet.png" alt="Completed text file download and filters by status or file type" width="212" /></a><br />
      Download manager
    </td>
  </tr>
</table>

</details>

<details>
<summary><strong>Preferences &amp; diagnostics</strong> (9 screenshots)</summary>

<table>
  <tr>
    <td align="center">
      <a href="docs/screenshots/settings.png"><img src="docs/screenshots/settings.png" alt="Searchable settings and browser preferences" width="212" /></a><br />
      Settings
    </td>
    <td align="center">
      <a href="docs/screenshots/settings-language.png"><img src="docs/screenshots/settings-language.png" alt="System default, English and Turkish language choices" width="212" /></a><br />
      App language
    </td>
    <td align="center">
      <a href="docs/screenshots/settings-engine.png"><img src="docs/screenshots/settings-engine.png" alt="Search provider selection and custom engine option" width="212" /></a><br />
      Search engine
    </td>
  </tr>
  <tr>
    <td align="center">
      <a href="docs/screenshots/settings-privacy.png"><img src="docs/screenshots/settings-privacy.png" alt="Link cleanup preferences and routing profiles" width="212" /></a><br />
      Privacy and link cleaning
    </td>
    <td align="center">
      <a href="docs/screenshots/settings-downloads.png"><img src="docs/screenshots/settings-downloads.png" alt="Download confirmation, Wi-Fi and private history settings" width="212" /></a><br />
      Download preferences
    </td>
    <td align="center">
      <a href="docs/screenshots/browser-clear-data.png"><img src="docs/screenshots/browser-clear-data.png" alt="Confirmation before clearing cookies and cached site data" width="212" /></a><br />
      Clear browsing data
    </td>
  </tr>
  <tr>
    <td align="center">
      <a href="docs/screenshots/exceptions.png"><img src="docs/screenshots/exceptions.png" alt="Saved exceptions for a domain and a specific path" width="212" /></a><br />
      Routing exceptions
    </td>
    <td align="center">
      <a href="docs/screenshots/custom-services.png"><img src="docs/screenshots/custom-services.png" alt="Example source hostname and HTTPS frontend for a custom service" width="212" /></a><br />
      Custom services
    </td>
    <td align="center">
      <a href="docs/screenshots/diagnostics.png"><img src="docs/screenshots/diagnostics.png" alt="Local diagnostics showing the app version, routing data and error history" width="212" /></a><br />
      Diagnostics
    </td>
  </tr>
</table>

</details>

## Features

### Routing

- **Privacy-focused routing**: Redirect eligible links without accounts, analytics, or a backend.
- **Tracking-parameter stripping**: Well-known tracking parameters (`utm_*`, `fbclid`, `gclid`, YouTube's `si`, Amazon's `ref_*`, X's `s`/`t`, …) are removed before a link is opened — including links that are not routed at all. User exceptions keep their URLs byte-for-byte intact, and you can add your own global or per-host rules.
- **Query cleaning** preserves unknown and functional parameters. Known signed links are kept intact. Optional extra cleanup is scoped to verified Instagram share and YouTube watch links. Domain rules can keep named parameters, skip extra cleanup, or skip wrapper unwrapping.
- **Wrapper & AMP unwrapping**: Redirect wrappers (`google.com/url?q=`, `l.facebook.com`, `out.reddit.com`, AMP caches, …) are resolved entirely offline before routing (on by default).
- **Short-link resolution (opt-in, off by default)**: When enabled, links from a fixed allowlist of shorteners (t.co, bit.ly, …) are followed with HTTPS requests before routing. This is the one feature that makes routing touch the network — see [SECURITY.md](SECURITY.md).
- **Offline-first routing**: Route links locally — apart from the opt-in short-link feature, routing never makes a network request.
- **Smart instance selection**: Automatic mode is latency-weighted random over instances that are not in a failure cooldown; **Fastest** prefers recent successful probes and skips load cooldowns. Probes classify HTTP failures, including 429 and 5xx. Hosted frontends can use a personal HTTPS instance even when their public list is empty.
- **Automatic failover**: When a routed page fails (network error, 5xx/429, bot interstitial), the browser retries on the next healthy instance (up to twice) before offering the original site.
- **Instance health panel**: The service detail screen lists every instance with Fast/Slow/Unreachable/Not-measured/Cooldown badges, a "measure all" action, and an optional daily background measurement.
- **Per-service control**: Enable or disable individual services, choose the frontend for each service, set a service to **ask every time**, and pick an instance (Automatic / Fastest / Pinned / Custom). Choose a destination app per service or domain and decide how unavailable alternatives fall back.
- **Routing exceptions**: Host, host/path, and wildcard (`*.example.com`) rules, plus per-app exclusions based on the sending app's referrer (a convenience, not a security guarantee).
- **Temporary pause**: Pause routing for 15 minutes, an hour, or until you turn it back on — from the Routing dashboard or the Quick Settings tile.
- **Current link** — Tap the lock or shield and choose **Open on another instance** to switch servers for this page without changing your saved instance. **Open unchanged this time** loads the incoming address once in the same tab. Subsequent visits follow your usual rules.
- **"Why?" explainer**: Tap the lock or shield in the address bar to see **Site and routing**. Compare the incoming and cleaned links with the current address and see which parameters were removed. **Opening options** lets you choose an app for one link or open the original once. Use **Another link** or **LibRedirect · Clean links** in Android share to preview a message and choose which links to clean before copying or sharing it. Private previews keep opening actions in the private tab and omit sharing.
- **Original-link share/copy**: The browser menu can share or copy the pre-redirect URL, computing it from frontend URLs where safely reversible.
- **Custom services**: Add, edit, duplicate and test local URL rules with an HTTPS instance or a template using `{instance}`, `{path}`, `{query:name}`, and `{fragment}`.
- **Fallback policies**: Open the original, ask first, or block automatic fallback for each service. External app handoff and an in-app page load are reported separately.
- **Redirect-loop prevention**: When handing a link to an external browser, the app can never be chosen as its own target.
- **Quick access**: A Quick Settings tile and a home-screen widget toggle routing (the widget also routes the clipboard link); launcher shortcuts open a new browser tab or the services list.

### Built-in browser

- **Multi-tab browsing**: A tabbed WebView browser ("LibRedirect Browser") that receives routed links directly, with a tab switcher (sort, groups, close all / close other tabs), navigation controls, and a combined URL/search address bar. Open tabs survive process death; stale tabs can auto-close.
- **Private tabs**: Child tabs inherit their parent’s session. Isolated profiles require a compatible Android System WebView. Site-only data deletion is available when the WebView exposes that capability.
- **Content blocking**: Well-known tracker/ad hosts are blocked per-request (on by default). A bundled list works offline; updates come from one fixed HTTPS source through the same validation pipeline as the routing data.
- **Per-site settings**: JavaScript, desktop mode, text size, forced dark rendering, and content blocking per host, from the address bar's security icon.
- **Picture-in-picture**: Fullscreen video continues in a PiP window when you leave the app.
- **Background audio (opt-in)**: A media foreground service keeps audio playing with play/pause/stop notification controls.
- **Reader mode**: A locally packaged, dependency-free article extractor renders pages in a clean, theme-aware view.
- **Start page**: Native new tabs show editable pinned sites, recent tabs, bookmarks, frequent sites and local privacy counters.
- **Search engines**: Choose DuckDuckGo, SearXNG, Brave Search, Google, Startpage, or add a custom engine via a `%s` URL template.
- **Bookmarks and history**: Bookmarks of routed links retain the source URL when it is known, so they can reopen through the currently selected instance. History limits and HTML/JSON bookmark import and export are available.
- **Built-in download manager**: OkHttp-backed transfer engine running in a foreground service with live progress, speed, and ETA notifications (`Pause all` / `Cancel`), HTTP `Range` pause/resume, failure categorization and retry, **Wi-Fi only** scheduling (resumes automatically on unmetered networks or via manual override), and `http(s):` / `data:` / `blob:` support.
- **Pre-download confirmation & smart filename resolution**: A configurable confirmation sheet (also forced for executables/installers) supports renaming files, live `Range`-probed size and MIME previews, and stripped tracking-parameter counts. Proxy query URLs (e.g. `/mediaproxy?url=...`), `Content-Disposition` headers, server `Content-Type`, and leading container signatures (`MP4`, `MOV`, `WebM`, `JPEG`, `PNG`, `PDF`, …) resolve automatically so proxied media saves with its real extension instead of `.bin`.
- **Downloads library & privacy controls**: In-app downloads sheet with search, category filter chips (`Active`, `Completed`, `Images`, `Videos`, `Audio`, `Documents`, `Archives & apps`, `Failed`), system `MediaStore` / `FileProvider` open and share actions without storage permissions, optional local-file cleanup on removal, and settings for confirmation prompts and Wi-Fi-only downloads. Private transfer records stay out of the saved download index. Files you deliberately save remain available in their storage location.
- **Page appearance**: Light/dark rendering, auto-darkening, and a hide-toolbars-while-scrolling option.
- **Browsing tools**: Find in page, desktop-site toggle, print/save-as-PDF, share page/link, share/copy original link, open in external browser, clear cookies and cache, HTTPS security indicator, and a banner showing the original → redirected URL mapping.

### App

- **Backup & restore**: Choose settings, custom rules and bookmarks for a JSON export, or share selected service rules. The import preview shows conflicting and invalid rules, and the result reports items that failed.
- **Routing setup**: Open the setup from the Routing dashboard to review the browser role and Android app defaults, launch an example link, and see which delivery stages were observed.
- **Privacy statistics card**: Local counters for redirects, cleaned parameters, unwrapped wrappers, resolved short links, and blocked requests — resettable, never leaves the device.
- **Diagnostics**: Device and WebView capabilities, host-only routing outcomes, and recent errors stay local. You can add reproduction steps and review a report before sharing it.
- **Two-pane layout**: On tablets/foldables, the services screen shows list and detail side by side; service categories and filters help discovery.
- **Update check**: A best-effort check of the project's GitHub Releases with in-app release notes (no push notifications; purely informational, fail-safe).
- **Distribution**: `fastlane/metadata/android/` metadata (EN/TR) for F-Droid/IzzyOnDroid, Obtainium-friendly releases, and a CI reproducible-build check.
- **In-app language selection**: English and Turkish, independent of the system language.

## Open supported links from another browser

Keep your usual default browser and let Android send selected links to LibRedirect. On Android 12 or later:

1. Open **Settings → Routing setup** in LibRedirect. If LibRedirect is already your default browser, use **Choose default browser** to switch to your usual browser first.
2. Enable **Supported links only** to remove LibRedirect from the list of general browsers. This helps browsers that exclude other browsers from **Open in app**. Restart your browser after changing this setting.
3. Tap **Manage supported links**, enable **Open supported links** in Android and add the addresses you want. If a site already opens in another app, turn off link handling for that app first. Names vary by device.
4. Return to **Routing setup**. Under **Target browser**, select your usual browser or **System Default** to open redirected pages externally. New installations use the built-in browser. Site and service overrides take priority.
5. Scroll down to **Search services or domains**. Filter by category or type a service name or part of a hostname. Expand a service and tap an address to see where Android would send the link without loading the site.

The installed list is generated from the bundled routing catalog at build time. Each address is an independent choice. For example, selecting `github.com` leaves `gist.github.com` unchanged. Other examples include TikTok, Medium, Stack Overflow, YouTube Music, Reddit and X / Twitter.

The generator keeps exact web destinations with a usable alternative, skips infrastructure and passthrough-only services, and checks a limited set of concrete addresses for pattern-based routes. For example, Maps offers `maps.google.com` without claiming general Google links. The list in **Routing setup** is the complete list for your installed version.

With automatic frontend selection, LibRedirect skips an empty server list when another hosted frontend is available. Explicit frontend, pinned and custom server choices keep priority. For YouTube short links and privacy-enhanced embeds, select Invidious.

For Instagram posts and Reels, select both Instagram addresses in **Manage supported links**. If the Instagram app already opens these links, turn off **Open supported links** for Instagram first.

If links start opening in your browser again after an update, check **Manage supported links** and reselect any addresses Android cleared.

Try tapping a selected link in another app, or use **Open in app** in a browser that offers it. In Firefox, check the **Open links in apps** preference. A browser can keep navigation inside its own tabs. Typing a URL in the address bar may bypass Android link handling. **Share** and the text selection action remain available in either mode.

Android controls which addresses reach LibRedirect. Service settings control what happens afterwards. For example, select Invidious to convert short `youtu.be` links. Turning off a service does not remove its Android association. To stop receiving an address, remove it in **Manage supported links**. Live catalog updates and custom services cannot add addresses to the installed APK.

On Android 8–11 use the system app chooser and app defaults where available. To use LibRedirect as your default browser again, turn off **Supported links only** and tap **Choose default browser**. The general browser entry stays enabled by default, including on upgrades.

## How routing works

The Android client reads a manifest of source hosts, frontends, instances and routing strategies. The routing core also has fixed URL transformations for supported frontend formats.

| Frontend | Supported special link formats |
| --- | --- |
| Invidious | YouTube watch, results, playlist, channel, short, live and supported embeds |
| BreezeWiki and Phantom | Fandom wiki articles and wiki search with the source wiki name |
| Wikiless | Language-specific Wikipedia article links |
| OpenStreetMap | Google Maps coordinates and zoom, text search, and coordinate-to-coordinate directions |
| Other YouTube frontends | Supported direct YouTube page links. Check **Site and routing** for the selected frontend's decision. |

Unsupported formats follow the service's fallback preference.

The manifest supports a fixed set of routing primitives, enforced by a sealed type in the core routing module:

- `replace-origin`
- `template`
- `custom-scheme`
- `passthrough`

There is no expression or eval variant: adding a new primitive requires an app release, by design. The app never executes JavaScript or arbitrary expressions from the manifest. The routing manifest is generated by the app itself from the live upstream [LibRedirect configuration and instance data](https://github.com/libredirect), validated and self-tested before activation. The manifest bundled into the APK is the first-start/offline fallback and supplies the Android link filters at build time.

The service fallback policy applies when an enabled alternative cannot handle the link. Disabled routes and explicit exceptions can pass eligible links through.

## Project structure

| Path | Purpose |
| --- | --- |
| `android/app/` | Kotlin + Jetpack Compose application (UI, redirect handling, browser, settings, updates) |
| `android/core/` | Pure-Kotlin routing engine: manifest model, validator, router, template renderer, URL utilities, upstream converter — no Android dependencies |

## Requirements

- JDK 17
- Android SDK Platform 37.2, as configured in `android/app/build.gradle.kts`

## Build and test the Android app

Run these commands from the `android/` directory:

```bash
./gradlew ktlintCheck detekt
./gradlew :core:test
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

To install the debug build on a connected device or emulator:

```bash
./gradlew installDebug
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

### Browser regression tests

Run `./gradlew :app:connectedDebugAndroidTest` on an isolated test emulator. The device suite exercises routing, session recovery, the toolbar, tab groups, private profiles, downloads and backup import. In a debug build, **Customize browser → Debug · Classic navigation and routing on launch** restores the four navigation destinations for migration checks. Disable it to return to the current browser layout.

`BrowserRecoveryTest` uses an offline two-second video in `app/src/androidTest/assets/browser-offline.webm`. It exercises fullscreen playback and picture-in-picture on supported devices. A separate test terminates the test WebView renderer on Android 10 or later and checks that retry keeps the same tab. To recreate the synthetic clip from the Android project directory, run

```bash
ffmpeg -f lavfi -i color=c=purple:s=96x54:r=3:d=2 -f lavfi -i anullsrc=r=8000:cl=mono \
  -t 2 -threads 1 -c:v libvpx -deadline realtime -c:a libopus -b:a 8k app/src/androidTest/assets/browser-offline.webm
```

## Updating routing data

The manifest is generated by the app itself from two live upstream sources: `config.json` from [libredirect/browser_extension](https://github.com/libredirect/browser_extension) (services, target hosts, frontends) and `data.json` from [libredirect/instances](https://github.com/libredirect/instances) (instance lists). The generator follows a strict "never guess" principle: a target, frontend, or service that cannot be converted with full confidence is dropped and reported, not approximated.

Generation runs automatically in the background on app start (throttled to once a day), via the "Routing Database → Update Data Now" action in Settings, and optionally daily via a background worker. Every generated manifest must pass schema validation and a routing self-test before it is activated atomically; any failure keeps the last known good manifest in use.

## Releases and updates

Releases are built by the `Android Release` GitHub Actions workflow, which reads the version from `android/app/build.gradle.kts`, requires a green Android CI run for the exact main commit, builds a signed APK, smoke-tests the bundled manifest inside it, and publishes the APK and SHA-256 checksum under `v{versionName}`. CI includes emulator tests on Android 9 (API 28), Android 16 (API 36), Android 17 (API 37), and Android 17 QPR2 (API 37.2, 16 KB page size).

The app checks GitHub's "latest release" endpoint and, if a newer version exists, shows a banner on the Routing and Settings screens linking to the release page. Release notes are shown in-app ("What's new").

- [Download the signed APK from GitHub Releases](https://github.com/sametcn99/libredirect-mobile/releases/latest).
- [Add LibRedirect Mobile to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22dev.libredirect.mobile%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fsametcn99%2Flibredirect-mobile%22%2C%22author%22%3A%22sametcn99%22%2C%22name%22%3A%22LibRedirect%20Mobile%22%7D) to install it and track updates from the same GitHub Releases source.

CI runs a reproducible-build check (two release builds must hash identically). See [CONTRIBUTING.md](CONTRIBUTING.md) for the release checklist.

## Privacy and permissions

- The core permission is `INTERNET`. Two foreground/notification features declare additional system permissions, and nothing else:
  - **Background audio** (off by default): `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` keep audio playback alive with media controls in a notification.
  - **In-app downloads**: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC` (API 34+), and `POST_NOTIFICATIONS` (requested at runtime on Android 13+ when enabling background audio or starting a download) drive transfer progress and completion notifications. Completed files publish via `MediaStore` on Android 10+ (or app-private downloads storage exposed via `FileProvider` on older Android versions).
  - Otherwise no permissions are requested — no storage, no location, no contacts.
- No telemetry, analytics, or crash reporting.
- Routing happens locally on device. The outbound requests are: the (throttled) routing-data regeneration, the optional daily refreshes (instances, blocklist), the optional update check, and — only if you enable it — short-link resolution to the allowlisted shortener. All are direct HTTPS fetches to their documented sources.
- Bookmarks, history, the in-app downloads index (excluding transient transfer cookies/auth headers), settings, and the active manifest are stored locally in app-private storage. System backup is disabled (`allowBackup="false"`); a manual settings export/import exists instead (Settings → Backup & restore).

## Security model

Remote updates change nothing except instance origin lists. Fetched data is parsed strictly (HTTPS-only, origin-only URLs), merged, re-validated, and self-tested before activation. If an update fails any step, the app keeps the last known good manifest.

Routing accepts only safe URL schemes and rejects malformed or private/local redirect targets. The built-in browser pins a conservative WebView posture: third-party cookies are rejected, mixed content is never allowed, and Safe Browsing stays enabled. It stores all browsing data locally and never syncs it. Built-in downloads apply the same tracking-parameter stripping, wrapper unwrapping, and exception rules before connecting, warn before saving executables or installers, and keep active transfer cookies strictly in memory rather than persisting them on disk. For the full policy and threat model, see [SECURITY.md](SECURITY.md).

## Contributing

Read [CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request. Keep changes focused, run the relevant checks, and preserve the manifest's fixed routing primitive allowlist.

Do not report security vulnerabilities in a public issue. Follow the private reporting process in [SECURITY.md](SECURITY.md).

## License

This project is released into the public domain under the [Unlicense](LICENSE).
