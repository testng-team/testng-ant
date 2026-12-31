package org.testng.internal.ant;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.testng.ITestNGListener;
import org.testng.ITestObjectFactory;
import org.testng.ITestRunnerFactory;
import org.testng.TestNG;
import org.testng.TestNGException;
import org.testng.xml.XmlSuite;

/**
 * Configures TestNG with the arguments that {@code TestNGAntTask.createArguments} writes, through the
 * public setters of {@link TestNG}.
 *
 * <p>This is not the whole command line of TestNG. It knows only the options of the Ant task.
 */
final class TestNGArguments {

  private TestNGArguments() {}

  static void configure(TestNG testng, List<String> args) {
    // Null keeps the value of each suite file. The default of TestNG is false, which replaces it.
    testng.setSkipFailedInvocationCounts(null);
    List<String> suiteFiles = new ArrayList<>();
    Iterator<String> iterator = args.iterator();
    while (iterator.hasNext()) {
      String option = iterator.next();
      if (option.startsWith("-")) {
        configure(testng, option, iterator);
      } else {
        suiteFiles.add(option);
      }
    }
    testng.setTestSuites(suiteFiles);
  }

  private static void configure(TestNG testng, String option, Iterator<String> values) {
    switch (option) {
      case "-skipfailedinvocationcounts":
        testng.setSkipFailedInvocationCounts(true);
        return;
      case "-randomizesuites":
        testng.setRandomizeSuites(true);
        return;
      case "-ignoreMissedTestNames":
        testng.setIgnoreMissedTestNames(true);
        return;
      default:
        break;
    }

    if (!values.hasNext()) {
      throw new TestNGException("The option " + option + " needs a value, or is unknown");
    }
    String value = values.next();
    switch (option) {
      case "-log":
      case "-verbose":
        testng.setVerbose(toInt(option, value));
        break;
      case "-usedefaultlisteners":
        testng.setUseDefaultListeners(Boolean.parseBoolean(value));
        break;
      case "-d":
        testng.setOutputDirectory(value);
        break;
      case "-testjar":
        testng.setTestJar(value);
        break;
      case "-xmlpathinjar":
        testng.setXmlPathInJar(value);
        break;
      case "-groups":
        testng.setGroups(value);
        break;
      case "-excludegroups":
        testng.setExcludedGroups(value);
        break;
      case "-testclass":
        testng.setTestClasses(
            split(value, ",").stream().map(TestNGArguments::loadClass).toArray(Class<?>[]::new));
        break;
      case "-listener":
        testng.setListenerClasses(loadListeners(value));
        break;
      case "-methodselectors":
        for (String selector : split(value, ",")) {
          addMethodSelector(testng, selector);
        }
        break;
      case "-objectfactory":
        testng.setObjectFactory(loadClass(option, value, ITestObjectFactory.class));
        break;
      case "-testrunfactory":
        testng.setTestRunnerFactoryClass(loadClass(option, value, ITestRunnerFactory.class));
        break;
      case "-parallel":
        testng.setParallel(toParallelMode(value));
        break;
      case "-configfailurepolicy":
        testng.setConfigFailurePolicy(XmlSuite.FailurePolicy.getValidPolicy(value));
        break;
      case "-threadcount":
        testng.setThreadCount(toInt(option, value));
        break;
      case "-dataproviderthreadcount":
        testng.setDataProviderThreadCount(toInt(option, value));
        break;
      case "-suitethreadpoolsize":
        testng.setSuiteThreadPoolSize(toInt(option, value));
        break;
      case "-suitename":
        testng.setDefaultSuiteName(value);
        break;
      case "-testname":
        testng.setDefaultTestName(value);
        break;
      case "-testnames":
        testng.setTestNames(split(value, ","));
        break;
      case "-methods":
        testng.setCommandLineMethods(split(value, ","));
        break;
      case "-reporter":
        testng.addReporter(value);
        break;
      default:
        throw new TestNGException("The Ant task does not support the option " + option);
    }
  }

  private static List<String> split(String value, String separator) {
    return Arrays.stream(value.split(separator))
        .map(String::trim)
        .filter(element -> !element.isEmpty())
        .collect(Collectors.toList());
  }

  private static int toInt(String option, String value) {
    try {
      return Integer.parseInt(value.trim());
    } catch (NumberFormatException e) {
      throw new TestNGException("The option " + option + " needs a number: " + value);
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
        selector.substring(0, colon), toInt("-methodselectors", selector.substring(colon + 1)));
  }

  private static List<Class<? extends ITestNGListener>> loadListeners(String value) {
    List<Class<? extends ITestNGListener>> result = new ArrayList<>();
    for (String name : split(value, "[,;]")) {
      Class<?> listener = loadClass(name);
      // As the command line of TestNG does, ignore the other classes.
      if (ITestNGListener.class.isAssignableFrom(listener)) {
        result.add(listener.asSubclass(ITestNGListener.class));
      }
    }
    return result;
  }

  private static <T> Class<? extends T> loadClass(String option, String name, Class<T> type) {
    Class<?> result = loadClass(name);
    if (!type.isAssignableFrom(result)) {
      throw new TestNGException(
          "The class of the option " + option + " is not a " + type.getName() + ": " + name);
    }
    return result.asSubclass(type);
  }

  /** Loads a class from its name, or from the path of its class file or source file. */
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
    String[] segments = path.split("[/\\\\]");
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

  private static Class<?> findClass(String name) {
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
