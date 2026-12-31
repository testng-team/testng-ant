package org.testng.ant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.apache.tools.ant.BuildException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * Checks what each option of the task changes in a run. The CI runs these tests with TestNG 7 and
 * with TestNG 8.
 */
public class OptionEffectsTest extends AntBuildTest {

  public OptionEffectsTest() {
    super("build-effects.xml");
  }

  @DataProvider
  public Object[][] messages() {
    return new Object[][] {
      {"reporter", "reporter label=*insert* enabled=true"},
      // TestNG does not call the setter for an empty value.
      {"reporter-with-empty-value", "reporter label=null enabled=true"},
      {"object-factory", "factory creates OutcomesSample"},
      {"test-runner-factory", "runner for made"},
    };
  }

  @Test(dataProvider = "messages")
  public void usesTheClass(String target, String expected) {
    build.run(target);
    assertThat(build.log()).containsOnlyOnce(expected);
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
  }

  @DataProvider
  public Object[][] effects() {
    return new Object[][] {
      effect("test-jar", "OutcomesSample.passes passed"),
      effect("method-selectors", "OutcomesSample.passes passed"),
      effect("parallel-methods", "EffectsSample.first passed", "EffectsSample.second passed"),
      effect("data-provider-threads", "EffectsSample.row passed", "EffectsSample.row passed"),
      effect("suite-threads", "EffectsSample.suite passed", "EffectsSample.suite passed"),
      effect(
          "skip-failed-invocations",
          "EffectsSample.invocation failed",
          "EffectsSample.invocation skipped",
          "EffectsSample.invocation skipped"),
    };
  }

  private static Object[] effect(String target, String... results) {
    return new Object[] {target, results};
  }

  @Test(dataProvider = "effects")
  public void changesTheResults(String target, String[] expected) {
    build.run(target);
    assertThat(build.results()).containsExactlyInAnyOrder(expected);
  }

  @DataProvider
  public Object[][] failedInvocations() {
    return new Object[][] {
      {"skip-failed-invocations-of-the-suite", "true", 1},
      {"skip-failed-invocations-of-the-suite", "false", 1},
      {"skip-failed-invocations-of-the-task", "true", 1},
      {"skip-failed-invocations-of-the-task", "false", 1},
      {"failed-invocations-of-the-task", "true", 3},
      {"failed-invocations-of-the-task", "false", 3},
      {"failed-invocations", "true", 3},
      {"failed-invocations", "false", 3},
    };
  }

  @Test(dataProvider = "failedInvocations")
  public void skipsTheFailedInvocations(String target, String fork, int calls) {
    build.setProperty("fork", fork);
    build.run(target);
    assertThat(build.log().split("invocation called", -1)).hasSize(calls + 1);
    assertThat(build.results())
        .filteredOn("EffectsSample.invocation failed"::equals)
        .hasSize(calls);
  }

  @Test
  public void selectsTheSuiteFileInTheJar() {
    build.run("test-jar");
    assertThat(build.tests()).containsExactly("from-file/passing");
  }

  @DataProvider
  public Object[][] configurationPolicies() {
    return new Object[][] {{"configuration-skip", 1}, {"configuration-continue", 2}};
  }

  @Test(dataProvider = "configurationPolicies")
  public void appliesTheConfigurationPolicy(String target, int calls) {
    build.run(target);
    assertThat(build.log().split("configure called", -1)).hasSize(calls + 1);
    assertThat(build.results())
        .containsExactlyInAnyOrder(
            "EffectsSample.configured1 skipped", "EffectsSample.configured2 skipped");
  }

  @DataProvider
  public Object[][] oneThread() {
    return new Object[][] {{"one-thread"}, {"one-data-provider-thread"}, {"one-suite-thread"}};
  }

  @Test(dataProvider = "oneThread")
  public void runsOneAfterTheOther(String target) {
    assertThatThrownBy(() -> build.run(target))
        .isInstanceOf(BuildException.class)
        .hasMessage("The tests failed.");
  }

  @Test
  public void selectsTheTestsByName() {
    build.run("test-names");
    assertThat(build.tests()).containsExactly("named/two");
  }

  @Test
  public void failsForAMissedTestName() {
    assertThatThrownBy(() -> build.run("missed-test-names")).isInstanceOf(BuildException.class);
    assertThat(build.log()).contains("three");
    assertThat(build.results()).isEmpty();
  }

  @Test
  public void ignoresAMissedTestName() {
    build.run("ignored-test-names");
    assertThat(build.tests()).containsExactly("named/two");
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
    assertThatThrownBy(() -> build.run(target)).isInstanceOf(BuildException.class);
    assertThat(build.log()).contains(expected);
    assertThat(build.results()).isEmpty();
  }

  @Test
  public void startsTheSuiteRunnerClass() {
    build.run("suite-runner-class");
    assertThat(build.log()).contains("custom runner, file=true");
    assertThat(build.results()).isEmpty();
    assertThat(build.getProperty("skipped")).isEqualTo("true");
  }

  @Test
  public void ignoresTheSuiteRunnerClassInTheSameJvm() {
    build.run("suite-runner-class-in-the-same-jvm");
    assertThat(build.log()).doesNotContain("custom runner");
    assertThat(build.results()).containsExactly("OutcomesSample.passes passed");
  }
}
