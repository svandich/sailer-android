<p align="center">
  <img src="docs/icon.svg" width="96" alt="Sailer logo">
</p>

# Sailer

An Android app for [U-Cursos](https://www.u-cursos.cl), Universidad de
Chile's course platform. Sailer shows its sections as native screens; what
has none opens in the real site, so nothing is missing.

**Website:** [sailer.erz.cl](https://sailer.erz.cl)

## Features

- **Sign in once.** A native sign-in form. If your session expires or the
  network drops, Sailer signs back in on its own.
- **Encrypted credentials.** Your password is stored with AES-256 and an
  Android Keystore key that never leaves your phone. It isn't included in
  backups.
- **Native sections.** Forum, grades, material, assignments, mail, polls,
  news and the rest, sized for a phone, with stars, downloads and a filter for
  long lists. Switch between a course's sections from the top bar.
- **Conversations you can follow.** Forum replies are drawn as a tree, so you
  can see who answers whom, and branches fold away. Going back to the forum
  leaves you where you were.
- **Files without downloading them.** Preview PDFs and images, and see what's
  inside compressed files.
- **Attendance at a glance.** A chart of how many classes you've been to, and
  how each one went.
- **Native forms.** Write messages, mails and events with your phone's own
  date, time and file pickers.
- **Native calendar.** Your schedule (Horario) and every course's calendar
  as Summary, Agenda, Day, 3-day, Week and Month views sized for a phone, with
  holidays.
- **QR attendance.** For whoever takes the roll: a full-screen scanner that
  checks students in instantly.
- **Your courses one tap away.** A side menu with your schedule, favorites, this
  semester's courses, communities and institutions, and U-Cursos's doodle on
  special days.
- **Opens U-Cursos links.** Links to www.u-cursos.cl from other apps open in
  Sailer. Since Android 12 you have to allow it first, from Settings → Links;
  or share the link and pick "Open in Sailer".
- **Report a problem.** From the three dots, or when the app crashes: it leaves a
  mail ready with the page's HTML, a screenshot and what you want to tell us. You
  choose what to attach.
- **Your theme and language.** Ralsei, UCursos+, Classic (the colors of the
  website) or Cobalt2, each light or dark; Spanish or English. Kept even after you sign out.

## Install

Requires Android 7.0 or newer.

- **F-Droid (recommended, updates automatically):** in F-Droid, go to
  Settings → Repositories, tap **+** and add
  `https://sailer.erz.cl/fdroid/repo`. Its fingerprint is
  `507CBFB86580379E43BD37A900DD8AEA3006A21D3DBF0EA1E9C34972E5828ED0`.
- **APK:** download the latest release from
  [sailer.erz.cl/apk](https://sailer.erz.cl/apk/) or the
  [releases page](https://github.com/svandich/sailer-android/releases). You'll need
  to allow installing unknown apps, and update by hand.

Coming from 1.0.1? Uninstall it first: the app's signature changed.

## Privacy

- Your password is only ever sent to u-cursos.cl, over HTTPS, through the
  site's own sign-in form.
- No analytics, ads or trackers. Sailer has no servers of its own.
- The site's own trackers are blocked too: Google Analytics, Google Fonts, and
  the counter that tells it who's online.
- Bug reports go through your own mail app, and only if you send them. They can
  include what was on the page, names and grades too.
- Certificate errors are never ignored.
- Signing out from the menu (Salir) deletes your saved credentials. Your
  theme and language settings stay on the phone.

## Help

Found a bug? In the app, tap the three dots → "Reportar un problema". You can
also write to dev.sailer@erz.cl or [open an issue](https://github.com/svandich/sailer-android/issues); issues are public, so
don't attach pages or screenshots with people's data there.

Working on the code? See [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

---

Sailer is an independent project and is not affiliated with Universidad de
Chile or U-Cursos.
