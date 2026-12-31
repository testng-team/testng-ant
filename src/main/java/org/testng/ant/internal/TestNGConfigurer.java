package org.testng.ant.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;
import org.testng.ITestNGListener;
import org.testng.ITestObjectFactory;
import org.testng.ITestRunnerFactory;
import org.testng.TestNG;
import org.testng.TestNGException;
import org.testng.xml.XmlSuite;

/**
 * Gives a configuration to TestNG through its public setters. TestNG 7.13 is the first with all of
 * them.
 */
final class TestNGConfigurer {

  private TestNGConfigurer() {}

  static TestNG run(RunConfiguration configuration, RunProgress progress) {
    TestNG testng = new TestNG();
    // The first one: an exception of another listener must not hide the start of a suite.
    testng.addListener(new CompletionReporter(progress));
    configure(testng, configuration);
    testng.run();
    return testng;
  }

  static void configure(TestNG testng, RunConfiguration configuration) {
    // Null too: it keeps the value of each suite file. The default of TestNG is false, which
    // replaces it.
    testng.setSkipFailedInvocationCounts(configuration.getSkipFailedInvocationCounts());
    set(configuration.getRandomizeSuites(), testng::setRandomizeSuites);
    set(configuration.getIgnoreMissedTestNames(), testng::setIgnoreMissedTestNames);
    set(configuration.getVerbose(), testng::setVerbose);
    set(configuration.getUseDefaultListeners(), testng::setUseDefaultListeners);
    set(configuration.getOutputDirectory(), testng::setOutputDirectory);
    set(configuration.getTestJar(), testng::setTestJar);
    set(configuration.getXmlPathInJar(), testng::setXmlPathInJar);
    set(configuration.getGroups(), testng::setGroups);
    set(configuration.getExcludedGroups(), testng::setExcludedGroups);
    set(
        configuration.getObjectFactory(),
        name -> testng.setObjectFactory(load(name, ITestObjectFactory.class)));
    set(
        configuration.getTestRunnerFactory(),
        name -> testng.setTestRunnerFactoryClass(load(name, ITestRunnerFactory.class)));
    set(configuration.getParallel(), value -> testng.setParallel(toParallelMode(value)));
    set(
        configuration.getConfigFailurePolicy(),
        value -> testng.setConfigFailurePolicy(XmlSuite.FailurePolicy.getValidPolicy(value)));
    set(
        configuration.getThreadCount(),
        value -> testng.setThreadCount(toInt("threadCount", value)));
    set(
        configuration.getDataProviderThreadCount(),
        value -> testng.setDataProviderThreadCount(toInt("dataProviderThreadCount", value)));
    set(configuration.getSuiteThreadPoolSize(), testng::setSuiteThreadPoolSize);
    set(configuration.getSuiteName(), testng::setDefaultSuiteName);
    set(configuration.getTestName(), testng::setDefaultTestName);

    if (!configuration.getClasses().isEmpty()) {
      testng.setTestClasses(
          configuration.getClasses().stream()
              .map(TestNGConfigurer::loadClass)
              .toArray(Class<?>[]::new));
    }
    if (!configuration.getListeners().isEmpty()) {
      testng.setListenerClasses(loadListeners(configuration.getListeners()));
    }
    configuration.getMethodSelectors().forEach(selector -> addMethodSelector(testng, selector));
    if (!configuration.getTestNames().isEmpty()) {
      testng.setTestNames(configuration.getTestNames());
    }
    if (!configuration.getMethods().isEmpty()) {
      testng.setCommandLineMethods(configuration.getMethods());
    }
    configuration.getReporters().forEach(testng::addReporter);
    testng.setTestSuites(configuration.getSuiteFiles());
  }

  private static <T> void set(@Nullable T value, Consumer<T> setter) {
    if (value != null) {
      setter.accept(value);
    }
  }

  private static int toInt(String attribute, String value) {
    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException e) {
      throw new TestNGException(attribute + " needs a number: " + value);
    }
  }

  private static XmlSuite.ParallelMode toParallelMode(String value) {
    try {
      return XmlSuite.ParallelMode.valueOf(value.trim().toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new TestNGException("Unknown parallel mode: " + value);
    }
  }

  private static void addMethodSelector(TestNG testng, String selector) {
    int colon = selector.lastIndexOf(':');
    if (colon < 0) {
      throw new TestNGException(
          "The method selector is not in the format org.example.Selector:4: " + selector);
    }
    testng.addMethodSelector(
        selector.substring(0, colon), toInt("methodSelectors", selector.substring(colon + 1)));
  }

  private static List<Class<? extends ITestNGListener>> loadListeners(List<String> names) {
    List<Class<? extends ITestNGListener>> result = new ArrayList<>();
    for (String name : names) {
      Class<?> listener = loadClass(name);
      // As the command line of TestNG does, ignore the other classes.
      if (ITestNGListener.class.isAssignableFrom(listener)) {
        result.add(listener.asSubclass(ITestNGListener.class));
      }
    }
    return result;
  }

  private static <T> Class<? extends T> load(String name, Class<T> type) {
    Class<?> result = loadClass(name);
    if (!type.isAssignableFrom(result)) {
      throw new TestNGException("This class is not a " + type.getName() + ": " + name);
    }
    return result.asSubclass(type);
  }

  private static Class<?> loadClass(String name) {
    Class<?> result = findClass(name);
    if (result == null) {
      throw new TestNGException("Cannot find class in classpath: " + name);
    }
    return result;
  }

  private static @Nullable Class<?> findClass(String name) {
    ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
    if (contextClassLoader != null) {
      try {
        return contextClassLoader.loadClass(name);
      } catch (ClassNotFoundException e) {
        // Try the class loader of this class.
      }
    }
    try {
      return Class.forName(name);
    } catch (ClassNotFoundException e) {
      return null;
    }
  }
}
