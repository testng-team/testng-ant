# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Before 1.0.0, the task was in TestNG. The sections `TestNG x.y` have the versions of TestNG, not of `testng-ant`. They were written in 2026, from the [changelog](https://github.com/testng-team/testng/blob/master/CHANGELOG.md) and the Git history of TestNG, and from a comparison of the task in the releases on Maven Central. The TestNG releases without a section have no known change of the task. TestNG 5.2 to 5.4 are not on Maven Central, so their sections have only what the changelog says. A section without a date has none in these sources.

## [Unreleased]

## [2.0.0] - 2026-12-31

One jar now works with TestNG 4.4.7 to 7.13, on Ant 1.10.0 or higher and Java 8 or higher. The support of TestNG 8, which needs Java 21, is experimental: its last version is 8.0.0-beta2, and the tests run with it. The [README](README.md#tested-versions) says what is tested for each version.

### Added

- Experimental support of TestNG 8, tested with 8.0.0-beta2. You do not need `testng-cli` or `testng-cli-jcommander` ([#18](https://github.com/testng-team/testng-ant/pull/18)).
- TestNG 4.4.7 to 7.9.0, and Java 8 ([#21](https://github.com/testng-team/testng-ant/pull/21)).
- `<taskdef resource="testngtasks"/>`, which TestNG 7.13 no longer has. The class path of the task needs only `testng-ant.jar` ([#13](https://github.com/testng-team/testng-ant/issues/13)).
- The documentation lists the settings that `forkJvm="false"` ignores, and says that the maintenance is on a best-effort basis ([#46](https://github.com/testng-team/testng-ant/issues/46)).
- The test classes can come from any nested resource collection of files, such as `<fileset>` or `<union>` ([#11](https://github.com/testng-team/testng-ant/issues/11)).

### Changed

- **Breaking:** The build fails when TestNG stops before the end of the tests, even without `haltonfailure`. For example, TestNG cannot create an instance of a test class, a test calls `System.exit`, or the run takes longer than `timeOut`. Before, the build could be successful without any test. If you set `failureProperty` and not `haltonfailure`, the task sets the property and the build goes on. A failed test still does not fail the build by default ([#10](https://github.com/testng-team/testng-ant/issues/10)).
- **Breaking:** The build fails if a file of `<classfileset>` can be the one of several classes. Before, the task took the first class that it found, which could be the wrong one ([#31](https://github.com/testng-team/testng-ant/pull/31)).
- **Breaking:** The task needs Ant 1.10.0 or higher. Ant 1.9 and older are at their end of life.
- **Breaking:** `forkJvm="false"` needs TestNG 7.13 or higher, because older versions can stop the JVM of Ant.
- **Breaking:** With `forkJvm="false"`, TestNG, the tests and their dependencies come from the class path of the tests. Before, a missing class could also come from the class path of the task or from the libraries of Ant, so the tests could run with another TestNG ([#44](https://github.com/testng-team/testng-ant/issues/44)).
- **Breaking:** `skipFailedInvocationCounts="false"` replaces the value of the suite files with TestNG 7.13 or higher. Before, `false` had no effect ([#32](https://github.com/testng-team/testng-ant/pull/32)).
- **Breaking:** The default names of the suite and of the test are `Ant-suite` and `Ant-test`, and not `Ant suite` and `Ant test`. The paths of some reports have these names. With the old ones, the task fails with TestNG 7.13 ([#16](https://github.com/testng-team/testng-ant/pull/16), by Ryan Schmitt).
- **Breaking:** The JVM of the tests starts `org.testng.ant.internal.TestNGLauncher`, and not `org.testng.TestNG`. With TestNG 8, a subclass of the task that adds an option to `createArguments()` gets an error if the task does not have this option.
- **Breaking:** The internal classes are in `org.testng.ant.internal`, and not in `org.testng.internal.ant`, which is also in `testng.jar` 7.3.0 to 7.9.0. A subclass of the task that overrides `addConfiguredReporter` must change its import and be compiled again.

### Fixed

- A space after a comma in `groups` and `excludedGroups` no longer splits the argument ([#9](https://github.com/testng-team/testng-ant/issues/9)).
- The path of the test classes can contain a comma ([#12](https://github.com/testng-team/testng-ant/issues/12)). The task finds the name of each class from the class path and the directory of the `<fileset>`, and fails if a file can be the one of several classes.
- Several `methodSelectors` reach TestNG. Before, it ignored them.
- The values can contain any character, whatever the default charset is ([#25](https://github.com/testng-team/testng-ant/issues/25)).
- `enableAssert`, which is `true` by default, also works with `forkJvm="false"`. Before, a test with a false Java `assert` could pass there ([#43](https://github.com/testng-team/testng-ant/issues/43)).
- `forkJvm="false"` without `verbose` no longer fails with a `NullPointerException` on a line of the `VerboseReporter` ([#26](https://github.com/testng-team/testng-ant/issues/26)).
- A `<reporter>` without `classname`, or with a property that has no name or no value, fails with a clear message ([#34](https://github.com/testng-team/testng-ant/pull/34)). Before, TestNG got the text `null`. An empty value stays accepted: TestNG does not set the property.
- A TestNG with neither the setters of 7.13 nor the command line of the older versions stops with a clear message, and not with a `StackOverflowError` ([#42](https://github.com/testng-team/testng-ant/issues/42)).
- The documentation has all the attributes, and the right default values.

### Security

- On POSIX systems, only the owner can read the temporary files of the task. The configuration can contain secrets, such as the property of a reporter ([#45](https://github.com/testng-team/testng-ant/issues/45)).

## [1.0.0] - 2024-06-19

The first release outside TestNG. It needs TestNG 7.10.2 or higher and Java 11 or higher.

### Changed

- `junit` and `mode` do nothing, because TestNG 7.10 no longer runs JUnit tests.

### Removed

- The `testngtasks` resource, which stays in `testng.jar` up to TestNG 7.12. `<taskdef resource="testngtasks"/>` works only with that one ([#13](https://github.com/testng-team/testng-ant/issues/13)).

## [TestNG 7.13.0] - 2026-12-22

### Removed

- The `testngtasks` resource, which still named the task although TestNG no longer had it ([testng#3281](https://github.com/testng-team/testng/pull/3281)).

## [TestNG 7.10.0] - 2024-04-07

### Removed

- The task, which moved to this repository ([testng#3033](https://github.com/testng-team/testng/issues/3033)).

## [TestNG 7.8.0] - 2023-05-19

### Added

- `ignoreMissedTestNames`, by Bruce Wen.

## [TestNG 7.3.0] - 2020-08-07

### Added

- `forkJvm` ([testng#2304](https://github.com/testng-team/testng/pull/2304)).

### Changed

- The class for `<reporter>` is `org.testng.internal.ant.AntReporterConfig`, and not `org.testng.ReporterConfig` ([testng#2306](https://github.com/testng-team/testng/pull/2306)).

## [TestNG 7.1.0] - 2019-12-24

### Removed

- `listener`. Use `listeners`.

## [TestNG 6.13] - 2017-11-22

### Changed

- The task writes all its messages with the log of Ant, by Krishnan Mahadevan ([testng#1589](https://github.com/testng-team/testng/issues/1589)).

## [TestNG 6.12] - 2017-07-25

### Changed

- A subclass of the task can change the arguments with `createArguments()`, by Denys Kurylenko.

### Fixed

- `<classfileset>`, which could fail with "Cannot load class from file", by Olivier Mourez ([testng#1430](https://github.com/testng-team/testng/issues/1430)).

## [TestNG 6.6] - 2012-07-14

### Changed

- The task no longer adds the `VerboseReporter` by default. It did so from TestNG 6.4.

## [TestNG 6.5.1] - 2012-04-10

### Added

- `mode`, with the values `testng`, `junit` and `mixed`, by Lukas Jungmann.

### Changed

- `classfilesetref` and `xmlfilesetref` accept a resource collection, by Lukas Jungmann. This needs Ant 1.7.0 or higher.

## [TestNG 6.2] - 2011-08-18

### Added

- `xmlPathInJar`.

## [TestNG 5.14.10] - 2011-02-15

### Removed

- `junit-converter` in the `testngtasks` resource.

### Fixed

- `testng` is again in the `testngtasks` resource. TestNG 5.14.9 did not have it, by mistake.

## [TestNG 5.14.7] - 2011-01-27

### Added

- `methodSelectors`, by toddq.

## [TestNG 5.14.1] - 2010-10-02

### Added

- `randomizeSuites`, by Nalin Makar.

### Fixed

- `testng.jar` has the `testngtasks` resource again. The releases 5.13 to 5.14 on Maven Central do not have it.

## [TestNG 5.14] - 2010-08-28

### Added

- `suiteThreadPoolSize`.

### Removed

- `target`, `annotations`, `sourcedir`, `sourcedirref` and `<sourcedir>`, because TestNG no longer reads the annotations of Javadoc.

### Fixed

- `excludedgroups`, which did not work because of a typing error.
- `<classfileset>` without any class, and several classes separated by commas.

## [TestNG 5.13] - 2010-07-31

### Added

- `methods`, `testNames`, `configFailurePolicy` (by Todd Quessenberry) and `<propertyset>` (by Todd Wells).

## [TestNG 5.11] - 2009-12-08

### Added

- `dataProviderThreadCount`, by Adrian Grealish.

### Fixed

- `classfilesetref`, by Ed Randall.

## [TestNG 5.10] - 2009-05-23

### Fixed

- `<xmlfileset>`, by Sean Shou.

## [TestNG 5.9] - 2009-04-09

### Added

- `delegateCommandSystemProperties` (by Justin) and `testRunnerFactory` (by Vitalyi Pamajonkov).

## [TestNG 5.7] - 2007-11-08

### Added

- `skipFailedInvocationCounts`.

## [TestNG 5.6] - 2007-06-14

### Added

- `<reporter>`, which gives properties to a reporter, and `objectFactory`.

## [TestNG 5.5] - 2007-01-25

### Added

- `threadCount`, `onHaltTarget`, `dumpEnv`, `dumpSys` and `annotations`, which replaced `target`. TestNG 5.1 does not have them. They can be in TestNG 5.2 to 5.4 already.

### Fixed

- `useDefaultListeners`.

## [TestNG 5.4]

### Fixed

- The paths with spaces.

## [TestNG 5.3] - 2006-10-30

### Added

- `listeners`, `parallel`, `suiteName` and `testName`.

### Fixed

- The paths with spaces in a file set, and empty values of `groups` and `excludedGroups`.

## [TestNG 5.2]

### Added

- `useDefaultListeners`.

### Changed

- The task gives the arguments to TestNG in a file.

## [TestNG 5.0] - 2006-07-19

### Added

- `jvm`, `workingDir`, `timeout` and `listener`.

### Fixed

- `haltOnFSP`, which was always true.

## [TestNG 4.6.1]

### Added

- `reporter`. It was not there in TestNG 4.4.7, the previous release on Maven Central.

## [TestNG 4.3]

### Added

- `excludedGroups`.

## [TestNG 4.0] - 2005-10-11

### Changed

- The task creates the output directory if it does not exist.

## [TestNG 2.5] - 2005-08-08

### Added

- The `testngtasks` resource, for `<taskdef resource="testngtasks"/>`.

## [TestNG 2.4] - 2005-07-05

The first version for which the changelog of TestNG names the task.

### Added

- `groups`.

[Unreleased]: https://github.com/testng-team/testng-ant/compare/v2.0.0...HEAD
[2.0.0]: https://github.com/testng-team/testng-ant/compare/v1.0.0...v2.0.0
[1.0.0]: https://github.com/testng-team/testng-ant/releases/tag/v1.0.0
[TestNG 7.13.0]: https://github.com/testng-team/testng/tree/v7.13.0
[TestNG 7.10.0]: https://github.com/testng-team/testng/tree/7.10.0
[TestNG 7.8.0]: https://github.com/testng-team/testng/tree/7.8.0
[TestNG 7.3.0]: https://github.com/testng-team/testng/tree/7.3.0
[TestNG 7.1.0]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#710---2019-12-24
[TestNG 6.13]: https://github.com/testng-team/testng/tree/6.13
[TestNG 6.12]: https://github.com/testng-team/testng/tree/6.12
[TestNG 6.6]: https://github.com/testng-team/testng/tree/testng-6.6
[TestNG 6.5.1]: https://github.com/testng-team/testng/tree/testng-6.5.1
[TestNG 6.2]: https://github.com/testng-team/testng/tree/testng-6.2
[TestNG 5.14.10]: https://github.com/testng-team/testng/tree/testng-5.14.10
[TestNG 5.14.7]: https://github.com/testng-team/testng/tree/testng-5.14.7
[TestNG 5.14.1]: https://github.com/testng-team/testng/tree/testng-5.14.1
[TestNG 5.14]: https://github.com/testng-team/testng/tree/testng-5.14
[TestNG 5.13]: https://github.com/testng-team/testng/tree/testng-5.13
[TestNG 5.11]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#511---2009-12-08
[TestNG 5.10]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#510
[TestNG 5.9]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#59---2009-04-09
[TestNG 5.7]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#57
[TestNG 5.6]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#56---2007-06-14
[TestNG 5.5]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#55---2007-01-25
[TestNG 5.4]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#54
[TestNG 5.3]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#53---2006-10-30
[TestNG 5.2]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#52
[TestNG 5.0]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#50---2006-07-19
[TestNG 4.6.1]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#46---2006-02-27
[TestNG 4.3]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#43
[TestNG 4.0]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#40---2005-10-11
[TestNG 2.5]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#25---2005-08-08
[TestNG 2.4]: https://github.com/testng-team/testng/blob/master/CHANGELOG.md#24---2005-07-05
