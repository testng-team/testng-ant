package org.testng.ant.samples.broken;

import org.testng.annotations.Test;

/** Passes, and then stops the JVM with a status that is not the one of TestNG. */
public class HaltSample {

  @Test
  public void passes() {
    Runtime.getRuntime().addShutdownHook(new Thread(() -> Runtime.getRuntime().halt(1)));
  }
}
