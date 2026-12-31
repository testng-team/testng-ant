package org.testng.ant.internal;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/**
 * Writes a configuration as arguments of the command line of TestNG, and reads these arguments.
 *
 * <p>Only three cases need this: TestNG 7.12 and older, which do not have all the setters, a
 * subclass of the task with its own {@code createArguments}, and another {@code suiteRunnerClass}.
 * It has only the options of the task, and is not the whole command line of TestNG.
 */
public final class CommandLine {

  private static final List<Option> OPTIONS =
      Collections.unmodifiableList(
          Arrays.asList(
              flag(
                  "-skipfailedinvocationcounts",
                  RunConfiguration::getSkipFailedInvocationCounts,
                  RunConfiguration::setSkipFailedInvocationCounts),
              number("-log", RunConfiguration::getVerbose, RunConfiguration::setVerbose)
                  .withAlias("-verbose"),
              new Option(
                  "-usedefaultlisteners",
                  configuration -> single(configuration.getUseDefaultListeners()),
                  (configuration, value) ->
                      configuration.setUseDefaultListeners(Boolean.parseBoolean(value))),
              text(
                  "-d", RunConfiguration::getOutputDirectory, RunConfiguration::setOutputDirectory),
              text("-testjar", RunConfiguration::getTestJar, RunConfiguration::setTestJar),
              text("-groups", RunConfiguration::getGroups, RunConfiguration::setGroups),
              text(
                  "-excludegroups",
                  RunConfiguration::getExcludedGroups,
                  RunConfiguration::setExcludedGroups),
              names(
                  "-testclass",
                  RunConfiguration::getClasses,
                  RunConfiguration::setClasses,
                  ",",
                  ","),
              // TestNG 7 separates the listeners with a semicolon or a comma, the others with a
              // comma.
              names(
                  "-listener",
                  RunConfiguration::getListeners,
                  RunConfiguration::setListeners,
                  ";",
                  "[,;]"),
              names(
                  "-methodselectors",
                  RunConfiguration::getMethodSelectors,
                  RunConfiguration::setMethodSelectors,
                  ",",
                  ","),
              text(
                  "-objectfactory",
                  RunConfiguration::getObjectFactory,
                  RunConfiguration::setObjectFactory),
              text(
                  "-testrunfactory",
                  RunConfiguration::getTestRunnerFactory,
                  RunConfiguration::setTestRunnerFactory),
              text("-parallel", RunConfiguration::getParallel, RunConfiguration::setParallel),
              text(
                  "-configfailurepolicy",
                  RunConfiguration::getConfigFailurePolicy,
                  RunConfiguration::setConfigFailurePolicy),
              flag(
                  "-randomizesuites",
                  RunConfiguration::getRandomizeSuites,
                  RunConfiguration::setRandomizeSuites),
              text(
                  "-threadcount",
                  RunConfiguration::getThreadCount,
                  RunConfiguration::setThreadCount),
              text(
                  "-dataproviderthreadcount",
                  RunConfiguration::getDataProviderThreadCount,
                  RunConfiguration::setDataProviderThreadCount),
              text("-suitename", RunConfiguration::getSuiteName, RunConfiguration::setSuiteName),
              text("-testname", RunConfiguration::getTestName, RunConfiguration::setTestName),
              names(
                  "-testnames",
                  RunConfiguration::getTestNames,
                  RunConfiguration::setTestNames,
                  ",",
                  ","),
              flag(
                  "-ignoreMissedTestNames",
                  RunConfiguration::getIgnoreMissedTestNames,
                  RunConfiguration::setIgnoreMissedTestNames),
              names(
                  "-methods", RunConfiguration::getMethods, RunConfiguration::setMethods, ",", ","),
              new Option(
                  "-reporter",
                  RunConfiguration::getReporters,
                  (configuration, value) ->
                      configuration.setReporters(append(configuration.getReporters(), value))),
              number(
                  "-suitethreadpoolsize",
                  RunConfiguration::getSuiteThreadPoolSize,
                  RunConfiguration::setSuiteThreadPoolSize),
              text(
                  "-xmlpathinjar",
                  RunConfiguration::getXmlPathInJar,
                  RunConfiguration::setXmlPathInJar)));

  private CommandLine() {}

  public static List<String> write(RunConfiguration configuration) {
    List<String> args = new ArrayList<>();
    for (Option option : OPTIONS) {
      option.write(configuration, args);
    }
    args.addAll(configuration.getSuiteFiles());
    return args;
  }

  /**
   * Reads the arguments of a subclass of the task, for a TestNG without a command line. As the
   * command line of TestNG 7 does, it accepts the path of a file for a class.
   *
   * @param classLoader gives the names of the classes from the paths of their files.
   * @throws IllegalArgumentException for an option that the task does not have.
   */
  static RunConfiguration read(List<String> args, ClassLoader classLoader) {
    RunConfiguration configuration = new RunConfiguration();
    List<String> suiteFiles = new ArrayList<>();
    Iterator<String> iterator = args.iterator();
    while (iterator.hasNext()) {
      String argument = iterator.next();
      if (argument.startsWith("-")) {
        find(argument).read(iterator, configuration);
      } else {
        suiteFiles.add(argument);
      }
    }
    configuration.setSuiteFiles(suiteFiles);
    ClassNames names = new ClassNames(new String[0], classLoader);
    configuration.setClasses(toClassNames(configuration.getClasses(), names));
    configuration.setListeners(toClassNames(configuration.getListeners(), names));
    return configuration;
  }

  private static List<String> toClassNames(List<String> namesOrFiles, ClassNames names) {
    List<String> result = new ArrayList<>();
    for (String nameOrFile : namesOrFiles) {
      boolean isFile = nameOrFile.endsWith(".class") || nameOrFile.endsWith(".java");
      result.add(isFile ? names.nameOrPath(new File(nameOrFile), null) : nameOrFile);
    }
    return result;
  }

  private static Option find(String name) {
    for (Option option : OPTIONS) {
      if (option.names.contains(name)) {
        return option;
      }
    }
    throw new IllegalArgumentException("The Ant task does not support the option " + name);
  }

  private static Option text(
      String name,
      Function<RunConfiguration, @Nullable String> getter,
      BiConsumer<RunConfiguration, String> setter) {
    return new Option(name, configuration -> single(getter.apply(configuration)), setter);
  }

  private static Option number(
      String name,
      Function<RunConfiguration, @Nullable Integer> getter,
      BiConsumer<RunConfiguration, Integer> setter) {
    return new Option(
        name,
        configuration -> single(getter.apply(configuration)),
        (configuration, value) ->
            setter.accept(configuration, RunConfigurationCodec.toInteger(name, value)));
  }

  /** One argument for the whole list. */
  private static Option names(
      String name,
      Function<RunConfiguration, List<String>> getter,
      BiConsumer<RunConfiguration, List<String>> setter,
      String separator,
      String separators) {
    return new Option(
        name,
        configuration -> {
          List<String> names = getter.apply(configuration);
          return names.isEmpty() ? names : single(String.join(separator, names));
        },
        (configuration, value) -> setter.accept(configuration, NameList.split(value, separators)));
  }

  /** An option without a value. The command line cannot tell false from an absent attribute. */
  private static Option flag(
      String name,
      Function<RunConfiguration, @Nullable Boolean> getter,
      BiConsumer<RunConfiguration, Boolean> setter) {
    return new Option(
        name,
        configuration ->
            Boolean.TRUE.equals(getter.apply(configuration))
                ? single(true)
                : Collections.emptyList(),
        (configuration, value) -> setter.accept(configuration, true),
        false);
  }

  private static List<String> single(@Nullable Object value) {
    return value == null ? Collections.emptyList() : Collections.singletonList(value.toString());
  }

  private static List<String> append(List<String> values, String value) {
    List<String> result = new ArrayList<>(values);
    result.add(value);
    return result;
  }

  private static final class Option {

    /** The first one is the name to write. */
    private final List<String> names;

    private final Function<RunConfiguration, List<String>> getter;
    private final BiConsumer<RunConfiguration, String> setter;
    private final boolean hasValue;

    Option(
        String name,
        Function<RunConfiguration, List<String>> getter,
        BiConsumer<RunConfiguration, String> setter) {
      this(name, getter, setter, true);
    }

    /**
     * @param getter gives the value of each argument with this option.
     */
    Option(
        String name,
        Function<RunConfiguration, List<String>> getter,
        BiConsumer<RunConfiguration, String> setter,
        boolean hasValue) {
      this(Collections.singletonList(name), getter, setter, hasValue);
    }

    private Option(
        List<String> names,
        Function<RunConfiguration, List<String>> getter,
        BiConsumer<RunConfiguration, String> setter,
        boolean hasValue) {
      this.names = names;
      this.getter = getter;
      this.setter = setter;
      this.hasValue = hasValue;
    }

    Option withAlias(String alias) {
      return new Option(append(names, alias), getter, setter, hasValue);
    }

    void write(RunConfiguration configuration, List<String> args) {
      for (String value : getter.apply(configuration)) {
        args.add(names.get(0));
        if (hasValue) {
          args.add(value);
        }
      }
    }

    void read(Iterator<String> args, RunConfiguration configuration) {
      if (hasValue && !args.hasNext()) {
        throw new IllegalArgumentException("The option " + names.get(0) + " needs a value");
      }
      setter.accept(configuration, hasValue ? args.next() : "");
    }
  }
}
