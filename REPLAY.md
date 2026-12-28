# Replay (macros)

Records what you do on a site (clicks, taps, typing, selects, scrolls, keys, page changes) and plays it back. A macro has one of two modes.

- Clicks: simulates the UI. It sends no requests of its own.
- Requests: sends the recorded requests again from the page. A plan is shown and confirmed first, tokens are fetched live, and secrets are not stored. WebSocket frames are sent only when turned on for the macro, and only through a socket the page already opened. Up to 300 requests per macro.

A range of steps or requests can be repeated, up to 200 rounds, with a gap, a time limit and a stop condition. Stop always ends it.

## Compare two recordings

In Requests mode, "Record again and compare" records the same actions a second time. Requests are matched in order by method, host, path shape and GraphQL operation. A value that changed is linked to an earlier response only when it is found there in both runs. Otherwise it is generated (epoch, uuid, ISO date, random ids), adopted from the second run binding, or reported as unknown. A stable success field becomes a success rule. Requests missing from the second run can be turned off. Secret fields are ignored. Ids inside the URL path can be bound too.

## Pieces

- JS (assets/zerox/replay_*.js): core port, selector build/find, recorder, realistic events, player.
- Kotlin (replay/): ReplayWire (public, Compose state, owns the WebMessage bridge), ReplaySession (pure state machine), ReplayRecording, ReplayStore, ReplayJson, ReplayOps, ReplayClock, NativeTap, ReplayBridge, and the Compose UI (ReplayOverlay, ReplayPanel, ReplayEditor).
- Channel: WebViewCompat.addWebMessageListener named MxReplay, main frame only, origin rules identical to MicBridge. Kotlin answers through the JavaScriptReplyProxy of the last message.

## Protocol (JSON strings)

- Page to app: hello{url}, step{s}, net{n}, recStopped, prog{i,n}, did{i}, nav{url,i}, tap{i,x,y,vw}, manual{i}, fail{i,why,type,sel}, done{n}.
- App to page: rec{cont,count}, stopRec, play{steps,from,opts}, pause, resume, stop, ack.

## Session rules

- Kotlin owns the state across page loads. Every hello re-arms the page: recording sends rec{cont:true}, playing resumes at the right step, paused or failed sessions are marked stale and send play from the index on Resume.
- A hello inside a click, tap or key step assumes the step ran. Any other step is redone. After a nav step the next hello continues at the following step.
- A new page within 2 s of the last step is that step own navigation. A later change records a nav step.
- Stopping a recording sends stopRec and waits for recStopped, or 1.5 s.
- A page that does not answer after play (6 s) or after a load (20 s) fails with "noresponse".

## Safety

- Password and payment fields are never recorded. The recorder emits a manual step, playback pauses there until Resume.
- A nav step needs http(s) and a host inside the site family. A macro that touches other domains asks first in an in-app card. Confirming extends the MxReplay origin rules for that run only.
- A visible Compose indicator shows while recording or replaying. It is not part of the page.
- The WebView is not paused and the screen stays on while a session is active.
- Limits: 30 macros per site, 1000 steps, 200 net entries. The net log keeps no query strings and is display only; it is separate from the requests of the Requests mode.

## Daily schedule: design only, not built

ReplayStore keeps an optional schedule (hour, minute, enabled) per macro and ReplayClock decides when a run is due. Nothing runs it, on purpose.

- WorkManager is out. It adds permissions and manifest merges (RECEIVE_BOOT_COMPLETED, WAKE_LOCK, FOREGROUND_SERVICE, its own services and receivers), and scripts/check-manifest-permissions.py allows only INTERNET, ACCESS_NETWORK_STATE and POST_NOTIFICATIONS. It also cannot host a WebView.
- A WebView cannot be trusted without a visible activity. Doze and App Standby defer work, hidden pages get throttled timers, and a view that is not attached or is paused may not run scripts. The replay engine depends on timers and real layout.
- What would fit the rules if it is ever wanted: when the app opens, call ReplayClock.due with the last run time and show a card "Macro X is due, run now". An inexact AlarmManager.setAndAllowWhileIdle alarm needs no permission and could post a notification (POST_NOTIFICATIONS is allowed) that opens the app on that card. It does not survive a reboot without RECEIVE_BOOT_COMPLETED, so it would be re-armed on the next app start.
