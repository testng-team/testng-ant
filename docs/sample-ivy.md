# Sample with Apache Ivy

This sample is for `testng-ant` 2.0.0, which is not released yet: see [Install the task](index.md#install-the-task). It does not work with 1.0.0. It needs Java 11 or higher, because it uses TestNG 7.13.0.

[Apache Ivy](https://ant.apache.org/ivy/) downloads the task, TestNG and its dependencies from Maven Central, so you copy no jar by hand. This build has three files:

```text
build.xml
ivy.xml
src/example1/SimpleTest.java      the class of the other sample
```

The test class is that of the [sample without Ivy](sample.md).

The dependencies, in `ivy.xml`:

```xml
<ivy-module version="2.0">

    <info organisation="com.example" module="sample"/>

    <configurations>
        <conf name="ant" description="The Ant task"/>
        <conf name="test" description="TestNG, its dependencies, and those of your tests"/>
    </configurations>

    <dependencies>
        <dependency org="org.testng" name="testng-ant" rev="2.0.0" conf="ant->default"/>
        <dependency org="org.testng" name="testng" rev="7.13.0" conf="test->default"/>
    </dependencies>

</ivy-module>
```

Add the libraries that your tests use with `conf="test->default"`.

The build, in `build.xml`:

```xml
<project default="test" xmlns:ivy="antlib:org.apache.ivy.ant">

    <property name="ivy.version" value="2.6.0"/>
    <property name="ivy.jar" location="lib/ivy-${ivy.version}.jar"/>

    <target name="install-ivy">
        <mkdir dir="lib"/>
        <get src="https://repo1.maven.org/maven2/org/apache/ivy/ivy/${ivy.version}/ivy-${ivy.version}.jar"
             dest="${ivy.jar}" skipexisting="true"/>
        <taskdef resource="org/apache/ivy/ant/antlib.xml" uri="antlib:org.apache.ivy.ant" classpath="${ivy.jar}"/>
    </target>

    <target name="resolve" depends="install-ivy">
        <ivy:resolve/>
        <ivy:cachepath pathid="ant.path" conf="ant"/>
        <ivy:cachepath pathid="test.path" conf="test"/>
        <taskdef resource="testngtasks" classpathref="ant.path"/>
    </target>

    <target name="compile" depends="resolve">
        <mkdir dir="build"/>
        <javac srcdir="src" destdir="build" classpathref="test.path" includeantruntime="false"/>
    </target>

    <target name="test" depends="compile">
        <testng groups="fast" haltonfailure="true">
            <classpath>
                <path refid="test.path"/>
                <pathelement location="build"/>
            </classpath>
            <classfileset dir="build" includes="example1/*.class"/>
        </testng>
    </target>

</project>
```

Run it with `ant`. The first run downloads Ivy to `lib`, and the other jars to the cache of Ivy, `~/.ivy2/cache`. The next runs use them.

To use another version of TestNG, change its `rev` in `ivy.xml`. The task works with [these versions](https://github.com/testng-team/testng-ant#supported-versions).

If your build must not use Maven Central, write the address of your own repository in an [`ivysettings.xml`](https://ant.apache.org/ivy/history/2.6.0/settings.html) file beside `build.xml`, and in the `<get>` of the target `install-ivy`.

[Back to the description of the task](index.md)
