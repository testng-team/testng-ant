package org.testng.ant.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class RunConfigurationCodecTest {

  private static final String TEXT = " a, b;c=d:e\\f #é 日本\n\t!";

  /** All the properties, written by hand: the test must not follow a change of the names. */
  private static Properties properties() {
    Properties properties = new Properties();
    for (String name :
        new String[] {"skipFailedInvocationCounts", "useDefaultListeners", "randomizeSuites"}) {
      properties.setProperty(name, "false");
    }
    properties.setProperty("ignoreMissedTestNames", "true");
    properties.setProperty("verbose", "0");
    properties.setProperty("suiteThreadPoolSize", "2");
    for (String name :
        new String[] {
          "outputDirectory",
          "testJar",
          "xmlPathInJar",
          "groups",
          "excludedGroups",
          "objectFactory",
          "testRunnerFactory",
          "parallel",
          "configFailurePolicy",
          "threadCount",
          "dataProviderThreadCount",
          "suiteName",
          "testName"
        }) {
      properties.setProperty(name, name + TEXT);
    }
    for (String name :
        new String[] {
          "classes",
          "listeners",
          "methodSelectors",
          "testNames",
          "methods",
          "reporters",
          "suiteFiles"
        }) {
      properties.setProperty(name + ".0", name + TEXT);
      properties.setProperty(name + ".1", "");
      properties.setProperty(name + ".2", "last");
    }
    return properties;
  }

  @Test
  public void keepsEachValueInAFile() throws Exception {
    StringWriter file = new StringWriter();
    RunConfigurationCodec.encode(RunConfigurationCodec.decode(properties())).store(file, null);
    Properties copy = new Properties();
    copy.load(new StringReader(file.toString()));
    assertThat(copy).isEqualTo(properties());
  }

  @Test
  public void givesEachValueToItsOption() {
    RunConfiguration configuration = RunConfigurationCodec.decode(properties());
    assertThat(configuration).hasNoNullFieldsOrProperties();
    assertThat(configuration.getSkipFailedInvocationCounts()).isFalse();
    assertThat(configuration.getIgnoreMissedTestNames()).isTrue();
    assertThat(configuration.getVerbose()).isZero();
    assertThat(configuration.getSuiteThreadPoolSize()).isEqualTo(2);
    assertThat(configuration.getGroups()).isEqualTo("groups" + TEXT);
    assertThat(configuration.getExcludedGroups()).isEqualTo("excludedGroups" + TEXT);
    assertThat(configuration.getSuiteName()).isEqualTo("suiteName" + TEXT);
    assertThat(configuration.getTestName()).isEqualTo("testName" + TEXT);
    assertThat(configuration.getClasses()).containsExactly("classes" + TEXT, "", "last");
  }

  @Test
  public void writesNothingForAnEmptyConfiguration() {
    assertThat(RunConfigurationCodec.encode(new RunConfiguration())).isEmpty();
  }

  @DataProvider
  public Object[][] wrongProperties() {
    return new Object[][] {
      {"unknown", "1", "[unknown]"},
      {"classes", "1", "[classes]"},
      {"classes.1", "1", "[classes.1]"},
      {"verbose.0", "1", "[verbose.0]"},
      {"verbose", "many", "verbose needs a number: many"},
      {"randomizeSuites", "yes", "randomizeSuites needs true or false: yes"},
    };
  }

  @Test(dataProvider = "wrongProperties")
  public void refusesAWrongProperty(String name, String value, String message) {
    Properties properties = new Properties();
    properties.setProperty(name, value);
    assertThatThrownBy(() -> RunConfigurationCodec.decode(properties))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(message);
  }

  @Test
  public void copiesTheLists() {
    List<String> classes = new ArrayList<>(Arrays.asList("one"));
    RunConfiguration configuration = new RunConfiguration();
    configuration.setClasses(classes);
    classes.add("two");
    assertThat(configuration.getClasses()).containsExactly("one");
    assertThatThrownBy(() -> configuration.getClasses().add("two"))
        .isInstanceOf(UnsupportedOperationException.class);
  }
}
