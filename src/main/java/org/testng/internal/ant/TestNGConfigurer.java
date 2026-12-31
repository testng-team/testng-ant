package org.testng.internal.ant;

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

  static TestNG run(RunConfiguration configuration) {
    TestNG testng = new TestNG();
    // The first one: an exception of another listener must not hide the start of a suite.
    testng.addListener(new CompletionReporter());
    configure(testng, configuration);
    testng.run();
    return testng;
  }

  static void configure(TestNG testng, RunConfiguration configuration) {
    set(configuration.skipFailedInvocationCounts, testng::setSkipFailedInvocationCounts);
    set(configuration.randomizeSuites, testng::setRandomizeSuites);
    set(configuration.ignoreMissedTestNames, testng::setIgnoreMissedTestNames);
    set(configuration.verbose, testng::setVerbose);
    set(configuration.useDefaultListeners, testng::setUseDefaultListeners);
    set(configuration.outputDirectory, testng::setOutputDirectory);
    set(configuration.testJar, testng::setTestJar);
    set(configuration.xmlPathInJar, testng::setXmlPathInJar);
    set(configuration.groups, testng::setGroups);
    set(configuration.excludedGroups, testng::setExcludedGroups);
    set(
        configuration.objectFactory,
        name -> testng.setObjectFactory(load(name, ITestObjectFactory.class)));
    set(
        configuration.testRunnerFactory,
        name -> testng.setTestRunnerFactoryClass(load(name, ITestRunnerFactory.class)));
    set(configuration.parallel, value -> testng.setParallel(toParallelMode(value)));
    set(
        configuration.configFailurePolicy,
        value -> testng.setConfigFailurePolicy(XmlSuite.FailurePolicy.getValidPolicy(value)));
    set(configuration.threadCount, value -> testng.setThreadCount(toInt("threadCount", value)));
    set(
        configuration.dataProviderThreadCount,
        value -> testng.setDataProviderThreadCount(toInt("dataProviderThreadCount", value)));
    set(configuration.suiteThreadPoolSize, testng::setSuiteThreadPoolSize);
    set(configuration.suiteName, testng::setDefaultSuiteName);
    set(configuration.testName, testng::setDefaultTestName);

    if (!configuration.classes.isEmpty()) {
      testng.setTestClasses(
          configuration.classes.stream().map(TestNGConfigurer::loadClass).toArray(Class<?>[]::new));
    }
    if (!configuration.listeners.isEmpty()) {
      testng.setListenerClasses(loadListeners(configuration.listeners));
    }
    configuration.methodSelectors.forEach(selector -> addMethodSelector(testng, selector));
    if (!configuration.testNames.isEmpty()) {
      testng.setTestNames(configuration.testNames);
    }
    if (!configuration.methods.isEmpty()) {
      testng.setCommandLineMethods(configuration.methods);
    }
    configuration.reporters.forEach(testng::addReporter);
    testng.setTestSuites(configuration.suiteFiles);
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

  /**
   * Loads a class from its name. A subclass of the task can also give the path of its class file or
   * source file.
   */
  static Class<?> loadClass(String nameOrFile) {
    int extension = Math.max(nameOrFile.lastIndexOf(".class"), nameOrFile.lastIndexOf(".java"));
    if (extension < 0 || !nameOrFile.substring(extension).matches("\\.(class|java)")) {
      Class<?> result = findClass(nameOrFile);
      if (result == null) {
        throw new TestNGException("Cannot find class in classpath: " + nameOrFile);
      }
      return result;
    }
    // The path does not say where the package starts, so try the shortest name first.
    String path = nameOrFile.substring(0, extension);
    String[] segments = path.split("[/\\\\]", -1);
    String name = "";
    for (int i = segments.length - 1; i >= 0; i--) {
      name = name.isEmpty() ? segments[i] : segments[i] + "." + name;
      Class<?> result = findClass(name);
      if (result != null) {
        return result;
      }
    }
    throw new TestNGException("Cannot load class from file: " + nameOrFile);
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
