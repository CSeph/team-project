# CSC207 Java style checks

The Maven build checks **every Java file under `src/main/java` and
`src/test/java`** during `validate`. Any Google-style warning fails the build.
The protected code imported from `main` at `b86da8a` keeps its existing formatting.
`checkstyle-suppressions.xml` records its existing violations by file, check (or module ID),
line and, where reported, column. New movie code has no legacy suppressions. The composition
files `AppBuilder.java` and `ProfileOverviewView.java` retain main's four-space indentation
through indentation-only exceptions; their other checks still run. There are no whole-file Checkstyle exclusions.

```sh
mvn validate
mvn spotless:apply
mvn spotless:check
mvn test
```

`spotless:apply` formats the movie-owned sources and new tests selected in `pom.xml` in place;
it excludes protected main sources and the six original main regression tests. It does not supply meaningful
Javadoc or resolve every Checkstyle rule. Review and fix remaining violations.
Spotless is intentionally an explicit command and never rewrites code during a
normal build.

The configuration follows the locally supplied CSC207 course-notes project:

- `maven-checkstyle-plugin` 3.6.0 with Checkstyle 10.26.1.
- The course's vendored Google rules and an explicit protected-main legacy baseline.
- Spotless 2.43.0 with Google Java Format 1.17.0, compatible with Java 11.
- Tests are checked in addition to the course example's production sources.
- Maven compiler `release=11` checks both Java language features and available
  JDK APIs, including when Maven runs on a newer JDK.

One package-name rule is adapted to allow the team's established underscores
(`data_access`, `interface_adapter`, `use_case`). Renaming those packages would
break existing integrations. The baseline and its portable default path also support the unchanged legacy files.
The remaining Google rules are unchanged. Do not add new movie warnings to the baseline;
fix those warnings. Updates to a protected file should review its baseline entries explicitly.

In IntelliJ IDEA:

1. Reload the Maven project after opening `pom.xml`.
2. Install **CheckStyle-IDEA** from Settings → Plugins.
3. Open Settings → Tools → Checkstyle. The tracked
   `.idea/checkstyle-idea.xml` already selects engine **10.26.1**, the project
   Google rules, and **Only Java sources (including tests)**. Confirm these
   values after reloading the project. If needed, add
   `code/checkstyle/google_checks.xml` as the active configuration.
4. Scan the whole project, including tests. Use the repository configuration,
   since the plugin's built-in Google configuration can differ by version.
5. For automatic formatting, install Google Java Format and enable it, or run
   `spotless:apply` from the Maven tool window.

Each teammate installs their own IntelliJ plugins. The portable project settings
use `$PROJECT_DIR$` rather than a laptop-specific path. Maven enforcement travels
with the repository and works without IDE plugins. The plugin scope and portable
path are supported by the upstream [scan-scope enum](https://github.com/jshiell/checkstyle-idea/blob/main/src/main/java/org/infernus/idea/checkstyle/model/ScanScope.java)
and [project-relative configuration implementation](https://github.com/jshiell/checkstyle-idea/blob/main/src/main/java/org/infernus/idea/checkstyle/model/RelativeFileConfigurationLocation.java).
