# Forge v1.4.4 release verification

**Security & Release Reliability Update.** Forge 1.4.4 hardens update validation and recovery, makes automatic GitHub checks optional, discloses unencrypted backups before export and sanitizes production diagnostic logs. It retains Forge Dark, the production signing identity and existing workout and nutrition records.

- Android 8.0/API 26 and newer, target API 37.
- Application ID `com.forge.workout`, version code 13, Room schema 4 and portable backup format 3.
- APK SHA-256 `63e8bc6fd105a878a3f5608c2209e048a9c4228214786a507a9787c15689512a`, 6,695,620 bytes.
- Production certificate SHA-256 `7845655dd1614ae614f9cf0b1386f1c215fe3a8b96b0c16415116460cb425019`. The public APK verified with one signer and valid v2 and v3 signatures.

[GitHub release](https://github.com/ritikverma098/Forge-Fitness-Tracker/releases/tag/v1.4.4) · [Download APK](https://github.com/ritikverma098/Forge-Fitness-Tracker/releases/download/v1.4.4/Forge-1.4.4.apk) · [SHA256SUMS.txt](https://github.com/ritikverma098/Forge-Fitness-Tracker/releases/download/v1.4.4/SHA256SUMS.txt)

## Source and build provenance

Tag `v1.4.4` points to `0013a6544e964bd55bdc4c6cd52a444c3b866d02`, the original production build commit embedded in the APK. Its tree is `cf15821051e51349cd08d1b1df103ef7330cce6a`. The approved descendant `5f34f32fd6406643cdb19c5bc1742fe9fe0a5048` adds the missing official Maven POM checksum for `org.apache.groovy:groovy-bom:4.0.29` and records the evidence. The application code, resources, permission manifest, dependency lockfiles, compiler and R8 settings, Room schema and signing configuration match the original build. The published binary is the retained production candidate.

The publisher POM matched its published SHA-1 and two retained copies. Its SHA-256 is `c24277dec93f146bcda25f5ae4391d6527e384e2132efa32184c1e852b42bca9`. The existing Gradle module pin was preserved. [Publisher POM](https://repo.maven.apache.org/maven2/org/apache/groovy/groovy-bom/4.0.29/groovy-bom-4.0.29.pom) · [Release provenance process](release-provenance.md)

The original Linux run failed on that missing pin. Two standard runs on the correction reached the build tasks and were blocked by Maven Central HTTP 429 for the already-pinned Robolectric native-runtime JAR. The successful isolated run checked out the corrected source and fetched that JAR from an alternate Maven Central endpoint, validating it against the existing SHA-256 pin before using the runner cache. Strict verification found all 13 locked graphs and all 136 release runtime coordinates unchanged. [Original run](https://github.com/ritikverma098/Forge-Fitness-Tracker/actions/runs/47532603598) · [Rate-limited attempts](https://github.com/ritikverma098/Forge-Fitness-Tracker/actions/runs/47534456850) · [Successful isolated Linux run](https://github.com/ritikverma098/Forge-Fitness-Tracker/actions/runs/47536465608) · [Successful main CI at the correction](https://github.com/ritikverma098/Forge-Fitness-Tracker/actions/runs/47538043146)

## Test and installation results

| Check | Result |
| --- | --- |
| Host and importer suites | 768 host and Robolectric tests and 21 importer tests passed on Linux. No failures or skips. |
| Lint and builds | Debug build, debug lint, release lint and optimized unsigned release verification passed. Release lint reported eight warnings and zero errors. |
| Instrumentation | 54 tests passed on the reviewed hardening tree on Android 17. Hosted CI did not run this suite. |
| Controlled install and upgrade | Android 8 and Android 17 accepted normal installation and in-place upgrades with synthetic records. Android 17 gave the exact APK an explicit SAFE verdict in controlled testing and completed a clean post-install scan. The first Android 8 fresh-install verifier timeout was inconclusive. A subsequent fresh install completed with ALLOW. |
| Public updater, Android 17 | Stock Forge 1.4.2 used public GitHub metadata to download and verify the APK in-app. Android’s normal installer completed after Play Protect returned ALLOW. The completed post-install scan reported “No harmful apps found.” |
| Public updater data preservation | Android first install time and the installed APK hash were verified. Backup exports matched after excluding their export timestamps. The fixture contained 10 workouts, 184 sets, 4 routines, 5 diary entries and 1 recipe. Manual update check in 1.4.4 reported “Forge is up to date.” |
| Settings and rest alerts | Isolated Android 17 tests covered notification access, exact-alarm grant and revocation, precise background rest alerts, the backup privacy disclosure and persistent opt-out with manual updates still available. |
| Physical phone | The owner confirmed normal installation, functioning app and a safe Play Protect result on a Samsung SM-S918B running Android 17. Individual device workflows were not separately reported. |

Play Protect results describe the tested v1.4.4 artifact and environments. Forge 1.4.3 remains withdrawn. [Withdrawal record](release-1.4.3.md)

## Before updating

Create and verify a portable backup outside Forge. It is unencrypted JSON, so keep it private and choose the file provider deliberately. Existing production-signed 1.4.2 installations can upgrade in place via **Settings → About Forge → Check for Updates**. Development-signed installations need the one-time [signing migration](signing.md).
