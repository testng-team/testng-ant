# TestNG Ant Integration

This repository houses the code related to TestNG Ant integration so as to help run TestNG tests via an Ant build file.

## Pre-requisites

* JDK 8 or higher, for Ant and for the tests. To build this project, JDK 11 or higher.
* TestNG 6.0 or higher on the class path of the tests, with its dependencies. The class path of the task does not need it.
* The JDK that your version of TestNG needs: 11 from TestNG 7.6.0, and 21 from TestNG 8. The attribute `jvm` of the task selects the JVM of the tests.
* With TestNG 8, you do not need `testng-cli` or `testng-cli-jcommander`.

Two releases of TestNG do not work as published on Maven Central: 6.8.15 needs Guice 2.0 but does not declare it, and 6.13 depends on a version of JCommander that is not there.

## Tests with each version of TestNG

[src/it/versions.txt](src/it/versions.txt) lists the versions of TestNG that the CI tests, each with the last LTS of Java at the date of its release. Add each new release of TestNG there. To run these tests:

```bash
./mvnw package
src/it/run.sh          # the versions for the current Java
src/it/run.sh 6.14.3   # these versions only
```

## Jar location

The TestNG Ant jar can be downloaded from [here](https://repo1.maven.org/maven2/org/testng/testng-ant/1.0.0/)

This jar contains ONLY the TestNG Ant integration code alone. It is NOT a fat/uber jar that includes TestNG within it.
TestNG jar needs to be explicitly provided in the CLASSPATH for the integration to work fine.