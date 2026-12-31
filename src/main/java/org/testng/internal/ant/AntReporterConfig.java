package org.testng.internal.ant;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Used with the &lt;reporter&gt; sub-element of the Ant task
 *
 * <p>NOTE: this class needs to be public. It's used by TestNG Ant task
 */
public class AntReporterConfig {

  /** The class name of the reporter listener */
  protected String className;

  /** The properties of the reporter listener */
  private final List<Property> properties = new ArrayList<>();

  public void addProperty(Property property) {
    properties.add(property);
  }

  public void setClassName(String className) {
    this.className = className;
  }

  /** Returns the value of the {@code -reporter} option of TestNG. */
  public String serialize() {
    if (properties.isEmpty()) {
      return className;
    }
    return properties.stream()
        .map(property -> property.name + "=" + property.value)
        .collect(Collectors.joining(",", className + ":", ""));
  }

  public static class Property {
    private String name;
    private String value;

    public void setName(String name) {
      this.name = name;
    }

    public void setValue(String value) {
      this.value = value;
    }
  }
}
