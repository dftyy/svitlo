# Svitlo

An Android app with a home screen widget that shows the current electricity outage schedule, so you don't need to open a browser to check it.

## Address setup

1. Before adding a widget, the user chooses an address in the app: region, locality, street and house number, using the [requests](#requests) below.
2. The app saves the address to persistent storage.
3. The user can then add a widget.
4. The user can change the saved address, add a new one or delete one in the app.

Several addresses can be saved, but only one is active, and all widgets show it.

## Main screen

Shows the active address, its queue number, the power status or message, today's timeline, today's and tomorrow's outages, and when the data was fetched. The schedule is hidden while it is not in effect.

The app uses the system font. A gear button in the header opens the settings.

## Settings

| Setting | Values | Default |
| --- | --- | --- |
| Theme | light, dark, as in the system | as in the system |

The theme applies to the app at once and is saved. The widgets always use the light style.

## Updates

While there is a widget or notifications are on, the app sends the `search` request every 15 minutes, also when it is closed. The widgets are redrawn at every hour and half hour, and when the time or time zone changes. Android may delay background work to save battery, so an update can be late by some minutes.

Without a connection, the widget keeps showing the last saved schedule, with the time it was updated.

The schedule is compared with the Android system time, in the time zone set on the device.

## Notifications

The app can warn the user before a scheduled outage. The settings are on a separate screen, opened from the main screen.

| Setting | Values | Default |
| --- | --- | --- |
| Notifications | on / off | off |
| Minutes before an outage | 5 to 180 in steps of 5, set with − and +, with quick choices 10, 15, 30 and 60 | 30 |
| Notify when power returns | on / off | off |
| Quiet hours | on / off | off |
| Quiet hours start and end | any two different times; may cross midnight | 23:00–07:00 |

The other settings are shown when notifications are on, and the start and end times when quiet hours are also on. A start or end time is chosen in a popup with a 24-hour clock.

- Warnings are for the active address only.
- One warning is sent per outage. Touching periods count as one outage, also across midnight.
- Only today's and tomorrow's schedule is used.
- If the start of an outage changes after its warning, a new warning is sent.
- No power return notification is sent for an outage that lasts to the end of tomorrow.
- If an outage first appears when it is closer than the chosen time, the warning is sent at once.
- No warnings are sent while the schedule is not in effect.
- A notification that falls within quiet hours is not sent, also not later.
- Without a connection, warnings use the last saved schedule and say when it was updated.
- Notifications are sent at the exact time. This needs a permission in the system settings on newer Android versions; without it they can be late.
- Tapping a notification opens the app.
- Turning notifications on asks for the Android permission. If it is refused, or exact timing is not allowed, the screen says so and links to the system settings.
- Notifications work without a widget and after a phone restart.

## Widgets

The app supports different widget types.

### Current status widget

Comes in two sizes. The small (2×2) one shows the queue number, the status and the next time; the larger one also shows the street and the time of the last update.

Shows:

- Queue number (`queues[0].number`); if an address has several queues, only the first is used
- Current status: **Світло є** (power on) or **Світла нема** (power off)
- If the power is on: the next outage time interval

The status uses only today's and tomorrow's schedule. Without an outage left in those two days, it says so. If the power does not return before the end of tomorrow, the return time is unknown.
- If the power is off: when the power will return

The larger widget also has today's outages as 24 hourly squares with a legend; the current hour is outlined, and an hour is dark if the power is off for any part of it. A day without outages shows only a short text. It is hidden for emergency messages, when the schedule is not in effect, and when the widget is too short.

If the response reports an emergency or planned outage, or that the schedule is not in effect, the widget shows that message instead of the power status.

## Design

The chosen style is **A**, with a light and a dark theme for the app. Mockups of the app screens and widget states are on the [design canvas](https://claude.ai/artifact/SFWGVy2C1z4SSN4EvQEShm) (private to its owner). The widget uses the system font.

## Data source

[https://energy.uz.gov.ua/outages](https://energy.uz.gov.ua/outages)

The site is run by Ukrzaliznytsia as a distribution system operator.

This is not a documented public API and may change without notice. The site's `robots.txt` disallows automated crawlers from `/api/`.

### Requests

All requests are `GET`, with base URL `https://energy.uz.gov.ua`. Parameter values must be URL-encoded. The user selects an address step by step:

| Path | Parameters | Response |
| --- | --- | --- |
| `/api/outages/regions` | none | `[{ "id": 5, "name": "Волинська" }]` |
| `/api/outages/cities` | `region_id` | array of locality names |
| `/api/outages/streets` | `region_id`, `city` | array of street names |
| `/api/outages/houses` | `region_id`, `city`, `street` | array of house numbers (strings) |
| `/api/outages/search` | `type`, `region_id`, `city`, `street`, `house` | schedule for the address |

The site's `type` filter offers all, GPV (hourly outage schedule), planned and emergency; `type=all` returns everything.

### Search response

Example, shortened to the main fields:

```json
{
  "status": "queue_planned",
  "address_type": "gpv",
  "address_status": null,
  "queue_status": "queue_planned",
  "region_emergency": false,
  "queues": [
    {
      "number": "4.2",
      "outage_type": "planned",
      "schedule": {
        "monday": ["15:00-18:30"],
        "tuesday": ["12:00-15:30"]
      },
      "updated_at": "2026-12-20T21:45:56.000000Z",
      "rem": null
    }
  ]
}
```

### How the site reads the response

Taken from the site's script; only the case above has been seen in a real response.

- `schedule` maps a weekday name to the periods **without** power. The site shows today and tomorrow, in half-hour steps. An end time of `00:00` means the end of the day.
- `queues` is a list, so an address may have more than one queue. The site treats queues with a non-null `rem` separately, showing a message and link instead of a grid.
- `region_emergency: true`: emergency outages across the region, schedules are not in effect.
- `queue_status: "queue_emergency"`: the schedule is not active because of an emergency outage.
- `address_status: "address_emergency"`: emergency outage at the address; see `outage_end` and `until_restored`.
- `address_status: "address_planned"`: planned outage at the address, from `outage_start` to `outage_end`.
