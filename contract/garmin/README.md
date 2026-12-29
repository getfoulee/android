# The messages of the Garmin watch app

Copied from `contract/` in [getfoulee/garmin](https://github.com/getfoulee/garmin/tree/main/contract), at
commit `e432b5b`. The iPhone app checks the same files in `GarminContractTests`.

No Android test reads them yet: they are for M11 (Garmin). They are the starting point of its plan.

| File | Direction | What it is |
|---|---|---|
| `snapshot.json` | watch to phone | The figures of the day |
| `session.json` | watch to phone | The session in progress |
| `summary.json` | watch to phone | A finished session |
| `water.json` | watch to phone | A glass drunk |
| `sync.json` | phone to watch | Streak, goals and hydration settings |
| `command.json` | phone to watch | Stop the session |
| `sports.json` | both | The numbers that name a sport |
| `app-ids.json` | | Ids of the production and beta watch apps |

## Format

- `message` is what travels, `expected` what the receiver makes of it. `null` means refused whole.
- `writtenByPhone` marks a message this app must write exactly so. `writtenByWatch` marks one the
  current watch app writes exactly so. The others are what a receiver must survive.
- Instants are epoch seconds. `now` is the phone's clock when it reads the message.
- In `snapshot.json`, a `null` `dayStart` means the phone's own time zone decides the day.

Every key is described in
[messages.md](https://github.com/getfoulee/garmin/blob/main/contract/messages.md) (French).

## Changing a message

It changes in getfoulee/garmin first, then the board copies the files here again and updates the
commit above. Never edit a case here.
