package org.testng.ant.it;

import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.launch.Launcher;
import org.apache.tools.ant.launch.Locator;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.ant.TestFiles;

/**
 * Runs {@code src/it/build.xml} in a real Ant, with the jar of the task. {@code src/it/run.sh} runs
 * the same file with the older versions of TestNG.
 */
public class PackagedTaskIT {

  /** The artifacts that only this project needs. The others are TestNG and its dependencies. */
  private static final String TEST_ARTIFACTS =
      "(ant|ant-launcher|ant-testutil|assertj-core|byte-buddy|junit|hamcrest(-core)?|surefire-[a-z0-9-]+)"
          + "-[0-9].*";

  private final Path target = Paths.get("target/it/maven").toAbsolutePath();
  private String testngVersion;
  private String taskJar;
  private List<Path> libraries;

  @BeforeClass
  public void findJars() {
    testngVersion = property("it.testng.version");
    taskJar = property("it.jar");
    libraries =
        Stream.of(System.getProperty("java.class.path").split(File.pathSeparator))
            .filter(entry -> entry.endsWith(".jar"))
            .map(Paths::get)
            // "mvn verify" also gives the packaged task to the tests.
            .filter(jar -> !jar.getFileName().equals(Paths.get(taskJar).getFileName()))
            .filter(jar -> !jar.getFileName().toString().matches(TEST_ARTIFACTS))
            .collect(Collectors.toList());
  }

  private static String property(String name) {
    String value = System.getProperty(name);
    assertThat(value).as("the system property %s, which the POM sets", name).isNotBlank();
    return value;
  }

  /** So a new jar on the class path of the tests cannot hide a dependency that the task needs. */
  @Test
  public void usesOnlyTestNGAndItsDependencies() {
    String testng = "testng-" + testngVersion + ".jar";
    assertThat(names()).containsOnlyOnce(testng);
    assertThat(names())
        .filteredOn(name -> !name.equals(testng))
        .allMatch(name -> name.matches("(jcommander|jspecify|slf4j-api|jquery)-[0-9].*"));
  }

  @Test(description = "TestNG 8 has its command line in other artifacts")
  public void needsNoCommandLineOfTestNG8() {
    if (!testngVersion.startsWith("7.")) {
      assertThat(names()).noneMatch(name -> name.matches("(testng-cli|jcommander).*"));
    }
  }

  private List<String> names() {
    return libraries.stream().map(jar -> jar.getFileName().toString()).collect(Collectors.toList());
  }

  @DataProvider
  public Object[][] directories() {
    return new Object[][] {{"simple"}, {"with a space, a comma and é"}};
  }

  @Test(dataProvider = "directories")
  public void runsInAnt(String name) throws Exception {
    Path work = target.resolve(name);
    TestFiles.delete(work);
    Path lib = Files.createDirectories(work.resolve("lib"));
    for (Path library : libraries) {
      Files.copy(library, lib.resolve(library.getFileName()), REPLACE_EXISTING);
    }
    Path jar = Files.copy(Paths.get(taskJar), work.resolve("testng-ant.jar"));
    Path log = work.resolve("log.txt");

    Process ant =
        new ProcessBuilder(
                Paths.get(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dran=" + work.resolve("ant-jvm.txt"),
                "-cp",
                Locator.getClassSource(Project.class)
                    + File.pathSeparator
                    + Locator.getClassSource(Launcher.class),
                "org.apache.tools.ant.Main",
                "-f",
                "src/it/build.xml",
                "-Dtestng-ant.jar=" + jar,
                "-Dtestng.version=" + testngVersion,
                "-Dwork=" + work)
            .redirectErrorStream(true)
            .redirectOutput(log.toFile())
            .start();
    boolean ended;
    try {
      ended = ant.waitFor(3, TimeUnit.MINUTES);
    } finally {
      stop(ant);
    }

    assertThat(ended).as("Ant ended, see %s", log).isTrue();
    assertThat(ant.exitValue()).as("the status of Ant, see %s", log).isZero();
    // A test can stop Ant with the status 0, before the last step.
    assertThat(work.resolve("finished")).exists();
  }

  /** Stops Ant and the JVMs of the tests, which would keep their files open on Windows. */
  private static void stop(Process ant) throws InterruptedException {
    List<ProcessHandle> processes =
        Stream.concat(ant.descendants(), Stream.of(ant.toHandle()))
            .filter(ProcessHandle::isAlive)
            .collect(Collectors.toList());
    processes.forEach(ProcessHandle::destroyForcibly);
    for (ProcessHandle process : processes) {
      try {
        process.onExit().get(30, TimeUnit.SECONDS);
      } catch (ExecutionException | TimeoutException e) {
        throw new IllegalStateException("Cannot stop the process " + process.pid(), e);
      }
    }
  }
}
