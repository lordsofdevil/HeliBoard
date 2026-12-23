# HeliBoard Globe

Personal fork of [HeliBoard](https://github.com/HeliBorg/HeliBoard) 4.2 with one added feature: Android's
own globe button below the keyboard switches between the languages enabled in HeliBoard (Android 14+).
Not affiliated with HeliBoard. The changes were written with AI help. License: same as HeliBoard.

## Updating to a new official release
Example for going from 4.2 to 4.3:

1. `git remote add upstream https://github.com/HeliBorg/HeliBoard.git` (only the first time)
2. `git fetch upstream tag v4.3`
3. `git switch -c globe-4.3 globe-4.2`
4. `git merge v4.3`. If there are conflicts, the files to look at are `LatinIME.java`, `SubtypeSettings.kt` and
   `build.gradle.kts`. Keep the official code and add the `SystemSubtypeSync` lines again.
   Delete official files in `.github/workflows` if they come back.
5. Compare the permissions in `AndroidManifest.xml` with `.github/check_apk.py`.
6. `git push -u origin globe-4.3`. This runs the tests and checks, but publishes nothing.
7. Review `https://github.com/lordsofdevil/HeliBoard/compare/v4.3...globe-4.3`, then start the release by hand.
