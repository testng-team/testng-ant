# Sample

This sample is for `testng-ant` 2.0.0, which is not released yet: see [Install the task](index.md#install-the-task). It does not work with 1.0.0.

This build compiles and runs a test class. It has these files:

```text
build.xml
lib/testng-ant.jar
lib/testng/          testng.jar and its dependencies
src/example1/SimpleTest.java
```

The test class, in `src/example1/SimpleTest.java`:

```java
package example1;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

public class SimpleTest {

    @BeforeClass(alwaysRun = true)
    public void setUp() {
        // This code runs before the first test of the class.
    }

    @Test(groups = "fast")
    public void aFastTest() {
        System.out.println("Fast test");
    }

    @Test(groups = "slow")
    public void aSlowTest() {
        System.out.println("Slow test");
    }

}
```

The build, in `build.xml`:

```xml
<project default="test">

    <path id="cp">
        <fileset dir="lib/testng" includes="*.jar"/>
        <pathelement location="build"/>
    </path>

    <taskdef resource="testngtasks" classpath="lib/testng-ant.jar"/>

    <target name="compile">
        <mkdir dir="build"/>
        <javac srcdir="src" destdir="build" classpathref="cp" includeantruntime="false"/>
    </target>

    <target name="test" depends="compile">
        <testng classpathref="cp" groups="fast" haltonfailure="true">
            <classfileset dir="build" includes="example1/*.class"/>
        </testng>
    </target>

</project>
```

Run it with `ant`:

```text
test:
   [testng] Fast test
   [testng]
   [testng] ===============================================
   [testng] Ant-suite
   [testng] Total tests run: 1, Passes: 1, Failures: 0, Skips: 0, Ignored: 1
   [testng] ===============================================

BUILD SUCCESSFUL
```

The reports are in `test-output`. Open `test-output/index.html` in a browser.

[Back to the description of the task](index.md)
