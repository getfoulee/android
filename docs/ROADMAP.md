# Roadmap

Each milestone ends with something a person can check. Dates are left out on purpose. The screens of
each milestone, and the picture each one must match, are listed in [`design/README.md`](../design/README.md).

| Milestone | Content | Done when |
|---|---|---|
| M0: Foundation | Factory, Gradle build, shared cases in the gates | A red case blocks a merge |
| M1: Truth | Health Connect sessions, daily minutes, streak | The emulator shows the right streak for sessions added by hand |
| M2: The look | Pictures of real screens made by the tests, theme, font, shared components, then home, goal and access as drawn | The three screens match their pictures, light and dark |
| M3: The day | Steps, distance and calories of the day, steps goal, second track of the hero (epic #242) | The home shows them, and still works when each one is refused |
| M4: First launch and settings | Welcome, favourite sports, settings, about, reset, news (epic #323) | Someone sets the app up without help |
| M5: Looking back | Summary of the week and month, streak over 12 months, statistics, detail of a session, sharing a picture (epic #410) | A session of the emulator opens from the summary with its real figures |
| M6: At a glance | Widgets, background refresh, reminders, time slot and countdown | The widget is right in the morning without opening the app |
| M7: Hydration | Card, screen, reminders, writing water in Health Connect | A glass added in Foulée is in Health Connect |
| M8: Recording | Choosing a sport, session on the phone, GPS, map, notification, writing the session in Health Connect | A recorded outing counts once in the streak and shows its route |
| M9: Weather | Weather of the home and of the time slot | It works without a key, and disappears cleanly without network or location |
| M10: Strength | Sets, progress, routines, gyms | A strength session shows its sets |
| M11: Garmin | Watch linked, session followed on the phone, routines sent | Checked by the board on a real watch and a real phone |

The release (#12) is a board task. It can happen from the end of M6, with what exists.

## Rules of order

- A milestone starts when the previous one is finished. One epic per milestone; a large one may be
  split into several epics, in order.
- The first story of M2 is the one that lets an agent **see** a screen: a test task that renders a
  composable to a PNG on the JVM, without an emulator. No screen is built before it works.
- Issues opened before this page belong to a milestone and wait for it: #8 to M4, #9 to M5, #10 and #11
  to M6. Their acceptance criteria are completed with the target screens before they become ready.
- Any milestone may start with a research story for what is not verified.

## To verify at the source before building

| Milestone | Question |
|---|---|
| M3 | Which Android versions count the steps of the phone itself in Health Connect, and what the screen says on the others |
| M3 | Which calories Health Connect gives (active or total) and which one iOS shows |
| M5 | How the route of a session written by another app can be read, and what the user has to accept, and the exact name of the permission |
| M8 | Map library and source of the map background: free, no secret key, attribution, licence, offline behaviour |
| M8 | What keeps a session alive when the screen is off, on several manufacturers |
| M9 | Weather service: free for this use, no secret key, attribution, licence |
| M11 | What the Connect IQ Mobile SDK for Android allows, and what the existing Garmin app already understands (its messages are in `contract/garmin/`) |

## Testing without a phone

M0 to M5 run on the emulator, with sessions added through the Health Connect Toolbox. M6 to M8 and M11
need real phones: widgets, background work and GPS differ between manufacturers. Say what waits for one.
