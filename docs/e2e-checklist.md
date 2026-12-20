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
