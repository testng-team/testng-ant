package org.testng.ant.internal;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.tools.ant.BuildException;
import org.jspecify.annotations.Nullable;

/**
 * Used with the &lt;reporter&gt; sub-element of the Ant task
 *
 * <p>NOTE: this class needs to be public. It's used by TestNG Ant task
 */
public class AntReporterConfig {

  /** The class name of the reporter listener */
  protected @Nullable String className;

  /** The properties of the reporter listener */
  private final List<Property> properties = new ArrayList<>();

  public void addProperty(Property property) {
    properties.add(property);
  }

  public void setClassName(String className) {
    this.className = className;
  }

  /**
   * Returns the value of the {@code -reporter} option of TestNG.
   *
   * @throws BuildException if the class, or the name or the value of a property, is missing. An
   *     empty value is accepted: TestNG then does not set the property.
   */
  public String serialize() {
    if (className == null || className.trim().isEmpty()) {
      throw new BuildException("The element <reporter> needs the attribute classname");
    }
    if (properties.isEmpty()) {
      return className;
    }
    return properties.stream()
        .map(Property::serialize)
        .collect(Collectors.joining(",", className + ":", ""));
  }

  public static class Property {
    private @Nullable String name;
    private @Nullable String value;

    public void setName(String name) {
      this.name = name;
    }

    public void setValue(String value) {
      this.value = value;
    }

    private String serialize() {
      if (name == null || name.trim().isEmpty()) {
        throw new BuildException("A <property> of <reporter> needs the attribute name");
      }
      if (value == null) {
        throw new BuildException(
            "The property " + name + " of <reporter> needs the attribute value");
      }
      return name + "=" + value;
    }
  }
}
