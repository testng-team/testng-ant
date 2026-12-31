package org.testng.ant.it;

import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.launch.Launcher;
import org.apache.tools.ant.launch.Locator;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Runs {@code src/it/build.xml} in a real Ant, with the jar of the task. {@code src/it/run.sh} runs
 * the same file with the older versions of TestNG.
 */
public class PackagedTaskIT {

  private static final String TESTNG = System.getProperty("it.testng.version");

  private final Path target = Paths.get("target/it/maven").toAbsolutePath();
  private List<Path> libraries;

  /** The jars of the class path of the tests, without those that the runs do not need. */
  @BeforeClass
  public void findLibraries() {
    libraries =
        Stream.of(System.getProperty("java.class.path").split(File.pathSeparator))
            .filter(entry -> entry.endsWith(".jar"))
            .map(Paths::get)
            .filter(
                jar ->
                    !jar.getFileName().toString().matches("(ant|assertj|byte-buddy|surefire).*"))
            .collect(Collectors.toList());
    assertThat(libraries)
        .extracting(jar -> jar.getFileName().toString())
        .contains("testng-" + TESTNG + ".jar");
  }

  @Test
  public void isInTheListOfVersions() throws IOException {
    assertThat(Files.readAllLines(Paths.get("src/it/versions.txt")))
        .anyMatch(line -> line.startsWith(TESTNG + " "));
  }

  @Test(description = "TestNG 8 has its command line in other artifacts")
  public void needsNoCommandLineOfTestNG8() {
    if (!TESTNG.startsWith("7.")) {
      assertThat(libraries)
          .extracting(jar -> jar.getFileName().toString())
          .noneMatch(name -> name.matches(".*(testng-cli|jcommander).*"));
    }
  }

  @DataProvider
  public Object[][] directories() {
    return new Object[][] {{"simple"}, {"with a space, a comma and é"}};
  }

  @Test(dataProvider = "directories")
  public void runsInAnt(String name) throws Exception {
    Path work = target.resolve(name);
    delete(work);
    Path lib = Files.createDirectories(work.resolve("lib"));
    for (Path library : libraries) {
      Files.copy(library, lib.resolve(library.getFileName()), REPLACE_EXISTING);
    }
    Path jar = Files.copy(Paths.get(System.getProperty("it.jar")), work.resolve("testng-ant.jar"));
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
                "-Dtestng.version=" + TESTNG,
                "-Dwork=" + work)
            .redirectErrorStream(true)
            .redirectOutput(log.toFile())
            .start();
    boolean ended = ant.waitFor(3, TimeUnit.MINUTES);
    ant.destroyForcibly();

    assertThat(ended).as("Ant ended, see %s", log).isTrue();
    assertThat(ant.exitValue()).as("the status of Ant, see %s", log).isZero();
    // A test can stop Ant with the status 0, before the last step.
    assertThat(work.resolve("finished")).exists();
  }

  private static void delete(Path directory) throws IOException {
    if (Files.exists(directory)) {
      try (Stream<Path> files = Files.walk(directory)) {
        for (Path file :
            files.sorted((a, b) -> b.compareTo(a)).collect(Collectors.toList())) {
          Files.delete(file);
        }
      }
    }
  }
}
