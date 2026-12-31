# Changelog

## 2.0.0 (not released yet)

One jar now works with TestNG 4.4.7 to 8, on Ant 1.8.0 or higher and Java 8 or higher. The [README](README.md#supported-versions) says what is tested for each version.

### Changes that can break a build

- The build fails when TestNG stops before the end of the tests, even without `haltonfailure`. For example, TestNG cannot create an instance of a test class, a test calls `System.exit`, or the run takes longer than `timeOut`. Before, the build could be successful without any test. If you set `failureProperty` and not `haltonfailure`, the task sets the property and the build goes on. A failed test still does not fail the build by default ([#10](https://github.com/testng-team/testng-ant/issues/10)).
- `forkJvm="false"` needs TestNG 7.13 or higher, because older versions can stop the JVM of Ant.
- The default names of the suite and of the test are `Ant-suite` and `Ant-test`, and not `Ant suite` and `Ant test`. The paths of some reports have these names ([#16](https://github.com/testng-team/testng-ant/pull/16), by Ryan Schmitt).
- The JVM of the tests starts `org.testng.internal.ant.TestNGLauncher`, and not `org.testng.TestNG`. With TestNG 8, a subclass of the task that adds an option to `createArguments()` gets an error if the task does not have this option.

### Added

- TestNG 8. You do not need `testng-cli` or `testng-cli-jcommander` ([#18](https://github.com/testng-team/testng-ant/pull/18)).
- TestNG 4.4.7 to 7.9.0, and Java 8 ([#21](https://github.com/testng-team/testng-ant/pull/21)).
- `<taskdef resource="testngtasks"/>`, which TestNG 7.13 no longer has. The class path of the task needs only `testng-ant.jar` ([#13](https://github.com/testng-team/testng-ant/issues/13)).
- The test classes can come from any nested resource collection of files, such as `<fileset>` or `<union>` ([#11](https://github.com/testng-team/testng-ant/issues/11)).

### Fixed

- A space after a comma in `groups` and `excludedGroups` no longer splits the argument ([#9](https://github.com/testng-team/testng-ant/issues/9)).
- The path of the test classes can contain a comma ([#12](https://github.com/testng-team/testng-ant/issues/12)). The task finds the name of each class from the class path and the directory of the `<fileset>`, and fails if a file can be the one of several classes.
- Several `methodSelectors` reach TestNG. Before, it ignored them.
- The values can contain any character, whatever the default charset is ([#25](https://github.com/testng-team/testng-ant/issues/25)).
- `forkJvm="false"` without `verbose` no longer fails with a `NullPointerException` on a line of the `VerboseReporter` ([#26](https://github.com/testng-team/testng-ant/issues/26)).
- The documentation has all the attributes, and the right default values.

## 1.0.0 (2024-06-19)

The first release outside TestNG. It needs TestNG 7.10.2 or higher and Java 11 or higher.
