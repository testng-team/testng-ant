# TestNG Ant Integration

This repository houses the code related to TestNG Ant integration so as to help run TestNG tests via an Ant build file.

## Pre-requisites

* JDK 8 or higher, for Ant and for the tests. To build this project, JDK 11 or higher.
* TestNG 4.4.7 or higher on the class path of the tests, with its dependencies. The class path of the task does not need it.
* The JDK that your version of TestNG needs: 11 from TestNG 7.6.0, and 21 from TestNG 8. The attribute `jvm` of the task selects the JVM of the tests.
* With TestNG 8, you do not need `testng-cli` or `testng-cli-jcommander`.

The task works with each release of TestNG on Maven Central since 4.4.7, with these exceptions and limits:

* 5.0, 5.0.1, 5.14.3, 5.14.5, 7.0.0-beta2 and 7.0.0-beta4 do not work, because classes are missing from their jars.
* 5.14.4 and 6.8.15 also need Guice 2.0, JCommander and BeanShell on the class path of the tests. They do not declare all of them.
* 6.13 depends on JCommander 1.66, which is not on Maven Central. Use 1.72.
* TestNG 5.1 and older ignore `suitename` and `testname`, and their suite files need the line `<!DOCTYPE suite SYSTEM "http://testng.org/testng-1.0.dtd">`.
* TestNG 7.12 and older do not work with `forkJvm="false"`, because a wrong option can make them stop Ant.
* An attribute works only if your version of TestNG has the option for it. If it does not know the option, the task reports a failure.

## Tests with each version of TestNG

The unit tests run with the last TestNG 7 and with TestNG 8. For the older versions, a build of Ant only checks the main functions: this does not mean that we maintain these versions.

[src/it/versions.txt](src/it/versions.txt) lists the versions of TestNG that the CI tests, each with the last LTS of Java at the date of its release, and Java 8 at least. Add each new release of TestNG there. To run these tests:

```bash
./mvnw package
src/it/run.sh          # the versions for the current Java
src/it/run.sh 6.14.3   # these versions only
src/it/run-test.sh     # checks that run.sh finds the failures
```

## Jar location

The TestNG Ant jar can be downloaded from [here](https://repo1.maven.org/maven2/org/testng/testng-ant/1.0.0/)

This jar contains ONLY the TestNG Ant integration code alone. It is NOT a fat/uber jar that includes TestNG within it.
TestNG jar needs to be explicitly provided in the CLASSPATH for the integration to work fine.