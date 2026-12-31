package org.testng.ant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.BuildFileRule;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public class AntOptionsTest {

  private BuildFileRule rule;

  @BeforeMethod
  public void configureProject() {
    rule = new BuildFileRule();
    rule.configureProject("src/test/resources/ant/build-options.xml");
  }

  @Test
  public void reportsEachOutcome() {
    rule.executeTarget("outcomes");
    assertThat(rule.getLog()).contains("Total tests run: 3, Passes: 1, Failures: 1, Skips: 1");
    assertThat(rule.getProject().getProperty("failed")).isEqualTo("true");
    assertThat(rule.getProject().getProperty("skipped")).isEqualTo("true");
  }

  @Test
  public void selectsGroupsAndNamesTheSuite() {
    rule.executeTarget("groups");
    assertThat(rule.getLog())
        .contains("started passes in my-suite/my-test")
        .contains("Total tests run: 1, Passes: 1, Failures: 0, Skips: 0");
  }

  @Test
  public void selectsMethods() {
    rule.executeTarget("methods");
    assertThat(rule.getLog()).contains("Total tests run: 1, Passes: 1, Failures: 0, Skips: 0");
  }

  @Test
  public void runsSuiteFiles() {
    rule.executeTarget("suite");
    assertThat(rule.getLog()).contains("started passes in from-file/passing");
  }

  @Test
  public void haltsOnFailure() {
    assertThatThrownBy(() -> rule.executeTarget("halt"))
        .isInstanceOf(BuildException.class)
        .hasMessage("The tests failed.");
  }

  @Test(description = "testng-ant#9")
  public void selectsTheGroupsInEachTestOfASuiteFile() {
    rule.executeTarget("groups-of-each-test");
    assertThat(rule.getLog())
        .contains("started passes in two/first")
        .contains("started passes in two/second")
        .doesNotContain("started fails", "started skips");
  }

  @Test(description = "testng-ant#10")
  public void failsTheBuildWhenTestNGStops() {
    assertThatThrownBy(() -> rule.executeTarget("aborted"))
        .isInstanceOf(BuildException.class)
        .hasMessageContaining("TestNG stopped before the end of the tests");
    assertThatThrownBy(() -> rule.executeTarget("aborted-in-the-same-jvm"))
        .isInstanceOf(BuildException.class);
  }

  @Test(description = "testng-ant#10")
  public void setsTheFailurePropertyWhenTestNGStops() {
    rule.executeTarget("aborted-with-property");
    assertThat(rule.getProject().getProperty("failed")).isEqualTo("true");
  }

  @Test
  public void setsTheFailurePropertyWithoutTests() {
    rule.executeTarget("no-tests");
    assertThat(rule.getProject().getProperty("failed")).isEqualTo("true");
    assertThat(rule.getProject().getProperty("failed-group")).isEqualTo("true");
    assertThat(rule.getLog()).doesNotContain("TestNG stopped");
  }

  @Test(description = "testng-ant#10")
  public void failsTheBuildAfterTheTimeout() {
    assertThatThrownBy(() -> rule.executeTarget("timeout"))
        .isInstanceOf(BuildException.class)
        .hasMessage("The tests timed out and were killed.");
  }

  @Test(description = "testng-ant#11")
  public void acceptsSourceFiles() {
    rule.executeTarget("source-files");
    assertThat(rule.getLog()).contains("Total tests run: 1, Passes: 1, Failures: 0, Skips: 0");
  }

  @Test(description = "testng-ant#12")
  public void acceptsACommaAndASpaceInThePaths() {
    rule.executeTarget("comma-and-space");
    assertThat(rule.getLog())
        .contains("My suite")
        .contains("Total tests run: 1, Passes: 1, Failures: 0, Skips: 0");
    assertThat(new File("target/Project, Test/output")).isDirectory();
  }

  @Test
  public void failsWhenAListenerIsMissing() {
    assertThatThrownBy(() -> rule.executeTarget("unknown-listener"))
        .isInstanceOf(BuildException.class);
    assertThat(rule.getFullLog()).contains("org.example.Missing");
  }

  @Test
  public void runsInTheSameJvm() {
    rule.executeTarget("same-jvm");
    assertThat(rule.getProject().getProperty("skipped")).isEqualTo("true");
  }
}
