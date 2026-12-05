# Forge release provenance

Use [the ledger template](release-evidence-template.json) for each authorized production candidate. Keep a copy with the candidate's tests and build outputs outside the checkout. Mark missing evidence and skipped tests explicitly. Keep private key material, passwords, environment values, and personal backups out of Git, CI logs and the ledger.

## Verify source and dependencies

1. Record the exact clean commit, expected application version and intended tag. Select and verify the exact committed lockfiles and verification metadata. Preserve prior release artifacts and tags intact.
2. Run dependency inventory and verification with the pinned Gradle wrapper and strict verification. The inventory names all 12 locked app configurations and the root buildscript classpath. Ten app configurations contain Maven components. Both test KSP processor configurations are explicitly locked empty. The inventory includes empty configurations even when they have no component or artifact rows. Detached tool inputs are verified by Gradle's checksum metadata when consumed by the applicable task. Preserve their selected tool versions and verified coordinates in the release evidence.

   ```sh
   ./gradlew --console=plain --dependency-verification strict -I tools/release/dependency-inventory.init.gradle :forgeDependencyInventory :app:forgeDependencyInventory
   ```

3. When an approved dependency change requires lock regeneration, use `./gradlew :app:dependencies --write-locks` and review the root buildscript and app lock diffs. Generate candidate checksums in an isolated checkout using the affected tasks and `--write-verification-metadata sha256`. Compare candidate hashes against the official Google Maven, Maven Central or Gradle Plugin Portal artifact, its published digest, or prior independently verified identical bytes. Consult publisher module metadata when a variant's published filename differs from its logical Gradle name. Require a reviewed digest for each accepted file. Investigate mismatches before accepting new values.
4. Run host tests, fixture tests, lint and debug instrumentation on isolated synthetic data. Record the JDK vendor/version/build, Gradle, AGP, Kotlin/Compose, KSP, R8, installed SDK revisions, and selected AAPT2. CI uses strict verification and continues to use explicit unsigned release verification.

## Authorized production build and publication

1. Obtain separate approval for the production build. Configure the existing external production signing inputs per [signing instructions](signing.md). Gradle requires the exact published production certificate fingerprint before it accepts production signing. For a non-production check without signing inputs, run `./gradlew :app:verifyForgeReleaseSigning -Pforge.allowUnsignedRelease=true`.
2. Record a sanitized release build log. Preserve the generated R8 mapping, configuration, seeds, and usage and their SHA-256 hashes together with the candidate. Preserve any additional symbol data actually emitted. Record final application ID, version and APK byte size from the finished file.
3. Use `apksigner verify --verbose --print-certs` on the final APK. Match its public certificate fingerprint against the ledger. Independently compute the whole-file SHA-256 and compare it to the release asset after authorization and upload.
4. Verify ordinary installation and upgrade from the stable version with Play Protect enabled on isolated supported devices. Exercise current and withdrawn metadata, install cancellation, and offline deferral with controlled fixtures. Confirm workout, nutrition, timers and backup compatibility. Record the exact artifact hash for each test.
5. Record owner approval and the immutable commit/tag and verify published assets against the ledger only after approval. Keep all production-artifact fields pending until the authorized production build.

## Forge 1.4.4 Linux verification correction

The production APK was built from commit `0013a6544e964bd55bdc4c6cd52a444c3b866d02` (tree `cf15821051e51349cd08d1b1df103ef7330cce6a`). Its file SHA-256 is `63e8bc6fd105a878a3f5608c2209e048a9c4228214786a507a9787c15689512a`. If approved for publication, tag that original commit and identify the Linux verification descendant separately in the release ledger.

[The original Linux run](https://github.com/ritikverma098/Forge-Fitness-Tracker/actions/runs/47532603598) requested the Maven POM for `org.apache.groovy:groovy-bom:4.0.29`. Its verification metadata already pinned the Gradle module file. This correction preserves that pin and adds the POM SHA-256 `c24277dec93f146bcda25f5ae4391d6527e384e2132efa32184c1e852b42bca9`. A fresh download matched the publisher's SHA-1 `28e01939d9c9e1ff7c2670f5733b1a95824c6411`, the retained artifact and the Gradle cache copy byte for byte. [Maven Central POM](https://repo.maven.apache.org/maven2/org/apache/groovy/groovy-bom/4.0.29/groovy-bom-4.0.29.pom)

## Update and backup policies

Forge checks the exact tagged public release and its selected APK URL, byte size and SHA-256 before and after download, before staging an installation, and before opening a pending Android confirmation. Deferring on inconclusive metadata preserves offline tracking. A draft, prerelease or corroborated missing release invalidates that download. An authoritative change to the selected artifact, or an expired download, invalidates the cached copy. The retention limit is 24 hours. Device time that predates download creation also invalidates the cached copy. Forge can clear its own update cache and abandon an owned session. An APK copied elsewhere or approval already presented by Android remains outside Forge's direct control.

Android-blocked installs do not offer routine retries. Forge retires the file and session when possible. If cleanup fails, its private update journal preserves the rejection for recovery. Android controls the block and Forge does not infer its cause.

The automatic check preference defaults to enabled. It is device-local and excluded from portable backups along with check timestamps and dismissal choices. Restoring an older or current portable backup preserves the receiving installation's preference. Manual checks and explicit install-time verification remain available independently. Backups retain their existing JSON format and are unencrypted. Android document providers control where the user-selected file is stored.
