package org.testng.ant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.BuildFileRule;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Checks what each option of the task changes in a run. The CI runs these tests with TestNG 7, which
 * reads its command line, and with TestNG 8, which {@code TestNGArguments} configures.
 */
public class OptionEffectsTest {

  private BuildFileRule rule;

  @BeforeMethod
  public void configureProject() {
    rule = new BuildFileRule();
    rule.configureProject("src/test/resources/ant/build-effects.xml");
  }

  @DataProvider
  public Object[][] effects() {
    return new Object[][] {
      {"reporter", "reporter label=*insert* enabled=true"},
      {"test-jar", "started passes in from-file/passing"},
      {"object-factory", "factory creates OutcomesSample"},
      {"test-runner-factory", "runner for made"},
      {"method-selectors", "Total tests run: 1, Passes: 1, Failures: 0, Skips: 0"},
      {"parallel-methods", "Total tests run: 2, Passes: 2, Failures: 0, Skips: 0"},
      {"data-provider-threads", "Total tests run: 2, Passes: 2, Failures: 0, Skips: 0"},
      {"suite-threads", "started suite in parallel 2/test"},
      {"skip-failed-invocations", "Total tests run: 3, Passes: 0, Failures: 1, Skips: 2"},
      {"configuration-skip", "Configuration Failures: 1, Skips: 1"},
      {"configuration-continue", "Configuration Failures: 2, Skips: 0"},
    };
  }

  @Test(dataProvider = "effects")
  public void changesTheRun(String target, String expected) {
    rule.executeTarget(target);
    assertThat(rule.getLog()).contains(expected);
  }

  @DataProvider
  public Object[][] oneThread() {
    return new Object[][] {{"one-thread"}, {"one-data-provider-thread"}, {"one-suite-thread"}};
  }

  @Test(dataProvider = "oneThread")
  public void runsOneAfterTheOther(String target) {
    assertThatThrownBy(() -> rule.executeTarget(target))
        .isInstanceOf(BuildException.class)
        .hasMessage("The tests failed.");
  }

  @Test
  public void selectsTheTestsByName() {
    rule.executeTarget("test-names");
    assertThat(rule.getLog()).contains("in named/two").doesNotContain("in named/one");
  }

  @Test
  public void failsForAMissedTestName() {
    assertThatThrownBy(() -> rule.executeTarget("missed-test-names"))
        .isInstanceOf(BuildException.class);
    assertThat(rule.getFullLog()).contains("three").doesNotContain("started");
  }

  @Test
  public void ignoresAMissedTestName() {
    rule.executeTarget("ignored-test-names");
    assertThat(rule.getLog()).contains("in named/two").doesNotContain("in named/one");
  }

  @DataProvider
  public Object[][] wrongValues() {
    return new Object[][] {
      {"wrong-thread-count", "many"},
      {"wrong-object-factory", "org.example.Missing"},
    };
  }

  @Test(dataProvider = "wrongValues")
  public void failsForAWrongValue(String target, String expected) {
    assertThatThrownBy(() -> rule.executeTarget(target)).isInstanceOf(BuildException.class);
    assertThat(rule.getFullLog()).contains(expected).doesNotContain("started");
  }

  @Test
  public void startsTheSuiteRunnerClass() {
    rule.executeTarget("suite-runner-class");
    assertThat(rule.getLog()).contains("custom runner, file=true").doesNotContain("started");
    assertThat(rule.getProject().getProperty("skipped")).isEqualTo("true");
  }

  @Test
  public void ignoresTheSuiteRunnerClassInTheSameJvm() {
    rule.executeTarget("suite-runner-class-in-the-same-jvm");
    assertThat(rule.getFullLog()).doesNotContain("custom runner");
  }
}
