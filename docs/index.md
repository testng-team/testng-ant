# TestNG Ant Task

This task runs TestNG tests from an Ant build. It needs Ant 1.10.0, Java 8 and TestNG 4.4.7, or higher versions. The [README](https://github.com/testng-team/testng-ant#tested-versions) has the limits of the older versions of TestNG, and the [changelog](https://github.com/testng-team/testng-ant/blob/main/CHANGELOG.md) has the changes of each release.

The task is maintained on a [best-effort basis](https://github.com/testng-team/testng-ant#maintenance): there is no guarantee of a fix, of a release, or of support for a future version of TestNG. The versions that the README gives as tested work today.

**This page is for `testng-ant` 2.0.0, which is not released yet.** The last release is 1.0.0: see [Use 1.0.0](#use-100). To try 2.0.0, use its [snapshot](#try-200-before-its-release).

## Install the task

Put `testng-ant.jar` in your build, then define the task:

``` xml
<taskdef resource="testngtasks" classpath="lib/testng-ant.jar"/>
```

The class path of the task needs only `testng-ant.jar`. Put `testng.jar` and its dependencies on the class path of the tests, with the attribute `classpathref` or the nested element `<classpath>`.

If you keep `testng.jar` on the class path of the task, put `testng-ant.jar` before it: up to 7.9.0, `testng.jar` has its own older version of the task.

The [sample](sample.md) is a complete build. [Another one](sample-ivy.md) downloads the jars with Apache Ivy.

### Try 2.0.0 before its release

The snapshot `org.testng:testng-ant:2.0.0-SNAPSHOT` changes with each commit, and is not for production. This Maven command downloads it:

``` shell
mvn dependency:get -Dartifact=org.testng:testng-ant:2.0.0-SNAPSHOT -Dtransitive=false -DremoteRepositories=https://central.sonatype.com/repository/maven-snapshots/
```

The jar is then in `~/.m2/repository/org/testng/testng-ant/2.0.0-SNAPSHOT`.

### Use 1.0.0

Download [testng-ant-1.0.0.jar](https://repo1.maven.org/maven2/org/testng/testng-ant/1.0.0/testng-ant-1.0.0.jar) from Maven Central. It needs Java 11, and TestNG 7.10.2 or higher, but not TestNG 8. Put TestNG and its dependencies on the class path of the task too, for example with the jars in `lib/testng`:

``` xml
<taskdef name="testng" classname="org.testng.TestNGAntTask">
    <classpath>
        <pathelement location="lib/testng-ant-1.0.0.jar"/>
        <fileset dir="lib/testng" includes="*.jar"/>
    </classpath>
</taskdef>
```

With TestNG 7.13, also set `suitename` and `testname` to names without a space, for example `suitename="Ant-suite" testname="Ant-test"`. The default names of 1.0.0 have a space, and TestNG 7.13 then fails with "Failed to parse suite".

Some attributes and rules of this page are only in 2.0.0: see [Move from 1.0.0](#move-from-100), and the [changelog](https://github.com/testng-team/testng-ant/blob/main/CHANGELOG.md).

### Move from 1.0.0

* You can use `<taskdef resource="testngtasks"/>`. 1.0.0 does not have this resource, and needs `classname="org.testng.TestNGAntTask"`, with TestNG 7.10.2 or higher on the class path of the task.
* The build fails if TestNG stops before the end of the tests: see [When the build fails](#when-the-build-fails).
* The build also fails if a file of `<classfileset>` can be the one of several classes. This happens only for a file that is not in a directory of the class path, nor at its place under the `dir` of the `<fileset>`. The message names the classes. Set `dir` to the root of the packages.
* The task needs Ant 1.10.0 or higher.
* `forkJvm="false"` needs TestNG 7.13 or higher, on the class path of the tests with its dependencies: see [In the JVM of Ant](#in-the-jvm-of-ant).
* A subclass of the task that uses `org.testng.internal.ant.AntReporterConfig`, for example to override `addConfiguredReporter`, must import `org.testng.ant.internal.AntReporterConfig` and be compiled again. A class compiled with 1.0.0 does not override this method any more.
* `skipFailedInvocationCounts="false"` replaces the value of the suite files with TestNG 7.13 or higher.
* The default names are `Ant-suite` and `Ant-test`, without a space. The paths of some reports have these names.

## Attributes

This task runs TestNG tests, by default in a forked JVM. The names of the attributes are not case-sensitive.

### Which tests to run

Give the tests with one of `classfilesetref`, `xmlfilesetref`, `methods` or `testJar`, or with a nested element: `<classfileset>`, `<xmlfileset>` or a [resource collection](#other-resource-collections). Give their class path with `classpath`, `classpathref` or a nested `<classpath>`.

| Attribute | Description | Default |
| --- | --- | --- |
| `classpath` | A PATH-like structure with the tests, TestNG and its dependencies. | |
| `classpathref` | A reference to such a PATH-like structure. | |
| `classfilesetref` | A reference to a [resource collection](https://ant.apache.org/manual/Types/resources.html#collection) of files with the test classes, such as a [FileSet](https://ant.apache.org/manual/Types/fileset.html). | |
| `xmlfilesetref` | A reference to a [resource collection](https://ant.apache.org/manual/Types/resources.html#collection) of files with the suite files (`testng.xml`). | |
| `methods` | The methods to run, separated by commas. For example, `com.example.Foo.f1,com.example.Bar.f2`. | |
| `testJar` | The path of a jar with the tests and a suite file. | |
| `xmlPathInJar` | The path of the suite file in `testJar`. | `testng.xml` |
| `groups` | The groups to run, separated by commas. Needs test classes or suite files. | All |
| `excludedGroups` | The groups to exclude, separated by commas. | None |
| `testnames` | The names of the `<test>` tags to run, separated by commas. | All |
| `ignoreMissedTestNames` | If `true`, a name in `testnames` that no suite file has is not an error. | `false` |
| `methodSelectors` | The method selectors, separated by commas, each with its priority. For example, `com.example.MySelector:1`. | |

### How TestNG runs them

| Attribute | Description | Default |
| --- | --- | --- |
| `suitename` | The name of the suite, if no suite file gives one. | `Ant-suite` |
| `testname` | The name of the test, if no suite file gives one. | `Ant-test` |
| `parallel` | What to run in parallel: `methods`, `tests`, `classes`, `instances` or `none`. | |
| `threadCount` | The number of threads for `parallel`. | 5 |
| `dataProviderThreadCount` | The number of threads for the data providers with `parallel = true`. | 10 |
| `suiteThreadPoolSize` | The number of suites to run at the same time. | 1 |
| `configFailurePolicy` | After the failure of a configuration method, `skip` the tests that need it, or `continue`. | `skip` |
| `skipFailedInvocationCounts` | If `true`, skip the next invocations of a method with an `invocationCount` after a failure. | The value of each suite file. Before TestNG 7.13, `false` does not replace it. |
| `randomizeSuites` | If `true`, ask TestNG to run the suites in a random order. TestNG 7.13.0 and 8.0.0-beta2 still run them in the given order. | `false` |
| `objectFactory` | The class that creates the instances of the tests, an `ITestObjectFactory`. | |
| `testRunnerFactory` | The class that creates the test runners, an `ITestRunnerFactory`. | |

### Reports and log

| Attribute | Description | Default |
| --- | --- | --- |
| `outputdir` | The directory of the reports. | `test-output` |
| `useDefaultListeners` | If `false`, do not write the default reports. | `true` |
| `listeners` | The classes of the listeners and reporters, separated by commas or spaces. | |
| `reporter` | The class of one more listener. To set its properties, use the [nested element](#reporter). | |
| `verbose` | The level of the log of TestNG. From 5, the log of Ant also has the lines of its `VerboseReporter`. | |
| `dumpCommand` | If `true`, print the configuration of the run in the log, and keep the temporary file that has it. Do not use it with [secrets](#secrets). | `false` |
| `dumpEnv` | If `true`, print the environment variables that the task sets. `ant -debug` shows them. | `false` |
| `dumpSys` | If `true`, print the system properties of Ant. `ant -debug` shows them. | `false` |

#### Secrets

The configuration of the run has the values of the build file, for example the properties of a [reporter](#reporter). The task writes it to a temporary file that only its owner can read, where the system has POSIX permissions, and deletes the file after the run.

`dumpCommand` prints these values and keeps the file, `dumpEnv` and `dumpSys` print the variables and the properties, and `ant -verbose` shows the command line of the JVM, with its system properties. Do not use them when a value is secret, above all in a public CI.

### The result

See also [When the build fails](#when-the-build-fails).

| Attribute | Description | Default |
| --- | --- | --- |
| `haltonfailure` | If `true`, a failed test fails the build. | `false` |
| `failureProperty` | The property to set to `true` after a failure, if `haltonfailure` is `false`. | |
| `haltonskipped` | If `true`, a skipped test fails the build. | `false` |
| `skippedProperty` | The property to set to `true` after a skipped test, if `haltonskipped` is `false`. | |
| `haltonFSP` | If `true`, a failure within the `successPercentage` of its method fails the build. | `false` |
| `FSPProperty` | The property to set to `true` after such a failure, if `haltonFSP` is `false`. | |
| `onHaltTarget` | A target to run just before the task fails the build. It can read the properties `testng.outputdir` and `testng.returncode`. | |

### The JVM of the tests

| Attribute | Description | Default |
| --- | --- | --- |
| `forkJvm` | If `false`, run the tests in the JVM of Ant, which must have the Java version that TestNG needs. Needs TestNG 7.13 or higher. The task then [ignores the options of the forked JVM](#in-the-jvm-of-ant), such as `sysproperty`, `jvmarg` and `timeOut`. | `true` |
| `jvm` | The command that starts the JVM. | `java` |
| `workingDir` | The directory where the JVM starts. | |
| `timeOut` | The maximum duration of the run, in milliseconds. | None |
| `enableAssert` | If `true`, enable the `assert` keyword of Java. | `true` |
| `delegateCommandSystemProperties` | If `true`, pass the properties of the command line of Ant (`-Dname=value`) as system properties. | `false` |
| `suiteRunnerClass` | The main class of the JVM. | The launcher of this task |

#### In the JVM of Ant

Keep the default, `forkJvm="true"`, unless you have a reason to change it. With `forkJvm="false"`, the task ignores these settings without a message:

| Setting | Ignored attributes | Ignored nested elements |
| --- | --- | --- |
| The JVM | `jvm`, `suiteRunnerClass` | `<jvmarg>`, `<bootclasspath>` |
| The system properties | `delegateCommandSystemProperties` | `<sysproperty>`, `<propertyset>` |
| The environment and the directory | `workingDir` | `<env>` |
| The duration of the run | `timeOut` | |
| The diagnostics | `dumpCommand`, `dumpEnv`, `dumpSys` | |

If your tests need one of them, use the forked JVM. If not, a test can read a missing system property, or run in another directory than you expect.

The tests then have their own class loader, but not their own process:

* TestNG, the tests and their dependencies come from the class path of the tests. The task does not look for a missing class in the rest of its own class path, or in the libraries of Ant. If TestNG is missing, the task reports a failure.
* Two things add to the class path of the tests, also in a forked JVM: `testng-ant.jar`, with the jar of your [subclass of the task](#extend-the-task) if you have one, and the class path of Ant if you set its property [`build.sysclasspath`](https://ant.apache.org/manual/sysclasspath.html). If they have TestNG or other libraries, the tests can use them.
* The tests still see the classes of the JDK, and those of Ant itself (`org.apache.tools`).
* `enableAssert` applies to all the classes that this class loader loads: TestNG, the tests and their dependencies. The classes of the JDK and of Ant keep the settings of the JVM of Ant.
* The tests share the rest with Ant and with the other tasks: for example the system properties, the environment, the default locale, the threads and the static fields of the JDK. A test that calls `System.exit` stops Ant.

## When the build fails

By default, a failed test does not fail the build. Set `haltonfailure`, or test the property that `failureProperty` names.

If TestNG stops before the end of the tests, the build fails, even without `haltonfailure`. If you set `failureProperty` and not `haltonfailure`, the task sets the property and logs an error, and the build goes on. This happens, for example, when:

* TestNG is not on the class path, or a class, a listener or a value of the task is wrong.
* TestNG cannot create an instance of a test class.
* A test calls `System.exit`, or the forked JVM crashes.
* The run takes longer than `timeOut`.

With `forkJvm="false"`, a test that calls `System.exit` stops Ant, and the task cannot prevent it. Keep the default, `true`, for tests that you do not control.

With another `suiteRunnerClass`, the task knows only the exit status of the JVM. A status from 1 to 15 is then a normal end of TestNG, so the task cannot tell a JVM that did not start from a failed test.

## Extend the task

A subclass of `org.testng.TestNGAntTask` can override `getSuiteFileNames()`, or `createArguments()` to change the arguments of TestNG:

* With TestNG 7 and older, these arguments go to the command line of TestNG, so all its options work.
* With TestNG 8, only the options of this task work. The run fails for any other option.

Without its own `createArguments()`, the task does not use the command line of TestNG 7.13 or higher: it calls the public setters of TestNG.

The main class of `suiteRunnerClass` gets one argument: `@` and the path of a file, with one argument of TestNG on each line, in the default charset.

## TestNG modes

The task ignores the attributes `mode` and `junit`, and only keeps them for old build files. TestNG does not run JUnit tests since 7.10.0. To run them with TestNG tests, use the [TestNG engine for the JUnit Platform](https://github.com/junit-team/testng-engine).

## Nested Elements

### classpath

The `<testng>` task supports a nested \<classpath\> element that represents a PATH-like structure.

### bootclasspath

The location of bootstrap class files can be specified using this PATH-like structure - ignored if `forkJvm` is `false`. Only Java 8 has this option.

### xmlfileset

The suite definitions (`testng.xml`) can be passed to the task with a FileSet structure.

### classfileset

TestNG can also run directly on classes, also supplied with a FileSet structure. The task keeps only the `.class` files of this FileSet.

### Other resource collections

The test classes can also come from any nested [resource collection](https://ant.apache.org/manual/Types/resources.html#collection) of files, such as `<fileset>` or `<union>`. The build fails if a resource is not a file. The task keeps all their files, so they can be source files too. The compiled classes must still be on the classpath: the task runs the class of the class path that has the name of the file, and not the file itself. The name starts at the directory of the class path or of the `<fileset>` that has the file. Without one, the build fails if the path can be the one of several classes. For example, to run the tests of two source folders at once:

``` xml
<testng classpathref="run.cp">
    <fileset dir="a/b" includes="**/*_Test.java"/>
    <fileset dir="c/d" includes="**/*_Test.java"/>
</testng>
```

### jvmarg

Additional parameters may be passed to the new VM via nested \<jvmarg\> elements. For example:

``` xml
<testng>
    <jvmarg value="-Xmx512m" />
    <!-- ... -->
</testng>
```

### sysproperty

Use nested `<sysproperty>` elements to specify system properties required by the class. These properties will be made available to the virtual machine during the execution of the test. The attributes for this element are the same as for environment variables:

``` xml
<testng>
    <sysproperty key="basedir" value="${basedir}"/>
    <!-- ... -->
</testng>
```

will run the test and make the basedir property available to the test.

### propertyset

You may also use a nested \<propertyset\> element to specify a set of system properties that are defined outside of the TestNG ant task. This allows for more flexible definitions of system properties, for instance selecting all properties with a specific prefix or matching a regex. See the [PropertySet](https://ant.apache.org/manual/Types/propertyset.html) page in the [Ant manual](https://ant.apache.org/manual/) for full details. Here’s a simple example:

``` xml
<project name="Hello World Project">
    <property name="myprop1" value="value 1"/>
    <property name="myprop2" value="value 2"/>

    <propertyset id="propset1">
        <propertyref name="myprop1"/>
        <propertyref name="myprop2"/>
    </propertyset>

    <testng outputdir="${testng.report.dir}" classpathref="run.cp">
        <xmlfileset dir="${test15.dir}" includes="testng-single3.xml"/>
        <propertyset refid="propset1"/>
    </testng>
</project>
```

In this case, the system properties named "myprop1" and "myprop2" are passed along to the TestNG process.

### reporter

An inner `<reporter>` element is an alternative way to inject a custom report listener allowing the user to set custom properties in order to fine-tune the behavior of the reporter at run-time. The element has one classname attribute which is mandatory, indicating the class of the custom listener. In order to set the properties of the reporter, the `<reporter>` element can contain several nested \<property\> elements which will provide the name and value attributes as seen below:

``` xml
<testng>
    <!--... -->
    <reporter classname="com.test.MyReporter">
        <property name="methodFilter" value="*insert*"/>
        <property name="enableFiltering" value="true"/>
    </reporter>
    <!--... -->
</testng>
```

``` java
public class MyReporter implements IReporter {

  public String getMethodFilter() { /* code */ }
  public void setMethodFilter(String methodFilter) { /* code */ }
  public boolean isEnableFiltering() { /* code */ }
  public void setEnableFiltering(boolean enableFiltering) { /* code */ }
  // code
}
```

The build fails if `classname`, or the `name` or the `value` of a property, is missing. An empty `value` is accepted, but TestNG then does not set the property.

You have to consider though that for the moment only a limited set of property types are supported:

- `String`
- `int`
- `boolean`
- `byte`
- `char`
- `double`
- `float`
- `long`
- `short`

### env

It is possible to specify environment variables to pass to the TestNG forked virtual machine via nested `<env>` elements. For a description of the `<env>` element’s attributes, see the description in the [exec](https://ant.apache.org/manual/CoreTasks/exec.html) task.

## Examples

**Suite xml**

``` xml
<testng classpathref="run.cp" outputDir="${testng.report.dir}" haltOnFailure="true">
   <xmlfileset dir="${test14.dir}" includes="testng.xml"/>
</testng>
```

**Class FileSet**

``` xml
<testng classpathref="run.cp" outputDir="${testng.report.dir}" haltOnFailure="true" verbose="2">
    <classfileset dir="${test.build.dir}" includes="**/*.class" />
</testng>
```
