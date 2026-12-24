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

## Phases 6–8

Before you start: as admin, set shared configuration "AI enablement threshold" to 1 so the advisor opens after one
completed booking (put it back to 1000 afterwards).

- [ ] Take a booking through inspection with Partially accepted. As the officer, open it: "Procurement and payment"
      offers Send for approval. A quantity above the accepted one is refused; a lower one needs a reason.
- [ ] The manager gets a notification (bell count goes up). Procurement approvals lists it. The officer sees no
      Approve button. The manager approves: the amount uses today's rate and deductions, and a Pending payment appears.
- [ ] The farmer sees the outcome on the booking page, in Inspection and procurement, and in Payments, plus notifications.
- [ ] As the manager, Payment summary says view-only. As admin, grant Payment permission on the centre's staff panel.
      The manager moves the payment Processing → Completed; Failed or On hold asks for a note. Completed shows a SIM reference.
- [ ] Decline another prepared procurement with a reason: the booking completes and the farmer sees the reason.
- [ ] As admin, AI enablement → Recount now: the centre shows Enabled. The other centre shows Coming soon with progress.
- [ ] As the farmer, Readiness check: wheat, the enabled centre, 13% moisture, 10 days, Covered shed. The result shows
      a band labelled "(estimate)", factor points, what would help, and up to 10 slots. Book this slot pre-selects it.
- [ ] Choosing a Coming-soon centre explains why and links to Book a slot instead.
- [ ] The officer sees "Farmer's readiness check" on that booking.
- [ ] As admin, Advisor rule sets → Wheat → New version: weights not adding to 100 are refused. Save v2 active; a new
      check uses v2, the old one still says v1. Make v1 active again.
- [ ] Switch AI off at the centre with a reason: the readiness check is refused there. Switch it back on.
- [ ] Reports: a manager sees only their centres; Download CSV opens in Excel with names intact. Admin can choose All centres.
- [ ] Demand forecast shows estimates at the enabled centre and "coming soon" elsewhere.
- [ ] Admin dashboard, Audit log (filter by Payment) and System health load; a manager gets an access error on them.

## Farmer onboarding and redesign (V6)

1. Register a farmer: state, district and village are picklists, and changing the state clears the district and village. After saving you land on **Verify mobile**, and the dashboard shows the Farmer ID `KIS-…`.
2. Try to book before verifying: the booking is refused with "verify your mobile number".
3. Send the code. Find it in the back-end console (or on the page if `AGRICONNECT_OTP_SHOW_CODE=true`). Enter a wrong code once (you see the tries left), then the right one.
4. Add a land record with a PDF or photo. Try a `.docx` file: it is refused. The dashboard now says the land is being checked.
5. As admin, open **Land verification**, download the document, reject with a reason. As the farmer, see the reason, fix and resubmit. As admin, verify it. The farmer gets a notification and can now book.
6. As admin, **Locations**: add villages in bulk to a district, rename one, turn one off; it disappears from the farmer's picklist.
7. As admin, **Centre master**: add a centre without typing a code; it gets the next `INPC…` code.
8. As admin, **Users and roles → Edit** a farmer: change the village and set the account to Verified with a reason.
9. As manager, **Crop requirements**: publish a requirement for a crop the farmer grows. The farmer gets a notification and sees it on the dashboard under "Centres are buying".
10. **Reports → Download Excel**: the file opens in Excel with a bold header row and filters.
11. Hide the side panel with the button at the top left, reload: it stays hidden. On a phone-sized window it opens over the page and closes after choosing a page.
