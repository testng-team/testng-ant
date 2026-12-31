package org.testng.ant.internal;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/** The lists of names in the attributes of the task and in the arguments of TestNG. */
public final class NameList {

  private NameList() {}

  /** Splits a value at a separator, and removes the spaces around the names and the empty ones. */
  public static List<String> split(String value, String separator) {
    return Arrays.stream(value.split(separator))
        .map(String::trim)
        .filter(name -> !name.isEmpty())
        .collect(Collectors.toList());
  }
}
