# AccessFlow: Test cases

Team 01 · Western Caspian University · Fall 2026

Run every test on your own computer, starting from a fresh database: stop the app,
delete the `data` folder, start it with `mvnw.cmd spring-boot:run` (or
`./mvnw spring-boot:run`) and open http://localhost:8080. Every demo account uses the
password `demo123`.

Some tests try actions that the interface hides, such as approving a request for
another reviewer's system. To check that the **server** rejects them, you change the
page in the browser: press F12, open the Elements tab, edit the form's `action` or an
option's `value`, then submit the form. A passing test shows that the server checks
permissions and does not rely on hidden buttons.

Demo data IDs: systems Moodle = 1, Library portal = 2, Lab servers = 3; access levels
Moodle Student = 1, Moodle Teacher = 2, Library Reader = 3, Library Editor = 4,
Lab SSH user = 5, Lab Administrator = 6.

T1–T4 are the four acceptance scenarios from the assignment (page 6). Run them in
order, because T2 and T3 change the data. The numbers in their steps match our data
during the run on 06.12.2026. You can run T5–T11 in any order on a fresh database.

## Summary

| ID | Scenario | Roles | Result |
|---|---|---|---|
| T1 | Submit a request; the server rejects a second pending request and a level of another system | user3, user1 | Pass (after a fix) |
| T2 | Only the reviewer of the system can decide, and never on their own request; one approval creates one grant | reviewer2, reviewer1, admin | Pass |
| T3 | A repeated approval creates no grant; admin suspends with a reason; an expired grant does not count as active | reviewer1, admin | Pass |
| T4 | Two filtered requests match in the list and the CSV; an applicant sees only their own | admin, user3 | Pass |
| T5 | Report numbers for the administrator | admin | Pass |
| T6 | Report numbers for an applicant | user1 | Pass |
| T7 | Report numbers for a reviewer | reviewer1 | Pass |
| T8 | An expired grant does not count as active | user3 | Pass |
| T9 | Filtered list and CSV match; the CSV has no private fields | admin | Pass |
| T10 | An applicant cannot export other users' requests | user1 | Pass |
| T11 | CSV injection protection | admin, user1 | Pass |

---

## T1. Submitting a request

**Precondition:** fresh database. user3 has no pending request and no active access for
Moodle, because his Moodle grant has expired. user1 has a pending request (No. 2) for
Library portal.

**Steps:**
1. Sign in as **user3**. Open *Systems* → *Moodle* → *Request access*. Choose level
   *Student*, write a justification, set the end date to 16.12.2026, click **Submit**.
2. Sign in as **user1**. Open *Library portal* → *Request access*, choose *Reader*, set a
   valid end date, click **Submit**.
3. As user1, open *Library portal* → *Request access* again. Press F12 and change the
   `value` of the *Reader* option from `3` to `1` (Moodle Student). Click **Submit**.

**Expected:**
1. The app saves the request as *Pending*, and its history shows "Submitted" by user3.
2. The app refuses to submit: "Saved as a draft, but not submitted: You already have a
   pending request for this system". The request stays a draft.
3. The form opens again with "This access level does not belong to the selected system",
   and the app saves nothing.

**Actual:**
1. The app saved request No. 11 as *Pending*; the history shows "Submitted" by user3.
2. The expected message appeared, and request No. 12 stayed a draft.
3. First run: the server rejected the level, but the form then failed with a 500 error
   (template parsing). The rollback cleared the Hibernate session, so the form could not
   load the system's access levels. We fixed it in commit `52e573c`: the controller now
   loads the system again after a failed save. Second run: the form opened with "This
   access level does not belong to the selected system", and the app saved nothing.

**Result:** Pass (after the fix in `52e573c`)

---

## T2. Who may decide on a request

**Precondition:** after T1. Request No. 5 (user2, Moodle Teacher) is pending.
reviewer1 reviews Moodle and Library portal; reviewer2 reviews Lab servers.

**Steps:**
1. Sign in as **reviewer2**, open *Review*. With F12 change the action of the *Approve*
   form from `/review/10/approve` to `/review/5/approve` and click **Approve**.
2. Sign in as **reviewer1**. Create and submit a request for *Moodle*, level *Teacher*,
   so reviewer1 becomes the author of a Moodle request. Note its number N.
3. As reviewer1, open *Review* and check that request N is missing from the list. With
   F12 change an *Approve* form action to `/review/N/approve` and click **Approve**.
4. As reviewer1, approve request **No. 5** in the normal way.
5. Sign in as **admin**, open *Grants*.

**Expected:**
1. 403 Forbidden: "You are not a reviewer of this system". Request No. 5 stays *Pending*.
2. The app submits the request.
3. 403 Forbidden: "You cannot decide on your own request". Request N stays *Pending*.
4. "Request #5 approved", and the status changes to *Approved*.
5. One grant for request No. 5, state *Active*.

**Actual:**
1. 403 Forbidden, "You are not a reviewer of this system". Request No. 5 stayed *Pending*.
2. The app submitted request No. 13.
3. The review list did not show No. 13. 403 Forbidden, "You cannot decide on your own
   request". Request No. 13 stayed *Pending*.
4. reviewer1 approved request No. 5 at 15:18.
5. One grant for request No. 5 (grant No. 4), state *Active*.

Note: at 15:18 the tester also clicked Approve on the row of request No. 2 (user1,
Library portal). This tester action, not a defect, added grant No. 5 and changed the
numbers in T3.

**Result:** Pass

---

## T3. Repeated approval, suspension and expiry

**Precondition:** after T2. Request No. 5 has one active grant. The grant of request
No. 8 (user3) has expired.

**Steps:**
1. As **reviewer1**, open *Review*. With F12 change an *Approve* form action to
   `/review/5/approve` and click **Approve**, a second approval of No. 5.
2. Sign in as **admin**, open *Grants*.
3. Open *Report* and note *Active access*.
4. In *Grants*, on the row with Request = 5, type only spaces as the reason and click
   **Suspend**. Then type "Test: access no longer needed" and click **Suspend** again.
5. Open request No. 5 and read its history.
6. Open *Report* again.

**Expected:**
1. Error: "This request has already been decided or cancelled".
2. One grant for request No. 5. The grant of No. 8 shows *Expired*.
3. *Active access* counts active grants and leaves out the expired grant of No. 8.
4. Blank reason: "A reason is required to suspend access". With the reason, the grant
   turns *Suspended*.
5. The last history line shows "Suspended" by admin with the reason and time.
6. *Active access* drops by one for each suspended grant.

**Actual:**
1. "This request has already been decided or cancelled"; the app created no grant.
2. One grant for request No. 5 (grant No. 4). Grant No. 3 (request No. 8) shows *Expired*.
3. *Active access* = 4: requests No. 1, 2, 5 and 6. No. 2 counts because of the extra
   approval in T2; No. 8 does not count.
4. Blank reason: "A reason is required to suspend access". The tester suspended grant
   No. 5 (request No. 2) at 16:50 and grant No. 4 (request No. 5) at 16:53, both with
   the reason "Test: access no longer needed". Both turned *Suspended*.
5. History of request No. 5: Submitted (user2, 15:00), Approved (reviewer1, 15:18),
   Suspended (admin, 16:53, "Test: access no longer needed"). Request No. 2 shows its
   own suspension at 16:50.
6. *Active access* = 3 after the first suspension and 2 after the second (requests
   No. 1 and 6).

**Result:** Pass

---

## T4. Filters, list and CSV agree

**Precondition:** after T3. Requests No. 13 (reviewer1) and No. 11 (user3) are pending
requests for Moodle.

**Steps:**
1. Sign in as **admin**, open *Report*. Choose System = *Moodle*, Status = *Pending*,
   click **Filter**.
2. Click **Download CSV** and open the file.
3. Sign in as **user3**, open *Report* with the same filters.

**Expected:**
1. Found: 2, requests No. 13 and No. 11.
2. The CSV holds the same two rows with the columns No, Applicant, System, Level,
   Status, Created and End date, and no justification or rejection reason.
3. user3 sees only his request No. 11, not No. 13 by reviewer1. The cards count only
   user3's records.

**Actual:**
1. Found: 2, requests No. 13 (reviewer1, Teacher) and No. 11 (user3, Student).
2. The CSV holds the header and the same two rows, No. 13 and No. 11, with the listed
   columns only.
3. Found: 1, request No. 11. Pending requests = 3 (No. 9, 10, 11), Active access = 0.

**Result:** Pass

---

## T5. Report numbers for the administrator

**Precondition:** fresh database.
**Steps:** sign in as **admin**, open http://localhost:8080/report.
**Expected:** Pending = 4, Active = 2.
**Actual:** Pending = 4, Active = 2; the list shows 9 requests, all except user1's draft.
**Result:** Pass

## T6. Report numbers for an applicant

**Precondition:** fresh database.
**Steps:** sign in as **user1**, open `/report`.
**Expected:** Pending = 1, Active = 1, only user1's requests.
**Actual:** Pending = 1, Active = 1; the list shows 4 requests, all by user1 (No. 1–4, with the draft).
**Result:** Pass

## T7. Report numbers for a reviewer

**Precondition:** fresh database.
**Steps:** sign in as **reviewer1**, open `/report`.
**Expected:** Pending = 3, Active = 1, only requests for Moodle and Library portal.
**Actual:** Pending = 3, Active = 1; the list shows 6 requests (No. 1, 2, 5, 7, 8, 9) and none for Lab servers.
**Result:** Pass

## T8. An expired grant does not count as active

**Precondition:** fresh database. user3's only grant (request No. 8) has expired.
**Steps:** sign in as **user3**, open `/report`.
**Expected:** Active = 0.
**Actual:** Pending = 2, Active = 0; the report leaves out the grant of request No. 8.
**Result:** Pass

## T9. Filtered list and CSV match

**Precondition:** fresh database.
**Steps:** sign in as **admin**, open `/report`, choose Status = *Pending*, click
**Filter**, then **Download CSV**.
**Expected:** the CSV holds the same requests as the page and no justification or rejection reason.
**Actual:** 4 rows (No. 10, 9, 5, 2), the same as the page; columns No, Applicant, System,
Level, Status, Created, End date.
**Result:** Pass

## T10. An applicant cannot export other users' requests

**Precondition:** fresh database.
**Steps:** sign in as **user1**. (a) Download the CSV with no filters. (b) Type `user2`
in Search, click **Filter**, then **Download CSV**.
**Expected:** the CSV holds only user1's requests and none of other users.
**Actual:** (a) 4 rows, No. 1–4, all by user1; (b) the file holds only the header row.
**Result:** Pass

## T11. CSV injection protection

**Precondition:** fresh database.
**Steps:** as **admin**, create a system named `=1+1 Test` with the level *Basic*.
As **user1**, submit a request for it (No. 11). As **admin**, download the CSV and open it in Excel.
**Expected:** Excel shows the value as text and does not run it as a formula.
**Actual:** the CSV contains `'=1+1 Test`; Excel shows the text, not `2`.
**Result:** Pass

---

Əbdül Zeynalov ran T5–T11 on 04.12.2026 on a fresh database.
Rasul Huseynzade ran T1–T4 on 06.12.2026.
