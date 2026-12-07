# Releasing ParkPin

## Versions

- CI is the only source of `versionCode` and `versionName`. Do not edit them in `app/build.gradle.kts`.
- `versionCode` = 100 + the run number of the Release workflow. It only ever goes up and is never reused, even if a run fails.
- `versionName` = the tag without a leading `v`. Use semantic versions: `v1.0.0`, `v1.0.1-beta.1`.
- Local builds are `1` / `0.0.0-dev` and must never be uploaded.

## Privacy policy

The privacy policy is at <https://nikhil914.github.io/parkpin/privacy/>. Its source is `parkpin/privacy/index.html` in the `nikhil914/nikhil914.github.io` repository, which publishes from `main`. The app (`PRIVACY_POLICY_URL` in `SettingsScreen.kt`) and the Play listing use this URL. When the app's data use changes (a new permission, SDK or network call), update that page and its "Last updated" date in the same release.

## Signing

There are two keys. Keep them apart.

| Key | Who holds it | Used for |
|---|---|---|
| **App signing key** | Google (Play App Signing). Let Play generate it. | Signs what users download from Play. |
| **Upload key** | Owner's computer plus the GitHub secrets below | Signs the .aab that CI uploads to Play. Google checks it, then re-signs. |

The old `parkpin` key (SHA-256 `4B:44:81:F7:…:F1:AF`) had its password shown in a chat. Do **not** use it for Play. Keep it only for GitHub APKs, or retire it.

### Make a new upload key (on your own computer, never in a chat)

```sh
keytool -genkeypair -v -storetype PKCS12 -keystore parkpin-upload.jks \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 parkpin-upload.jks > parkpin-upload.b64   # macOS: base64 -i parkpin-upload.jks
```

Store `parkpin-upload.jks` and its password in a password manager, with an offline backup. Then in GitHub **Settings > Secrets and variables > Actions**, set `KEYSTORE_BASE64` (contents of the .b64 file), `KEYSTORE_PASSWORD`, `KEY_ALIAS` (`upload`) and `KEY_PASSWORD`. Delete the .b64 file afterwards.

Changing these secrets means GitHub APKs are signed by the new key too. Android cannot update an installed APK signed by the old key. Testers who installed `0.1` from GitHub must uninstall first.

### If the upload key is lost or leaked

Play Console > **Test and release > App integrity > App signing > Request upload key reset**. Generate a new key, export its certificate (`keytool -export -rfc -keystore new.jks -alias upload -file upload_certificate.pem`), and upload the .pem. Google applies it after a short wait. The app signing key is not affected.

## Build a release

1. Make sure `main` is green in **Actions > Android CI** (tests, release lint, release build, 16 KB check).
2. Create and push a tag: `git tag v1.0.0 && git push origin v1.0.0`, or create a release with that tag in the GitHub UI.
3. **Actions > Release** builds and attaches to the GitHub release:
   - `parkpin-v1.0.0.aab`: upload this to Play.
   - `parkpin-v1.0.0.apk`: for GitHub users.
   - `mapping-v1.0.0.txt`: R8 mapping. Play reads it from the .aab automatically. Keep it for decoding other stack traces.
   The .aab and mapping are also kept for 90 days as workflow artifacts.
4. With a signed build and the Play variables below set, the same run uploads the .aab (and R8 mapping) to the Play **internal testing** track. This happens only when the run creates a new GitHub release. If the release already existed, nothing goes to Play.
5. To rebuild an existing tag: **Actions > Release > Run workflow** from `main` with the tag name. Untick "Also upload the .aab to Play internal testing" to skip Play.

## Automatic upload to Play internal testing

The release workflow signs in to Google Cloud with Workload Identity Federation (GitHub's OIDC token, no JSON key) and uploads the .aab with `r0adkll/upload-google-play`.

One-time setup:

1. **Google Cloud (Cloud Shell, project `micromind-516917`).** Each provider in the `github` pool only accepts the repository named in its condition, so this repository needs its own provider and binding:

   ```bash
   PROJECT_ID=micromind-516917
   REPO=nikhil914/Car-park-locator
   gcloud config set project "$PROJECT_ID"
   PROJECT_NUMBER=$(gcloud projects describe "$PROJECT_ID" --format='value(projectNumber)')
   gcloud iam workload-identity-pools providers create-oidc parkpin \
     --location=global --workload-identity-pool=github \
     --issuer-uri="https://token.actions.githubusercontent.com" \
     --attribute-mapping="google.subject=assertion.sub,attribute.repository=assertion.repository" \
     --attribute-condition="assertion.repository=='$REPO'"
   gcloud iam service-accounts add-iam-policy-binding "play-upload@$PROJECT_ID.iam.gserviceaccount.com" \
     --role=roles/iam.workloadIdentityUser \
     --member="principalSet://iam.googleapis.com/projects/$PROJECT_NUMBER/locations/global/workloadIdentityPools/github/attribute.repository/$REPO"
   gcloud iam workload-identity-pools providers list --workload-identity-pool=github --location=global --format='value(name)'
   ```

2. **Play Console > Users and permissions.** ParkPin must already have one .aab uploaded by hand, signed with the same upload key as the `KEYSTORE_*` secrets. The service account `play-upload@micromind-516917.iam.gserviceaccount.com` needs ParkPin app access with "Release apps to testing tracks".
3. **GitHub > Settings > Secrets and variables > Actions > Variables** (variables, not secrets):
   - `GCP_WORKLOAD_IDENTITY_PROVIDER` = `projects/874414672628/locations/global/workloadIdentityPools/github/providers/parkpin`
   - `PLAY_SERVICE_ACCOUNT` = `play-upload@micromind-516917.iam.gserviceaccount.com`
   - `PLAY_RELEASE_STATUS` = `draft`, only while the app has never been published. Play rejects `completed` releases for a draft app. Delete the variable after the first rollout.

If either of the first two variables is missing, or the build is unsigned, the workflow skips the Play upload and still publishes the GitHub release.

To test: push a new tag (for example `v1.0.2`), or run **Actions > Release > Run workflow** with the Play upload box ticked.

Each upload needs a higher versionCode than any build already on Play. CI sets it to 100 + run number, so it always goes up.

## Rollout plan

| Step | Track | Who | Exit rule |
|---|---|---|---|
| 1 | **Internal testing** | Owner plus up to 100 testers | Install works, pre-launch report has no crashes or accessibility errors you have not triaged |
| 2 | **Closed testing** | At least 12 opted-in testers for 14 days in a row (needed for personal accounts created after 13 Nov 2023) | No open P1 bugs, crash-free sessions above 99% |
| 3 | Apply for production access | Console > Dashboard | Answer the questions about the closed test |
| 4 | **Production, staged** | 5% for 2 days, then 20%, 50%, 100% | Move on only when the halt rule has not fired |

**Halt rule:** pause the rollout (Console > Production > Releases > Halt rollout) if any of these happens:
- User-perceived crash rate above 1% or ANR rate above 0.4% for the new version.
- A new crash cluster becomes the top crash.
- A Play policy warning arrives.

Fix, bump the tag, and resume from the same percentage.

First policy review can take several days. Keep the reviewer notes in `docs/PLAY_CONSOLE_ANSWERS.md` (App access) current.

## Closed test: tester plan

- **Goal:** 15 testers enrolled (3 spare), each opted in for 14 days in a row. A tester who leaves and rejoins restarts their 14 days.
- **Who:** friends and family who drive, plus one tablet or foldable owner and one older phone (Android 8 to 10).
- **How:** Console > Test and release > Closed testing > Create track > Testers: add a Google Group or an email list. Share the opt-in link. Each tester must open the link, accept, and install from Play.
- **Schedule:** day 0 invite; day 1 check that 12 or more have opted in; days 2 to 14 one short task every few days (below); day 15 apply for production.
- **Tasks for testers:**
  1. Save a spot in an open car park and walk back with the arrow.
  2. Save in a multi-storey or underground car park and check the floor hint.
  3. Try the AR view.
  4. Turn on flight mode and find the car.
  5. Set a 15-minute meter reminder.
  6. Add the Quick Settings tile and save from it.
  7. Deny location and camera once, then see that the app explains what to do.

## Feedback form (copy into Google Forms)

1. Phone model and Android version (short text)
2. Which tasks did you try? (checkboxes: tasks 1 to 7 above)
3. How close was the arrow when you reached the car? (Within 5 m / 5 to 15 m / 15 to 50 m / Didn't find it)
4. Did the app crash or freeze? If yes, what were you doing? (paragraph)
5. Was anything confusing? (paragraph)
6. Anything hard to read or tap, including with TalkBack or large text? (paragraph)
7. How likely are you to keep using ParkPin? (1 to 5)
8. Can we contact you about your answers? (email, optional)
