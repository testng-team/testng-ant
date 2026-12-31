package org.testng.internal.ant;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import org.jspecify.annotations.Nullable;

/**
 * What the task asks TestNG to run. A field is null, or an empty list, when the task does not set
 * it.
 *
 * <p>The task and its launcher can be in different JVMs or class loaders, so {@link
 * #toProperties()} gives the configuration as a type of the JDK. To add an option, add a field
 * here, and use it in {@link TestNGConfigurer} and {@link CommandLine}.
 */
public final class RunConfiguration {

  public @Nullable Boolean skipFailedInvocationCounts;
  public @Nullable Integer verbose;
  public @Nullable Boolean useDefaultListeners;
  public @Nullable String outputDirectory;
  public @Nullable String testJar;
  public @Nullable String xmlPathInJar;

  /** Separated by commas, as in the public API of TestNG. */
  public @Nullable String groups;

  /** Separated by commas, as in the public API of TestNG. */
  public @Nullable String excludedGroups;

  /** The names of the classes, or the paths of those that the task did not find. */
  public List<String> classes = new ArrayList<>();

  public List<String> listeners = new ArrayList<>();
  public List<String> methodSelectors = new ArrayList<>();
  public @Nullable String objectFactory;
  public @Nullable String testRunnerFactory;
  public @Nullable String parallel;
  public @Nullable String configFailurePolicy;
  public @Nullable Boolean randomizeSuites;

  /** The value of the attribute. The launcher reads the number, so a wrong one is a failed run. */
  public @Nullable String threadCount;

  /** See {@link #threadCount}. */
  public @Nullable String dataProviderThreadCount;

  public @Nullable Integer suiteThreadPoolSize;
  public @Nullable String suiteName;
  public @Nullable String testName;
  public List<String> testNames = new ArrayList<>();
  public @Nullable Boolean ignoreMissedTestNames;
  public List<String> methods = new ArrayList<>();

  /** Each one as TestNG reads it, for example {@code org.example.Reporter:property=value}. */
  public List<String> reporters = new ArrayList<>();

  /** The paths of the suite files. */
  public List<String> suiteFiles = new ArrayList<>();

  /** Returns a property for each value, and one with an index for each element of a list. */
  public Properties toProperties() {
    Properties properties = new Properties();
    for (Field field : RunConfiguration.class.getFields()) {
      if (field.getType() == List.class) {
        int index = 0;
        for (String element : getList(field)) {
          properties.setProperty(field.getName() + "." + index++, element);
        }
      } else {
        Object value = get(field);
        if (value != null) {
          properties.setProperty(field.getName(), value.toString());
        }
      }
    }
    return properties;
  }

  /**
   * Reads the result of {@link #toProperties()}.
   *
   * @throws IllegalArgumentException if a property is not one of a configuration.
   */
  public static RunConfiguration fromProperties(Properties properties) {
    RunConfiguration configuration = new RunConfiguration();
    Set<String> unknown = new TreeSet<>(properties.stringPropertyNames());
    for (Field field : RunConfiguration.class.getFields()) {
      if (field.getType() == List.class) {
        List<String> values = configuration.getList(field);
        while (unknown.remove(field.getName() + "." + values.size())) {
          values.add(properties.getProperty(field.getName() + "." + values.size()));
        }
      } else if (unknown.remove(field.getName())) {
        configuration.set(field, properties.getProperty(field.getName()));
      }
    }
    if (!unknown.isEmpty()) {
      throw new IllegalArgumentException("Unknown properties in the configuration: " + unknown);
    }
    return configuration;
  }

  static Field field(String name) {
    try {
      return RunConfiguration.class.getField(name);
    } catch (NoSuchFieldException e) {
      throw new IllegalArgumentException(e);
    }
  }

  @Nullable Object get(Field field) {
    try {
      return field.get(this);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException(e);
    }
  }

  @SuppressWarnings("unchecked") // Each list has strings.
  List<String> getList(Field field) {
    return (List<String>) Objects.requireNonNull(get(field));
  }

  /** Sets a field that is not a list from the text of its value. */
  void set(Field field, String text) {
    Object value = text;
    if (field.getType() == Boolean.class) {
      value = Boolean.valueOf(text);
    } else if (field.getType() == Integer.class) {
      try {
        value = Integer.valueOf(text.trim());
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException(field.getName() + " needs a number: " + text);
      }
    }
    try {
      field.set(this, value);
    } catch (IllegalAccessException e) {
      throw new IllegalStateException(e);
    }
  }
}
