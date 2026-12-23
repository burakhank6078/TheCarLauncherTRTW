# TheCarLauncherTRTW — fork notes

- Fork of LazarC11/TheCarLauncher (`upstream`), Turkish translation maintained here (`origin`).
- UI texts use `s("Serbian", "English")`. Turkish lives only in `mib/Tr.java`, keyed by the English text; never edit the upstream call sites for translation (keeps merges clean). Texts with dynamic parts or different Turkish word order use `Mib.t(ctx, sr, en, tr)`.
- `mib/Tr.java` wins over upstream's `assets/lang/tr.tsv` (see `Lang.text`); the shipped build is the `tw` flavor.
- On merges keep: `radio/TwRadio` as the only client of TWUtil module 1 (`TwService` delegates to it), `Updater.REPO` = this fork, our `build.yml` (upstream's deletes old releases and force-pushes a `builds` branch), no `Weather`.
- Stay inside the VW MIB 2 look; do not restyle the interface.
- After every upstream release/merge: run `powershell -ExecutionPolicy Bypass -File tools/check-translations.ps1`, add missing strings to `Tr.java`, write the Turkish bulletin in `CHANGELOG-TR.md`, and tell the user which new features arrived together with the new/changed strings.
- Files use CRLF line endings; keep them.
