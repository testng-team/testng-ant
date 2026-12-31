package org.testng.internal.ant;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Writes a configuration as arguments of the command line of TestNG, and reads these arguments.
 *
 * <p>Only three cases need this: TestNG 7.12 and older, which do not have all the setters, a
 * subclass of the task with its own {@code createArguments}, and another {@code suiteRunnerClass}.
 * It has only the options of the task, and is not the whole command line of TestNG.
 */
public final class CommandLine {

  private static final List<Option> OPTIONS =
      Arrays.asList(
          new Option("-skipfailedinvocationcounts", "skipFailedInvocationCounts", Kind.FLAG),
          new Option("-log", "verbose", Kind.VALUE),
          new Option("-usedefaultlisteners", "useDefaultListeners", Kind.VALUE),
          new Option("-d", "outputDirectory", Kind.VALUE),
          new Option("-testjar", "testJar", Kind.VALUE),
          new Option("-groups", "groups", Kind.VALUE),
          new Option("-excludegroups", "excludedGroups", Kind.VALUE),
          new Option("-testclass", "classes", Kind.COMMAS),
          // TestNG 7 separates the listeners with a semicolon or a comma, the others with a comma.
          new Option("-listener", "listeners", Kind.SEMICOLONS),
          new Option("-methodselectors", "methodSelectors", Kind.COMMAS),
          new Option("-objectfactory", "objectFactory", Kind.VALUE),
          new Option("-testrunfactory", "testRunnerFactory", Kind.VALUE),
          new Option("-parallel", "parallel", Kind.VALUE),
          new Option("-configfailurepolicy", "configFailurePolicy", Kind.VALUE),
          new Option("-randomizesuites", "randomizeSuites", Kind.FLAG),
          new Option("-threadcount", "threadCount", Kind.VALUE),
          new Option("-dataproviderthreadcount", "dataProviderThreadCount", Kind.VALUE),
          new Option("-suitename", "suiteName", Kind.VALUE),
          new Option("-testname", "testName", Kind.VALUE),
          new Option("-testnames", "testNames", Kind.COMMAS),
          new Option("-ignoreMissedTestNames", "ignoreMissedTestNames", Kind.FLAG),
          new Option("-methods", "methods", Kind.COMMAS),
          new Option("-reporter", "reporters", Kind.REPEATED),
          new Option("-suitethreadpoolsize", "suiteThreadPoolSize", Kind.VALUE),
          new Option("-xmlpathinjar", "xmlPathInJar", Kind.VALUE));

  private CommandLine() {}

  public static List<String> write(RunConfiguration configuration) {
    List<String> args = new ArrayList<>();
    for (Option option : OPTIONS) {
      option.write(configuration, args);
    }
    args.addAll(configuration.suiteFiles);
    return args;
  }

  /**
   * Reads the arguments of a subclass of the task, for a TestNG without a command line.
   *
   * @throws IllegalArgumentException for an option that the task does not have.
   */
  static RunConfiguration read(List<String> args) {
    RunConfiguration configuration = new RunConfiguration();
    Iterator<String> iterator = args.iterator();
    while (iterator.hasNext()) {
      String argument = iterator.next();
      if (argument.startsWith("-")) {
        find(argument).read(iterator, configuration);
      } else {
        configuration.suiteFiles.add(argument);
      }
    }
    return configuration;
  }

  private static Option find(String name) {
    for (Option option : OPTIONS) {
      if (option.name.equals(name)) {
        return option;
      }
    }
    throw new IllegalArgumentException("The Ant task does not support the option " + name);
  }

  /**
   * Splits a value at a separator, and removes the spaces around the elements and the empty ones.
   */
  public static List<String> split(String value, String separator) {
    return Arrays.stream(value.split(separator))
        .map(String::trim)
        .filter(element -> !element.isEmpty())
        .collect(Collectors.toList());
  }

  private enum Kind {
    /** Without a value: the option is there if the field is true. */
    FLAG,
    VALUE,
    /** One value for the whole list. */
    COMMAS,
    SEMICOLONS,
    /** The option is there for each element of the list. */
    REPEATED
  }

  private static final class Option {

    private final String name;
    private final Field field;
    private final Kind kind;

    Option(String name, String field, Kind kind) {
      this.name = name;
      this.field = RunConfiguration.field(field);
      this.kind = kind;
    }

    void write(RunConfiguration configuration, List<String> args) {
      Object value = configuration.get(field);
      if (value == null || (kind == Kind.FLAG && value.equals(false))) {
        return;
      }
      if (kind == Kind.FLAG) {
        args.add(name);
      } else if (kind == Kind.VALUE) {
        add(args, value.toString());
      } else {
        List<String> values = configuration.getList(field);
        if (kind == Kind.REPEATED) {
          values.forEach(element -> add(args, element));
        } else if (!values.isEmpty()) {
          add(args, String.join(kind == Kind.COMMAS ? "," : ";", values));
        }
      }
    }

    private void add(List<String> args, String value) {
      args.add(name);
      args.add(value);
    }

    void read(Iterator<String> args, RunConfiguration configuration) {
      if (kind == Kind.FLAG) {
        configuration.set(field, "true");
        return;
      }
      if (!args.hasNext()) {
        throw new IllegalArgumentException("The option " + name + " needs a value");
      }
      String value = args.next();
      switch (kind) {
        case COMMAS:
          configuration.getList(field).addAll(split(value, ","));
          break;
        case SEMICOLONS:
          configuration.getList(field).addAll(split(value, "[,;]"));
          break;
        case REPEATED:
          configuration.getList(field).add(value);
          break;
        default:
          configuration.set(field, value);
      }
    }
  }
}
