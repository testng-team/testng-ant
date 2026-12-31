# TestNG Ant Integration

This repository houses the code related to TestNG Ant integration so as to help run TestNG tests via an Ant build file.

## Pre-requisites

| | Version |
| --- | --- |
| Ant | 1.10.0 or higher |
| TestNG | 4.4.7 or higher, on the class path of the tests, with its dependencies. The class path of the task does not need it. |
| Java for the task | 8 or higher |
| Java for the tests | The one that your version of TestNG needs: 11 from TestNG 7.6.0, and 21 from TestNG 8. The attribute `jvm` of the task selects the JVM of the tests. |
| Java to build this project | 11 or higher |

With TestNG 8, you do not need `testng-cli` or `testng-cli-jcommander`.

## Maintenance

This project is maintained on a best-effort basis, for every version of TestNG, 7.13 and 8 included:

* No fix, no answer time and no release date are guaranteed. After 2.0.0, no other release is planned, maybe for years.
* A new version of TestNG, Ant or Java can break the task, and nothing guarantees a new release for it.
* Issues and pull requests are welcome, but they can stay open for a long time.

This is about `testng-ant` only, and not about Apache Ant or TestNG, which have their own policies.

## Tested versions

This table says what the tests check for the current code. It shows what works today, and is not a promise of support.

| Version | Tests in the CI | Known state |
| --- | --- | --- |
| TestNG 7.13.0 | All the tests, on Linux and Windows. The jar also runs with Ant 1.10.0 and with Ant 1.10.18. | Works |
| TestNG 8.0.0-beta2 | All the tests, on Linux and Windows | Works. Experimental: the final TestNG 8 can be different. |
| Each older release since TestNG 4.4.7 | One build of Ant on Linux, which checks the main functions | Works, with the limits below. An attribute works only if this version of TestNG has the option for it. If not, the task reports a failure. |
| Any other version | None | Unknown. If TestNG has nothing that the task can call, the run fails. |

The [documentation](docs/index.md#attributes) says which attributes do nothing or have limits, such as `mode`, `junit` and `randomizeSuites`.

The tests do not cover each combination of Ant, Java, TestNG and operating system. These versions have limits:

* 5.0, 5.0.1, 5.14.3, 5.14.5, 7.0.0-beta2 and 7.0.0-beta4 do not work, because classes are missing from their jars.
* 5.14.4 and 6.8.15 also need Guice 2.0, JCommander and BeanShell on the class path of the tests. They do not declare all of them.
* 6.13 depends on JCommander 1.66, which is not on Maven Central. Use 1.72.
* TestNG 5.1 and older ignore `suitename` and `testname`, and their suite files need the line `<!DOCTYPE suite SYSTEM "http://testng.org/testng-1.0.dtd">`.
* TestNG 7.12 and older do not work with `forkJvm="false"`, because a wrong option can make them stop Ant.

## Format and lint

With Java 21 or higher, each build checks the code, and fails when one of these tools reports a problem:

* [google-java-format](https://github.com/google/google-java-format), through Spotless. `./mvnw spotless:apply` formats the code.
* [Error Prone](https://errorprone.info) and [NullAway](https://github.com/uber/NullAway). A warning also fails the build.

NullAway checks the code of this project. TestNG is also in the package `org.testng`, so NullAway reads its methods as if they said where null is possible. The older versions of TestNG do not: a green check says nothing about what they return or accept, and the [tests with each version](#tested-versions) do. If TestNG accepts or returns null where NullAway refuses it, put `@SuppressWarnings("NullAway")` on the method, with the reason. The task needs neither these tools nor `@Nullable` at run time, and the tests of the old versions run without them.

With an older Java, the build skips them. The CI always runs them.

## Tests

`./mvnw verify` runs the unit tests, then `src/it/build.xml` in a real Ant, with the jar of the task. The logs are in `target/ant-logs` and `target/it/maven/*/log.txt`. To test the built jar with other versions:

```bash
./mvnw package -DskipTests
./mvnw surefire:test failsafe:integration-test failsafe:verify -Dtestng.version=8.0.0-beta2   # on Java 21
./mvnw failsafe:integration-test failsafe:verify -Dant.version=1.10.0
```

These tests need no network when the local repository of Maven has the dependencies of the build. After a release, run the [sample with Ivy](docs/sample-ivy.md) as it is, with the jars of Maven Central:

```bash
./mvnw verify -Dit.test=PackagedTaskIT#runsTheIvySampleWithMavenCentral -Dit.excludedGroups=none
```

[src/it/versions.txt](src/it/versions.txt) lists the releases of TestNG that the CI tests, each with the last LTS of Java at the date of its release, and Java 8 at least. To test a new release of TestNG, add it there: this is optional, see [Maintenance](#maintenance). To run `src/it/build.xml` with them:

```bash
src/it/run.sh          # the versions for the current Java
src/it/run.sh 6.14.3   # these versions only
src/it/run-test.sh     # checks that run.sh finds the failures
```

The logs are in `target/it/java-*/*/log.txt`.

## Jar location

The releases are on [Maven Central](https://repo1.maven.org/maven2/org/testng/testng-ant/). The last one is 1.0.0: this page and the documentation are for 2.0.0, which is not released yet, and say how to [try its snapshot](docs/index.md#try-200-before-its-release). The [changelog](CHANGELOG.md) has the changes of each release, and [testng.org/testng-ant](https://testng.org/testng-ant/) has the documentation of the task.

This jar contains ONLY the TestNG Ant integration code alone. It is NOT a fat/uber jar that includes TestNG within it.
TestNG jar needs to be explicitly provided in the CLASSPATH for the integration to work fine.

## Publishing

### Snapshots

Each push to `main` publishes the snapshot to `https://central.sonatype.com/repository/maven-snapshots/`, with the workflow `deploy.yml`. A push that changes only Markdown files does not. The workflow only runs from `main`, and skips a version that is not a snapshot.

The workflows publish with [.github/maven-settings.xml](.github/maven-settings.xml). `.github/deploy-test.sh` runs the deployment of a snapshot and of a release with a local server and false credentials: use it after a change of Maven, of the publishing plugin or of these settings. The CI also runs it.

### Releases

First, complete [CHANGELOG.md](CHANGELOG.md), which has the format of [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). For example, for 2.0.0:

* Rename `[Unreleased]` to `[2.0.0] - 2027-01-31`, with the date of the release, and remove its text "Next release: 2.0.0.".
* Add a new empty `[Unreleased]` section above it.
* At the end of the file, replace the link of `[Unreleased]` with these two:

  ```text
  [Unreleased]: https://github.com/testng-team/testng-ant/compare/v2.0.0...HEAD
  [2.0.0]: https://github.com/testng-team/testng-ant/compare/v1.0.0...v2.0.0
  ```

For 2.0.0, also remove the text about the unreleased version from this file, `docs/index.md`, `docs/sample.md` and `docs/sample-ivy.md`: `grep -rn "not released yet" README.md docs` finds it.

To use the changelog for the GitHub release, save a draft release for the new tag: the workflow publishes this draft. Without a draft, GitHub writes the notes from the pull requests.

In the *Actions* tab, select **Release**, then **Run workflow**. Every field is optional:

* `releaseVersion`: the version to release. The default is the current version without `-SNAPSHOT`.
* `nextVersion`: the next development version. The default is the next minor version on `main`, and the next patch version on a branch such as `1.0.x`.
* `resumeTag`: the tag of a release that stopped after its push, such as `v1.0.1`. The workflow then does only what is missing.
* `nothingInPortal`: only with `resumeTag`, see below.

The workflow first runs all the tests of the CI. Then it builds and signs the release, pushes its commit and its tag, publishes it to Maven Central, creates the GitHub release, and sets the next development version. Maven Central publishes the release without a manual step, and nobody can remove it afterwards.

If a run stops after the push of the tag, do not delete the tag:

1. Look at the [deployments in the Central Portal](https://central.sonatype.com/publishing/deployments).
2. If a deployment of this version is in progress or published, wait until `https://repo1.maven.org/maven2/org/testng/testng-ant/<version>/` exists. Then run the workflow again from the same branch, with `resumeTag`. It checks that the published POM and sources are those of the tag, and does not deploy again.
3. If there is no deployment, or if it failed, run the workflow again with `resumeTag` and `nothingInPortal`.

The workflow stops when Maven Central gives no clear answer, for example a timeout. Run it again later.

The workflow pushes to the branch with the `GITHUB_TOKEN`. Two things follow:

* A rule that protects `main` must let this workflow push.
* This push does not start `deploy.yml`. To publish the first snapshot of the next version, run `deploy.yml` by hand, or wait for the next change on `main`.

### Secrets

* `NEXUS_USERNAME` and `NEXUS_PASSWORD`: a [user token of the Central Portal](https://central.sonatype.com/account), not the old OSSRH account.
* `GPG_PRIVATE_KEY` and `GPG_PASSPHRASE`: the key that signs the artifacts.
