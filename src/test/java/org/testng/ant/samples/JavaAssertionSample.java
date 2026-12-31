package org.testng.ant.samples;

import org.testng.annotations.Test;

/** Fails only if the JVM checks the assertions of Java. */
public class JavaAssertionSample {

  @Test
  public void asserts() {
    assert false : "expected";
  }
}
