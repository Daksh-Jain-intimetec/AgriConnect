# Manual end-to-end checklist

Run before each release with the back end and website running. Tick each line; note failures with the date.

## Phases 1–2: identity and web shell

- [ ] Back end starts on an empty database and Flyway reports 3 migrations applied.
- [ ] First start creates the admin from the `AGRICONNECT_ADMIN_*` variables; second start does not create another.
- [ ] Register with all fields empty: a message appears next to each required field and nothing is submitted.
- [ ] Register a farmer; you are sent to Log in with a success message.
- [ ] Register again with the same email and mobile: both fields show "already exists".
- [ ] Log in with the mobile number; you land on the farmer dashboard showing "Pending" verification.
- [ ] Log in with a wrong password: one generic message, no hint about which part was wrong.
- [ ] Edit the profile and save; the name in the top bar updates.
- [ ] Add a land record; adding the same survey number and village again is rejected next to the field.
- [ ] Declare Wheat for Rabi; declaring it again for Rabi is rejected.
- [ ] Remove a land record; it disappears from the list (and stays in the database as inactive).
- [ ] As the farmer, open `/admin/users` by typing the address: "Access denied" is shown.
- [ ] Log in as admin; the dashboard shows account counts per role.
- [ ] Create a procurement officer; log in as them and land on the officer dashboard.
- [ ] Deactivate the farmer while they are logged in elsewhere; their next action sends them to Log in with
      "no longer active".
- [ ] Reset a user's password; the temporary password works once shared.
- [ ] Narrow the browser to phone width: the menu collapses behind the ☰ button and tables stack as cards.
- [ ] Complete registration and login using only the keyboard (Tab, Shift+Tab, Enter).
- [ ] `audit_logs` has rows for registration, logins, land and crop changes, user creation and deactivation,
      and none of them contain a password or token.

## Phase 3: master data

- [ ] Starting the back end on the Phase 2 database applies migration 3 only, and existing data is kept.
- [ ] Admin adds a crop with two quality parameters; adding the same code again is rejected next to the field.
- [ ] Give a parameter a maximum below its minimum: the message appears on that row.
- [ ] Deactivate a crop: it disappears from the farmer's crop list but still shows on existing declarations.
- [ ] Admin adds two centres; a duplicate centre code is rejected.
- [ ] Assign a manager to centre 1 without rate permission and an officer to centre 1.
- [ ] As the manager: only centre 1 is listed; opening centre 2's address directly shows an access error.
- [ ] As the manager, accept Wheat; as the officer, the same screen has no Accept button.
- [ ] As the manager, adding a rate is refused until an admin grants rate permission on *Staff at …*.
- [ ] Add a Wheat rate from today. Adding another open-ended rate next month with the same priority is rejected
      with the overlap message; with priority 5 for a week it is accepted and shows as the rate on those dates.
- [ ] Try to change the price of the current rate: refused, only the end date can be set.
- [ ] Cancel a scheduled rate; it stays in the history as Cancelled.
- [ ] As the manager, assign and remove an officer; you cannot remove yourself.
- [ ] Admin sets the cancellation cut-off to 200: rejected (0–168); 24 is saved.
- [ ] `audit_logs` has rows for every crop, centre, acceptance, rate, staff and setting change.

## Phases 4–5: booking and centre operations

- [ ] As the manager, plan Wheat slots for next week (Mon–Sat, two windows, capacity 100). Running it again
      creates 0 and skips them all.
- [ ] Try a plan with end time before start time and a past start date: both messages show next to the fields.
- [ ] As a farmer, the centre directory shows the centre with today's rate; Book a slot lists the open slots.
- [ ] Book 40 in a slot; the slot shows 60 free. Booking the same slot again is refused ("already have a booking").
- [ ] Booking more than is free is refused with how much is left.
- [ ] The farmer cancels before the cut-off and the 40 returns to the slot. After the cut-off the Cancel button is
      gone; the manager can still cancel with a reason, and the farmer sees the reason in the history.
- [ ] Close a booked slot: it disappears from Book a slot, existing bookings stay; Remove is not offered.
- [ ] As the officer on the slot date, Arrivals today lists the booking; Check in issues token 1, the next token 2.
- [ ] Check in by reference with the reference in lower case and without `AC-`: found. A booking for tomorrow
      shows "only on its slot date" and no Check in button. A cancelled booking says not to check it in.
- [ ] Queue: Call next calls the lowest token. Mark another token no-show without a reason: refused; with a reason
      the booking becomes No show.
- [ ] Open Inspect for the called token. Submitting empty shows every field's message. Moisture above its maximum is
      refused. Partially accepted with accepted = actual is refused. A valid partial acceptance saves.
- [ ] The farmer's booking page shows the token while waiting, then the inspection result and remarks.
- [ ] An officer of another centre gets an access error on this centre's queue and cannot open the booking.
- [ ] `audit_logs` has rows for slot plans, slot changes, bookings, cancellations, check-ins, calls, no-shows and
      inspections; `booking_status_history` has each status change with actor and reason.
