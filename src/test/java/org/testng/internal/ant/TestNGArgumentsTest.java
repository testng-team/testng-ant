package org.testng.internal.ant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import org.testng.ITestObjectFactory;
import org.testng.TestNG;
import org.testng.TestNGException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.ant.SimpleSample;

/** TestNG 8 uses this class. TestNG 7.13 has the same setters, so the tests run with both. */
public class TestNGArgumentsTest {

  public static class ObjectFactorySample implements ITestObjectFactory {}

  @Test
  public void acceptsEachOptionOfTheTask() {
    TestNG testng = new TestNG(false);
    TestNGArguments.configure(
        testng,
        Arrays.asList(
            "-skipfailedinvocationcounts", "-randomizesuites", "-ignoreMissedTestNames",
            "-log", "1", "-usedefaultlisteners", "false", "-d", "target/ant",
            "-testjar", "tests.jar", "-xmlpathinjar", "suite.xml",
            "-groups", "a,b", "-excludegroups", "c",
            "-testclass", "target/test-classes/org/testng/ant/SimpleSample.class",
            "-listener", "org.testng.ant.samples.PrintingListener;org.testng.reporters.XMLReporter",
            "-methodselectors", "org.example.First:1,org.example.Second:2",
            "-objectfactory", ObjectFactorySample.class.getName(),
            "-parallel", "methods", "-configfailurepolicy", "continue",
            "-threadcount", "2", "-dataproviderthreadcount", "3", "-suitethreadpoolsize", "4",
            "-suitename", "My suite", "-testname", "My test", "-testnames", "one, two",
            "-methods", "org.testng.ant.SimpleSample.test",
            "-reporter", "org.testng.reporters.XMLReporter", "suite.xml"));
    assertThat(testng.getOutputDirectory()).isEqualTo("target/ant");
  }

  @DataProvider
  public Object[][] wrongArguments() {
    return new Object[][] {
      {new String[] {"-unknown", "value"}, "-unknown"},
      {new String[] {"-threadcount"}, "-threadcount"},
      {new String[] {"-threadcount", "many"}, "many"},
      {new String[] {"-parallel", "everything"}, "everything"},
      {new String[] {"-methodselectors", "org.example.NoPriority"}, "org.example.NoPriority"},
      {new String[] {"-objectfactory", "java.lang.String"}, "java.lang.String"},
      {new String[] {"-testclass", "/tmp/org/example/Missing.class"}, "Missing.class"},
    };
  }

  @Test(dataProvider = "wrongArguments")
  public void namesTheWrongArgument(String[] args, String expected) {
    assertThatThrownBy(() -> TestNGArguments.configure(new TestNG(false), Arrays.asList(args)))
        .isInstanceOf(TestNGException.class)
        .hasMessageContaining(expected);
  }

  @Test
  public void loadsAClassFromItsNameOrItsFile() {
    assertThat(TestNGArguments.loadClass("org.testng.ant.SimpleSample"))
        .isEqualTo(SimpleSample.class);
    assertThat(TestNGArguments.loadClass("src/test/java/org/testng/ant/SimpleSample.java"))
        .isEqualTo(SimpleSample.class);
    assertThat(TestNGArguments.loadClass("C:\\build\\org\\testng\\ant\\SimpleSample.class"))
        .isEqualTo(SimpleSample.class);
  }
}
