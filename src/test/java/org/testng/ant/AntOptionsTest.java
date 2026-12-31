package org.testng.ant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
