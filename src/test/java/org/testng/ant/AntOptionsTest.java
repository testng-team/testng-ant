package org.testng.ant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.tools.ant.BuildException;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.ant.samples.broken.StopAfterOtherRunSample;

public class AntOptionsTest extends AntBuildTest {

  public AntOptionsTest() {
    super("build-options.xml");
  }

  @Test
  public void reportsEachOutcome() {
    build.run("outcomes");
    assertThat(build.results())
        .containsExactlyInAnyOrder(
            "OutcomesSample.passes passed",
            "OutcomesSample.fails failed",
            "OutcomesSample.skips skipped");
    assertThat(build.getProperty("failed")).isEqualTo("true");
    assertThat(build.getProperty("skipped")).isEqualTo("true");
  }

  @Test
  public void selectsGroupsAndNamesTheSuite() {
    build.run("groups");
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
    assertThat(build.tests()).containsExactly("my-suite/my-test");
  }

  @Test
  public void selectsMethods() {
    build.run("methods");
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
  }

  @Test
  public void runsSuiteFiles() {
    build.run("suite");
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
    assertThat(build.tests()).containsExactly("from-file/passing");
  }

  @DataProvider
  public Object[][] halts() {
    return new Object[][] {
      {"halt-on-failure", "The tests failed.", "3"},
      {"halt-on-skipped", "There are TestNG SKIPPED tests", "2"},
      {"halt-on-percentage", "There are TestNG FAILED WITHIN SUCCESS PERCENTAGE tests", "4"},
      {"halt-without-tests", "No tests were run", "8"},
    };
  }

  @Test(dataProvider = "halts")
  public void haltsAfterTheHaltTarget(String target, String message, String status) {
    assertThatThrownBy(() -> build.run(target))
        .isInstanceOf(BuildException.class)
        .hasMessage(message);
    assertThat(build.getProperty("halted.status")).isEqualTo(status);
    assertThat(build.getProperty("halted.output")).isEqualTo(build.getProperty("output"));
    assertThat(build.getProperty("failed")).isNull();
  }

  @Test
  public void setsThePropertyForAFailureWithinTheSuccessPercentage() {
    build.run("percentage");
    assertThat(build.results())
        .containsExactlyInAnyOrder(
            "PercentageSample.failsOnce failed-within-percentage",
            "PercentageSample.failsOnce passed");
    assertThat(build.getProperty("fsp")).isEqualTo("true");
  }

  @DataProvider
  public Object[][] wrongTasks() {
    return new Object[][] {
      {"missing-halt-target", "Target missing not found in this project"},
      {"nothing-to-run", "No suites, classes, methods or jar file was specified."},
      {"only-groups", "No class filesets or xml file sets specified while using groups"},
      {"not-a-file", "Only resources that are files are supported"},
      {"reporter-without-class", "The element <reporter> needs the attribute classname"},
      {"reporter-with-blank-class", "The element <reporter> needs the attribute classname"},
      {"reporter-property-without-name", "A <property> of <reporter> needs the attribute name"},
      {"reporter-property-with-blank-name", "A <property> of <reporter> needs the attribute name"},
      {
        "reporter-property-without-value",
        "The property label of <reporter> needs the attribute value"
      },
    };
  }

  @Test(dataProvider = "wrongTasks")
  public void refusesAWrongTask(String target, String message) {
    assertThatThrownBy(() -> build.run(target))
        .isInstanceOf(BuildException.class)
        .hasMessageContaining(message);
    assertThat(build.results()).isEmpty();
  }

  @Test
  public void runsTwiceInTheSameProject() {
    for (int i = 0; i < 2; i++) {
      build.run("methods");
      assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
    }
  }

  @Test(description = "testng-ant#9")
  public void selectsTheGroupsInEachTestOfASuiteFile() {
    build.run("groups-of-each-test");
    assertThat(build.results())
        .containsExactly("OutcomesSample.passes passed", "OutcomesSample.passes passed");
    assertThat(build.tests()).containsExactly("two/first", "two/second");
  }

  @Test(description = "testng-ant#10")
  public void failsTheBuildWhenTestNGStops() {
    assertThatThrownBy(() -> build.run("aborted"))
        .isInstanceOf(BuildException.class)
        .hasMessageContaining("TestNG stopped before the end of the tests");
    assertThatThrownBy(() -> build.run("aborted-in-the-same-jvm"))
        .isInstanceOf(BuildException.class);
  }

  @DataProvider
  public Object[][] stops() {
    return new Object[][] {
      {"stopped-no-instance", "true"},
      {"stopped-no-instance", "false"},
      {"stopped-missing-listener", "true"},
      {"stopped-missing-listener", "false"},
      {"stopped-wrong-number", "true"},
      {"stopped-wrong-number", "false"},
      {"stopped-wrong-factory", "true"},
      {"stopped-wrong-factory", "false"},
      {"stopped-after-the-reports", "true"},
      {"stopped-after-the-reports", "false"},
      {"stopped-exit", "true"},
      {"stopped-halt", "true"},
      {"stopped-without-testng", "true"},
    };
  }

  @Test(dataProvider = "stops", description = "testng-ant#10")
  public void goesOnWithTheFailureProperty(String target, String fork) {
    build.setProperty("fork", fork);
    build.run(target);
    assertThat(build.getProperty("failed")).isEqualTo("true");
    assertThat(build.log()).contains("TestNG stopped before the end of the tests");
  }

  @Test(dataProvider = "forks", description = "testng-ant#42")
  public void explainsThatItDoesNotKnowThisTestNG(String fork) {
    build.setProperty("fork", fork);
    build.run("stopped-unknown-testng");
    assertThat(build.getProperty("failed")).isEqualTo("true");
    assertThat(build.log())
        .contains("This TestNG has neither the method setCommandLineMethods(List)")
        .contains("TestNG stopped before the end of the tests")
        .doesNotContain("StackOverflowError", "TestNG 7.12 and older");
  }

  @Test
  public void keepsTheRunsOfTheSameJvmApart() {
    // The first run waits for the end of the second one, and stops. The second one must not hide
    // it.
    System.setProperty(StopAfterOtherRunSample.DIRECTORY, build.directory().toString());
    try {
      assertThatThrownBy(() -> build.run("parallel-in-the-same-jvm"))
          .isInstanceOf(BuildException.class)
          .hasMessageContaining("TestNG stopped before the end of the tests");
    } finally {
      System.clearProperty(StopAfterOtherRunSample.DIRECTORY);
    }
    assertThat(build.directory().resolve("other-ended")).exists();
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
    assertThat(build.getProperty("other-failed")).isNull();
  }

  @Test
  public void refusesAFileOfSeveralClasses() {
    assertThatThrownBy(() -> build.run("ambiguous-file"))
        .isInstanceOf(BuildException.class)
        .hasMessageContaining("src.a.b.Same, a.b.Same");
  }

  @Test(dataProvider = "forks", description = "testng-ant#44")
  public void ignoresTheClassesOfTheTaskToNameAFile(String fork) {
    build.setProperty("fork", fork);
    build.run("class-of-the-task");
    assertThat(build.directory().resolve("testng-results.xml"))
        .content()
        .containsPattern(
            "<class name=\"competing\\.org\\.testng\\.ant\\.samples\\.OutcomesSample\">\\s*"
                + "<test-method [^>]*status=\"PASS\"");
  }

  @Test
  public void acceptsAUnion() {
    build.run("union");
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
  }

  @Test
  public void setsTheFailurePropertyWithoutTests() {
    build.run("no-tests");
    assertThat(build.getProperty("failed")).isEqualTo("true");
    assertThat(build.getProperty("failed-group")).isEqualTo("true");
    assertThat(build.log()).doesNotContain("TestNG stopped");
  }

  @Test(description = "testng-ant#10")
  public void failsTheBuildAfterTheTimeout() {
    assertThatThrownBy(() -> build.run("timeout"))
        .isInstanceOf(BuildException.class)
        .hasMessage("The tests timed out and were killed.");
  }

  @Test(description = "testng-ant#11")
  public void acceptsSourceFiles() {
    build.run("source-files");
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
  }

  @Test(description = "testng-ant#12")
  public void acceptsACommaAndASpaceInThePaths() {
    build.run("comma-and-space");
    assertThat(build.results()).containsExactly("OnlyHere.test passed", "OnlyHere.test passed");
    assertThat(build.tests()).containsExactly("My suite/Ant-test", "My sources/Ant-test");
    assertThat(build.directory().resolve("Project, Test/output")).isDirectory();
  }

  @Test
  public void keepsTheArgumentsInAnotherCharset() throws IOException {
    build.run("another-charset");
    // With dumpCommand, the file stays.
    Path file = dumpedFile();
    try {
      assertThat(build.results()).containsExactly("AccentsSample.runs passed");
      assertThat(Files.readAllLines(file)).contains("groups=accentué 日本");
    } finally {
      Files.delete(file);
    }
  }

  @Test(description = "testng-ant#45")
  public void hidesItsFilesFromTheOtherUsers() throws IOException {
    if (!FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
      throw new SkipException("This system has no POSIX permissions");
    }
    build.run("private-files");
    Path file = dumpedFile();
    try {
      assertThat(build.results()).containsExactly("PermissionsSample.prints passed");
      assertThat(build.log()).contains("status file: rw-------");
      assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(file)))
          .isEqualTo("rw-------");
    } finally {
      Files.delete(file);
    }
  }

  private Path dumpedFile() {
    Matcher file = Pattern.compile("TESTNG PASSED @(.*?) WHICH CONTAINS:").matcher(build.log());
    assertThat(file.find()).isTrue();
    return Paths.get(file.group(1));
  }

  @DataProvider
  public Object[][] forks() {
    return new Object[][] {{"true"}, {"false"}};
  }

  // Surefire enables the assertions in this JVM. src/it/build.xml runs Ant without them.
  @Test(dataProvider = "forks", description = "testng-ant#43")
  public void checksTheAssertionsOfJava(String fork) {
    build.setProperty("fork", fork);
    build.setProperty("assert", "true");
    assertThatThrownBy(() -> build.run("java-assertion"))
        .isInstanceOf(BuildException.class)
        .hasMessage("The tests failed.");
    assertThat(build.results()).containsExactly("JavaAssertionSample.asserts failed");
  }

  @Test(dataProvider = "forks", description = "testng-ant#43")
  public void ignoresTheAssertionsOfJava(String fork) {
    build.setProperty("fork", fork);
    build.setProperty("assert", "false");
    build.run("java-assertion");
    assertThat(build.results()).containsExactly("JavaAssertionSample.asserts passed");
  }

  @Test(dataProvider = "forks")
  public void usesTheArgumentsOfASubclass(String fork) {
    build.setProperty("fork", fork);
    build.setProperty("options", "passes -groups");
    build.run("subclass");
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
    assertThat(build.getProperty("failed")).isNull();
  }

  @Test(dataProvider = "forks")
  public void acceptsTheOtherNameOfTheLogInASubclass(String fork) {
    build.setProperty("fork", fork);
    build.setProperty("options", "2 -verbose passes -groups");
    build.run("subclass");
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
  }

  @Test(dataProvider = "forks")
  public void letsASubclassOverrideAddConfiguredReporter(String fork) {
    build.setProperty("fork", fork);
    build.setProperty("options", "passes -groups");
    build.run("subclass");
    assertThat(build.log())
        .containsOnlyOnce("The subclass got the reporter org.testng.reporters.EmailableReporter2");
    assertThat(Paths.get(build.getProperty("output"), "emailable-report.html")).exists();
  }

  @Test(dataProvider = "forks")
  public void doesNotIgnoreAnUnknownArgumentOfASubclass(String fork) {
    build.setProperty("fork", fork);
    build.setProperty("options", "value -unknown");
    build.run("subclass");
    assertThat(build.results()).isEmpty();
    assertThat(build.getProperty("failed")).isEqualTo("true");
    assertThat(build.log()).contains("-unknown");
  }

  @Test(dataProvider = "endings")
  public void deletesTheTemporaryFiles(String target) {
    build.run(target);
    // The command, at the level verbose, has the paths of the arguments and of the status.
    Matcher files =
        Pattern.compile("'(?:-Dtestng\\.ant\\.status\\.file=)?([^']*testng\\d+(?:\\.status)?)'")
            .matcher(build.log());
    for (int i = 0; i < 2; i++) {
      assertThat(files.find()).isTrue();
      assertThat(Paths.get(files.group(1))).doesNotExist();
    }
  }

  @DataProvider
  public Object[][] endings() {
    return new Object[][] {{"outcomes"}, {"stopped-exit"}};
  }

  @Test
  public void acceptsTheLinesOfTheVerboseReporterInTheSameJvm() {
    build.run("verbose-reporter-in-the-same-jvm");
    assertThat(build.results()).containsExactly("AccentsSample.runs passed");
  }

  @Test
  public void runsInTheSameJvm() {
    ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
    build.run("same-jvm");
    assertThat(Thread.currentThread().getContextClassLoader()).isSameAs(contextClassLoader);
    assertThat(build.results())
        .containsExactlyInAnyOrder("OutcomesSample.passes passed", "OutcomesSample.skips skipped");
    assertThat(build.getProperty("skipped")).isEqualTo("true");
  }
}
