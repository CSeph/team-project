# Java quality checks and evidence

Maven checks every Java source under `src/main/java` and `src/test/java` during `validate`.
The project pins Checkstyle **10.26.1**, Google rules, and Google Java Format **1.17.0**.
Checkstyle warnings fail the build. Spotless checks both production and test sources; a normal
build never rewrites files. `checkstyle-suppressions.xml` is intentionally empty: there is no
per-file legacy baseline or blanket source exclusion.

The documented naming adaptation allows the team's established package underscores
(`data_access`, `interface_adapter`, and `use_case`). This avoids breaking existing Java package
APIs. It is a project-specific adaptation, so describe compliance as **the project's Google-based
rules**, rather than claiming an entirely unmodified Google configuration.

## Resolve the IntelliJ DTD warning

`google_checks.xml` references Checkstyle's configuration DTD. An IntelliJ “URI is not registered”
message concerns XML schema resolution; it is separate from Java style violations.

The project now includes exact DTD copies from the pinned Checkstyle JAR under `dtds/`. The
project's `.idea/misc.xml` maps their HTTPS, HTTP, and public identifiers to these local files.
The mappings keep XML validation enabled and work without downloading a schema. Reload or reopen
the project if IntelliJ still displays a cached warning.

In IntelliJ **Settings → Tools → Checkstyle**, confirm engine **10.26.1**, **All sources including
tests**, and the single active **CSC207 Project Google Checks** configuration. The portable
`.idea/checkstyle-idea.xml` uses the same repository rules as Maven. Each teammate installs the
CheckStyle-IDEA plugin on their own computer; Maven enforcement does not depend on that plugin.

If necessary, inspect **Settings → Languages & Frameworks → Schemas and DTDs**. The Checkstyle
configuration URI should resolve to `code/checkstyle/dtds/configuration_1_3.dtd`, and the suppression
URI to `code/checkstyle/dtds/suppressions_1_2.dtd`. Register the local file rather than ignoring the URI
or disabling XML inspections. Existing project SDK and Maven settings are preserved by the mapping.

## Run the quality gate

Use JDK **11** for Google Java Format 1.17.0; newer compiler internals can be incompatible with that
formatter. This formatter requirement does not mean Checkstyle itself requires JDK 11 exclusively.
On this Mac, select the installed Temurin 11 SDK in IntelliJ's Maven runner or run:

```sh
export JAVA_HOME=$(/usr/libexec/java_home -v 11)
export PATH="$JAVA_HOME/bin:$PATH"
mvn --batch-mode --no-transfer-progress clean verify spotless:check
```

For a quick style-only check, run `mvn validate`. For explicit, reviewable formatting, run
`mvn spotless:apply`, inspect the diff, then rerun the quality gate. Spotless formats all Java source
and test files; it does not replace meaningful Javadocs, domain review, or tests.

Do not use `-Dcheckstyle.skip`, `-DskipTests`, or the focused movie/cloud profiles when presenting
whole-project evidence. A focused profile is useful while developing, but its passing result covers
only its selected tests. A clean build also avoids reusing stale class files or report caches.

Ordinary builds deliberately skip the two external API checks unless `DDD_LIVE_TEST=true` is set.
Report these as skipped, not passed. To demonstrate the live provider path as well, explicitly run:

```sh
DDD_LIVE_TEST=true mvn --batch-mode --no-transfer-progress clean verify spotless:check
```

These live checks read movie data; they do not create hosted user accounts or saved-movie rows.
The separate database/Edge Function tests under `supabase/tests/` validate ownership policies,
constraints, and account-deletion behavior using an isolated local PostgreSQL engine.

## Show evidence in a demo or submission

1. Record the commit with `git rev-parse HEAD` and show `git status --short` so the tested revision
   and any uncommitted changes are clear.
2. Show the pinned configuration in `pom.xml`, the empty suppression file, and the fact that both
   Java source roots are checked. Run the complete quality-gate command without skip flags.
3. Show **BUILD SUCCESS**, **zero Checkstyle violations**, the actual test totals, and any skipped
   tests. Save the terminal output with the commit ID and JDK/Maven versions.
4. Open the machine-readable reports:
   - `target/checkstyle-result.xml`: Checkstyle results for the checked sources.
   - `target/surefire-reports/TEST-*.xml`: unit, integration, and application test outcomes.
   - `target/failsafe-reports/TEST-*.xml`: packaged-application outcomes.
5. Explain representative scenarios instead of showing only a test count: metadata/JSON isolation,
   missing movies and provider failures, save/remove through details and profile, restart persistence,
   and account-switch isolation. Test Javadocs identify the inputs, actions, and expected outputs.
6. Show `ApiCsvArchitectureTest` for enforced inward dependencies, then use code review to justify
   responsibilities, interfaces, and SOLID/design-pattern decisions. Static style checks alone do
   not establish clean architecture or runtime correctness.

Passing checks provide reproducible evidence of the configured rules and exercised scenarios.
They do not prove that every input, security issue, accessibility requirement, or concurrent hosted
execution has been covered. Describe local service fixtures separately from live-service checks.

## GitHub Actions evidence

`.github/workflows/java-quality.yml` runs the same JDK 11 quality gate for pushes and pull requests.
A manually dispatched run can explicitly enable the live read-only API checks. The workflow uses
read-only repository permissions and action revisions pinned to verified commit SHAs.

The workflow uploads the checked commit ID, Java/Maven versions, and Checkstyle/Surefire/Failsafe XML
reports even when the build fails. In a demo, open the run for the demonstrated commit and download its
`java-quality-evidence-<commit>` artifact. A workflow file committed locally is not evidence of a
remote CI run: show an actual completed run after the team chooses to push the branch.

The mapping approach follows [IntelliJ's Schemas and DTDs documentation](https://www.jetbrains.com/help/idea/settings-languages-schemas-and-dtds.html).
The rule format follows [Checkstyle configuration documentation](https://checkstyle.org/config.html).
The action repositories document [checkout](https://github.com/actions/checkout),
[Java setup](https://github.com/actions/setup-java), and
[artifact preservation](https://github.com/actions/upload-artifact).
