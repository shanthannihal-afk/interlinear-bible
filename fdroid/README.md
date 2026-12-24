# Publishing on F-Droid

F-Droid builds every app from its source code and signs it with its own key. New apps
are added through a merge request to F-Droid's data repository on GitLab,
[fdroid/fdroiddata](https://gitlab.com/fdroid/fdroiddata). Volunteers review it; this
usually takes a few days to a few weeks, and they may ask for changes.

Files here:

- [`org.hebrewgreekbible.app.yml`](org.hebrewgreekbible.app.yml): the build recipe. It
  goes into fdroiddata as `metadata/org.hebrewgreekbible.app.yml`.
- [`merge-request.md`](merge-request.md): the title and text for the merge request.

The recipe was checked on 2026-12-24: a fresh clone of the v1.6.0 commit, with the
recipe's `prebuild` line applied, builds `app-release-unsigned.apk` (versionCode 29,
internet only for the optional Bible downloads, no dependency-info block).

## Submitting (first time)

1. Create a free account at [gitlab.com](https://gitlab.com/users/sign_up) and confirm
   your email. GitLab may ask you to verify the account (phone or card) before it runs
   the automatic build checks on your copy of fdroiddata; this is free.
2. Open [gitlab.com/fdroid/fdroiddata](https://gitlab.com/fdroid/fdroiddata) and press
   **Fork**, keeping the defaults.
3. In your fork, open the `metadata` folder, choose **+ → New file**, name it
   `org.hebrewgreekbible.app.yml`, and paste the content of the recipe file here.
4. Commit it to a **new branch** (for example `hebrew-greek-bible`) and choose
   **Create merge request**. The target is `fdroid/fdroiddata`, branch `master`.
5. Use the title and text from `merge-request.md`.
6. Watch the pipeline on the merge request and answer the reviewers' questions.

Claude can do steps 2–6 for you in its browser pane once you are signed in to GitLab
there.

A slower alternative is a "Request for Packaging" issue at
[gitlab.com/fdroid/rfp](https://gitlab.com/fdroid/rfp/-/issues): a volunteer then writes
the recipe, which can take months.

## Releasing updates later

F-Droid checks this repository for new tags (`UpdateCheckMode: Tags`) and builds them.
For each release:

1. Bump `versionCode` and `versionName` in `android-app/app/build.gradle.kts` and add
   `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` (500 characters at
   most).
2. If the data changed, run `npm run package` in `data-pipeline/` and commit
   `android-app/app/bible-data/`.
3. Commit, tag `v<versionName>` (for example `v1.1.1`), and push the tag.

A tag is built only if the data for that version is committed in the same commit or
before it.
