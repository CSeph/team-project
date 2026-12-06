# Java quality checks

Run Maven from the project root. Use JDK 11 for the pinned Google Java Format version.

| Component | Purpose |
| --- | --- |
| `google_checks.xml` | Checkstyle rules for source conventions and documentation. |
| `checkstyle-suppressions.xml` | Empty project suppression list; movie use cases follow the same summary rules. |
| Root `pom.xml` | Pins tool versions, checks production/test sources, and runs Checkstyle during `validate`. |
| `.idea/checkstyle-idea.xml` | Shares the same rules and Checkstyle 10.26.1 with IntelliJ's CheckStyle-IDEA plugin. |
| `.github/workflows/java-quality.yml` | Runs the complete quality command on pushes/PRs and saves reports. |

```sh
mvn validate                           # Checkstyle; violations fail the build
mvn spotless:check                     # Check formatting without editing files
mvn clean verify spotless:check        # Fresh style, compilation, tests, JAR, and format checks
```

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
