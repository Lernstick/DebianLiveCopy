# AGENTS.md

Lernstick "storage media management" app (DebianLiveCopy): NetBeans/Ant build, Debian packaging. The **Swing frontend (`gui/swing/`) is the current maintained version**; the JavaFX frontend (`gui/javafx/`) is an unfinished work in progress. Entry point: `ch.fhnw.dlcopy.DLCopy` (`--new-ui` selects the unfinished JavaFX UI, default is Swing).

## Build

Sibling repos must live in the same parent directory and be built **first**:

```sh
cd ../lernstickTools && gradle build   # -> build/libs/lernstickTools.jar
cd ../jbackpack      && ant jar        # -> dist/JBackpack.jar
cd ../DebianLiveCopy                    # this repo (see note below)
ant jar                                  # -> dist/DLCopy.jar + dist/DLCopy_full.jar
```

Other targets: `ant run` (launch app), `ant javadoc`, `ant checkstyle`, `ant bin-jar` (just `dist/DLCopy.jar`).

The project directory name varies by clone: GitHub clones default to `DebianLiveCopy`, while the GitLab mirror calls it `storage-media-management`. Sibling repos (`lernstickTools`, `jbackpack`) are always cloned as siblings of this directory.

- `nbproject/private/private.properties` (gitignored — never commit) must set `project.JBackpack`, `project.lernstickTools`, `reference.lernstickTools.jar`. CI writes it (see `.gitlab-ci.yml` / `.github/workflows/ci.yml`).
- INSTALL.md is stale (says openjdk-11, `gradle jar`). Local uncommitted changes target JDK 21 (`platform.active=JDK_21__System_`, javac 21) and reference lernstickTools via an absolute path — the committed CI image (`ci/Dockerfile`) still installs openjdk-11, so the two are out of sync. Do not revert or "fix" the local uncommitted changes.

## Tests

TestFX GUI tests need a display and a fake Lernstick environment:

```sh
sudo apt install -y --no-install-recommends junit libmockito-java xauth xvfb
mkdir -pv /run/live/medium
mkdir -pv /usr/lib/syslinux/mbr
touch /usr/lib/syslinux/mbr/mbr.bin
xvfb-run ant test
```

(The `/run/live/medium` + `/usr/lib/syslinux/mbr/mbr.bin` files trick the app into thinking it runs on a Lernstick — see `DebianLiveVersion.java`.)

Single test: `xvfb-run ant test-single -Dtest.includes=<class>` or `ant test-single-method -Dtest.class=<class> -Dtest.method=<method>`.

- Tests live in `test/` (`test.src.dir=test`). `src/test/DbusTest.java` is **not** wired into the build (stale).
- The only real test is `test/ch/fhnw/dlcopy/gui/javafx/ui/StartscreenUITest.java`, targeting the unfinished JavaFX UI; many of its tests are `@Ignore`d. There are no tests for the maintained Swing frontend.

## Checks (CI-enforced)

- `checkstyle -c config/checkstyle/checks.xml src/` (warning severity; also `ant checkstyle`)
- Line endings: no CRLF in `.css/.fxml/.xml/.java/.md/.properties/.svg/.txt`
- xmllint on all FXML; non-`controls` FXML must use the JavaFX 11 namespace `http://javafx.com/javafx/11` (CI checks this — do not "modernize" the FXML namespace)
- `ant 2_check_strings` / `ant 3_sort_strings` wrap `check_strings.sh` / `sort_strings.sh` — note both only cover the Swing bundle, not the JavaFX one (below)

## Debian packaging

`dpkg-buildpackage --no-sign` (needs `build-essential debhelper junit`). Produces `dlcopy`, `dlcopy-exam`, `dlcopy-common` (see `debian/rules`).

## Architecture notes

- `DLCopy.main`: `--new-ui` → `StorageMediaManagement` (JavaFX, unfinished), else `DLCopySwingGUI` (Swing, current maintained version).
- Swing frontend (maintained): `gui/swing/` with NetBeans-generated `.form`/`.java` pairs.
- JavaFX frontend (unfinished work in progress, do not treat as a reference for maintained behavior): `gui/javafx/`, views in `gui/javafx/ui/` (`View`/`SceneContext` glue, `PresentationModel` cross-cutting state), FXML in `src/main/resources/fxml/`, CSS in `fxml/css/`.
- Two string bundles: `ch/fhnw/dlcopy/Strings` (Swing/core, `src/main/java/ch/fhnw/dlcopy/`, maintained) and `strings/Strings` (JavaFX, `src/main/resources/strings/`, unfinished). Both are loaded at runtime; keep them in sync when editing strings.
- Resources: icons/branding under `src/main/resources/`.

## Conventions

**Forbidden:** executing `git add` or `git commit` (or any git write that stages or commits changes) without first presenting the changes to the user and getting explicit approval. Everything must go through a human review before it is added or committed via git.

- Commit style (`.gitmessages`): `feat:` / `refactor:` / `fix:` / `chore:` + description, optional `# VT342105-NNN` issue link.
- FXML and `.css` (unfinished JavaFX UI) are CI-checked for line endings and the JavaFX 11 namespace — keep them clean.
