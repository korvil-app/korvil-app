## Connected device

Name: moto g15

Device: 7f13e04d26867227

Platform: android

Last seen: 2026-12-21T04:29:47.817191262+00:00 (UTC)

Capabilities: alarm.dismiss: Dismiss upcoming alarms, matched by alarm id, label or clock time.
alarm.dismiss_all: Dismiss all scheduled alarms. Reminders are not affected.
alarm.list: List the upcoming alarms set with alarm.set. Also returns the next alarm another app on the phone will ring.
alarm.set: Set alarms that ring on the device at a clock time (hour and minutes), once or on a repeating schedule. An alarm the Clock app can hold (a time, optionally on chosen weekdays) is set there when this app can open it (on screen, or as the default assistant); any other rings in this app, which needs the user's Alarms & reminders permission and asks for it once. Use it whenever the user says alarm or wake me, even for a relative time: for 'alarm in 5 minutes', add the minutes to the current device time and pass that `hour` and `minutes`.
alarm.update: Change alarms that ring in this app; alarms in the Clock app can't be changed here. Only the fields passed change; the rest are kept.
app.info: Reports the state of this app on the device: the installed app version, where the app was installed from, whether it is the device's default digital assistant and whether the device lets the user make it the default, whether its home screen shortcut is supported and already added, whether Run in background is on, and which setup actions are available right now (available_actions, as command ids).
app.list: List the apps the user can open on this device, with each app's name and package.
app.open: Open an installed app on this device, by package or by name. Pass exactly one of package or app_name.
app.open_link: Open a web link or an app deep link on this device in the app that handles it.
app.search: Search inside an installed app on this device for a query. Pass 'query' and exactly one of 'package' or 'app_name'.
app.update.check: Checks Google Play for a newer version of this app. Reports the installed version, whether an update is available and its version code, how many days Play has known about it, and whether an update is already downloading, downloaded and waiting to install, or failed.
app.update.start: Shows a card in the conversation that starts a Google Play update of this app, and waits for the user. The update downloads in the background and the app offers a restart when it is ready.
assistant.set_default: Shows a card in the conversation that opens the system settings where the user picks the device's default digital assistant app, and waits for the user. When this app already is the default, it shows no card.
audio.outputs.get: List the audio output devices currently available on this phone (speaker, Bluetooth headphones, wired headset, USB audio, hearing aids), plus whether audio is actively playing.
background.session: Suggest that the user let the app keep running in the background so it can continue a long-running task even after they leave the app. Use this when a task requires waiting for and reacting to incoming events over time — e.g. texting back and forth with a customer-service agent over SMS where replies take minutes, watching for a message or status change, or any multi-step task you cannot finish in a single turn. This requires the user's "Run in background" permission. If it is not yet enabled, calling this returns a message with a card link you must relay to the user verbatim — it shows an Enable button that turns it on; the task is not protected until they enable it. You do NOT start, extend, or end background running — once the user enables it the app keeps running in the background until the user turns it off. Just call this once to surface the suggestion when a task needs it.
battery.get: Reports the device's current battery state — charge level percent, whether it's charging, the charging source, whether the battery is low, and battery health.
browser.endpoint.v1: 
calendar.events.create: Create calendar events, one-time or repeating.
calendar.events.delete: Delete calendar events, or single occurrences of a repeating event.
calendar.events.update: Update existing calendar events. Only the fields passed change; the rest are kept.
calendar.reminders.list: List the alerts set on calendar events.
calendar.reminders.remove: Remove alerts from calendar events: all of them, or one by lead time.
calendar.reminders.set: Set alerts on calendar events, replacing the existing ones unless `replace` is false.
calendar.search: Search or browse the device's calendar events in a date window. With `query`, returns events whose title, description, location, organizer or attendees match the keywords (typo-tolerant, accent-insensitive), best matches first; without it, every event in the window except ones that end before they start. Without `end_date`, a keyword search spans two years from `start_date` and a browse one month.
call_log.search: Search or browse the device's call log and return matching calls, most recent first. Without `query` it lists the most recent calls.
camera.open: Open the device camera app in photo or video mode, for the user to take a picture or record a video.
clipboard.set: Copies text to the phone's clipboard for the user to paste into another app.
contacts.app_actions: Find messaging and voice/video calling actions registered for a contact in apps like WhatsApp, Telegram, Signal, and Google Meet.
contacts.create: Create device contacts, written directly to the Android Contacts provider. One call can create several contacts.
contacts.delete: Delete existing device contacts from the Android Contacts provider. One call can delete several contacts.
contacts.open_app_action: Open a third-party messaging or calling action (WhatsApp, Telegram, Signal, Google Meet) for a contact using the action_id, contact_name, app, and kind returned by contacts.app_actions.
contacts.search: Search the device's contacts by keyword and return the matching people, best match first. Matching is typo-tolerant and accent-insensitive across name, organization, job title, email, note, postal address and phone number.
contacts.update: Update existing device contacts in the Android Contacts provider, replacing the fields passed. One call can update several contacts.
display.brightness.set: Set the screen brightness or turn auto-brightness on or off. Pass exactly one of level_percent or auto. Setting a level turns auto-brightness off.
dnd.get: Reads the phone's Do Not Disturb mode: off, priority, alarms_only or total_silence, regardless of who turned it on (the user, a schedule or an app).
dnd.set: Sets the phone's Do Not Disturb mode until it is changed again.
flashlight.set: Turns the phone's flashlight (the camera torch) on or off.
geofence.list: List all currently registered geofences.
geofence.remove: Remove a previously set geofence by its ID.
geofence.set: Register a geofence that shows a notification on the device when the user arrives at or leaves a place, given as an address or as latitude/longitude. It fires once unless `persistent` is true, and only within the `active_start`-`active_end` window when one is set.
invite.upsell: Opens the invite-sharing sheet so the user can invite friends and earn free additional usage.
location.get: Reports the device's current location — latitude, longitude, accuracy in meters, timestamp, and a reverse-geocoded address when available. Asks the user for location access if it hasn't been granted.
media.control: Send a playback action (play, pause, skip, seek, stop) to media in an app on this phone. Without 'package' it acts on what is playing, or on the app that played last.
media.now_playing: Report what is playing on this phone: the app, playback state, title, artist and album.
media.play: Start or resume playback in an audio or video app on this phone, optionally searching for a query. Pass 'query', 'package', or both.
media.volume.set: Set a volume stream on this phone (media, ring, call or notification) to a level or by a change. Pass exactly one of 'level_percent' or 'delta'.
message.attachment.get: Upload the files behind text-message (MMS/RCS) attachments, such as photos, voice notes, videos, vCards or documents, from the phone and return a path for each.
message.search: Search or browse the device's text messages (SMS, MMS, RCS). With `query`, returns messages whose body or address match the keywords (typo-tolerant, accent-insensitive), best matches first; without it, the most recent messages. When no dates are given, a keyword search covers about the last three months and a browse the last month.
message.send: Send an SMS directly from the user's phone to one phone number. For a group, email recipients or attachments, it shows one messaging card with all recipients for the user to send in Messages instead. Provide at least one of `recipients` or `contact_ids`. A send that timed out may still have been delivered. With `send_separately`, it instead sends each phone number in `recipients` its own SMS (at most 10 numbers), after the user approves them on one card; recipients don't see each other.
navigation.start: Start turn-by-turn navigation to a place in Google Maps on this device. For transit it shows the route; without Google Maps it opens the place in another map app.
network.state: Reports the device's current network state — transport type (Wi-Fi, cellular, VPN, ethernet, other, or none), connectivity, whether the link is metered, and Wi-Fi or carrier details when available.
note.create: Open a notes app on this device with a new note pre-filled for the user to save.
notifications.action: Operate on a device notification by key: reply to a message, dismiss one, dismiss all, or trigger one of its buttons.
notifications.announce.get: Reads whether the phone reads incoming messages aloud in the user's headphones, which apps it covers, and whether headphones are connected right now.
notifications.announce.set: Turns reading incoming messages aloud in the user's headphones on or off. While on, the phone speaks the app name, sender and text of each new message notification with on-device text to speech while headphones are connected, unless Do Not Disturb silences it. Omitted fields keep their current value.
notifications.get: Reports the device's current active notifications — app, title, body, sender, and the notification key used by `notifications.action`.
phone.dial: Place a phone call from the user's own phone and number, with the user speaking. It dials directly when calling permission is granted and the app is in the foreground; otherwise it posts a tap-to-call notification or shows a calling card for the user to place the call.
reminder.dismiss: Dismiss upcoming reminders, matched by reminder id or by label.
reminder.dismiss_all: Dismiss all scheduled reminders. Alarms are not affected.
reminder.list: List the upcoming reminders set with reminder.set.
reminder.set: Set reminders that alert on the device at the chosen date and time, once or on a repeating schedule. They alert from this app, which needs the user's Alarms & reminders permission and asks for it once.
reminder.snooze: Snooze reminders so they alert again after a delay.
reminder.update: Change existing reminders. Only the fields passed change; the rest are kept.
ringer.get: Read the phone's current ringer mode: normal, vibrate or silent.
ringer.set: Set the phone's ringer mode to normal, vibrate or silent.
screen.actions.list: List structured Direct Actions exposed by the foreground app the assistant was opened over.
screen.actions.perform: Execute a Direct Action exposed by the foreground app using an action_id returned by screen.actions.list.
screen.get: Get what is on the user's screen right now: a screenshot of the app they opened the assistant over, uploaded so you can view it. Works while the assistant is open over another app.
settings.open: Open a quick settings panel or Settings app page on the device, where the user can change that setting. internet, wifi, nfc and volume open a panel over the current screen; the others open the Settings app.
share.content: Open another app with text, a link or one file filled in, or the system share sheet when no app is named, for the user to send from there. It sends nothing itself. Pass at least one of text, url or attachments.
shortcut.add_home: Shows a card in the conversation that asks the launcher to add a shortcut to this assistant on the home screen, and waits for the user to confirm.
subscriptions.upgrade: Opens the Meta AI subscription upgrade flow so the user can subscribe.
timer.cancel: Cancel a running timer started with timer.set, by `timer_id` or by `label`. For a timer running in the Clock app, it opens the Clock app's timers screen instead.
timer.list: List the running timers started with timer.set.
timer.set: Start a countdown timer that rings on the device when the given duration has passed. It runs in the device Clock app when this app can open it (on screen, or as the default assistant); otherwise it runs in this app, which needs the user's Alarms & reminders permission and asks for it once. Use it only when the user asks for a timer; when they say alarm, use alarm.set.
alarms: permission true, refresh false, backfill false
calendar: permission true, refresh false, backfill true
call_log: permission true, refresh false, backfill true
contacts: permission true, refresh false, backfill true
geofences: permission true, refresh false, backfill false
health: permission true, refresh false, backfill true
location: permission true, refresh false, backfill false
notifications: permission true, refresh false, backfill false
reminders: permission true, refresh false, backfill false
sms: permission true, refresh false, backfill true

Local cache: Contacts: 5 retained; last sync status success; last synced 2026-12-21 03:47:35 UTC. Cached readers cover contacts and calendar. Other sources, including location, require an advertised live read and its authorization.

Granted permissions: contacts, location, calendar, sms, sms_send, call_log, phone, notifications, health, photos, location_always, camera, notifications_post

## Connected device

Name: WhatsApp on Android phone

Device: whatsapp-6cebc628-acb2-43d6-a4bc-933145881684

Platform: android

Last seen: 2026-12-21T05:06:40.380669099+00:00 (UTC)

Capabilities: alarm.dismiss: Dismiss an upcoming alarm. Target by alarm_id (from alarm.list or alarm.set) or by label. The Clock app takes the request: it may dismiss a single match right away or ask the user to pick or confirm, and the result can't say which. Dismissing a repeating alarm only skips its next ring; it keeps repeating, and only the user can turn it off or change it, in the Clock app. Only works while WhatsApp is open on the phone. Use this for requests like 'Dismiss my alarm', 'Cancel the 7am alarm', 'Turn off the alarm'. Always pass `targets_json`, a JSON array string of target objects, even for one alarm. Each object must include `alarm_id` or `message`. Result of dismissing the alarm.
alarm.dismiss_all: Dismiss every scheduled ALARM on the device at once (reminders are NOT affected — use reminder.dismiss_all for those). Use this for requests like 'cancel all my alarms', 'clear my alarms', 'remove every alarm'. For a single specific alarm use alarm.dismiss instead. The Clock app takes the request, including for alarms the user set in Clock directly: it may dismiss them right away or ask the user to finish there, and the result can't say which. Repeating alarms only skip their next ring and keep repeating. Only works while WhatsApp is open on the phone. Result of dismissing all alarms.
alarm.list: List the ALARMS set with alarm.set, from the app's own record of them. This is not the phone's full alarm list: Android doesn't let apps read the Clock app's alarms, so changes made directly in Clock are not reflected. An alarm the user created in Clock won't appear, and one they edited or deleted there may still be listed as it was. Use this before dismissing alarms by id, to confirm an alarm you set was saved correctly (including its trigger date/time), or when the user asks 'what alarms do I have?'. To change a one-time alarm, dismiss it and set a new one; only the user can change or turn off a repeating alarm, in the Clock app. Returns { alarms: [...] } where each entry contains: id, label, hour, minute, trigger_time_ms (absolute epoch), trigger_time_iso (human-readable ISO-8601 in device local time), days, days_weekdays, vibrate, type ('ALARM'). Alarms set with alarm.set, from the app's own record. This is not what the Clock app currently holds: alarms created in Clock are missing, and ones edited or deleted there may be out of date. When you answer, say the list covers alarms set through you; an empty list means none of those, not that the phone has no alarms. Show the time from `trigger_time_iso`, which is already in the device's local time. For a recurring alarm, name the days from `days_weekdays` (a list of full weekday names). `days` is a raw CSV of Java Calendar constants where 1=Sunday through 7=Saturday — NOT the ISO numbering where 1=Monday — so never read it directly or you will report the alarm one day late.
alarm.set: Set a new alarm on the user's device. The alarm appears in the device Clock app and rings there. Use this for anything the user calls an alarm or a wake-up, including relative ones: 'Set an alarm for 7am', 'Wake me up at 6:30', 'Set an alarm for 10 minutes from now', 'Wake me in 20 minutes', or 'Set a recurring alarm for weekdays at 8am'. Prefer this over reminder.set whenever the user says 'alarm' or 'wake me', even when the time is only minutes away. An alarm has no relative-offset field: for 'in N minutes/hours', add N to the current device time and pass the resulting absolute `hour` and `minutes`. The Clock app supports a one-time alarm or a weekly weekday mask only: no date, no interval, no end. For every day, pass all seven days. Always pass `alarms_json`, a JSON array string of alarm objects, even for one alarm. Each object must include `hour` and `minutes`; optional per-alarm fields are `message`, `days` and `vibrate`. Only works while WhatsApp is open on the phone; otherwise it fails with needs_foreground, and you should ask the user to open WhatsApp and ask again. Confirmation that the alarm is set on the device; it is already active and needs no further steps.
calendar.events.create: Create one or more calendar events on the device. ALWAYS pass `events_json`, a JSON array string of event objects, even for a single event.

Each object REQUIRES title, start_date, and either end_date or duration; start_date must be earlier than end_date.

calendar_id is OPTIONAL. Omit it and the event goes to the device's default calendar for new events, else the first calendar that reports writable. Supply it whenever the user names a calendar or a provider ('my Google calendar'): match the name against the calendars list's provider, account_name, account_type and title, and prefer is_owner_account=true AND is_primary=true within a provider over shared or 'Family' calendars, unless the user names that calendar. Writability is decided by the OS at save time, not by the calendars list: is_writable from calendar.search is advisory, so do NOT filter candidates on it and do not refuse to try. A calendar the OS actually rejects fails with calendar_read_only carrying the provider's error, and there is no silent redirect — the create fails rather than landing the event somewhere the user did not ask for. Do NOT infer calendar_id from an event payload alone; the calendar that happens to hold an event is often a shared, read-only one. If no calendar on the device reports writable the create fails with no_default_calendar — report that to the user rather than retrying.

Optional per-event fields: location, notes, is_all_day (whole local days; end_date is the day after the last day, so 2026-10-25 to 2026-10-26 is one day; timezone is ignored), availability ('busy' default, 'free', 'tentative', 'unavailable'; Android stores 'unavailable' as busy), timezone (IANA/Olson, defaults to the device zone), reminder_minutes (alert this many minutes before start; 0 = at start), duration (ISO 8601 length, e.g. PT1H — used as the end when end_date is omitted), rrule, and the recurrence_* fields.

Recurrence is OPTIONAL. Set recurrence_frequency to one of 'daily', 'weekly', 'monthly', 'yearly' to repeat; recurrence_interval repeats every N periods (default 1, e.g. 2 with 'weekly' = every other week). For weekly recurrence, recurrence_days_of_week is a comma-separated list of two-letter weekday codes (SU,MO,TU,WE,TH,FR,SA) — omit to repeat on the start day's weekday. Bound the series with EITHER recurrence_count (total occurrences) OR recurrence_end_date (ISO 8601, last day it can occur); supplying both returns 'invalid_argument'. Omit both for an open-ended series.

Response: {ok, created_count, event_ids, results}, where `results` carries one entry per input object in order. Entries are applied one at a time and are NOT rolled back, so a failure partway leaves the earlier ones applied — read `results` rather than `ok` alone to see which succeeded. Each successful entry is {ok: true, event_id, calendar_id, calendar_name}. An entry also carries used_fallback_calendar: true when no calendar_id was given and the event went somewhere other than the device default — tell the user which calendar it landed in. (requires calendar)
calendar.events.delete: Delete one or more calendar events from the device. ALWAYS pass `targets_json`, a JSON array string of target objects, even for a single event.

Each object REQUIRES event_id and may include span ('this_event' default or 'future_events').

For recurring events, each occurrence is returned as a separate row with a composite event_id of the form '<numeric event id>#<ISO start>'. When calling calendar.events.update or calendar.events.delete on a recurring event, pass the EXACT event_id you received from calendar.search so the operation targets the intended occurrence. Per-event payload also includes 'is_recurring' (bool) and 'occurrence_date' (ISO 8601, recurring events only). event_id is stable within a single app session but is not guaranteed across reinstalls — do not persist beyond a session.

Response: {ok, deleted_count, event_ids, results}, where `results` carries one entry per input object in order. Entries are applied one at a time and are NOT rolled back, so a failure partway leaves the earlier ones applied — read `results` rather than `ok` alone to see which succeeded. Each successful entry is {ok: true, event_id}.

Always confirm with the user before deleting. (requires calendar)
calendar.events.update: Update one or more existing calendar events on the device. ALWAYS pass `updates_json`, a JSON array string of update objects, even for a single event.

Each object REQUIRES event_id and calendar_id. Pass the event's CURRENT calendar_id (returned in every calendar.search event payload) to keep it in place, or a DIFFERENT one to move it between calendars — there is no implicit "keep current calendar", so omitting it fails with missing_required_param. Only the fields you supply change.

Optional per-event fields: title, start_date, end_date (if both, start must be earlier), location, notes, is_all_day (on an all-day event, end_date is the day after the last day, i.e. end_local_date + 1; timezone is ignored), availability, timezone, reminder_minutes (replaces existing alerts), rrule, the recurrence_* fields, and span ('this_event' default or 'future_events').

Recurrence is OPTIONAL. Set recurrence_frequency to one of 'daily', 'weekly', 'monthly', 'yearly' to repeat; recurrence_interval repeats every N periods (default 1, e.g. 2 with 'weekly' = every other week). For weekly recurrence, recurrence_days_of_week is a comma-separated list of two-letter weekday codes (SU,MO,TU,WE,TH,FR,SA) — omit to repeat on the start day's weekday. Bound the series with EITHER recurrence_count (total occurrences) OR recurrence_end_date (ISO 8601, last day it can occur); supplying both returns 'invalid_argument'. Omit both for an open-ended series. Pass recurrence_frequency: 'none' to remove recurrence and make the event one-off. Recurrence changes respect `span`.

For recurring events, each occurrence is returned as a separate row with a composite event_id of the form '<numeric event id>#<ISO start>'. When calling calendar.events.update or calendar.events.delete on a recurring event, pass the EXACT event_id you received from calendar.search so the operation targets the intended occurrence. Per-event payload also includes 'is_recurring' (bool) and 'occurrence_date' (ISO 8601, recurring events only). event_id is stable within a single app session but is not guaranteed across reinstalls — do not persist beyond a session.

Response: {ok, updated_count, event_ids, results}, where `results` carries one entry per input object in order. Entries are applied one at a time and are NOT rolled back, so a failure partway leaves the earlier ones applied — read `results` rather than `ok` alone to see which succeeded. Each successful entry is {ok: true, event_id, calendar_id, calendar_name}. (requires calendar)
calendar.search: Search or browse the device's calendars and return events. All parameters are OPTIONAL.

Pass `query` to find events by keyword — a typo-tolerant, accent-insensitive match across event title, location, notes, organizer, and attendees, ranked best-first. Use it for requests like 'When is my dentist appointment?', 'Find my 1:1 with Sarah', or 'Look for the budget review'. Omit `query` to simply list every event in the window, for requests like 'What's on my calendar next week?' or 'Do I have anything Friday afternoon?'.

start_date and end_date bound the window, anchored to start of today (UTC) when omitted: a keyword search defaults to today-365d → today+365d; a plain browse defaults to today-7d → today+14d. Date arguments accept either an ISO 8601 timestamp (e.g. '2025-04-24T00:00:00Z') OR a named anchor ('now', 'today', 'yesterday', 'tomorrow') OR a SIGNED relative offset ('-7d', '+7d', '-24h', '+30m', '-1h'). Bare unsigned tokens like '7d' or '24h' are REJECTED with error 'invalid_argument' because they don't say past vs. future — always include '+' or '-'. start_date MUST be earlier than end_date; inverted ranges return 'invalid_argument' with the parsed timestamps so you can fix the call. The window must not exceed two years.

Pass `limit` to cap how many events come back; keyword searches default to 25 (capped at 100).

Calendar filter inputs (calendar_id and calendars) are unioned: every value is matched first by calendar identifier, then case-insensitively by title; matches from both inputs are deduplicated and queried together. Either field accepts an identifier OR a title. When neither is supplied, every calendar on the device is queried.

Response (success): {ok: true, events: [...], event_count: N, calendars: [...], calendars_queried: [titles]}. `calendars` lists EVERY event calendar on the device — not just the ones queried — as {calendar_id, title, source, is_writable?, is_default?, provider, account_name, account_type, is_primary, is_owner_account}. `provider` is one of Google, Outlook, Samsung, Yahoo, Exchange, iCloud, Fastmail, Proton, Other; `is_owner_account` is true for the user's own calendar in an account and false for shared, group or subscribed ones. Use it to pick the calendar_id for calendar.events.create/update/delete: is_writable is the OS hint about which entries accept writes, and is_default marks the device's default calendar for new events. If the user hasn't named a calendar, prefer the is_default one, else a calendar with is_owner_account=true AND is_primary=true, preferring Google > Outlook > Exchange > iCloud > Yahoo > Samsung. On Samsung devices is_primary often points at a Samsung system calendar the user does not use, and a Google account auto-creates a 'Family' group calendar; neither is a good default when the choice is ambiguous; ask the user when several calendars could plausibly be meant. is_writable is advisory — the OS decides at save time, so do NOT refuse to try a calendar because it reports false. It is omitted entirely when the device could not report writability for any calendar; treat an absent is_writable as unknown, not as false. Each event in `events` includes: event_id, title, start_date, end_date, is_all_day, calendar_name, calendar_id, availability, is_recurring. Optional per-event keys: location and notes (only when non-empty; notes truncated at 500 chars). Some events also carry time_zone (Olson identifier); it is omitted when the calendar provider stores no zone for the event. Each event's own `start_date`/`end_date` (the response fields, not the window arguments) are UTC and internal — never show them, and never read the day, date, or weekday off them. Use the local fields instead: `start_local`/`end_local` for a timed event (`is_all_day`=false), `start_local_date`/`end_local_date` (yyyy-MM-dd) for an all-day one, and `start_weekday`/`end_weekday` for the weekday, verbatim. `occurrence_date` and the ISO instant inside a recurring `event_id` repeat that same UTC `start_date`, so read the row's own local fields for that occurrence's day rather than either of them. When a `recurrence` object carries an `end_date`, that one is UTC with no local counterpart: convert it to the user's time zone — the `client_timezone` on their message — before stating when the series stops. For recurring events the response also includes occurrence_date (ISO 8601) and a `recurrence` object {frequency, interval, days_of_week?, end_date?, occurrence_count?}. `calendars_queried` is title-keyed; use `calendars` when you need identifiers or writability.

For recurring events, each occurrence is returned as a separate row with a composite event_id of the form '<numeric event id>#<ISO start>'. When calling calendar.events.update or calendar.events.delete on a recurring event, pass the EXACT event_id you received from calendar.search so the operation targets the intended occurrence. Per-event payload also includes 'is_recurring' (bool) and 'occurrence_date' (ISO 8601, recurring events only). event_id is stable within a single app session but is not guaranteed across reinstalls — do not persist beyond a session.

The on-device sync cache covers `[today-7d, today+14d]`; queries outside this window perform a fresh device fetch and may be slower. (requires calendar)
alarms: permission true, refresh false, backfill false
calendar: permission false, refresh false, backfill true

Local cache: Contacts: 0 retained; last sync status never; last synced unknown. Cached readers cover contacts and calendar. Other sources, including location, require an advertised live read and its authorization.

Granted permissions: alarms

