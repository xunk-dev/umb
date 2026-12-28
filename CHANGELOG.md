## WhatsApp mode

- web.whatsapp.com opens with the desktop identity even when the site is set to phone, because it redirects phones to a page without chats. A custom identity and Ghost are still respected. Tests: SiteNeedsTest. Not compiled for Android.

## Desktop mode consistency

- The desktop screen, matchMedia and platform overrides now wrap the native functions, so names and wrong-receiver errors match. Hash routes reset the fitted width. Tests: desktop-consistency.js, page-fit.js.

## Stay alive for a code

- While a popup or a one-time code field waits, a short foreground service runs after leaving, for under three minutes, and stops on return. No new permission. It lowers the chance of the process being killed and does not rule it out. Not compiled for Android.

## Code grace

- Leaving while a popup is open or a one-time code field is visible delays the app lock to at least three minutes for that one return. Tests: code-wait.js, LockGraceTest. Not compiled for Android.

## Sign-in and lock

- Sites protected by HTTP authentication now show a sign-in dialog naming the host. A popup is hidden, not closed, while the app is locked, and returns after unlock. Not compiled for Android.

## Audit fixes

- A phone page is no longer shrunk by one very wide element, and a widening that does not remove the overflow is undone. Tapped tel, mailto, sms and geo links open the matching app. HTTPS downloads work inside popups. A popup closes on tab switch and pauses with the screen. Not compiled for Android.

## Popup windows

- A window opened by a tap now opens above the page with the same site profile and scripts, so sign-in popups keep their link to the opener. It has no downloads or app bridges. Plain links that ask for a new tab still open in place. Same-origin device-width rules follow the desktop screen. Tests: PopupRouteTest, page-fit.js. Kotlin not compiled for Android and not run on a device.

## Page fitting

- Desktop mode without a Ghost screen now reports a screen that matches the desktop layout width. A page wider than its viewport is widened to fit, up to 1600 pixels or the Ghost screen width, unless it hides horizontal overflow; a Ghost phone is never widened. Location requests are refused instead of being left unanswered. Tests: page-fit.js, PageViewportTest. Kotlin not compiled for Android and not run on a device.

## One identity per site

- A Ghost system and its user agent can no longer disagree: the missing half is filled and a mismatch follows the system. An agent alone also sets the system the page sees. iPhone and iPad agents are no longer announced as macOS, the client hints follow the Chrome version written in the agent, desktop mode reports a desktop navigator.platform, and the editor warns about non-Chrome agents. Tests: GhostCoherenceTest. Not compiled for Android and not run on a device.

## Replay - compare two recordings (requests mode)

- A saved requests macro can be recorded a second time. Changed values are linked to an earlier response (verified in both runs), generated, or listed as unknown. Success rules and unused requests are suggested, and ids inside the URL path can be bound. Response previews are kept up to 2000 characters. Tests: ReplayCompareTest. Kotlin UI not compiled for Android and not run on a device.

## Video notes

- Injecting with a video camera source now starts the video from its first frame when recording starts, plays only the video's own sound and sends at the end of the video. A silent video or a picture still follows the chosen sound. Calls are unchanged.
- A square camera request now gets a square picture instead of being cropped twice by the tall shape.
- Experiment against white flashes: the Telegram page is drawn in its own hardware layer. Not confirmed to fix them.
- The default grey play poster of WebView is replaced by a blank one.
- The deleted and save video buttons moved below the site header.
- Tested in headless Chromium against a model of the Telegram recorder. Not compiled for Android and not run on a device.

## Site editor

- The display name is edited in place under the icon, blocking choices open from one row, and the pull to refresh switch is gone from the editor while sites keep their stored setting. Not compiled for Android and not run on a device.

## Readable interface font

- All interface text now uses the Android system font at larger sizes; the custom Ghost font is kept only for the home wordmark. Titles and badges use Aref Ruqaa Bold (OFL, colour tables removed) at larger sizes. Not compiled for Android and not run on a device.

## Form downloads

- A file returned by a POST form, including forms with attached files, forms in frames and forms aimed at another domain, is downloaded by sending the form once more, so the server receives that POST twice. A form that crosses origins asks first. The data is read only after the response turns out to be a file, up to 200 MB. Forms inside shadow roots and sandboxed frames without an origin are not supported. Not compiled for Android and not run on a device.

## One-time download links

- Tapping a same-origin download or document link now fetches it once from the page with the site session and no cache, so single-use links are not consumed twice. Native downloads send no-cache headers and a referer, keep cookies set during redirects and follow up to 10 of them. Names and types come from the response headers, interrupted downloads resume when the server supports ranges, short files are reported as failed, and blob links on the main page are read in parts without the 32 MB limit. Links without a download attribute or a known file ending, and cross-origin links, behave as before. Not compiled for Android and not run on a device.

## Segmented playback

- Long press saves video that plays through MediaSource: the parts already loaded are collected and the video and audio tracks are joined. Protected video and view-once media are not saved. Not compiled for Android and not run on a device.

## Temporary files

- Files are fetched as soon as download is chosen, before the save location is asked, so short-lived links do not expire. Blob links survive revoking and have no 32 MB limit on the main page. Long press covers more file types. Not compiled for Android and not run on a device.

## Hide seen and typing

- A per-site switch in the site menu blocks story seen, read receipts and typing requests on Instagram, Facebook, Messenger, Discord, X and Slack, and silences the read, typing and available calls inside WhatsApp Web. Online status is not hidden elsewhere. Tested against mock requests only. Not compiled for Android and not run on a device.

## Media pick

- Long press removes a transparent cover, picks the clearest image, reads same-origin frames and shows blob progress with cancel. Your own deleted messages are labelled. View-once media is not saved. Not compiled for Android and not run on a device.

## Screen motion
## Covered media

- Long press now finds media under overlay layers, in open shadow roots, backgrounds and canvas, even when the page blocks the context menu. Not compiled for Android and not run on a device.

## Long press download

- Long press on a picture, video or audio offers to download it, including blob links. Not compiled for Android and not run on a device.

## Permissions

- Added a foreground service for recordings, an optional gallery copy. Media reading, camera and microphone stay forbidden. Not compiled for Android and not run on a device.

## Recording library

- Recordings are written straight into app storage and managed from settings: play, save to phone, delete. Incomplete captures are kept and marked, and recording stops when storage is low. Not compiled for Android and not run on a device.

## Recording settings

- Settings now have switches for automatic call recording and for the call and video buttons. Not compiled for Android and not run on a device.

## Call recording

- Records WebRTC calls on demand after a consent reminder: incoming audio, the sound being sent and one incoming video. Not compiled for Android and not run on a device.

## Segmented video

- Saves finished and live HLS and DASH video as one file and joins separate audio and video without re-encoding. Not compiled for Android and not run on a device.

## Live recording

- Records HLS and FLV live streams without re-encoding, with a quality list, saving to a chosen file. Encrypted streams, DASH, WebRTC and separate audio tracks are not supported. Not compiled for Android and not run on a device.

## Deleted vault

- Deleted items are grouped by chat in a full screen vault with filters, multi select, storage size, save to phone, keep in vault and go to message. Fixed lost files when the list was edited during a capture. Not compiled for Android and not run on a device.


- Bottom tabs fade and slide toward the new tab (mirrored in right to left), and the home backdrop fades with them. Moving between the app and a site uses a depth zoom. Banners drop in as a small capsule that opens up, and confirmations rise over a fading scrim while their icon is traced. All of it is off when system animations are off.
- Fixed the project checks: file length, function length and comments.
- Not compiled for Android and not run on a device.

## 0x00 Ghost font

- The interface and the self check page now use the 0x00 Ghost font (v0.4, Medium and Bold). Readex Pro, Reem Kufi and their license files are removed. Characters the font lacks fall back to the system font. Not compiled for Android and not run on a device.

## Rename to 0x00

- The app is now named 0x00 with the package com.zerox00.browser, so it installs as a new app. Storage names, export formats and the signing key alias are renamed too, so earlier exports cannot be imported. Not compiled for Android and not run on a device.

## Arabic wording

- Colloquial Arabic strings now use Modern Standard Arabic.

## Usage walkthrough fixes

- The lock hold for activity recreation now applies only while the app is visible, each settings page keeps its own scroll position, and leaving the site editor with unsaved changes asks for a second back. Not compiled for Android and not run on a device.

## Lock screen fixes

- A correct PIN opens without pressing the check key. PINs saved before this change need one manual confirmation. The lockout shows a live countdown and dims the keys, and the unlock check runs off the main thread. Not compiled for Android and not run on a device.

## Vault lock screen

- PIN entry and the unlock screen are a full screen vault: a turning dial that fills with each digit, a moving shackle, springy dots and keys, a shake on errors and a seal animation. Not compiled for Android and not run on a device.

## Security center

- The security center shows each row's state under its title, a real protection count, a lock button, a VPN warning and a pinned header. Not compiled for Android and not run on a device.

## App lock redesign

- The app lock screen now uses a status card with the delay, PIN change and screenshot options below it, round PIN keys, a step indicator and a help sheet. Not compiled for Android and not run on a device.

## Security hardening

- A file picker no longer skips the PIN. The lock delay applies after it like after any other exit.
- The chosen sound and camera source are pushed only into https pages of the site itself.
- With the Ghost on, worker scripts are fetched with cookies only for requests from the site itself, and redirects are not followed.
- While locked, pages cannot open the file picker or a save dialog. Waiting downloads are limited.
- Uploads and downloads accept content addresses only.
- Restored backups drop sites that are not web links and sounds with unsafe names.
- A proxy login is never set on requests that reach a site, and page bridges are https only.
- Imported macros that leave the site always ask first. Copied macros and proxies are marked sensitive.
- App data is excluded from device transfer and cloud backup. Oversized icons are refused.
- Not compiled for Android and not run on a device.

## Screenshot setting

- App lock has a new switch that allows or blocks screenshots and screen recording. With the lock on, allowing them needs the PIN. By default they stay blocked while the lock is on.
- The lock screen is always protected, and on Android 13+ the recent apps preview stays hidden while the lock is on.
- Pressing OK with fewer than 4 digits in the settings no longer counts as a failed PIN try.
- Not compiled for Android and not run on a device.

## Ghost main screen redesign

- A drawing of the phone, the mascot and the device a site sees, six ready devices, four tiles (location, language and time, calls, fingerprint) and a row for manual setup, per-site devices, identity and self-check.
- New icons: pin, call, fingerprint. Sub-screens are unchanged.
- Not compiled for Android and not run on a device.

## Pull to refresh

- Pulling down from the top of a page reloads it, with a ring and a short vibration. Off during a call or a replay, and each site can turn it off.
- Not compiled for Android and not run on a device.

## Templates per site

- A site can use a saved template. Saving over a template updates its sites, and deleting it returns them to the general device.
- Not compiled for Android and not run on a device.

## Manual Ghost screen redesign

- A consistency ring with a fix button, one row per part, and a sheet for each with ready and manual values that saves only on Save.
- Random phone, saved templates, undo and return to the real device.
- Not compiled for Android and not run on a device.

## Own key for added sites

- Every site added by hand gets its own key, so separate cookies, account slots and the Ghost device choice are no longer shared between them. Sites saved earlier or restored from a backup are fixed on load, and keep the device that was chosen for them.
- Signing in again may be needed on these sites. Cookies and site storage kept in separate profiles under the old shared key are erased once, at the first start after the update.
- Not compiled for Android and not run on a device.

## Device per site

- Each site now gets its own seed, derived from the general seed and the site key, so fonts, storage size and the automatically picked graphics card no longer match across sites. It is not stored or exported. Every site sees a changed fingerprint once after this update.
- Choosing a phone shows touch support again, also for a stored phone profile that had it hidden.
- New screen: one row per site with the device it actually sees, and a sheet with preview and warnings that saves only on Done.
- A catalog device is named instead of showing as the general choice.
- A banner says when the Ghost is off, and all sites can be reset to the general device.
- Bottom sheets can keep their buttons pinned at the bottom.
- Unit tests for the new logic were run with a plain Kotlin compiler. Not compiled for Android and not run on a device.

## Remaining gaps

- The downloads list updates while it is open.
- Reading a site name and logo signs in to the proxy and follows the same call rule as site pages.
- A built-in site moved to another domain no longer keeps its old cookies.
- A sound whose length cannot be read is refused.
- The link and notification texts say what really happens.
- Not compiled for Android and not run on a device.

## Follow-up to the earlier fixes

- Confirming a site deletion says what is erased, and waits longer.
- The https proxy relay serves only requests carrying a pass made by the app, and adds the proxy login itself.
- The security state is read off the main thread and only while the screen is visible.
- Not compiled for Android and not run on a device.

## VPN detection

- The guard asks Android whether the network the app uses is a VPN, instead of reading interface names. Adds ACCESS_NETWORK_STATE.
- Not compiled for Android and not run on a device.

## Documents and leftovers

- REPLAY.md describes both replay modes, and PLAN.md lists what changed since it was written.
- The blocked page says the VPN guard is on by default and that the app proxy also works.
- Unused strings and two retired preference files are removed. Old backups still restore.
- Not compiled for Android and not run on a device.

## Functional gaps

- The app's own requests reach an https proxy over TLS through a local relay.
- Notifications are separate for each account, show the site name and open the right account.
- Deleting a site closes its tabs and removes its accounts, cookies, storage, macros and pins. Data shared with another site is kept.
- A due identity change finishes clearing before a page opens.
- Two blob downloads no longer share one name.
- Not compiled for Android and not run on a device.

## Screen texts match behaviour

- Call, location, backup and proxy checker texts now describe what the app does.
- The security center counts the VPN guard and the proxy only when they are in effect.
- Closing sites names the real cause: VPN or proxy.
- Backups now keep pinned sites and chosen accounts. Older app versions cannot restore these new files.
- Not compiled for Android and not run on a device.

## Identity page redesign

- Card illustration, new identity button, export and import tiles, rotation and two toggles, each with an icon.
- Not compiled for Android and not run on a device.

## Privacy and location redesign

- Dotted globe, location card, mode bar, four tiles with bottom sheets, and one card for identity and device per site.
- Not compiled for Android and not run on a device.

## Flat bottom bar and no floating button

- The bar is flat with five fixed places: home, open sites, inject, sounds and video, more.
- The floating button settings and their code are removed.
- Reload and home are removed from quick switch.
- Not compiled for Android and not run on a device.

## Usage fixes

- The inject button stays above the keyboard while typing.
- Picking a sound in the media panel no longer sends it; a separate button injects it.
- The inject button stops a playing sound, also inside frames.
- The name of the playing sound is shown, and a busy send now says so.
- Switching to another account asks first.
- Not compiled for Android and not run on a device.

## Browser bar and media panel

- One capsule docked under the page replaces the floating buttons and top chips. It hides while the keyboard is open.
- Sound injection has its own button. Accounts, replay, reload and home are under the three dots.
- A media panel picks and sends sounds, changes their volume, and switches and adjusts the camera source during a call.
- The replay panel is a bottom sheet with one start button; the squeezed export button is fixed.
- Not compiled for Android and not run on a device.

## App lock behaviour

- When the lock screen appears, page audio is muted, the injected sound stops and a running replay is paused.
- Notifications show only the site name while the lock is on.
- Returning from a file picker within two minutes does not ask for the PIN.
- A longer lock delay needs the PIN.
- Hardware keys and screen readers cannot reach the screens under the lock.
- The lock screen scrolls, so it fits in landscape.
- A PIN attempt is counted before it is checked.
- Not compiled for Android and not run on a device.

## App lock gaps

- A wrong PIN before a reboot no longer locks the user out for as long as the old uptime.
- Full screen video and page dialogs are closed when the app locks and cannot appear over the lock screen.
- The keyboard is dropped and the page is hidden from screen readers while locked.
- Screenshot protection is applied again on every start, and to page dialogs.
- The short hold after a recreate is used once.
- The unused LockCard file is removed.
- Not compiled for Android and not run on a device.

## Open speed option removed

- The open speed row, its sheet and the open time measurement are removed from settings.
- Not compiled for Android and not run on a device.

## Proxy checker redesign

- One input card with its tools, a settings strip, hidden format help, a result summary with a split bar, speed marks, copy working and fastest, all and failed filters.
- Not compiled for Android and not run on a device.

## Customization tiles

- Appearance, floating button and notifications use static icons in one shared style.
- Not compiled for Android and not run on a device.

## Chosen animations

- Buttons bounce on release, the sounds and camera thumb stretches, sound rows rise in, the sound in use flares, the hero wave dances while playing and play/stop icons scale in.
- The use instead of the camera switch is removed. The selected source is always used.
- Rotate and mirror bounce, wide and tall morph, other sources dim, deleted items shrink, error and undo cards shake, sheets ease in and the selected dock icon glows.
- Not compiled for Android and not run on a device.

## Camera and remaining media gaps

- Camera changes reach an open page without reloading it, including during a call.
- The wide or tall choice is saved per source and sent to the page. An exact size request from a site is still honoured.
- Loop and speed are saved per source. Importing no longer turns the camera back on after it was switched off.
- The preview shows when the site would see black, can play the video sound, and warns about HEVC and large videos.
- Sources can be renamed, reordered, deleted from their editor and restored after deletion. Camera imports can be cancelled.
- The media tab and its sub tab are remembered when switching tabs.
- Bottom sheets animate out. The boost note and narrow trim layout are in the sound editor.
- Web tests pass. Not compiled for Android and not run on a device.

## Sound gaps

- The preview boosts volume above 100%, follows volume and trim changes while playing, and shows a play position.
- The sound editor has Save and Cancel. Nothing is stored until Save, and an empty name cannot be saved.
- Bottom sheets slide in and can be dragged down by the handle.
- The import bar moves and a sound import can be cancelled.
- Trim start and end have step buttons that move 0.1 s, then 1 s when held.
- The empty sound screen's top card no longer has its own add button.
- Not compiled for Android and not run on a device.

## Media screen fixes

- Camera changes while the fake camera is off no longer reload open sites. While a call is in use the new camera settings wait for the next load.
- The sound preview stops when switching to the camera tab.
- The two trim handles sit on opposite sides of the selection and no longer cover each other.
- The media title and add button follow the theme colors, so they show in the light theme.
- In landscape the media screen uses two columns.
- A sound or camera import keeps running and keeps its progress when the media screen is left.
- The camera preview no longer shows the failure text while the frame is loading.
- Camera previews, thumbnails and length no longer show the previous item for a moment.
- The camera preview has a true 3:4 or 4:3 shape and starts tall.
- A video source plays muted in the preview and follows the loop, speed, mirror, rotate and zoom settings.
- The zoom and speed buttons show their names, with the value inside the button.
- A short note says why camera buttons are off, and the camera switch cannot be pressed without a source.
- The rotate button has its own icon.
- Mirror, zoom and rotate are kept per source.
- Switching between two videos plays the new one in the preview.
- The selected camera source has a visible remove button. Long press still works.
- Each camera source shows its name, and videos carry a play badge.
- The library scrolls to a newly added or selected source.
- A full camera library hides the add cell and says so before the file picker opens.
- The camera tab explains when changes apply and what sites receive.
- Each sound row has its own preview and edit buttons, so a sound can be heard before it is used.
- Not compiled for Android and not run on a device.

## Large videos and size gaps

- Camera videos have no fixed size limit, only free space. They are read and sent to the page in pieces and held there as a Blob.
- Video sound: MP3 audio inside a video is copied out, and the size limit is worded as an audio limit. The sound limit is 50 MB, up from 8 MB, also in backups, and sounds longer than 15 minutes are refused.
- Backup restore is limited by free space, not 96 MB. Concurrent camera imports no longer share a temp file.
- Not compiled for Android and not run on a device.

## Link and name fields

- The site editor link and name fields are a sculpted pill with a docked name tab. The site icon shows inside the link field, URL and name errors show under their own field, and the link is checked before the name. Pasting text that contains a link keeps only the link, a clear button shows while the link is edited, the keyboard Next key moves to the name, and the loading ring stops when system animations are off. Not compiled and not run on a device.

## Self check button, mic test removed

- The mic test page, its site entry and its adapter are gone. Saved copies of it are removed when the site list loads.
- The self check opens from a new header button with its own icon, and is no longer a tile in the grid. The add tile in the grid still adds sites.
- Fixed in right to left layouts: a tap on a site opened the mirrored one, and the site grid and the floating mic moved against the finger.
- Not compiled and not run on a device.

## Check fixes

- HomeGrid.kt is split into HomeGrid, HomeGridGeo, HomeGridDrag, HomeGridGesture and HomeGridTiles. Save and delete buttons moved from SiteEditor.kt to EditorActions.kt.
- Long functions were split and the remaining comments removed. No behaviour change intended.
- check-all passes. Not compiled and not run on a device.

## Self check as a receipt

- The self check page (test/self.html) is now the receipt design: items grouped in collapsible sections, a total of what the site could read, a refund box for contradictions and tamper traces, and a barcode from the browser fingerprint. Fonts are served from test/fonts and the style from test/self.css.
- The reading code moved out of the page into self_kit, self_probe, self_build, self_scan, self_deep, self_extras and self_view (all under 300 lines). It reads model, brand, system, GPU, battery, storage, screen, refresh rate, languages and zone, network, camera and mic counts and permissions, sensors, codecs, canvas, WebGL and audio fingerprints, fonts, CSS preferences, WebGPU, DRM, storage and the Worker values.
- The server box (ipwho.is, httpbin.org, tls.peet.ws and a STUN server) runs only on a button press, and now also compares Accept-Language, User-Agent and Sec-CH-UA-Platform with the page through MxLies.compare. The old headers button was removed.
- scripts/web-tests/ghost.js follows the new page. check-all still fails only on the files that failed before (SiteEditor, HomeGrid, EditorOptions, GlassField). Kotlin was not compiled here and the page was not run on a device.

## Site editor cleanup

- The move earlier and move later buttons and the colour row were removed from the site editor. Moving by dragging comes later.
- Editor icons (paste, phone, computer, custom, images, video, feed, ads) were redrawn on one 24 grid with rounded corners and the same stroke. The advanced row has a chevron that turns when it is open.
- Delete site is a full width button at the end of the form, and it turns red on the second tap to confirm.
- Not compiled and not run on a device.

## Home screen gaps

- The block says "continue where you left off" only when the site really comes from the recent list. Before, a recent id of a deleted site made the first site wrongly read as resumed.
- The block grows from 150dp up to 180dp with the name, and the Open pill keeps the width of the widest line, so a long name is no longer cut early.
- The sites panel starts lower when the font is larger, so the block never runs under it.
- Long press on a site cell and on the block now has a spoken label (edit site) for screen readers.
- A badge initial that is an emoji or another surrogate pair is no longer cut in half.
- Not compiled and not run on a device.

## Icon loading gaps

- Icons are now stored per site address (host without www) and not per id and URL, so the same site added twice shows the same icon in both places instead of a letter in one. Stored icons are renamed icon4_, so every icon is fetched once more.
- The home fetches up to four icons at a time, and only once per host, so many sites no longer wait one behind the other. A fetch that was still queued when the list changed is no longer marked as tried.
- IconStore keeps decoded bitmaps and parsed vectors in memory, so a new icon no longer makes every badge read and decode its file again on the main thread.
- Not compiled and not run on a device.

## Settings redesign, phase 3: Checker, sheets and art

- Proxy checker: input, checking (radar) and results views, and an options sheet built from ProxyCheckModel.TIMEOUTS, WORKERS, ROUNDS and FASTS. Editing the list and the options stay reachable while a check runs and after it. The input box is now multi-line.
- Theme, floating button, opening speed and my data open as bottom sheets over the page they were opened from. Downloads and notifications restyled. Opening times are shown in seconds, red above 10 seconds.
- Animated art: moon or sun, mic waves and bell tiles on Settings home, orbit badge on the security center and PIN pages, radar in the checker. HubTile was replaced by ArtTile. Touch targets of the float stepper and notification button raised to 48dp, settings sheets use the 20dp margin, checker and float numbers follow Arabic digits, and art behind an open sheet pauses.
- Not compiled and not run on a device.

## Settings redesign, phase 2: Proxy and Ghost

- Proxy page: animated flow (phone, proxy, site) with a dashed line that stops when system animations are off, when the window loses focus or when it scrolls out of view. Type chips (HTTP, HTTPS, SOCKS, SOCKS5, the schemes ProxyUrl accepts), address, port, username and password rows, match region and self-check rows, a status pill and the apply button. ProxyFields turns the stored url into scheme, host and port and back (IPv6 brackets, a pasted full url fills every field, unreadable saved text is kept as typed). Storage and ProxyApply are untouched.
- Ghost home: hero with the device the site sees, a floating drawn device, the ghost switch, six ready-device tiles, and rows for catalog, manual setup, privacy and the self-check. Warnings stay visible.
- New Ghost pages (SettingsPage entries GHOST_CATALOG, GHOST_MANUAL, GHOST_PRIVACY, GHOST_IDENTITY, GHOST_SITES): catalog with tier, brand chips, radio list, summary and a use button (applies GhostPresets.apply and goes back); manual setup with platform tiles, core and memory chips (memory values come from GhostProfile.MEMORY) plus exact cores, screen, user agent and graphics card; privacy with language, zone, country chips, location, touch, WebRTC and noise switches; identity page (new identity, export, import, rotation, isolation) and device per site, restyled with the same behaviour.
- Shared: ten icons (SERVER, PLUG, USER, KEY, CLOCK, LANG, PHONE, EYE, LAYERS, DOOR) added by hand in IconShapes3.kt (scripts/icons was already out of sync), Motion.kt (MotionBox, rememberLoop), StatusPill, HeroPanel, FieldRow, ChipGrid, RadioMark, DeviceArt, DeviceTile, TileGrid. HubRow and HubToggleRow gained subtitle, BackHeader gained trailing, SegmentedControl gained ltr.
- 36 new strings in English and Arabic. Not compiled and not run on a device. check-comments, check-lines, check-locale and check-strings pass; check-function-lines still fails only on SiteEditor.kt and EditorHero.kt. ProxyFieldsTest is new and was not run.

## Shadow eye switch and obsidian buttons

- ToggleSwitch is now the shadow eye: the whole switch is an almond eye drawn on a Canvas, so every switch in the app (GlassToggle, HubToggleRow, the camera row) changes at once. Off: closed curved lids with seven lashes. On: the lids spring open on the iris (accent colours, fibres, dark limbal ring), the pupil flares and settles, two light reflections, a red rim with a glowing upper lash line and a soft halo. Pressing an off switch opens it a crack (a peek), pressing an on switch squeezes the pupil and half closes the lids.
- While on, the iris glances around and blinks on its own (a short coroutine loop that stops when the switch turns off). Light reflections move less than the iris so the eye looks wet. Haptic tick on every change. No blur and no new strings; colours come from AppColors plus seven new Palette entries (EyeVoid, EyeVoidEdge, LidHigh, LidMid, LidLow, EyeLash, IrisPale).
- Touch area is 80 x 48dp (was 52 x 48). New files EyeSwitch.kt (state and animation) and EyeDraw.kt (drawing). Not compiled or tried on a device. check-comments and check-lines pass; check-function-lines still fails on SiteEditor.kt and EditorHero.kt, which were already over 40 lines before this change.
- Buttons: GlassButton and PillButton now use the obsidian button. Dark graphite-to-black pill with a light top edge and a thin rim. The primary (GlassButton primary = true, PillStyle.Primary) adds a crimson glow rising from the bottom and a glowing line along the bottom edge; the secondary stays plain; PillStyle.Ember is an obsidian pill with ember text and rim; PillStyle.Light keeps its pearl fill. Text and icons on the dark pill are fixed light colours, so they stay readable in the light theme. Every button now springs down to 96% while pressed. Signatures are unchanged, so all 100+ call sites change without edits. The old pillGlow halo is removed. No new strings. Not compiled or tried on a device.

## Pearl design, phase 3 (part 2): Camera

- Camera tab rebuilt from the A1 camera designs and wired into MediaScreen, replacing CameraScreen and its three cards. Hero: a 176dp preview card with the "what a site will see" chip, Wide / Tall chips and the kind and length of the video (CameraPreview.durationMs); empty state is a dashed Add box. Panel: a thumbnail strip (tap selects, long press asks to delete, dashed add cell), five round actions (mirror, rotate, zoom, repeat, speed; repeat and speed only for video, the lit ones show a red ring) and the "use instead of the camera" row with the switch and glowing edge.
- Delete confirmation sheet shows the thumbnail and says the original stays on the phone. New icons ZOOM, MIRROR and LOOP. The header add button now adds to the tab that is open. Strings added in both languages. Not compiled or tried on a device.

## Pearl design, phase 3 (part 1): Media and Sounds

- Media tab rebuilt from the A1 designs: title bar with the round add button, the sound hero (trim wave with white handles, mic state, 38sp time, Preview pill) over a glass sheet at 332dp holding the Sounds / Camera segmented control. New MediaScreen, MediaPanel, TitleBar (shared with the home header).
- Sounds: rows with the red dot and glowing edge for the sound in use, an adding card with the file name and a progress bar, a two-line error card with a close button, a dashed drop box for the empty state, the edit sheet (name, trim, volume, Done, Delete) and a delete confirmation that says where the mic moves to. Missing strings added in both languages. SoundsScreen was replaced by MediaScreen wiring.
- Sheets now draw over the whole screen including the dock through OverlayHost, provided by AppRoot. Removed an invalid import and split VolumeSlider to pass the function length check. The camera tab still shows the old screen inside the new sheet; its redesign is next. Not compiled or tried on a device.

## Pearl design, phase 2: home, open tab and browser layer

- Home rebuilt from Pearl.dc.html: brand header with a round add button, the ghost on the left over a red halo, a "continue where you left off" block (name sized by length through HeroName, account line, 46dp red Open pill), and a glass sheet from 300dp with a 1dp top rim holding a 4-column grid of 58dp pearl discs. An open site gets an Ember ring and a glowing dot; the last cell is a dashed Add. HomeHero, HomeBackdrop, HomeDraw and their tests were removed, as were the plural summary strings.
- Open tab rebuilt from Switcher.dc.html: sheet with the count in the title, "Close unpinned", a pill search field and 2-column 112dp cards (disc, site, account, 44dp close target, Pinned tag). The card of the account shown in the browser is filled red. Long press pins or unpins (PinStore, saved). OpenSites now lists accounts, knows the shown one, and lets BrowserActivity bind a closer so the tab can close an account from outside; the ghost and the quick bar open the Open tab through a tab request to MainActivity.
- Browser layer from Browser.dc.html: a 60dp floating ghost button with the open count (tap opens the Open tab, long press shows the quick bar) on the side opposite the floating mic (GhostSide), and a quick bar with five site discs plus a "+N" chip (QuickPick), with small Home and Reload buttons kept above it. Tests: OpenOps, QuickPick and GhostSide, OpenSites, HeroName, OpenCount digits. Not compiled or tried on a device.

## Pearl design, phase 1: foundation and navigation

- New palette from the design handoff (Ink 0A0A0B, card Graphite 151517, Crimson C8102E, Ember FF5464, text F4F2F3 / C9BFC2 / A8A3A6) in Palette and AppColors, with the light theme kept. Contrast tests extended for the dock and the cards. PLAN.md colour, shape and font sections rewritten to match.
- Type scale: hero 40, brand 28, title 24 semi-bold, badge 19 and badgeSmall 15 (all Reem Kufi), plus section 14, rowTitle 14, tab 12 and small 12 (Readex Pro).
- New components: SurfaceCard, HighlightCard (the red corner glow), SettingRow, SegmentedControl, ToggleSwitch (48x28), ScreenHeader with the drawn MascotMark, CountBadge, Mascot (the ghost picture, zerox_mascot.webp in drawable-nodpi), CardTitle, and a pill option on GlassField. GlassButton is now a pill with a 44dp minimum height, GlassToggle uses the new switch, AppShape gained Card, Hero, Track, Segment, Pill and Sheet.
- The dock now has four tabs: Sites, Open, Media, Settings. The Open tab shows the number of open accounts as a badge at the top corner of its icon (OpenCount, with tests) and has a first screen (OpenScreen) listing the open sites; the full switcher comes in phase 2. Strings added in both languages. Not compiled or tried on a device.

## Home: badge letters and the hero name

- A site named with the Arabic article (such as the self-check) showed the same letter on its badge as every other name starting with it. The badge now skips the article and shows the first letter of the word after it (badgeInitial, with tests).
- The big name on the hero card was set in Reem Kufi SemiBold, where the joined Arabic letters and the space between words ran together at that size. It now uses Readex Pro SemiBold like the other card names. Not compiled or tried on a device.

## Sharper badge icons

- The badge icon looked soft because the page script stretched every favicon (often 32px) to 256px, and Image drew it with the default low filter. icon.js now keeps the icon's own size (never above 256), IconFetcher tries up to four candidates and keeps the largest decoded one instead of the first, and IconStore treats an icon under 128px as not sharp so it is looked for again (stored icons are renamed icon3_ so the old stretched ones are dropped). A vector icon still wins when the site has one.
- The icon is drawn at 58% of the badge, with the high filter quality, inside a rounded square instead of a circle, so square app icons keep their corners. Not compiled or tried on a device.

## Content runs behind the dock arc

- The screens no longer stop at a straight line above the dock. AppRoot now lays the dock over the content, so the content shows right down to the arc and the arc is the only edge, on the home, media and settings tabs. A LocalDockInset (84dp plus the navigation bar) is added as bottom padding to the home, settings, camera and sounds scrolls, so the last item still stops above the highest point of the arc. The site editor keeps its own layout with no dock. Not compiled or tried on a device.

## Icons fetched on launch

- The home now pulls each site's icon in the background when the app opens, so a badge shows the real icon without the person ever opening the site. IconFetcher reads the site's page for icon links (SVG first, then the largest size, then apple-touch, then /favicon.svg, /apple-touch-icon.png and /favicon.ico), downloads the first one that decodes and stores it through IconStore. Only https sites without a fresh icon are fetched, once per launch, through ProxyRoute so the proxy and the VPN guard apply. Opening a site still refreshes its icon as before. Not compiled or tried on a device.

## System bars on the dark home

- With the light theme the home (always dark) showed dark status bar icons on a dark background, and the navigation bar icons under the dock were dark too, on every tab. The bars now take their icon style from what is behind them: light icons on the status bar while the home is shown, and light icons on the navigation bar whenever the dock is shown. The site editor, the lock screen and the other tabs' status bar still follow the theme. BarStyle holds the rule and BarStyleTest covers it.
- AppRoot reports what is on screen to MainActivity and resets it when it leaves the screen (for example when the lock screen covers it), so the lock screen keeps the theme's icons. Not compiled or tried on a device.

## Fonts: Reem Kufi and Readex Pro

- The app now ships two fonts (OFL, license texts in licenses/): Reem Kufi for the title style and the 0x00 wordmark, Readex Pro for everything else, including the letters inside the badges. Static files, not variable ones, because Android 7 ignores variable axes. About 0.5 MB added.
- Reem Kufi stays at 20sp and above: in a preview its isolated letters and short names were cramped and weak at 14sp and in the badges, so those use Readex Pro. PLAN.md font section updated. Not compiled or tried on a device.

## Home: sizes, colors, borders and shadows against the mockup

- Header: title weight 600 and line height 28.6, subtitle 12, logo ring (1px, 30% pink), halo breathing 0.7 to 0.45 over 6s with ease-in-out, drawn as a soft rounded square instead of a radial gradient.
- Recent cards: the first card is 218dp wide (the second takes the rest), its gradient now runs at 150 degrees along the CSS gradient line, eclipse centre moved 1dp to sit inside the border, glow is a soft disc (blur 12). Text sizes and colors follow the mockup (11.5, 22 semi-bold, 12, soft pink E4C9CD). The open dot has the 3px, 10px blur glow.
- Badges are now the mockup orb: radial fill (#1B1418 to #0A0608 at 38%, 36%), inset colored shade offset 5 to 6dp with a soft edge, 1px inner ring at 33%, and a drop glow (8dp down, blur 18). The initial is 37.5% of the badge, semi-bold, white.
- Cards and the grid get the glass top highlight (1px, 8% white) and the drop shadow (10dp down, blur 22, 35% black, clipped out under the card). The section rule fades out with the layout direction. The add tile is a dashed red ring with a red plus and a muted label "New site" / "موقع جديد".
- Screen: top padding 26dp, and the home ground is the vertical gradient #0E090C to #050405 at 65%. Blurs are drawn with stacked shapes and radial gradients, not blur filters, so there is no per-frame cost on old phones.
- Not matched: backdrop blur behind the cards, the IBM Plex Sans Arabic font, the press scale, and the site colors of the mockup (PLAN.md keeps its own table). Not compiled or tried on a device.

## Home: open accounts

- The home header now reads "N sites" and, when accounts are open, "N sites · K accounts open", with Arabic counting forms (one, two, few, many). It counts the account tabs that are open in the browser, not sites.
- The two recent-site cards show the account of that site ("Account N", from the account slot already chosen for it). The second card adds "Open" when that account is open, and the first card shows a glowing red dot in that case. Nothing is shown that is not real: a closed site shows only its chosen account.
- OpenSites now tracks site and account slot together, and the home recomposes when a tab opens, closes or switches account. Long-press to edit is unchanged and there is still no search field.
- Strings: home_count replaced by home_sites_*, home_open_*, home_open_tag and home_summary in both languages. New tests: HomeAccountTest and a case in OpenSitesTest. Not compiled or tried on a device.

## Eclipse home

- New home: header, two recent-site cards, a four-column grid and an add tile. Long-press a site to edit it. The search field is gone. Not compiled or tried on a device.

## Shadow dock

- The bottom bar is now a curved dock with three tabs: Sites, Media (Sounds and Camera) and Settings. Changing tabs slides the glow and a pair of eyes opens, blinks and fades. Not compiled or tried on a device.

## Proxy checker

- Settings has a new Proxy checker card. It checks one proxy, a pasted list or a text file, and keeps only the working ones. Press Paste or File, or type a proxy in the field, then Check.
- It reads host:port, scheme://user:pass@host:port, user:pass@host:port, host:port@user:pass, host:port:user:pass, user:pass:host:port, host and port separated by space, comma or semicolon, IPv6 in brackets, a type word next to the address, and JSON lists. Percent-encoded logins are decoded. Duplicates, comments and lines that are not proxies are skipped and counted. File text is read as UTF-8, UTF-16 (with or without a BOM) or single-byte text.
- A proxy counts as working only when it opens a tunnel to a real HTTPS host and gets the expected 204 answer with a valid certificate, so a proxy that hijacks or re-signs traffic fails. HTTP, HTTPS (TLS to the proxy), SOCKS4 and SOCKS5 are supported, with logins. When the type is missing it is detected by trying the likely ones for the port. A second host is tried when the tunnel is refused or the answer is wrong.
- The time shown is the whole round trip: DNS, connect, proxy handshake, TLS and the request. With 2 or 3 rounds the median is shown and a proxy that fails some rounds shows how many passed. Failures are counted by reason: timeout, refused, unreachable, no DNS, wrong protocol, login needed, tunnel denied, bad certificate, bad reply.
- It runs 25 to 200 checks at once with a per-proxy timeout of 5 to 20 seconds, so 10,000 proxies are fine; progress, the fastest eight and the counts update live, and Stop closes every open connection at once. Memory stays small because only working proxies are kept.
- Save working writes every working proxy, fastest first, and Save fast only writes those under the chosen limit (500, 1000, 2000 or 3000 ms) to a text file you pick, one scheme://user:pass@host:port per line. Use the fastest applies the quickest proxy the app can use (http, https, or socks5 without a login) as the app proxy.
- The check runs from the device directly, not through the app proxy, and does not start while the VPN guard is on and no VPN is active. Nothing is stored; the list and results are gone when the screen is left. Tests cover the parser, text decoding, export and fake HTTP and SOCKS5 proxies on the loopback. Not compiled or tried on a device.

## Accounts stay open side by side

- Switching accounts no longer recreates the activity, which reloaded every open site. Each account of a site now keeps its own live page. Pasting cookies still reloads that one account. Not compiled or tried on a device.
- The Ghost Android preset now picks a phone screen size, so the real one is not reported. Profiles saved earlier need the preset chosen again.

## Ghost screen size without a broken layout

- With Ghost on, the page is now laid out at the spoofed width (phone profiles: the screen width itself; desktop profiles: 1024), so innerWidth, CSS media queries and screen.width agree and the real width is not used. outerWidth and outerHeight are spoofed for phone profiles too. The height still follows the real window shape. Not tried on a device.

## Send as soon as playback ends

- A sound played into a recording started on the site itself, or into a video recording, is now sent when it ends; before, only runs started from the floating button on a voice recording pressed Send. Nothing is pressed during a call or over a typed draft. The delay before pressing Send went from 300 ms to 100 ms. Web test send-on-end.js covers it. Not tried on a device.

## Feed visible and lighter pages

- Hide feed is off by default, and a one-time fix turns it off on saved built-in sites, so pages no longer show empty gaps. The switch still works where a site has feed rules or custom selectors.
- The identity-spoofing scripts are no longer injected when no spoofing is on (about 95 KB of 260 KB per frame). In headless Chromium at 4x CPU slowdown this took the startup cost from about 32 ms to 24 ms. Not compiled or tried on a device.

## Links and page size

- Web links, including sign-in pages on other domains, now load inside the app instead of being handed to Android, which showed an "Open with" chooser and broke logins. The outside_blocked message is gone. Store links are still ignored.
- WebView now honours the page viewport (wide viewport with overview mode) and allows pinch zoom. Sites set to the desktop agent are laid out 1024 wide so the desktop layout fits the screen. Not compiled or tried on a device.

## Instagram browsing

- Instagram no longer has its own feed-hiding rules: they hid every post (article) and the Reels and Explore links, which broke browsing. New installs also start with Hide feed off for Instagram. Saved sites need no migration; the Hide feed switch now does nothing on Instagram.

## Camera picture controls

- The Camera tab has a new Picture card: Mirror (moved here from the source card), Zoom (1x, 1.5x, 2x, 3x), Rotate 90 degrees, and for videos Repeat the video and Playback speed (0.5x to 2x). Like Mirror, they apply when a site is next opened (the page reloads when a setting changes).
- The page script reads zoom, turn, loop and speed from the camera config. paint() rotates the source, fits it to fill the frame, then zooms about the centre and flips last, so the preview in the app matches what a site gets.
- With Repeat off the video stops on its last frame; the keep-alive that resumes paused videos now skips an ended one, so it is not restarted.
- The preview card applies rotation, zoom and mirror. The video label no longer says it repeats automatically, since that can be turned off.
- Settings are stored as one CameraLook value (CameraStore.look and setLook) and a change of any of them triggers the page refresh. Added CameraLookTest and web tests for rotate, zoom, loop off and speed.
- Web tests and check-all pass. Kotlin was not compiled here (no Gradle) and none of this was tried on a device.

## Camera source library

- The Camera tab now keeps up to 8 videos and pictures instead of one. Add as many as you like, and tap an item in the new Library card to make it the active source; the choice applies the next time a site is opened, like the other camera settings. The Library card shows once there are two or more items, each with a small thumbnail and a check on the active one.
- Remove deletes the active item and the next one becomes active; removing the last one turns the substitute camera off. A full library says so instead of failing silently.
- Existing installs keep their current file: it is moved into the library on first launch and stays active.
- Priming a page now sends the bytes of the item it asked about, so a switch made while a page is loading cannot push the wrong file under another id.
- CameraStore is split into CameraStore, CameraImporter, CameraIndex and CameraModel to stay under the file limit. Added CameraIndexTest.
- Web tests and check-all pass. Kotlin was not compiled here (no Gradle) and none of this was tried on a device.

## Mirror option for the camera

- The Camera tab has a Mirror the picture switch. It flips the picture left to right, like a front camera, and applies when a site is next opened (the page reloads when the setting changes, like the other camera settings). The page script reads mirror from the camera config and flips the canvas before drawing.
- The too-large message said 12 MB after the limit became 24 MB; both languages now say 24.
- Not compiled here and not tried on a device.

## Reload button

- The open sites panel (the chip with the number, top right of every site window) now has a Reload this page button above Home. It calls the same reload the failed screen uses and clears the failed state. Not compiled here and not tried on a device.

## Mic track details

- The substitute mic track now reports label Default, deviceId, groupId, sample rate, channel count and the echo, noise and gain flags, with a capabilities range and a no-op applyConstraints. Calls (Telegram Web A group calls included) read these to match the track to the device list.
- Telegram Web has no round video message recorder (confirmed by Telegram on its bug tracker), so live video there means calls. Web A has the better group video calls; the default Telegram site is still /k/ and the address can be changed in the site editor.

## Smoother mic sound

- The substitute mic context now runs at 48 kHz when the site asks for no rate (the rate Opus and most call stacks use), so the browser no longer resamples a 44.1 kHz context, and uses the interactive latency hint instead of playback, which cuts the buffering delay in calls.
- A limiter (threshold -3 dB, 20:1, 2 ms attack) sits before the stream, so a gain above 1 no longer clips hard.
- A very quiet noise floor (about -68 dBFS, inaudible) keeps the stream from being pure digital silence between sounds, which some sites read as a dead or muted mic.
- Web tests and check-all pass. Not tried on a device.

## Live video and call gaps

- With a proxy on, WebRTC is no longer deleted: calls and live video work and the peer connection is forced to relay-only (no host or server-reflexive candidates, so the real address is not exposed). The WebRTC block switch still deletes it. GhostProfile sends rtcRelay for the proxy case.
- A video request with no sound and no camera media now gets a black stream like video with sound, instead of a NotAllowedError.
- Camera video limit raised from 12 to 24 MB. A video is accepted only if the device has a decoder for its codec (HEVC files the phone cannot decode are refused at import instead of failing in the page).
- Telegram adapter: Web A fallbacks for the record and send buttons (main-button, aria-label).
- Not compiled here, not tried on a device.

## Live video fixes

- A video camera source that the system pauses (audio focus loss, WebView pause and resume) is now resumed from the frame loop, about once a second, so a live video no longer freezes on the last frame. A video error after start reloads and replays the source, up to three times.
- Frames are skipped until the video has data and a failed draw no longer stops the frame loop.
- The camera track now reports what sites read: label Camera, deviceId default, groupId, facingMode user, current width, height and frame rate, and a capabilities range. Before, a site that matched the track to enumerateDevices or read facingMode found nothing.
- The video element sets preload and playsinline.
- scripts/web-tests/camera.js covers the resume, the error recovery and the track metadata. Not compiled here (no Kotlin was changed) and not tried on a device.

## Icons instead of words

- Second pass: the icon set is now 45 icons, generated from one source (scripts/icons/icons.py, run scripts/icons/gen.py to rebuild AppIcon, IconPainter and IconShapes1 and 2, and to draw the preview sheet). New: Theme, Sun, Moon, Lock, Move, Bell, Shield, Globe, Gauge, Download, Archive, Cookie, Image, File, Arrow left and right, Minus, Open, Chevron, Send, Warn, Shuffle, Wide and Tall.
- Every card in Settings now has an icon beside its title (SectionTitle), and so do the switcher, accounts and replay panels. Theme choices show a moon, a sun and a half circle. The plus and minus steppers, move earlier and later, back, send, open, clear, apply, backup, restore, new identity and the camera and sound pickers all carry an icon. IconSetTest checks that every icon has a shape and a dispatch entry.

- Eleven new line icons in the same stroke style as the nav icons: Ghost (the hooded ghost of the app icon, with two ember eyes), Sites (stacked windows with an ember dot), Replay (loop with a play mark), Record, Play, Pause, Stop, Retry, Trash, Import and Export. They live in IconPainterMore.kt.
- GlassButton takes an optional icon and an iconOnly flag (the text becomes the accessibility description). The three chips in a site window are now icons: accounts (ghost with 1/5), open sites (windows with the count) and replay (loop only).
- Replay controls (pause, resume, stop, dismiss, edit, delete, remove) are icon-only; record, play, save, cancel, close, import, export, retry, delete site and the rest keep their word next to an icon.
- Not compiled here and not seen on a device.

## One window for all sites

- Opening a site no longer opens a new window or a new card in the recents list. BrowserActivity is now a single window (launchMode singleTask, documentLaunchMode removed) that keeps every opened site as a tab: each tab has its own WebView, controller and page chrome, so its page, scroll and call state stay as they were when you switch away. Opening a site that is already open just brings its tab forward (and loads the link if one was given); a site edited since it was opened is rebuilt.
- The Open sites chip switches tabs inside the window instead of starting another activity. Home brings the launcher forward. Back inside a site goes back in its page, then closes that tab and shows the previous one; with notifications on it returns Home and keeps the tab alive, as before. A tab whose WebView process dies closes only that tab.
- Only the shown tab is resumed; the others are paused as before (kept running only when notifications are on).
- TabWindowTest guards the manifest. Not compiled here and not tried on a device.

## Device test fixes

- A thin load line now runs along the top of every site window while a page loads (PageChrome reports progress, LoadProgress holds it, BrowserScreen draws it in the accent color).
- Open in app: links that leave the page for an app are no longer swallowed silently. An intent: link loads its browser_fallback_url, or the https address it wraps, when that address belongs to the site (once per page, so a loop is not possible); other app schemes and Play Store, App Store, Branch and Adjust pages are refused in every frame, and an unsupported scheme error no longer shows the failed screen. AppLinks holds the parsing and is covered by AppLinksTest.
- The built-in Messenger, Discord, TikTok, Reddit and LinkedIn sites now use the desktop agent like WhatsApp, Snapchat and Slack, so they stop serving the get the app wall. SiteFixes applies this once to sites already saved by an older version (only built-in sites on the plain mobile agent) and never touches custom sites or a custom agent.
- Built-in sites no longer block video by default. The old default answered every mp4, webm and stream request empty, which broke Telegram stickers, GIFs and video notes and made the page flicker. SiteFixes lifts it once on saved built-in sites that still have exactly the old rules; images, feed and ads rules are unchanged and every rule can still be switched on in the site editor.
- WebView darkening is set explicitly: algorithmic darkening is off and only a theme the page ships itself is used, so pages are no longer recolored on top of their own colors.
- Voice: when a recorder starts after the sound is already playing, the old playback is now faded out before the recorder starts (6 ms ramp, no hard gain cut) and the restart waits for the fade. Measured in Chromium with a late MediaRecorder: the leftover 30 ms tail before the cut is gone. Stopping a sound anywhere else fades the same way, so there is no click.
- Not compiled here and not tried on a device; scripts/check-all.sh and scripts/web-tests pass. The audio hint is unchanged (playback): no dropouts were seen in desktop Chromium for either hint, so it was left alone.

## Calls with processed sound

- A peer connection sending any live audio now counts as a call, so noise suppression or other Web Audio processing no longer makes the floating mic press Send.
- The substitute mic resumes its audio context if the system pauses or interrupts it while the mic is open.
- Not tried on a device.

## Mic fixes

- During a call (our track on a peer connection, sound asked with picture, or a mic open in a trusted frame) the floating mic only plays the sound and presses nothing.
- A mic open in a trusted frame counts as live, so semi-automatic plays into it. getUserMedia on MediaDevices.prototype and the legacy navigator calls go through the substitute stream.
- A second press while a run or a sound is going is ignored. An auto send is reported only when the mic closes or the send button goes away, otherwise it is reported as unconfirmed. Manual mode asks for an open mic. A drop to semi-automatic or manual is shown on screen.
- Not compiled here, not tried on a device; scripts/web-tests/mic-call.js runs in Chromium.

## Camera in video calls

- A call asking for sound and picture no longer fails: the sound side is the same substitute stream as voice calls, the real microphone is still never used. With the camera off, such a call gets a black picture and the substitute sound.
- Cloned tracks keep the picture and the sound alive until the last one stops. Changing or switching off the camera file reloads the site page on return. Waiting for the file follows transfer progress. Trusted frames get the file from the top page.
- Picture size follows width, height, aspectRatio, min, max and applyConstraints, and is portrait by default on a tall screen. The camera is listed and reported as granted. A live camera keeps the screen on and the page running. A video file sends its own sound when the sound is asked for in the same or an earlier request. HEVC files are accepted.
- Not handled: facingMode (one file), calls opened in a new window. Not compiled here, not tried on a device; scripts/web-tests/camera.js runs in Node with stand-in browser objects.

## Device catalog for the Ghost

- New Device catalog in the Ghost card: 64 ready devices in eight files under assets/zerox/devices (Dell, HP, Lenovo, ASUS, Acer, Apple, Microsoft and Generic), each marked Professional or Mid-range. Pick a tier, a maker and a device, and the system, browser identity, cores, memory, screen, pixel ratio and graphics card fill in together. Changing any field afterwards makes the device manual.
- A device is a preset: it works per site, survives New identity and the automatic rotation, and is saved in the exported identity file. A file with a broken entry loses only that entry.
- The Ghost profile has a new graphics card field. A device sends its own WebGL renderer, vendor, limits and WebGPU adapter instead of a random card for the system. It can also be typed by hand, in the shape Chrome reports (ANGLE (maker, name ...)); other text is ignored, and a card of another system is flagged.
- Manual specs: new pixel ratio and graphics card fields, and the memory field now accepts 0.25.
- Specs are the usual factory values of each model, not checked against real machines. Not compiled here as an app; the ghost unit tests and the Chromium checks were run, the new screens were not seen on a device. ghost-clock.js already failed before this change.

## Open links from other apps

- 0x00 now appears in the Android "Open with" list for https links to the sites it knows: Instagram, Messenger, Telegram (t.me too), WhatsApp (wa.me too), Discord (discord.gg too), X and Twitter, Snapchat, TikTok, Reddit, Slack and LinkedIn. It never takes over links by itself; the person picks it, or picks Always.
- A small invisible LinkActivity finds the site in the list that owns the host (LinkRoute, using the same family rules as navigation) and opens that site's window on the link. If the site window is already open it loads the link there instead of starting over. Only https links without a user name are accepted; a link whose host belongs to another site, or to none, is refused with a message.
- BrowserActivity checks the link again against the site before loading it, so a forged address passed to it cannot send a site window anywhere else.
- Not compiled here and not checked on a device; the Open with entries should be tried with a real link from a messaging app.

## App lock

- New App lock card at the top of Settings: Lock with a PIN (4 to 8 digits, asked twice), a choice of how long you can leave before it asks again (at once, 1, 5 or 15 minutes), Change PIN (asks for the current one) and turning it off (also asks for the current PIN).
- The PIN is stored only as a salted PBKDF2 hash in its own preference file, which Backup never includes. After 5 wrong tries the wait grows from 30 seconds up to 15 minutes, and survives a restart of the app.
- A full-screen lock sits over both the launcher and every site window (LockGuard) and takes over Back. LockGate counts visible windows so moving between 0x00 windows does not lock; the lock returns when the last window has been away longer than the chosen time, and always after the process restarts. While the lock is on, windows are marked secure, which blanks the recent apps preview and blocks screenshots.
- The PIN pad is drawn inside the app, so no keyboard is involved. No biometric prompt: that needs the USE_BIOMETRIC permission, which the permission check forbids.
- The page of a site keeps running under the lock screen, and notifications can still show their text. A forgotten PIN cannot be recovered; clearing the app data is the way back in.
- Not compiled here and not checked on a device.

## Downloads history

- New Downloads card in Settings: every file saved from a site is listed with its name, the site, the size, the time and its state (Saving, Failed or the size when done). Done files have an Open button that hands the saved document to whichever app can view it, and every finished entry can be removed; Clear finished empties the rest. Up to 50 entries are kept.
- Downloads writes the entry when the save starts and finishes it from the writer thread, counting the bytes actually written. The save dialog now asks for persistable access so Open still works after a restart. Only the site name, file name, type, size and the document address are stored; the original download link is not, because links often carry tokens.
- Entries left in the Saving state by a process that died are marked Failed at the next start (ZeroApp).
- Not compiled here and not checked on a device.

## Backup and restore

- New Backup card in Settings: Save backup writes one 0x00-backup.zip through the system file picker (backup.json plus every sound file); Restore backup reads it back after a second confirming tap.
- backup.json holds the preference files for sites, theme, floating button, Ghost, macros, performance, notifications, sounds and the VPN guard, each value tagged with its type. Proxy settings and the proxy secret are never exported, and neither are logged-in sessions or cookies.
- Restore is strict: only the listed preference files, a version and format check, at most 300 entries, 4 MB for the JSON, 8 MB per sound, 96 MB in total and sound names of letters, digits, dash and underscore only. Everything is read into a staging folder first; nothing changes unless the whole file passes. Work runs on a background thread.
- After a restore the app must be closed and opened again, because settings are cached in memory.
- Not compiled here and not checked on a device.

## Several sites open at once

- Each site now opens as its own document in the recents list (documentLaunchMode intoExisting, one zerox://site/ID address per site). Opening another site no longer rebuilds the first one, so its page, scroll and call state stay as they were; opening the same site again returns to its existing window.
- A new Open sites chip at the top end of the browser shows how many sites are open and lists them. Tapping one brings it to the front, and Home returns to the launcher. OpenSites counts instances so a recreated window does not drop its site from the list.
- Cost: every open site keeps its own WebView in memory. Sites close with Back as before. Not compiled here and not checked on a device; document launch mode with Notifier's CLEAR_TOP intent should be tried on a real phone.

## More default sites

- Five new default sites: Snapchat (web, desktop identity), TikTok, Reddit chat, Slack (desktop identity) and LinkedIn messaging. Each has an English and an Arabic name, a badge colour from the fixed table, and a related-hosts entry in SiteFamily so its own CDN hosts are not treated as foreign.
- New installs get them in the seeded list; an existing list gets them through Restore default sites (SiteList.withMissing).
- No adapter selectors were added for them: their voice buttons were not checked on a live page, so the generic discovery path is used until an adapter is verified. Not compiled here and not checked on a device.

## App icon - hooded ghost in vector XML, notification silhouette

- New launcher icon drawn fully in VectorDrawable XML (no PNG anywhere): ic_launcher_background (Ink to Graphite with an Ember aura and a vignette) and ic_launcher_foreground (the hooded ghost with an Ember rim light, a cool right rim, glowing eyes and three droplets). Soft light is built from gradients and stacked strokes because VectorDrawable has no blur. Gradients in vectors need API 24, which is the minSdk, so no build-time PNGs are generated.
- The figure sits inside the 66 dp safe zone of the 108 dp adaptive canvas, so circle, squircle and rounded square masks never cut the hood or the face.
- mipmap-anydpi-v26/ic_launcher.xml now uses the new background drawable and adds a monochrome layer (ic_launcher_monochrome) for themed icons on Android 13 and later. mipmap-anydpi/ic_launcher.xml (API 24 and 25) stacks the same two drawables.
- Notifications used the old colored foreground as the small icon, which Android paints as one flat shape. They now use ic_notification, a white silhouette with the face cut out and the eyes kept, and setColor with the new notification_accent color (Ember).
- scripts/check-all.sh passes. Not compiled here (no Android SDK) and not checked on a device; the look was checked through an SVG rendered from the same shapes and values.

## Replay - requests mode, page side (first slice)

- New page scripts: replay_tok.js (finds where each token, nonce, id, timestamp or secret in a request came from and keeps only that source, never the value), replay_reqrec.js (recordReq and stopReq: records same-origin fetch and XHR with method, URL, headers, body, status and a short preview, skips cross-origin and binary bodies) and replay_req.js (playReq: rebuilds each request from live sources, retries once after 401/403/419/422 with a refreshed page, honours Retry-After, pauses for secrets and challenges, stops on login redirects, checks the status class and the recorded success flag).
- Sources handled: meta tag, readable cookie, form input, earlier response (header or JSON path), localStorage and sessionStorage (also with a Bearer prefix and JSON paths), page HTML regex, generated uuid, hex, epoch seconds and milliseconds. Passwords and card fields are manual bindings. An unfound Authorization value marks the request as unbound.
- Not done yet: the Kotlin side (Macro kind, messages req and reqProg, store, export v2, confirmation card, editor and panel), request signing formulas, page-native fallback, ETag handling, GraphQL persisted queries. Tests: scripts/web-tests/replay-req.js (20 checks). Kotlin untouched except the script list in HookScript.kt; not compiled, not run on a device.

## Replay - more reliable playback

- The player now waits for an element to stop moving and to be uncovered before a click, tap, input or select, waits for the page to go quiet after a click, tap or key, and wakes on DOM changes instead of plain polling. Retries back off, and later attempts also try partial text and single attribute matches before the screen position. A new failure reason, blocked, tells an element that exists but stays disabled or covered from one that is missing (English and Arabic text). Tests added in replay-play.js. Kotlin not compiled and not run on a device.

## Replay - record and replay macros per site

- A Replay chip at the top corner opens the macro list: Record, Play, Edit, Delete, import from and export to the clipboard (format 0x00-replay v1, only macros of the current site are imported, ids are always new). Up to 30 macros per site, 1000 steps, 200 network entries.
- Recording captures clicks, taps, typing, selects, scrolls, keys and page changes. Passwords and payment fields are never recorded: a manual step pauses playback until Resume. Replay simulates the UI only and never resends requests; the network log is for display.
- A Compose indicator (not in the page) shows REC or progress with Pause, Resume, Retry and Stop. A macro that visits domains outside the site asks first. Nav steps outside the site family are refused.
- Two way channel MxReplay (WebMessageListener, main frame only). The Kotlin session survives page loads: recording continues, playback resumes at the right step, paused or failed runs replay from the index on Resume. No new permission or dependency; the page stays resumed and the screen on while a session runs.
- Optional real touch taps per macro (MotionEvent through the WebView).
- Daily schedule: design only, see REPLAY.md. Tests: ReplayJsonTest, ReplayOpsTest, ReplaySessionTest, ReplaySessionExtraTest, ReplayRecordingTest, ReplayScheduleTest, ReplayStoreTest, scripts/web-tests/replay-rec.js and replay-play.js. Kotlin not compiled and not run on a device.

## Accounts - three slots per site, paste cookies

- Each site has three account slots, each with its own WebView profile (cookies and storage). Slot 1 is the profile the site already used, so its session is kept; slots 2 and 3 start empty. A chip at the top corner of the page opens the switcher, and switching rebuilds the WebView (Activity.recreate, slot read in WebPool.take; slot views are never pooled). Downloads and Ghost worker fetches take the cookies of the slot on screen. Without MULTI_PROFILE only slot 1 works, a message says so, and no fallback shows another account. A slot that cannot be built resets to slot 1 with a message.
- Paste cookies per slot: Netscape format (also #HttpOnly_ lines) or name=value; name2=value2. Only cookies inside the site's own registrable domain are kept, malformed lines are skipped silently, expired ones are skipped, and the number accepted is shown. Saving clears the cookies of that slot only (on the shared default jar only this site's visible cookies are expired), adds the valid ones, and reopens the site in that slot. The pasted text is held in memory until Save or Cancel and is never stored. Session cookies get a 30 day life so a login survives a restart.
- Identity change clears every slot of every site: the switcher and the Ghost card now say so.
- Tests: CookieParseTest, AccountSlotsTest. Kotlin not compiled and not run on a device.

## VPN guard - drop handling and leak paths

- Open page is closed when protection is lost; service worker requests refused; WebRTC off and outside links blocked while on; adapter update skipped when unprotected or proxied. Not compiled, not run on a device.

## VPN guard

- On by default: with no VPN interface and no active app proxy, page requests and Ghost/download fetches are refused. Switch in Settings. No new permission. Not compiled, not run on a device.

## Ghost - fixed location and country

- Choose a country or type latitude,longitude; pages get that position. "Refuse location requests" wins. Test: scripts/web-tests/ghost-spot.js. Kotlin not compiled, not run on a device.

## Notifications - permissions.query agrees with Notification.permission

- With app notifications on, permissions.query for notifications now answers granted, like the Notification shim. Test: scripts/web-tests/notify-permission.js. Not run on a device.

## Ghost - WebRTC no longer bypasses the proxy, candidate stats cleaned

- With the proxy switched on, new page scripts remove WebRTC even when the Ghost is off (calls inside sites stop).
- With "hide local addresses" on, getStats() no longer reports local host candidate addresses.
- Tests: scripts/web-tests/ghost-rtc.js. Kotlin not compiled and not run on a device.

## Ghost - canvas noise that agrees with itself, identity change with a clean session

- Found with a probe: the canvas noise was applied again to an image that was already noised, and its positions depended on the size of the area read. A page that read a canvas, exported it with toDataURL, decoded the image and read it again got different pixels (real hardware gives the same ones), and a part of a canvas disagreed with the same part of the whole. New noise (ghost_noise.js) is keyed to the absolute pixel position and writes a fixed value into the lowest bit instead of flipping it, so applying it twice changes nothing; which pixels are candidates ignores the lowest bit, solid areas are still never touched (only edge pixels with full alpha, one step at most). getImageData, toDataURL, toBlob, convertToBlob and WebGL readPixels (rows counted from the top, as the canvas is) now agree. Only the outer ring of pixels of a partial read can differ from a full read, because an edge needs a neighbour inside the area. The cost is now proportional to the rows read, not the pixels.
- Identity change now clears cookies and storage of every site at the same time (new GhostRotate, uses ClearSession), so a site never sees the same cookie with new canvas, audio and graphics values, the temporal inconsistency that bot checks look for. New switch under the rotation choices to keep the sign-ins instead (default: clear); texts in English and Arabic. GhostStore.rotateClears.
- Tests: new scripts/web-tests/ghost-noise.js (repeat, toDataURL round trip, OffscreenCanvas, sub-rectangle interior, solid fill pure, one-step difference, other seed, WebGL repeat). All web tests and check-all pass. Kotlin not compiled here; not run on a device: check that the clearing at start and on return to the browser screen leaves a signed-in page in a sane state.

## Ghost - consistency first: the phone keeps its real hardware, computers are a conscious choice

Item 5 of the research (claiming a computer on a phone is fragile) cannot be fixed in JS: the graphics chip can be timed, fonts and emoji are the phone's, and a classifier can compare the claimed values with the user agent. So the app stops walking into those contradictions by default instead of hiding them.

- The "Android phone" preset no longer writes cores, memory, screen size, pixel ratio or colour depth: they stay the phone's real values, so there is nothing to compare with the graphics chip, the timing or the user agent. (GhostPreset lists may now be empty; apply leaves the field at 0 = not overridden.) The fake graphics card was already limited to computer systems, so a phone keeps its real one.
- "Random" now only picks phone identities (GhostPresets.coherent). Before, four of five choices were computers, so the default identity was the weakest one. A computer preset has to be chosen by hand, and the existing per-site choice makes it a per-site decision: phone everywhere, computer only for a site that needs it.
- New warning GPU next to FONTS for any computer system (the card text says why: the chip can be timed and cannot be made to look like a computer card; the fonts text now says fonts and emoji). GhostConflict.UNFIXABLE lists the two that no setting removes.
- GhostPresetsTest: the old test required no conflicts for computer presets, which FONTS made impossible; it now ignores UNFIXABLE. New tests: random never picks a computer, the Android preset keeps every real value and sends none of them, computer presets still vary by site, GPU warning. Strings in English and Arabic. check-all passes; Kotlin not compiled here.
- Not done on purpose: a "claimed GPU" for phones, and anything that tries to hide GPU timing; both would add a mismatch rather than remove one.

## Ghost - touch looks like a mouse, computer-only interfaces

- New ghost_input.js (computer systems with the touch option on): PointerEvent reports pointerType mouse, pointerId 1, width and height 1 and the mouse pressure (0.5 while a button is down, 0 on pointerup and click) for events that really come from a finger; InputDeviceCapabilities.firesTouchEvents is false; touchstart, touchmove, touchend and touchcancel are stopped by a passive capture listener on the window before any page or inline handler sees them (works in frames too). Together with the existing matchMedia, ontouch* and createEvent handling, the first tap no longer shows a touch pointer. Not covered: the mouse events a tap produces still come in the touch order (no mousemove before the press) and the tap position has no preceding movement; pages that score pointer behaviour can still see that.
- New ghost_apis.js (computer systems, secure contexts, windows and dedicated workers; skipped when the interface already exists): PressureObserver (observe rejects with NotSupportedError, knownSources is cpu, takeRecords is empty), PressureRecord, HID, HIDDevice, HIDConnectionEvent, HIDInputReportEvent and navigator.hid. getDevices resolves with an empty list; requestDevice rejects with NotFoundError "No device selected." as if the chooser was closed, or SecurityError without a user gesture. The classes read as native code, refuse construction, and the rejections carry no frames of the Ghost. Phone systems get none of these.
- Tests: new scripts/web-tests/ghost-input.js (tap on a touch context with and without the option, the fake interfaces, a phone system, a Worker) and the script lists in ghost.js, ghost-frame.js and HookScript.kt. All web tests and scripts/check-all.sh pass. Not verified: the exact rejection text and error name of PressureObserver.observe on a computer without the sensor, the shape of navigator.permissions.query for hid (still the phone's answer), and nothing was run on a device. The Worker test runs against the browser's own interfaces, the fakes there are only exercised by the same code as in the page.

## Ghost - real client hint brand algorithm, core count never above the real one

- GhostBrands now builds the sec-ch-ua brand list the way Chromium does, seeded by the major version: the fake brand is "Not" + one of 11 characters (major % 11) + "A" + the next character + "Brand", its version is 8, 99 or 24 (major % 3), and the three brands are placed by one of six fixed orders (major % 6). Checked by hand against published headers: 110 gives Chromium, Not A(Brand 24, Google Chrome; 124 gives Chromium, Google Chrome, Not-A.Brand 99; 131 gives Google Chrome, Chromium, Not_A Brand 24. The old list always sent Not?A_Brand 99 first, which is wrong at almost every major.
- The full version is no longer major.0.0.0: GhostWeb takes the WebView's own full version from its metadata (the WebView and Chrome share the number) and uses it for sec-ch-ua-full-version and the full version list. It is used only when it starts with the same major and has four numeric parts, otherwise major.0.0.0 as before. The fake brand keeps x.0.0.0 like Chrome.
- hardwareConcurrency is now min(Ghost cores, real count), read before the getter is replaced, in pages, frames and Workers. Sites can find the real core count by timing growing numbers of Workers, so a larger fake number could be caught; a smaller one cannot. Preset values above the device's count (12 or 16 on a computer preset) therefore show the device's count.
- Tests: GhostBrandsTest (exact headers for 110, 124, 130, 131; three distinct brands for majors 100 to 160; full version rules); ghost.js checks the cap and that a lower count is kept, in the page and a blob Worker. Kotlin not compiled here and not run on a device: check sec-ch-ua and the Full-Version-List header on a real request (for example a header echo page) and that WebSettingsCompat accepts the new list.

## Ghost - automatic identity change, separate storage per site, match the proxy address

- Identity change on a schedule: Off, daily, weekly or monthly (Ghost card, Identity). GhostStore.rotateIfDue draws a new seed (and new values for a ready-made device) when a site is opened, or the browser screen comes back, after the time has passed; the choice stamps the time it was made, so nothing changes at once. GhostRotation.due is the pure rule (no change when off, with no stamp, or when the clock was set back).
- Separate cookies and storage for each site (Ghost card, Identity): each site gets its own WebView profile (androidx.webkit Profile API, name mx plus 16 hex digits of a SHA-256 of the site key), so cookies, local storage and caches are not shared between sites. It starts empty (one more sign-in) and applies the next time a site is opened. A WebView without MULTI_PROFILE keeps the shared storage and the card says so. Such a view is built fresh, never taken from or given back to the spare pool. Downloads and the Ghost worker fetches now take cookies from the profile of their own site, and "Clear session" in Settings clears every profile as well as the default one.
- Match time zone and language to the proxy (Proxy card): with the proxy applied, one request to ipapi.co goes through it, and the time zone and first language it reports are saved in the Ghost settings (GhostGeo.parse checks the zone against the installed list and the language against a tag pattern). Only the proxy address is seen by that service; nothing is asked while the proxy is off.
- Not done on purpose: WebGL limits and the extension list. The phone's values are lower than a desktop card's in several places, so claiming the desktop numbers makes pages that size buffers from them fail, and numbers written from memory would be a new mismatch; the card name still follows the system and the seed.
- Unit tests: GhostRotationTest, GhostGeoTest, SiteProfileTest, ProxyRouteTest (active). scripts/check-all.sh passes. Kotlin not compiled here and none of this was run on a device: check that setProfile is accepted on a fresh WebView, that a site keeps its login across restarts with the option on, that downloads from a signed-in site still work, and that Clear session empties every site.

## Ghost - desktop voices, UI locale pinned

- New ghost_voices.js: on a desktop system speechSynthesis.getVoices() lists desktop voices (Microsoft David, Zira and Mark on Windows; Alex, Samantha, Daniel and Victoria on macOS; none local on Linux) followed by the Google network voices, instead of the Android engine's list. The listed voices are real SpeechSynthesisVoice instances with no own keys and native-looking getters; an utterance that is given one reads it back and speaks with the default voice. Phone systems keep their real voices. Self check and Playwright (ghost-frame.js) cover it. visualViewport was never a contradiction (it matches the real inner size, which the Ghost keeps real); a check now guards that.
- The Ghost language still has to be the process default while a page is open, because Chromium takes Accept-Language of sub-requests from it, and with notifications on the browser screen stays alive while Home is shown. So the app UI is made immune instead: UiLocale pins the system language at start and AppText, GlassField and the home search field set it as the text locale (shaping, line breaking, font choice); the two hex escapes in AdapterScript and PageCss now format with Locale.ROOT; new scripts/check-locale.sh (part of check-all) fails any formatting without Locale.ROOT. Not seen on a device: check Home, Settings and Sounds while a site with another Ghost language is alive in the background.

## Ghost - client hint brands, window frame, media queries, GPU variety

- The sec-ch-ua brand list and navigator.userAgentData.brands no longer say "Android WebView" while the user agent says Chrome: with a spoofed system (or the desktop identity) the metadata now carries Not?A_Brand, Chromium and Google Chrome at the installed WebView's major version, and the full version is major.0.0.0 like the reduced user agent. New GhostBrands.kt, unit test GhostBrandsTest. The Self check page reports a WebView brand as a contradiction.
- outerWidth and outerHeight on a desktop system now follow the real inner size (outer width equals inner width, outer height is inner height plus 85) instead of the fake screen size, so the usual "outer minus inner is more than 160" developer-tools test no longer fires. Phone systems keep the real values.
- New ghost_media.js: matchMedia answers resolution, -webkit-device-pixel-ratio, device-width and device-height from the Ghost ratio and screen, and MediaQueryList.media returns the query the page asked (also for the pointer/hover rewrite of the touch option). CSS @media rules in style sheets are not covered.
- Desktop systems get window.chrome (app, csi, loadTimes) with native-looking text. The fake GPU is picked from a short per-system list by the install seed instead of one fixed card, so Ghost users no longer share one graphics card string. WebGL limits and the extension list are still the phone's.
- Self check: new rows for window frame and media (outer versus inner, window.chrome, resolution and device-width against the Ghost values, media text). New Playwright test ghost-frame.js; all web tests and scripts/check-all.sh pass. Kotlin not compiled here.

## Proxy - sign in, closed when it is down, no side doors

- Username and password for http:// and https:// proxies, answered through onReceivedHttpAuthRequest only for the proxy host (ProxyAuth, three tries per page). The password is encrypted with an Android Keystore AES-GCM key (ProxySecret); if that fails nothing is saved. SOCKS accounts are not supported by Chromium. Clearing the username removes both.
- Fail closed: with the proxy switched on and not applied (unsupported WebView, bad address, still starting), every request of the browser screen is answered with a 503 page that says so, instead of loading directly with the real address. ProxyCard turns the switch off again when applying fails, as before.
- Found while reading: Worker scripts fetched by the Ghost (GhostWorkers) and downloads (FileFetch) used a plain HttpURLConnection, which does not go through the WebView proxy, so the site saw the real address together with the cookies. Both now open through ProxyRoute (java.net.Proxy, SOCKS names resolved by the proxy, Proxy-Authorization for http proxies) and refuse to connect while the proxy is wanted but not active. AdapterUpdater still connects directly on purpose (it talks to the adapter host, not a site).
- Not verified on a device: the host string WebView passes for proxy challenges (the match accepts host, host:port and bracketed IPv6), Proxy-Authorization on the CONNECT of an https download, and DNS through SOCKS. Unit tests: ProxyAuthTest, ProxyRouteTest, ProxyUrlTest (split). Kotlin not compiled here.

## Ghost - per-site microphone group id and a fonts warning

- The fake default microphone keeps deviceId "default" (that is what Chrome reports) but its groupId is no longer the word "default": it is a 64-character hex value derived from the site origin and the user agent, stable for a site and different between sites, in enumerateDevices and in toJSON. New Playwright test device-ids.js. Still open: the fake device is a plain object, not a MediaDeviceInfo instance.
- The Ghost card warns when a computer system is chosen: sites can measure fonts and the phone has the Android fonts, which the Ghost cannot change. Unit test added in GhostPresetsTest. Not compiled here.

## Ghost - stack traces no longer show the wrappers

- The Self check page now reads the stack of errors thrown through wrapped functions (a getter and toDataURL called on a foreign object, Intl.DateTimeFormat with a bad locale, Function.prototype.toString on a non-function) and reports any frame that a native call would not have. The first run found a real leak: errors raised inside the wrappers listed the Ghost's own frames (Object.<anonymous>, get platform, Object.toDataURL, Object.toString).
- Fix in ghost_kit.js: every wrapper made by method, getter, setter, ctor and the shared toString now catches the error and rewrites its stack through K.mask, which drops the frames that have a line and column (the Ghost's own) and keeps the native ones. After the fix the stacks match the unwrapped browser for those cases. Remaining difference: an error thrown deep inside the Date wrappers (for example getHours on a non-Date) names the inner native call (Object.getTime) where the browser names Object.getHours.
- Playwright: ghost.js reports a plain wrapper that adds a frame. Not compiled here (JS only), not tried on a device; frame text on Android may differ from Chromium, so run the Self check there.

## Proxy for every site

- New Proxy card in Settings: one switch and one address (http://, https://, socks5:// or socks://, host and port, no password). It uses androidx.webkit ProxyController.setProxyOverride, so every WebView in the app goes through it; this is the only way here to hide the real public address, which the Ghost script cannot do. The address is validated before anything is applied (ProxyUrl, unit test ProxyUrlTest), the switch refuses to stay on when the WebView lacks PROXY_OVERRIDE or the address is rejected, and the status line shows the last result. The setting is restored at app start.
- The Self check page's headers button now also shows the public address a site receives (httpbin.org/ip).
- Not verified: whether DNS lookups go through the proxy (use socks5:// and check on a device with a DNS leak test), which schemes every WebView version accepts, and what happens to already open pages. If the proxy is on but cannot be applied at start, sites load directly; the card shows the status. Not compiled here.

## Ghost - turn WebRTC off

- New option "Turn WebRTC off" (profile field rtcBlock, sent as rtcBlock:true): RTCPeerConnection, webkitRTCPeerConnection and RTCDataChannel are removed from the page and from every adopted frame, so no address can leak through WebRTC. The older option only hides local host candidates and does not hide the public address; its hint now says so. In-site voice and video calls stop while it is on; voice messages are not affected. The field is saved, exported and imported with the identity. Unit test added in GhostProfileTest, Playwright checks in ghost.js. Not compiled here, not tried on a device.

## Ghost - identity screen, lie detection in the self check, browser tests

- The Ghost card has an Identity block: New identity (a fresh seed for the noise and the Random devices), Export and Import of a 0x00-ghost v1 JSON file through the system file picker (import is capped at 256 KB and refuses files that are not a Ghost identity). After an import the profile and the per-site device list reload at once. New file GhostIdentity.kt; GhostCard.kt wires it under the Identity label.
- The self check page now looks for lies: wrapped functions (native toString text, no prototype, length, name, Illegal invocation on a foreign receiver, no own toString or extra keys), own properties on navigator, screen, mediaDevices and permissions (the mic hooks on mediaDevices and permissions are shown as warnings, not contradictions), any __mx global, page versus blank and srcdoc iframe values, canvas stability (two reads and two exports equal, a flat fill stays flat), getHighEntropyValues and toJSON against platform, Intl locale against navigator.language, local Date values and offset against the Intl zone, and the Worker time zone and locale against the page. An optional button asks https://httpbin.org/headers and compares Accept-Language, User-Agent and Sec-CH-UA-Platform. The checks live in test/self_shape.js and test/self_lies.js.
- scripts/web-tests/ghost.js (Playwright): loads the Ghost scripts in the production order both as an init script and as a page script tag (so iframe adoption is exercised), simulates the __mxw Worker interception with a route, runs self.html and expects no contradictions, checks that a naive spoof is detected, and checks that every ghost script is ASCII. scripts/check-all.sh and scripts/run-web-tests.sh pass. Kotlin was not compiled here.
- Not tried on a device: whether shouldInterceptRequest is called for the Worker script on the installed WebView; what the LocaleList change does to the Accept-Language header (the header button on the self check page shows it); the service worker is installed once more because of the mark, after which it behaves as before.

## Gap fixes - desktop mode identity and repository checks

- A site set to the desktop browser identity (Ghost off) now claims the installed WebView's real Chrome major version instead of a fixed 130, and its Client Hints say Linux desktop, so the user-agent string and the sec-ch-ua headers agree. A custom identity text is left alone.
- BrowserController is back under 300 lines: the page script assembly, the mic call text and the camera priming moved to web/ControllerParts.kt without changing behaviour. The Camera screen's long function is split. The one-line doc comments the comment rule forbids were removed from seven files. scripts/check-all.sh passes. Not compiled here.

## Ghost - Client Hints from the WebView and the real browser version

- With the Ghost on and a system chosen, the WebView's own user-agent metadata is replaced (platform, platform version, architecture, bitness, model, mobile) through androidx.webkit, so the sec-ch-ua request headers and navigator.userAgentData agree with the chosen system in the page, workers and frames. The brand list and full version stay the real ones. The original metadata is kept and restored when a site is opened without a spoofed system (the WebView is reused).
- The preset browser identities no longer carry a fixed Chrome 130: they hold a placeholder that is replaced by the major version of the installed WebView each time a site opens, so the claimed version follows WebView updates. Identities saved before this change keep their old text until a preset is chosen again. Not compiled here; the feature needs a WebView that supports USER_AGENT_METADATA and is skipped otherwise.

## Ghost - time zone, ready-made devices, per-site device, more fields

- Time zone: the Ghost can set an IANA zone; Intl.DateTimeFormat, Date.getTimezoneOffset, the local date getters, toString and toLocale*String follow it. Setters such as setHours are not changed. Location: an option makes every location request and permission query answer as denied (no fixed coordinates).
- Ready-made devices (Windows laptop, Windows PC, Mac, Linux PC, Android phone, Random) fill system, browser identity, cores, memory, screen, pixel ratio and colour depth with values that fit each other; the variant is picked from the install seed. Each site can use its own device; Random per site differs between sites. Editing a field by hand clears the preset mark.
- New page fields (ghost_env.js, loaded before ghost.js): devicePixelRatio, colorDepth, outerWidth and outerHeight (the inner size stays real on purpose, so layout scripts keep working), connection values, a battery object, PDF plugins and mime types on desktop systems. An opt-in option hides touch events and the coarse pointer on desktop systems and may break touch in some chats.
- The card lists conflicts it can see (browser identity of another system, phone system with a big screen, computer with a phone screen, too many cores, odd memory, Arabic with a far zone). Nothing is blocked.
- Not done: fonts, speech voices and media codec lists. They cannot be changed without making new contradictions. Request headers, the network address and the TLS fingerprint are outside what a page script can change. Not compiled here.

## Self check page and Worker coverage

- A new built-in site, Self check, shows what a page and a Worker can read from the device (system, user agent, Client Hints, cores, memory, language, time zone, screen, touch, graphics card, WebRTC) and lists contradictions between them, such as a desktop system with touch, a page and a Worker that disagree, or a graphics card name from another system. With the Ghost on, every Worker and SharedWorker script now gets the same platform, cores, memory and language values put in front of it (ghost_worker.js, loaded before ghost.js). Service Workers are not covered. A Worker started this way runs from a blob address, so a worker script that loads files by relative path can fail; a page that blocks blob workers in its policy keeps the real values. Existing installs get the new site through Restore defaults. Not compiled here.

## Gap fixes - keyboard and downloads

- The keyboard no longer covers the lower fields of the site editor or the rename field in Sounds (the app root now follows the keyboard inset). A saved data link is decoded on the background save thread instead of the main thread, and a corrupt one ends as a failed save. Not compiled here, scripts/check-all.sh passes.

## Gap fixes - load failure, stale volume, rotation, import

- A page that cannot be loaded after the automatic retries (or fails with a non-retryable network error) now shows a dark screen with a message and a Try again button instead of the system error page; the screen clears itself as soon as a page becomes visible. A volume change made in the Sounds tab is now picked up by a browser screen that was kept alive in the background (the cached sound was reused with its old volume). The reused WebView no longer keeps the keep-screen-on flag from a finished session. The main screen no longer restarts on rotation, language, font or display-size changes, so a site being edited keeps its unsaved fields. Home says so when a search matches no site. A picked file whose type is not audio is first tried as a container with an audio track (also when the system reports a generic type) and falls back to a plain copy if the audio cannot be pulled out. Not compiled here, scripts/check-all.sh and scripts/web-tests pass.

## Hardening - third review pass

- The screen stays on while the mic is open or a sound is playing, so a screen timeout in the middle of an automatic send can no longer pause the page. Two compile-time risks found by re-reading the new code were removed: the audio focus request for API 26 and above is now annotated so lint does not flag it on minSdk 24, and the padding byte in WavCut is an explicit Byte. Not compiled here.

## Hardening - second review pass

- The page script inject.js (560 lines) is now four files that share one state object, in load order inject.js (config, state, helpers), engine.js (audio context, decoding, playback), transfer.js (chunked upload, frame messaging, arming) and hooks.js (getUserMedia, enumerateDevices, permissions and MediaRecorder hooks and the window.__mx API). The temporary shared object is removed from the page once hooks.js has run. HookScript and the web-test harness load them in that order. check-lines.sh now covers .js and .py too, so the 300 line rule applies to the page scripts.
- A site on a shared hosting domain (github.io, vercel.app, netlify.app, pages.dev and similar) is trusted for its own subdomain only, not for every site on that domain, when deciding who gets the mic, notification and download bridges and which links stay inside the app.
- Image blocking now also catches images whose URL has an odd extension (such as pic.php) by their Accept header, still leaving SVG alone. Video blocking now also covers numbered stream segments ending in .ts.
- Notifications from a page are limited to one every two seconds, the same text is dropped for 30 seconds, and a later notice for the same site no longer makes a sound again while the earlier one is still showing.
- versionCode is 100 plus the GitHub run number so each CI build can update the last one, and the build prints a warning when it falls back to a throwaway signing key. A corrupt sites or sounds list is kept as one of the last three dated backups instead of overwriting the single earlier backup. Not compiled here, the page scripts pass scripts/web-tests.

## Hardening - review pass

- Importing a video whose audio track is larger than 8 MB now stops while reading and reports too large, instead of writing the whole track to storage first and checking afterwards. The browser screen no longer restarts when the system language, font size, display size or layout direction changes, so the page is not reloaded and a recording in progress is not lost. A file chooser the page opened is answered with no selection when the browser screen closes, so the reused WebView is not left waiting for a reply. Not compiled here.

## Hardening - send button, background, preview focus, trimmed upload

- The automatic send step no longer presses "the first new button on the page". It presses a button only when it is named like Send (or remembered or learned from the user's own tap), or when there is exactly one new button in the chat box's own row that has no text, no label, no title and is not a link. Anything else, including several unlabeled buttons or one far from the chat box, ends the run with miss|send and the user sends by hand. The words that rule a button out now also cover share, forward, report, reply, edit, save, download, upload, photo, image, gallery, location, contact, poll, menu and more, with Arabic equivalents. adapters.json is version 2.
- When notifications are turned on, leaving the browser no longer calls WebView.onPause, so the page keeps running while the app is in the background. With notifications off it is paused as before. Whether the system keeps delivering them with the app in the background still needs a test on a real device.
- Sound preview now asks for transient audio focus, so music playing in the background pauses while a sound is previewed and resumes afterwards. If focus is refused nothing plays, and if another app takes focus the preview stops.
- A trimmed sound is cut before it is sent to the page. WAV files are cut by bytes with a rewritten header, other formats are cut without re-encoding by MediaExtractor and MediaMuxer, and if a format cannot be cut the whole file is sent with the range applied in the page as before. The page then transfers and decodes only the chosen part, under its own id so a changed range never reuses an older upload. The cut runs off the main thread.
- scripts/web-tests now runs in GitHub Actions as its own job (scripts/run-web-tests.sh, Playwright 1.63.0, one retry for timing noise), and send-guard.js covers the send button rules. Not compiled here.

## Hardening - safer automatic clicks and icons

- Automatic sending no longer touches the page when the chat box holds an unsent draft: the page answers draft, the app drops to the semi-automatic level without lowering the saved level, and the user taps the site's mic after clearing the text. Before this the layout guess could press the send button that replaces the mic and send the draft. A site icon larger than 512 px on a side is refused when saved and when read, so a page cannot hand the home screen a small file that decodes into a huge bitmap. The notification shim now has addEventListener, removeEventListener and dispatchEvent so sites that call them do not throw. Not compiled here, the draft guard is covered by scripts/web-tests/draft-guard.js.

## Hardening - signed adapter updates

- Remote selector updates are now accepted only when adapters.json.sig, fetched next to the file, is a valid ECDSA P-256 SHA-256 signature of the exact bytes under the public key baked in at build time (ADAPTERS_PUBLIC_KEY repository variable). With no key the updater stays off. A higher version number is still required, so an old signed file cannot roll the selectors back. scripts/sign-adapters.sh makes the key pair and signs the file. Not compiled here, the signing script was checked against Java verification.

## Hardening - stored data and imports

- A damaged saved list no longer wipes the user's data: one broken site or sound entry is skipped instead of voiding the whole list, a list where every entry is broken is kept as a backup (list_corrupt) before defaults are seeded, and the sound library reads the same way. A picked file with no audio track is refused at import instead of failing later in the page. Without the WebMessage listener (old WebView) the app no longer reports a false send failure from timers that can never be satisfied. Not compiled here.

## Hardening - sound transfer under load

- The sound is no longer pushed to the page in one burst on the UI thread. SoundPusher sends 96 KB chunks one at a time, waits for the page to confirm each one, pauses a few milliseconds between them, retries the whole upload up to three times when a chunk is rejected or no answer comes in six seconds, and joins or cancels overlapping uploads so two sends can never interleave. The page checks chunk order, total size and an Adler-32 checksum and refuses a broken upload, so a half-received or corrupted file is never decoded and played as noise; ready now means fully verified. The sound file is read on a background thread when the site opens. A failed transfer has its own message instead of the no-hook one. In the page script the audio context uses the playback latency hint for fewer underruns, the sound is decoded as soon as it arrives and decoding retries once, playback waits for the context to resume with a timeout, a watchdog resumes a stalled context and ends a playback whose end event never came, an older pending play is dropped when a newer one starts, and a MediaRecorder that starts on the fake stream after the sound already began makes the sound restart once so the first words are not lost. Main-frame network errors retry with a growing delay. The spare WebView is dropped when the system runs low on memory. Not compiled here, the page script is covered by scripts/web-tests/sound-integrity.js.

## Fixes after third review

- A page kept alive returns to automatic sending when reopened and picks up new floating button settings. A deleted site no longer notifies. Sound preview stops when the app leaves the screen. Safer cleanup after a lost renderer and when removing the mic listener. Not compiled here.

## Fixes after second review

- Unescaped apostrophes in three English strings (they would fail the resource build) are escaped. Frames get the sound and report mic events only from the site and its related domains. With notifications on, back keeps the site page alive behind the list. http site links are saved as https. Site icons are removed with their site and refreshed after seven days. Not compiled here.

## Site icons

- After a site is opened for the first time its own icon is taken from the page (SVG first, otherwise the largest PNG), rendered by the web engine at 256 px, cached per site and shown inside the badge ring. The letter stays when no icon can be read. Not compiled here.

- SVG icons are now also kept as XML and drawn as vectors on a Compose canvas. Plain paths and shapes with solid colours are supported; gradients, transforms, CSS and strokes fall back to the PNG.

## Downloads and notification permission

- Files can be saved from chats through the system save dialog (https, data and blob links, blob up to 32 MB), with no storage permission. A refused notification permission now shows an explanation and a button to the system settings. Background notifications after Android stops the app stay unsupported: WebView has no Web Push and a foreground service needs a permission the project forbids. Not compiled here.

## Fixes after review

- Attaching files in chats now works through the system picker (it did nothing before). Back no longer walks into the blank page or the previously opened site left in the reused WebView. A crashed or killed WebView renderer closes the browser screen instead of the whole app. A remote adapters file without the discovery section is rejected. Not compiled here.

## Stage 9 - Notifications, performance, release

- Settings has a notifications switch (off by default, asks for POST_NOTIFICATIONS on Android 13+). When on, the page Notification API and service worker showNotification are bridged to one Android notification per site, shown only while the browser is in the background and the app process is alive. Settings also lists the last open time per site. Version 1.0.0. Not compiled here.

## Stage 8C - Remote adapter updates

- On app start the adapters file is fetched in the background from the GitHub repository that built the APK (HTTPS only, 64 KB limit), checked for shape, and saved only when its version is higher than the one in use; otherwise the saved or bundled copy stays. To publish new selectors, edit adapters.json and raise "version". The repository must be public. Local builds without GITHUB_REPOSITORY do not fetch. Not compiled here.

## Stage 8B - Finding the mic and send buttons

- When the adapter's selectors miss, the auto run now looks for the buttons itself. It reads the page for buttons whose label, icon name or class says mic, voice or record (English, Arabic and a few other languages, with a list of words that rule a button out such as call, video, camera and delete), recognises an unlabeled mic by its Material icon path, looks in the composer next to the text field, and as a last resort tries the buttons at the two ends of the field's row, end side first. The best three are pressed one by one and the first that makes the site ask for the mic wins, so one stray tap on a wrong button is possible. After the mic opens it also looks at what appeared on the page to find a send button. The words and icon paths live in adapters.json. Selectors that worked are remembered per site, language and adapter version, with a success count, and forgotten after two failures in a row; a selector is also learned from the user's own taps when they press the site's mic or the button that ends the recording, and a button that disappears when typing starts is ranked as the mic. Auto start time allowed is now 16 seconds. Remote updates (8C) are next. Not compiled here, the scripts were run in headless Chromium on test chat pages (scripts/web-tests, needs Playwright, not part of check-all).

## Stage 8A - Adapters and auto send

- Each site now has an adapter in assets/zerox/adapters.json (mic, optional stop, send selectors, with the test page, Instagram, Messenger, Telegram, WhatsApp, Discord and X). The app passes it to the page and a new adapter.js picks the entry by site key, or by host for custom sites. Tapping the floating button on the top level runs the whole send alone: if the site's mic is already open it plays at once, otherwise it clicks the mic, waits for the site to ask for it, plays the sound into it, then clicks stop (if the adapter has one) and send. A missing mic or send button, or a mic click that never opens the stream, is reported and lowers the level. The second level arms the next mic open so the sound starts by itself, or plays at once if the mic is already open, with a hint to tap the site's mic; the third level is the old manual play. MicSession now holds an auto run open until the send click is reported, with its own timeouts. Discovery strategies (8B) and remote selector updates (8C) are next. Selectors are first guesses that need a run on each real site. Not compiled here, the script was checked in a Node simulation.

## Stage 7 - Floating button

- The floating button now remembers where it was left (kept as a fraction of the free area, so it stays on screen after a rotation or a keyboard), cannot be dragged past the screen edge with a 16 dp margin, and starts at the bottom end corner. Settings has a Floating button card with a live preview, size steps (42 to 78 dp, default 54), visibility steps (30 to 100 percent) and a reset of the position. The button shows four states from the mic session: ready, recording (mic open or sound playing, larger halo and a thicker ring), sent (check, shown for 2.5 seconds) and failed (cross), using only palette colours, with the state also spoken by accessibility. Check and cross icons join the design system. Not compiled here.

## Stage 6 - Sound library

- Sounds are now a library: any number of sounds, each with a name, size and volume (10 to 200 percent), one marked as in use. The Sounds tab lists them as glass cards with use, rename, volume steps and delete (second tap confirms). A video picked from the device has its audio track copied out with MediaExtractor and MediaMuxer (AAC or WebM for Opus and Vorbis) and only that track is stored; files with no audio or an unsupported format get a clear message, and the 8 MB limit applies to the stored audio. The old single sound is migrated into the library. The chosen volume is passed to the page and applied as the peak of the fade. Preview and trim: Each sound keeps its length, and a start and end chosen on a draggable trim bar (at least 0.3 s apart, shown with times) are saved with it; the audio file itself is never rewritten. A MediaPlayer preview plays just the chosen range at the sound's volume (capped at full volume) from the card or the edit panel, and stops at the end of the range, when stopped, or when the tab closes. The range is passed to the page with the volume, and the script starts the buffer at the offset for the chosen length, so the fade, the lead-in and the reported play length follow the trimmed sound. Lengths of sounds added before this are read once when the tab opens. Not compiled here.

## Stage 5 - Mic engine

- The injected script is rewritten. A silent lead-in and a short fade keep the first and last syllable from being clipped, the audio context follows the sample rate and channel count the site asks for (rebuilt only while no stream is live), the playing source is cut at its end and when the site stops its track, and auto stop can end the tracks too. The script reports open, close, play (with duration), end and error to the app through a WebMessage listener limited to the site's own origins, and frames inside the page work: a frame with an open mic asks the top frame for the sound and plays it into its own stream. Kotlin side: MicSession turns the reports into IDLE, OPEN, PLAYING, ENDED or FAILED, runs a timeout per step, and lowers the fallback level (auto, semi, manual) on each failure; the browser shows a hint when a send fails. MicConfig (lead, tail, auto stop, auto play) is passed to the script and is the hook for stage 7 and 8 settings. Not compiled here, the script was checked in a Node simulation.

## Stage 4 - Light browser

- Blocking rules are now enforced. Requests for images (never SVG), video (never audio) and known ad and tracker hosts are answered empty in shouldInterceptRequest, and the feed flag plus custom selectors become a display none stylesheet injected at document start, one rule per selector so a bad selector cannot void the rest. A main-frame link the user taps that leaves the site and its related login domains opens in the system browser, other schemes are ignored, redirects are left alone so sign-in keeps working. One WebView is pre-built when the app is idle, handed to the browser through a context wrapper and cleaned and returned on exit (blank page, history and memory cache cleared, document-start scripts removed), and dropped when the app goes to the background. Cookies are flushed on pause. Time to first visible page per site is recorded in PerfStore for stage 9. Not compiled here.

## Stage 3 - Design pass

- Site badge colours are now a muted set that fits the charcoal and crimson look (Crimson, Wine, Rust, Slate, Steel, Moss, Plum, Ash) and the badge is a glass circle with a coloured ring instead of a filled bright circle. Saved sites with older colours snap to the nearest muted colour when loaded. Not compiled here.

## Stage 3 - Launcher

- Sites are now data: name, icon colour, direct chat link, browser identity (mobile, desktop or custom User-Agent) and blocking rules (images, video, feed, ads, hidden CSS selectors), saved as JSON in app storage and seeded with the seven default sites. Home shows them as a searchable grid with an edit button per tile and a plus button to add. The editor screen saves, deletes (second tap confirms) and moves a site earlier or later; an empty list offers to restore the defaults. The browser reads the chosen site by id and applies its User-Agent. Blocking rules are stored here and enforced in stage 4. GlassField, GlassToggle and the pencil icon join the design system. Not compiled here.

## Stage 2 - Mic injection proof of concept

- WebView host (BrowserActivity, BrowserController, WebSetup) with a document-start script that replaces getUserMedia for audio with a stream built from an AudioContext, plus enumerateDevices and the microphone permission query. A chosen sound or video file is copied to app storage, pushed to the page in chunks and played into that stream by a draggable floating mic button. Home tiles open the test page and the chat pages. INTERNET is the only permission, the real microphone is never used. Not compiled here.

## Stage 1 - Foundation

- Project skeleton with two modules (app, designsystem), version catalog, GitHub Actions build with the project checks, release signing and arm64 split. Charcoal and dark crimson glass theme (Palette, AppColors, AppType, AppShape), canvas line icons, GlassCard, GlassBar, GlassNavItem and the accent edge. App shell with Home, Sounds and Settings tabs, English and Arabic strings. No permissions declared yet. Not compiled here.

## Ghost - phone model no longer leaks, WebGPU follows the fake card

- The mobile identity no longer starts from the WebView's own user agent (which kept the real model, Android version and Build tag on Android 16 and older, where WebView does not reduce it). It is now the reduced Chrome form for every phone: Linux; Android 10; K with Chrome at the installed major version and .0.0.0. GhostHints.PHONE_AGENT is shared with the Android preset.
- Client hints are now always set: with the Ghost off, or on without a system, the platform, platform version, model and the rest come from the user agent in use (Android 10 and model K for the phone agent, Windows, macOS or Linux for those agents, phone values for anything unknown), so Sec-CH-UA-Model, Sec-CH-UA-Platform-Version and getHighEntropyValues no longer give the real model. A custom user agent and a Ghost agent without a system are covered too.
- WebGPU: GPUAdapterInfo vendor and architecture (adapter.info, device.adapterInfo, requestAdapterInfo) now match the fake WebGL card picked for a computer system (nvidia turing or ampere, intel gen-9 or gen-12lp, apple metal-3, amd gcn-5), device and description are empty. Same rule as the WebGL card: only with the noise option and a computer system. Still the phone's: adapter features (no texture-compression-bc, has etc2 and astc) and limits, for the same reason as WebGL limits. The architecture names are from memory of Dawn and need a check against a real desktop Chrome.
- Unit tests added to GhostHintsTest; ghost scripts checked in a Node sandbox; scripts/check-all.sh passes. Kotlin not compiled here. On a device check navigator.userAgent, Sec-CH-UA-Model on a site that sends Accept-CH, and whether navigator.gpu exists at all in this WebView.

## Ghost - device details that gave the phone away

- New ghost_device.js, after ghost_media in the Ghost scripts. With a computer system: the JS heap limit in performance.memory is 4294705152 (desktop 64-bit Chrome) instead of the phone's; AudioContext baseLatency is a desktop buffer at the real sample rate (480 frames at 48 kHz on Windows, 256 on macOS, 512 on Linux); devicemotion, deviceorientation and deviceorientationabsolute never reach the page (a first capture listener stops them), window.orientation and onorientationchange are removed as on desktop Chrome, and Sensor start (Accelerometer, Gyroscope and the rest) fires an error event with NotReadableError "Could not connect to a sensor" without starting the real sensor; enumerateDevices keeps only the first camera, so a phone's front and back cameras show as one webcam.
- With any Ghost system, phones included: storage.estimate() and webkitTemporaryStorage.queryUsageAndQuota report a quota of 60 percent of a disk picked by the seed (256, 512 or 1 TB for computers, 128 or 256 GB for phones, 92 to 98 percent of the nominal size), usage stays real. The quota was a stable value that came from the phone's real disk.
- navigator.connection on a computer system now also drops downlinkMax and ontypechange, not just type. Battery and screen.orientation were already covered.
- Not changed on purpose: the AudioContext sample rate (the mic engine depends on it) and outputLatency (desktop values vary too much to pick one); canPlayType and MediaCapabilities, because both depend on the hardware decoders on either side and a made-up desktop table would be a new mismatch. Desktop Chrome may fire one deviceorientation event with null values; that is not imitated. The heap limit and latency buffer sizes are from memory and need a check against real desktop Chrome.
- Checked in a Node sandbox with stand-in classes (quota, heap, latency, sensor error, camera list, native-looking toString); scripts/check-all.sh passes. Not run in a WebView or on a device.

## Ghost - form factor and wow64 in the native client hints

- Review of what was listed as already covered (formFactors, wow64, maxTouchPoints, cores, memory, speechSynthesis voices): the JS side covers them whenever the Ghost has a system. But the Sec-CH-UA-Form-Factors and Sec-CH-UA-WOW64 headers come from the WebView metadata, and with the desktop identity (Ghost off, or on without a system) they kept the WebView's own values, so a Linux desktop agent could still go out with form factor Mobile.
- androidx.webkit 1.15.0 to 1.16.0 (stable since May 2026, minSdk 24 as before; none of the APIs removed in 1.16 were in use). GhostWeb now sets the form factor (Mobile or Desktop, following the hints) when the WebView reports USER_AGENT_METADATA_FORM_FACTORS, and wow64 false always, next to the other hints. UnsupportedOperationException from the metadata call is now caught like IllegalArgumentException.
- Still open: with the desktop identity and the Ghost off no Ghost script runs, so navigator.platform, maxTouchPoints, cores and memory stay the phone's under a desktop agent. Turning the Ghost on with a computer system covers them.
- scripts/check-all.sh passes. Not compiled here (the dependency upgrade needs a Gradle sync in CI), not run on a device.

## Ghost - hiding touch the way desktop Chrome does

- The hide touch option used to delete TouchEvent, Touch and TouchList, which desktop Chrome always exposes, and removed ontouchstart and the others only from window, so 'ontouchstart' in document or in an element stayed true. It now matches what Chrome hides when no touchscreen is found: the four ontouch handlers on window, Window, Document, HTMLElement, SVGElement and MathMLElement, document.createTouch and createTouchList, and document.createEvent('TouchEvent') (any case) throws NotSupportedError with Chrome's "The provided event type ('...') is invalid." message. TouchEvent, Touch and TouchList stay.
- Self check: the touch row now also counts ontouchstart on document and on the root element, createTouch, a working createEvent('TouchEvent') and a missing TouchEvent.
- Checked in a Node sandbox (constructors kept, handlers gone on every holder, createEvent throws only for TouchEvent and keeps a native-looking text and length 1); scripts/check-all.sh passes. Not run in a WebView; the exact error text is from memory of Chrome.

## Ghost - data: URL workers, worker location

- Workers and shared workers made from a data: URL ran without the Ghost, so a page could ask such a worker for platform, cores, memory or language and compare. A data: URL with a JavaScript MIME type is now replaced by another data: URL that runs the Ghost and then importScripts (or imports, for module workers) the original, so the worker keeps its opaque origin and the original code keeps its own URL and line numbers in stack traces. A data: URL with any other type is left as it was, since Chrome only runs importScripts on script types.
- Found on the way: in a blob: worker wrapped by the Ghost (and now a data: one), self.location showed the wrapper's URL, not the one the page passed. The original URL now travels with the Ghost settings (entry), and WorkerLocation href, protocol, host, hostname, port, pathname, search, hash and toString answer from it; the resource timing entry that importScripts leaves for the original is dropped from performance.getEntries, getEntriesByType and getEntriesByName.
- Still open: PerformanceObserver can still report that entry, and an error thrown while the original script first runs has one extra frame from the wrapper at the bottom of its stack.
- Checked in a Node sandbox (page side builds the data: wrapper, text/plain is left alone, worker side imports the original, location and entries match the original, cores come from the Ghost); scripts/check-all.sh passes. Not run in a WebView.

## Ghost - macOS audio buffer

- AudioContext baseLatency on a macOS system now uses a 128 frame buffer (128 / sample rate, 0.00267 s at 48 kHz) instead of 256. Chromium sets baseLatency to the hardware buffer, and the Chrome audio team gives 128 frames as the usual macOS buffer (10 ms on Windows, 96 frames on Android). Linux stays at 512 frames, which still has no source behind it.
- scripts/check-all.sh passes. Not run on a device.

## Crash on opening a site, lock, backup and language fixes

- BrowserActivity crashed on launch (NullPointerException in the constructor): Downloads built its DownloadStore from activity.applicationContext in a field initializer, which runs before the activity has a base context. It is now created on first use. A new unit test (ActivityInitTest) fails if a class in web/ reads the context in a field initializer again.
- BrowserActivity: resume, pause, destroy and new-intent no longer touch the controller before it exists.
- Lock: the wait after wrong PINs is stored against the uptime clock, so after a reboot a wait recorded on a long-running phone could last days. The remaining wait is now capped at 15 minutes (LockOps.remainingMs). Failed attempts are written with commit instead of apply, so killing the app right after a wrong PIN no longer erases the count.
- Backup restore: sounds from the backup are copied first and only then are the sounds that are not in the backup removed. Before, every sound was deleted first, so a failed copy lost them all.
- Language: with several sites open, closing one restored the system language for the others, and switching between sites left the last site's language active. The system language is now restored only when no site is open, and each site re-applies its own language when it comes back to the front.
- R8: keep rule for JavascriptInterface methods (none in use today).
- scripts/check-all.sh and scripts/run-web-tests.sh pass. Kotlin not compiled here, not run on a device.

## Deleted sites, mirrored photos, VPN check clock

- BrowserActivity: opening a site that was deleted (an old notification, a recent task) used to open the first default site instead, with that site's profile and cookies. It now closes.
- Camera: photos with a mirrored EXIF orientation (flip, transpose, transverse; common on front cameras) were imported flipped. They are now turned upright like the rotated ones.
- VpnGuard: the one second cache of the VPN check used the wall clock, so setting the clock back kept an old "connected" answer for as long as the jump. It now uses the uptime clock.
- scripts/check-all.sh passes. Kotlin not compiled here, not run on a device.

## Home - cloak reveal intro and a living Ghost

- After the eyes land, a red rim traces the hood, the cloak opens from the face, the sites card rises with a spring, the tiles flip in by diagonal and a light sweeps the card. The intro now ends at 4.75s (was 3.15s); a tap still skips it.
- The Ghost stays alive on Home: cloth mesh warp (drawBitmapMesh), breathing cloak, blinking, eyes following the finger, rising embers. Driven at about 30 fps, paused when motion is off or the window is not focused.
- The "Your sites" title is gone; the arrange hint and Done show only while arranging. The sites sit in a rounded card.
- Removed the wordmark glitch.

## Home - site icons and the top add button

- Removed the floating add button at the top; the add tile in the grid stays.
- Site icons are fitted to the disc: transparent margins are trimmed, a flat square plate fills the circle, and a free glyph gets padding. The icon cache was renamed so icons are fetched again.

## Sites - icon fetching

- Relative icon links are resolved against the address the page redirected to, not the one requested.
- When the site's page gives nothing of 180px or more (a login wall), the site's root page is tried too, and the largest icon found wins.
- A smaller icon no longer overwrites a fresh larger one (the in-page capture could do that).
- Instagram and LinkedIn try a Wikimedia Commons link first (DirectIcons); both links were checked in a phone browser, not in the app. The icon cache was renamed again.

## Unreleased

- Camera: larger preview, touch pan/zoom/rotate, info sheet, collapsible picture tools, middle-ellipsized names.
- Replay: delete confirmation for macros.

## Replay - playback reliability fixes

- A POST, PUT, PATCH or DELETE that times out or loses the network is no longer sent again. GET, HEAD and OPTIONS retry twice, and retry three times on 5xx with a growing delay. 429 is retried up to three times.
- Time spent paused no longer counts against the element search timeout. A resumed loop reports before its gap, so a long gap no longer ends as no response. The wait for a request keeps working after many earlier requests. A reused XHR is recorded once per send. Tests: scripts/web-tests/replay-robust.js. Not run on a device.

## Replay - success rule and failure report (requests mode)

- Each HTTP request can have its own success rule: a field equals or differs from a value, or the response contains a text. A rule can be suggested from the recorded response. A response with error:false is now recorded as the success flag.
- A failed request shows a report: path, status, rule result, names of the sent fields and a short response with long values, emails and secret fields hidden. New script replay_check.js. Tests: scripts/web-tests/replay-rule.js and ReplayRuleTest (not compiled, not run on a device).

## Replay - take a value from an earlier response (requests mode)

- A query or body field can be filled from the response of an earlier request: a JSON path (with * for every item), or the text between two markers, then the first, last or a random match. When nothing matches, the run stops with a reason and nothing is sent. New script replay_extract.js. Tests: scripts/web-tests/replay-extract.js and ReplayExtractTest (not compiled, not run on a device).

## Replay - branch on the response (requests mode)

- A request can carry one branch: when its response matches a condition, run another request and send this one again (three times at most), skip forward to a request, or finish the run. A request used by a run branch is not sent in the normal order. Inside a loop, a skip past the last looped request ends that round. Tests: scripts/web-tests/replay-branch.js and ReplayBranchTest (not compiled, not run on a device).

## Replay - safer element matching

- When the recorded element is gone, candidates of the same tag are scored on id, attributes, text, path and position. A weak or tied match fails as missing. Position alone is used only for elements with no id, attributes or text.
- A click or typing target that stays covered or read only now fails as blocked instead of being used anyway. A label covering its own control is allowed. Retry delays have random jitter. Tests: scripts/web-tests/replay-resolve.js.
