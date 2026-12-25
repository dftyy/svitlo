# Implementation plan

Behavior is described in [`spec.md`](spec.md).

## Stages

1. **Data:** request the schedule, read the response, and work out whether the power is on and when it next changes. Cover this logic with unit tests.
2. **Address setup:** screens for choosing, saving and switching addresses.
3. **Widgets:** the large and small (2×2) current status widgets with all their states.
4. **Background updates:** periodic requests, status changes at outage times, and the no connection case.
5. **Notifications:** the settings screen, then alarms that send warnings before outages and, if chosen, when power returns.

## Dependencies

Each one needs the user's permission before it is added.

| Dependency | Purpose |
| --- | --- |
| Jetpack Glance | widgets |
| WorkManager | background updates |
| DataStore | saving addresses and the last schedule |
| `org.json` (tests only) | testing how responses are read |

Network requests and JSON parsing in the app use what is built into Android.

## Updates

The app checks for schedule changes every 15 minutes. Between checks, the status is worked out from the saved schedule.
