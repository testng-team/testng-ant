package org.testng.internal.ant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import org.apache.tools.ant.BuildException;
import org.testng.annotations.Test;

public class RunConfigurationTest {

  private static final String TEXT = " a, b;c=d:e\\f #é 日本\n\t!";

  @Test
  public void keepsEachValueInAFile() throws Exception {
    RunConfiguration configuration = new RunConfiguration();
    for (Field field : RunConfiguration.class.getFields()) {
      if (field.getType() == List.class) {
        field.set(configuration, Arrays.asList(TEXT, "", "second"));
      } else if (field.getType() == Boolean.class) {
        field.set(configuration, false);
      } else {
        field.set(configuration, field.getType() == Integer.class ? (Object) 0 : TEXT);
      }
    }
    assertThat(copy(configuration)).usingRecursiveComparison().isEqualTo(configuration);
  }

  @Test
  public void keepsTheFieldsThatAreNotSet() throws Exception {
    RunConfiguration configuration = new RunConfiguration();
    assertThat(configuration.toProperties()).isEmpty();
    assertThat(copy(configuration)).usingRecursiveComparison().isEqualTo(configuration);
  }

  @Test
  public void refusesAnUnknownProperty() {
    for (String name : new String[] {"unknown", "classes", "classes.1", "verbose.0"}) {
      Properties properties = new Properties();
      properties.setProperty(name, "1");
      assertThatThrownBy(() -> RunConfiguration.fromProperties(properties))
          .isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("[" + name + "]");
    }
  }

  @Test
  public void refusesAWrongNumber() {
    Properties properties = new Properties();
    properties.setProperty("verbose", "many");
    assertThatThrownBy(() -> RunConfiguration.fromProperties(properties))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("verbose needs a number: many");
  }

  @Test
  public void refusesAReporterWithoutAClass() {
    assertThatThrownBy(() -> new AntReporterConfig().serialize())
        .isInstanceOf(BuildException.class)
        .hasMessageContaining("classname");
  }

  private static RunConfiguration copy(RunConfiguration configuration) throws Exception {
    StringWriter file = new StringWriter();
    configuration.toProperties().store(file, null);
    Properties properties = new Properties();
    properties.load(new StringReader(file.toString()));
    return RunConfiguration.fromProperties(properties);
  }
}
