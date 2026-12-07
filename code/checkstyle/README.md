# Java quality checks

Use an installed **JDK 11** and **Maven 3.9.x** (or IntelliJ's bundled Maven 3).
Run commands from the project root, where `pom.xml` is located.
Terminal commands require `mvn` on `PATH`. IntelliJ's bundled Maven is not automatically
available there; with only bundled Maven, use an IntelliJ Maven run configuration below.

Choose Java 11 in the terminal session before running the checks. Replace the example
Linux/Windows paths with the JDK installation directory, not its `bin` subdirectory.

**macOS (zsh/bash):**

```sh
export JAVA_HOME="$(/usr/libexec/java_home -v 11)"
```

**Linux (bash):**

```sh
export JAVA_HOME="/path/to/jdk-11"
```

**Windows (PowerShell):**

```powershell
$env:JAVA_HOME = "C:\path\to\jdk-11"
```

Then check the Maven runtime on any of these systems:

```sh
mvn --version
```

Its output must report Java version `11`. The compiler release in `pom.xml` does not
select Maven's Java runtime. The pinned Google Java Format 1.17.0 can fail with
`NoSuchMethodError` on newer JDKs. Repeat the environment setup when opening a new terminal.

In IntelliJ, set **Settings > Build, Execution, Deployment > Build Tools > Maven > Runner >
JRE** to an installed JDK 11. A Maven run configuration with its own JRE setting must also
use JDK 11. Its goals field takes `clean verify spotless:check`, without the `mvn` prefix.
IntelliJ's Terminal uses the separate shell setup above. The application SDK can stay as it is.

| Component | Purpose |
| --- | --- |
| `google_checks.xml` | Checkstyle rules for source conventions and documentation. |
| `checkstyle-suppressions.xml` | Empty project suppression list; movie use cases follow the same summary rules. |
| Root `pom.xml` | Pins tool versions, checks production/test sources, and runs Checkstyle during `validate`. |
| `.idea/checkstyle-idea.xml` | Shares the same rules and Checkstyle 10.26.1 with IntelliJ's optional CheckStyle-IDEA plugin. |
| `.github/workflows/java-quality.yml` | Runs the complete quality command on pushes/PRs and saves reports. |

Choose the command for the checks you need; the last command includes the first two.

```sh
mvn validate
mvn spotless:check
mvn clean verify spotless:check
```

The first command runs Checkstyle, the second checks formatting, and the last runs the
complete `clean verify spotless:check` quality gate. Do not copy `#` comments into Maven goals.

The IntelliJ plugin is optional for these commands. If installed, use **CSC207 Project
Google Checks** and **Check Project** in its tool window so the IDE uses the repository's
rules, rather than the bundled Sun or Google defaults.

`clean` removes old build output. `verify` runs the build through its final checks.
Surefire runs the ordinary JUnit tests; Failsafe runs the packaged-application tests after
the JAR exists. Spotless uses Google Java Format 1.17.0; `spotless:apply` changes formatting
and should be followed by a diff review and tests.

Reports are under `target/checkstyle-result.xml`, `target/surefire-reports/`, and
`target/failsafe-reports/`. Keep the command, exit status, tested commit, and tool versions
with these reports. Report skipped tests separately from passed tests.

Live movie API checks require `DDD_LIVE_TEST=true`; normal builds skip them. Local service
fixtures test cloud adapters without requiring a Supabase dashboard account or proving the
hosted deployment works. Live checks also require working movie API configuration.

Some failure-path tests deliberately print `SAVED MOVIES ERROR` or `PROFILE LOADING ERROR`
while checking the failure view. Judge the final Maven result and JUnit failure/error counts;
those console messages alone do not mean a test failed. GitHub Actions runs the same full
quality gate on Ubuntu with Java 11 when the branch is pushed.

The rules allow existing package underscores and the configured Javadoc scope exemptions.
There are no movie-use-case summary exceptions. Missing `@param`/`@return` tags are allowed;
`MagicNumber` and `ConstantName` are not enabled.
Checkstyle checks conventions, Spotless checks formatting, and JUnit checks asserted behavior.
