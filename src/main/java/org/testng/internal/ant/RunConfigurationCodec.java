package org.testng.internal.ant;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/**
 * Writes a {@link RunConfiguration} as properties, and reads them. The task and its launcher can be
 * in different JVMs or class loaders, so they share only a type of the JDK.
 */
public final class RunConfigurationCodec {

  private static final List<Property> PROPERTIES =
      Arrays.asList(
          bool(
              "skipFailedInvocationCounts",
              RunConfiguration::getSkipFailedInvocationCounts,
              RunConfiguration::setSkipFailedInvocationCounts),
          integer("verbose", RunConfiguration::getVerbose, RunConfiguration::setVerbose),
          bool(
              "useDefaultListeners",
              RunConfiguration::getUseDefaultListeners,
              RunConfiguration::setUseDefaultListeners),
          text(
              "outputDirectory",
              RunConfiguration::getOutputDirectory,
              RunConfiguration::setOutputDirectory),
          text("testJar", RunConfiguration::getTestJar, RunConfiguration::setTestJar),
          text(
              "xmlPathInJar", RunConfiguration::getXmlPathInJar, RunConfiguration::setXmlPathInJar),
          text("groups", RunConfiguration::getGroups, RunConfiguration::setGroups),
          text(
              "excludedGroups",
              RunConfiguration::getExcludedGroups,
              RunConfiguration::setExcludedGroups),
          list("classes", RunConfiguration::getClasses, RunConfiguration::setClasses),
          list("listeners", RunConfiguration::getListeners, RunConfiguration::setListeners),
          list(
              "methodSelectors",
              RunConfiguration::getMethodSelectors,
              RunConfiguration::setMethodSelectors),
          text(
              "objectFactory",
              RunConfiguration::getObjectFactory,
              RunConfiguration::setObjectFactory),
          text(
              "testRunnerFactory",
              RunConfiguration::getTestRunnerFactory,
              RunConfiguration::setTestRunnerFactory),
          text("parallel", RunConfiguration::getParallel, RunConfiguration::setParallel),
          text(
              "configFailurePolicy",
              RunConfiguration::getConfigFailurePolicy,
              RunConfiguration::setConfigFailurePolicy),
          bool(
              "randomizeSuites",
              RunConfiguration::getRandomizeSuites,
              RunConfiguration::setRandomizeSuites),
          text("threadCount", RunConfiguration::getThreadCount, RunConfiguration::setThreadCount),
          text(
              "dataProviderThreadCount",
              RunConfiguration::getDataProviderThreadCount,
              RunConfiguration::setDataProviderThreadCount),
          integer(
              "suiteThreadPoolSize",
              RunConfiguration::getSuiteThreadPoolSize,
              RunConfiguration::setSuiteThreadPoolSize),
          text("suiteName", RunConfiguration::getSuiteName, RunConfiguration::setSuiteName),
          text("testName", RunConfiguration::getTestName, RunConfiguration::setTestName),
          list("testNames", RunConfiguration::getTestNames, RunConfiguration::setTestNames),
          bool(
              "ignoreMissedTestNames",
              RunConfiguration::getIgnoreMissedTestNames,
              RunConfiguration::setIgnoreMissedTestNames),
          list("methods", RunConfiguration::getMethods, RunConfiguration::setMethods),
          list("reporters", RunConfiguration::getReporters, RunConfiguration::setReporters),
          list("suiteFiles", RunConfiguration::getSuiteFiles, RunConfiguration::setSuiteFiles));

  private RunConfigurationCodec() {}

  /** Returns a property for each value, and one with an index for each element of a list. */
  public static Properties encode(RunConfiguration configuration) {
    Properties properties = new Properties();
    PROPERTIES.forEach(property -> property.encode(configuration, properties));
    return properties;
  }

  /**
   * Reads the result of {@link #encode}.
   *
   * @throws IllegalArgumentException if a property is unknown or has a wrong value.
   */
  static RunConfiguration decode(Properties properties) {
    RunConfiguration configuration = new RunConfiguration();
    Set<String> unknown = new TreeSet<>(properties.stringPropertyNames());
    PROPERTIES.forEach(property -> property.decode(properties, unknown, configuration));
    if (!unknown.isEmpty()) {
      throw new IllegalArgumentException("Unknown properties in the configuration: " + unknown);
    }
    return configuration;
  }

  private interface Property {

    void encode(RunConfiguration configuration, Properties properties);

    /** Also removes from {@code unknown} the names that it reads. */
    void decode(Properties properties, Set<String> unknown, RunConfiguration configuration);
  }

  private static Property text(
      String name,
      Function<RunConfiguration, @Nullable String> getter,
      BiConsumer<RunConfiguration, String> setter) {
    return new Value<>(name, getter, setter, (property, text) -> text);
  }

  private static Property bool(
      String name,
      Function<RunConfiguration, @Nullable Boolean> getter,
      BiConsumer<RunConfiguration, Boolean> setter) {
    return new Value<>(name, getter, setter, RunConfigurationCodec::toBoolean);
  }

  private static Property integer(
      String name,
      Function<RunConfiguration, @Nullable Integer> getter,
      BiConsumer<RunConfiguration, Integer> setter) {
    return new Value<>(name, getter, setter, RunConfigurationCodec::toInteger);
  }

  private static Property list(
      String name,
      Function<RunConfiguration, List<String>> getter,
      BiConsumer<RunConfiguration, List<String>> setter) {
    return new ListValue(name, getter, setter);
  }

  private static Boolean toBoolean(String name, String text) {
    if (text.equals("true") || text.equals("false")) {
      return Boolean.valueOf(text);
    }
    throw new IllegalArgumentException(name + " needs true or false: " + text);
  }

  static Integer toInteger(String name, String text) {
    try {
      return Integer.valueOf(text.trim());
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException(name + " needs a number: " + text, e);
    }
  }

  private static final class Value<T> implements Property {

    private final String name;
    private final Function<RunConfiguration, @Nullable T> getter;
    private final BiConsumer<RunConfiguration, T> setter;
    private final BiFunction<String, String, T> parser;

    Value(
        String name,
        Function<RunConfiguration, @Nullable T> getter,
        BiConsumer<RunConfiguration, T> setter,
        BiFunction<String, String, T> parser) {
      this.name = name;
      this.getter = getter;
      this.setter = setter;
      this.parser = parser;
    }

    @Override
    public void encode(RunConfiguration configuration, Properties properties) {
      T value = getter.apply(configuration);
      if (value != null) {
        properties.setProperty(name, value.toString());
      }
    }

    @Override
    public void decode(Properties properties, Set<String> unknown, RunConfiguration configuration) {
      String text = properties.getProperty(name);
      if (text != null) {
        unknown.remove(name);
        setter.accept(configuration, parser.apply(name, text));
      }
    }
  }

  private static final class ListValue implements Property {

    private final String name;
    private final Function<RunConfiguration, List<String>> getter;
    private final BiConsumer<RunConfiguration, List<String>> setter;

    ListValue(
        String name,
        Function<RunConfiguration, List<String>> getter,
        BiConsumer<RunConfiguration, List<String>> setter) {
      this.name = name;
      this.getter = getter;
      this.setter = setter;
    }

    @Override
    public void encode(RunConfiguration configuration, Properties properties) {
      int index = 0;
      for (String element : getter.apply(configuration)) {
        properties.setProperty(name + "." + index++, element);
      }
    }

    @Override
    public void decode(Properties properties, Set<String> unknown, RunConfiguration configuration) {
      List<String> elements = new ArrayList<>();
      String element = properties.getProperty(name + ".0");
      while (element != null) {
        unknown.remove(name + "." + elements.size());
        elements.add(element);
        element = properties.getProperty(name + "." + elements.size());
      }
      setter.accept(configuration, elements);
    }
  }
}
