package org.testng.ant.it;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;
import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.ivy.Ivy;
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
      "(ant|ant-launcher|ant-testutil|assertj-core|byte-buddy|ivy|junit|hamcrest(-core)?|surefire-[a-z0-9-]+)"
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
    Path work = createDirectoryWithLibraries(name, "lib");
    Path jar = Files.copy(Paths.get(taskJar), work.resolve("testng-ant.jar"));

    runAnt(
        work.resolve("log.txt"),
        "-f",
        "src/it/build.xml",
        "-Dtestng-ant.jar=" + jar,
        "-Dtestng.version=" + testngVersion,
        "-Dwork=" + work);

    // A test can stop Ant with the status 0, before the last step.
    assertThat(work.resolve("finished")).exists();
  }

  @Test
  public void runsTheSampleOfTheDocumentation() throws Exception {
    Path work = createDirectoryWithLibraries("sample", "lib/testng");
    Files.copy(Paths.get(taskJar), work.resolve("lib/testng-ant.jar"));
    Path source = work.resolve("src/example1/SimpleTest.java");
    Files.createDirectories(source.getParent());
    Files.write(source, block("sample.md", "java"));
    Path build = Files.write(work.resolve("build.xml"), block("sample.md", "xml"));
    Path log = work.resolve("log.txt");

    runAnt(log, "-f", build.toString());

    assertThat(new String(Files.readAllBytes(log), Charset.defaultCharset()))
        .contains("[testng] Fast test", "Total tests run: 1, Passes: 1", "BUILD SUCCESSFUL")
        .doesNotContain("Slow test");
  }

  /**
   * Ivy downloads TestNG from Maven Central, as for a user: the local repository of Maven can miss
   * a jar, because Ivy can choose another version of a dependency. The property {@code it.central}
   * gives the address of a mirror.
   */
  @Test
  public void runsTheIvySampleOfTheDocumentation() throws Exception {
    Path work = target.resolve("sample-ivy");
    TestFiles.delete(work);
    Path source = work.resolve("src/example1/SimpleTest.java");
    Files.createDirectories(source.getParent());
    Files.write(source, block("sample.md", "java"));
    List<List<String>> files = blocks("sample-ivy.md", "xml");
    assertThat(files).hasSize(2);
    String ivy = String.join("\n", files.get(0));
    assertThat(ivy).containsOnlyOnce("rev=\"7.13.0\"");
    Files.write(
        work.resolve("ivy.xml"),
        ivy.replace("rev=\"7.13.0\"", "rev=\"" + testngVersion + "\"").getBytes(UTF_8));
    Path build = Files.write(work.resolve("build.xml"), files.get(1));

    // The build does not download Ivy when lib has it.
    Path ivyJar = Paths.get(Ivy.class.getProtectionDomain().getCodeSource().getLocation().toURI());
    Files.createDirectories(work.resolve("lib"));
    Files.copy(ivyJar, work.resolve("lib").resolve(ivyJar.getFileName()));
    Files.write(work.resolve("ivysettings.xml"), ivySettings(work));
    Path log = work.resolve("log.txt");

    runAnt(log, "-f", build.toString(), "-Divy.default.ivy.user.dir=" + work.resolve("ivy"));

    assertThat(new String(Files.readAllBytes(log), Charset.defaultCharset()))
        .as("the page and the POM have the same version of Ivy")
        .contains("Destination already exists (skipping)");
    assertThat(new String(Files.readAllBytes(log), Charset.defaultCharset()))
        .contains("[testng] Fast test", "Total tests run: 1, Passes: 1", "BUILD SUCCESSFUL")
        .doesNotContain("Slow test");
  }

  /** The task comes from this build, even when Maven Central has this version. */
  private List<String> ivySettings(Path work) throws IOException {
    Path task = Files.createDirectories(work.resolve("repository"));
    Files.copy(Paths.get(taskJar), task.resolve("testng-ant-2.0.0.jar"));
    String central = System.getProperty("it.central", "https://repo1.maven.org/maven2/");
    return Arrays.asList(
        "<ivysettings>",
        "  <settings defaultResolver='central'/>",
        "  <resolvers>",
        "    <ibiblio name='central' m2compatible='true' root='" + central + "'/>",
        "    <filesystem name='task'>",
        "      <artifact pattern='" + task + "/[artifact]-[revision].[ext]'/>",
        "    </filesystem>",
        "  </resolvers>",
        "  <modules>",
        "    <module organisation='org.testng' name='testng-ant' resolver='task'/>",
        "  </modules>",
        "</ivysettings>");
  }

  /** Returns the only block of the page with this language. */
  private static List<String> block(String page, String language) throws IOException {
    List<List<String>> blocks = blocks(page, language);
    assertThat(blocks).hasSize(1);
    return blocks.get(0);
  }

  private static List<List<String>> blocks(String page, String language) throws IOException {
    List<List<String>> blocks = new ArrayList<>();
    List<String> rest = Files.readAllLines(Paths.get("docs", page));
    for (int start; (start = rest.indexOf("```" + language)) >= 0; ) {
      rest = rest.subList(start + 1, rest.size());
      blocks.add(rest.subList(0, rest.indexOf("```")));
    }
    return blocks;
  }

  private Path createDirectoryWithLibraries(String name, String libraryDirectory)
      throws IOException {
    Path work = target.resolve(name);
    TestFiles.delete(work);
    Path lib = Files.createDirectories(work.resolve(libraryDirectory));
    for (Path library : libraries) {
      Files.copy(library, lib.resolve(library.getFileName()), REPLACE_EXISTING);
    }
    return work;
  }

  private static void runAnt(Path log, String... args) throws Exception {
    List<String> command = new ArrayList<>();
    command.add(Paths.get(System.getProperty("java.home"), "bin", "java").toString());
    // src/it/build.xml checks that no test class runs in this JVM.
    command.add("-Dran=" + log.resolveSibling("ant-jvm.txt"));
    command.add("-cp");
    command.add(
        Locator.getClassSource(Project.class)
            + File.pathSeparator
            + Locator.getClassSource(Launcher.class));
    command.add("org.apache.tools.ant.Main");
    command.addAll(Arrays.asList(args));
    Process ant =
        new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
    boolean ended;
    try {
      ended = ant.waitFor(3, TimeUnit.MINUTES);
    } finally {
      stop(ant);
    }

    assertThat(ended).as("Ant ended, see %s", log).isTrue();
    assertThat(ant.exitValue()).as("the status of Ant, see %s", log).isZero();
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
