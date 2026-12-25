# Play Console answers

Privacy policy URL: https://sebastianortiza.github.io/puzzle-hub/privacy

## Data safety (App content → Data safety)

Basis: the app has no `INTERNET` permission, no analytics, no ads, no crash reporting, no third-party SDKs that handle data. Everything stays in app-private storage. Backup is a file the user saves themselves, and Android's own backup (`allowBackup="true"`) is the user's Google account, not the developer.

| Question | Answer |
| --- | --- |
| Does your app collect or share any of the required user data types? | **No** |
| Is all of the user data collected by your app encrypted in transit? | Not asked once you answer No above (the app has no network access) |
| Do you provide a way for users to request that their data is deleted? | Not asked once you answer No above (uninstalling deletes everything) |

Leave every data type unticked. The form then shows "No data collected" on the store page.

Notes if a reviewer asks:
- Android auto-backup to the user's own Google account is a device feature and is not "collection" by the developer.
- Saved games, stats and settings are processed only on the device.

## Other App content forms (expected answers)

| Form | Answer |
| --- | --- |
| Privacy policy | URL above |
| Ads | No, the app contains no ads |
| App access | All functionality available without login or special access |
| Content rating (IARC) | Category: Game. No violence, sexual content, language, controlled substances, gambling, user interaction, location sharing or purchases. Expect Everyone / PEGI 3 |
| Target audience | 13+ is the safe pick (not designed for children, so no Families policy). Choosing under 13 pulls in the Families programme requirements; the app would pass but it is extra work |
| News app | No |
| COVID-19 contact tracing / status | No |
| Government app | No |
| Financial features | None |
| Health features | None |
| Data deletion URL | Not required (no accounts) |
| Advertising ID | Not used. Declare "No" (the app does not use the `AD_ID` permission) |

## Automatic upload to the closed test

`.github/workflows/release.yml`: push a tag `vX.Y.Z` from a commit on `main` and it builds the signed AAB and uploads it to the Play track `alpha`
(Closed testing, default track). `versionCode` = number of commits on `main` (always increases); `versionName` = the tag without `v`.
Release notes come from `distribution/whatsnew/whatsnew-<locale>` (max 500 characters each): **edit them before each tag**.

```
git tag v0.9.1 && git push origin v0.9.1
```

One-time setup (GitHub: Settings > Secrets and variables > Actions, and Settings > Environments > `play-release`, add yourself as required reviewer):

| Secret | Value |
| --- | --- |
| `TINTA_KEYSTORE_BASE64` | `[Convert]::ToBase64String([IO.File]::ReadAllBytes("D:\Projects\Keystore\tinta-upload.jks"))` |
| `TINTA_KEYSTORE_PASSWORD`, `TINTA_KEY_PASSWORD` | the upload key passwords |
| `TINTA_KEY_ALIAS` | `tinta-upload` |
| `PLAY_SERVICE_ACCOUNT_JSON` | full JSON of a Google Cloud service account that has release permission in Play Console (Users and permissions) |

Local signed build is unchanged: `keystore.properties` + `.\gradlew.bat :app:bundlePlayRelease`.
