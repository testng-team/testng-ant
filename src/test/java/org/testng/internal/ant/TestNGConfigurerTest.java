package org.testng.internal.ant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collections;
import java.util.function.Consumer;
import org.testng.TestNG;
import org.testng.TestNGException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** OptionEffectsTest and AntOptionsTest check the right values, in real runs. */
public class TestNGConfigurerTest {

  @DataProvider
  public Object[][] wrongValues() {
    return new Object[][] {
      wrong(
          configuration -> configuration.setThreadCount("many"),
          "threadCount needs a number: many"),
      wrong(configuration -> configuration.setParallel("everything"), "everything"),
      wrong(
          configuration -> configuration.setObjectFactory("java.lang.String"), "java.lang.String"),
      wrong(
          configuration ->
              configuration.setMethodSelectors(Collections.singletonList("org.example.NoPriority")),
          "org.example.NoPriority"),
      wrong(
          configuration ->
              configuration.setClasses(Collections.singletonList("/tmp/a, b/Missing.class")),
          "/tmp/a, b/Missing.class"),
    };
  }

  private static Object[] wrong(Consumer<RunConfiguration> change, String expected) {
    return new Object[] {change, expected};
  }

  @Test(dataProvider = "wrongValues")
  public void namesTheWrongValue(Consumer<RunConfiguration> change, String expected) {
    RunConfiguration configuration = new RunConfiguration();
    change.accept(configuration);
    assertThatThrownBy(() -> TestNGConfigurer.configure(new TestNG(false), configuration))
        .isInstanceOf(TestNGException.class)
        .hasMessageContaining(expected);
  }

  @Test
  public void doesNotTakeAnotherClassForAFile() {
    // The task gives the path when the class path has no class for the file.
    RunConfiguration configuration = new RunConfiguration();
    String file = "/other/org/testng/ant/SimpleSample.class";
    configuration.setClasses(Collections.singletonList(file));
    assertThatThrownBy(() -> TestNGConfigurer.configure(new TestNG(false), configuration))
        .isInstanceOf(TestNGException.class)
        .hasMessageContaining(file);
  }
}
