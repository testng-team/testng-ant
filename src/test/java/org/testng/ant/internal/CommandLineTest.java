package org.testng.ant.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class CommandLineTest {

  private static final List<String> ALL =
      Arrays.asList(
          "-skipfailedinvocationcounts",
          "-log",
          "1",
          "-usedefaultlisteners",
          "false",
          "-d",
          "output, 1",
          "-testjar",
          "tests.jar",
          "-groups",
          "a,b",
          "-excludegroups",
          "c",
          "-testclass",
          "org.example.One,org.example.Two",
          "-listener",
          "org.example.First;org.example.Second",
          "-methodselectors",
          "org.example.First:1,org.example.Second:2",
          "-objectfactory",
          "org.example.Factory",
          "-testrunfactory",
          "org.example.RunnerFactory",
          "-parallel",
          "methods",
          "-configfailurepolicy",
          "continue",
          "-randomizesuites",
          "-threadcount",
          "2",
          "-dataproviderthreadcount",
          "3",
          "-suitename",
          "My suite",
          "-testname",
          "My test",
          "-testnames",
          "one,two",
          "-ignoreMissedTestNames",
          "-methods",
          "org.example.One.test,org.example.Two.test",
          "-reporter",
          "org.example.Reporter:a=b",
          "-reporter",
          "org.example.Reporter",
          "-suitethreadpoolsize",
          "4",
          "-xmlpathinjar",
          "suite.xml",
          "one.xml",
          "two.xml");

  @Test
  public void readsWhatItWrites() {
    RunConfiguration configuration = read(ALL);
    assertThat(configuration).hasNoNullFieldsOrProperties();
    assertThat(CommandLine.write(configuration)).isEqualTo(ALL);
  }

  @Test
  public void writesNoArgumentForAnEmptyConfiguration() {
    assertThat(CommandLine.write(new RunConfiguration())).isEmpty();
  }

  @DataProvider
  public Object[][] wrongArguments() {
    return new Object[][] {
      {new String[] {"-unknown", "value"}, "-unknown"},
      {new String[] {"-threadcount"}, "-threadcount"},
      {new String[] {"-log", "many"}, "many"},
    };
  }

  @Test(dataProvider = "wrongArguments")
  public void namesTheWrongArgument(String[] args, String expected) {
    assertThatThrownBy(() -> read(Arrays.asList(args)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(expected);
  }

  @Test
  public void acceptsTheOtherNameOfTheLog() {
    assertThat(read(Arrays.asList("-verbose", "3")).getVerbose()).isEqualTo(3);
  }

  @Test
  public void keepsTheRulesOfTheCommandLineOfTestNG() {
    assertThat(read(Arrays.asList("-usedefaultlisteners", "TRUE")).getUseDefaultListeners())
        .isTrue();
    assertThat(read(Arrays.asList("-usedefaultlisteners", "no")).getUseDefaultListeners())
        .isFalse();
    assertThat(read(Arrays.asList("-listener", "org.example.One, org.example.Two")).getListeners())
        .containsExactly("org.example.One", "org.example.Two");
  }

  @Test
  public void findsTheClassOfAFile() {
    assertThat(
            read(Arrays.asList(
                    "-testclass",
                    "src/test/java/org/testng/ant/SimpleSample.java,org.testng.ant.SimpleSample"))
                .getClasses())
        .containsExactly("org.testng.ant.SimpleSample", "org.testng.ant.SimpleSample");
  }

  private static RunConfiguration read(List<String> args) {
    return CommandLine.read(args, CommandLineTest.class.getClassLoader());
  }
}
