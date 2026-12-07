# Java quality checks

Run Maven from the project root. Use JDK 11 for the pinned Google Java Format version.

Check the Maven runtime with `mvn --version`. The compiler release in `pom.xml` does not
select the Java version that runs Maven or Spotless. Google Java Format 1.17.0 can fail
with `NoSuchMethodError` on newer JDKs.

In IntelliJ, set **Settings > Build, Execution, Deployment > Build Tools > Maven > Runner >
JRE** to an installed JDK 11 (for example, `temurin-11`). A Maven run configuration with
its own JRE setting must also use JDK 11. This does not require changing the application SDK.

IntelliJ's Terminal uses its shell environment, independently of the Maven runner setting.
On macOS, the commands below select an installed JDK 11 for each build. On other systems,
set `JAVA_HOME` to JDK 11 before running Maven.

| Component | Purpose |
| --- | --- |
| `google_checks.xml` | Checkstyle rules for source conventions and documentation. |
| `checkstyle-suppressions.xml` | Empty project suppression list; movie use cases follow the same summary rules. |
| Root `pom.xml` | Pins tool versions, checks production/test sources, and runs Checkstyle during `validate`. |
| `.idea/checkstyle-idea.xml` | Shares the same rules and Checkstyle 10.26.1 with IntelliJ's CheckStyle-IDEA plugin. |
| `.github/workflows/java-quality.yml` | Runs the complete quality command on pushes/PRs and saves reports. |

```sh
JAVA_HOME="$(/usr/libexec/java_home -v 11)" mvn validate
JAVA_HOME="$(/usr/libexec/java_home -v 11)" mvn spotless:check
JAVA_HOME="$(/usr/libexec/java_home -v 11)" mvn clean verify spotless:check
```

The first command runs Checkstyle, the second checks formatting, and the last runs the
complete `clean verify spotless:check` quality gate. Do not copy `#` comments into Maven goals.

`clean` removes old build output. `verify` runs the build through its final checks.
Surefire runs the ordinary JUnit tests; Failsafe runs the packaged-application tests after
the JAR exists. Spotless uses Google Java Format 1.17.0; `spotless:apply` changes formatting
and should be followed by a diff review and tests.

Reports are under `target/checkstyle-result.xml`, `target/surefire-reports/`, and
`target/failsafe-reports/`. Keep the command, exit status, tested commit, and tool versions
with these reports. Report skipped tests separately from passed tests.

Live movie API checks require `DDD_LIVE_TEST=true`; normal builds skip them. Local service
fixtures test cloud adapters without proving the hosted deployment works.

The rules allow existing package underscores and the configured Javadoc scope exemptions.
There are no movie-use-case summary exceptions. Missing `@param`/`@return` tags are allowed;
`MagicNumber` and `ConstantName` are not enabled.
Checkstyle checks conventions, Spotless checks formatting, and JUnit checks asserted behavior.
