package org.testng.internal.ant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collections;
import java.util.function.Consumer;
import org.testng.TestNG;
import org.testng.TestNGException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.ant.SimpleSample;

/** OptionEffectsTest and AntOptionsTest check the right values, in real runs. */
public class TestNGConfigurerTest {

  @DataProvider
  public Object[][] wrongValues() {
    return new Object[][] {
      wrong(
          configuration -> configuration.threadCount = "many", "threadCount needs a number: many"),
      wrong(configuration -> configuration.parallel = "everything", "everything"),
      wrong(configuration -> configuration.objectFactory = "java.lang.String", "java.lang.String"),
      wrong(
          configuration ->
              configuration.methodSelectors = Collections.singletonList("org.example.NoPriority"),
          "org.example.NoPriority"),
      wrong(
          configuration ->
              configuration.classes = Collections.singletonList("/tmp/a, b/Missing.class"),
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
  public void loadsAClassFromItsNameOrItsFile() {
    assertThat(TestNGConfigurer.loadClass("org.testng.ant.SimpleSample"))
        .isEqualTo(SimpleSample.class);
    assertThat(TestNGConfigurer.loadClass("src/test/java/org/testng/ant/SimpleSample.java"))
        .isEqualTo(SimpleSample.class);
    assertThat(TestNGConfigurer.loadClass("C:\\build\\org\\testng\\ant\\SimpleSample.class"))
        .isEqualTo(SimpleSample.class);
  }
}
