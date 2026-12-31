package org.testng;

/** Another version of TestNG, on the class path of the task. No run must load it. */
public class TestNG {

  static {
    if (true) {
      throw new IllegalStateException("This is the TestNG of the task, not the one of the tests");
    }
  }
}
