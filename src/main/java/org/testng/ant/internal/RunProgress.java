package org.testng.ant.internal;

import java.util.concurrent.atomic.AtomicInteger;

/** How far a run of TestNG went. */
final class RunProgress {

  /**
   * The run of the command line of TestNG, which creates its listeners from the names of their
   * classes: before 6.10, it has no other way to take a reporter. Each of these runs
   * has its own copy of this field, because it has its own JVM, or its own class loader in the JVM of
   * Ant.
   */
  static final RunProgress COMMAND_LINE = new RunProgress();

  private final AtomicInteger startedSuites = new AtomicInteger();
  private final AtomicInteger finishedSuites = new AtomicInteger();
  private volatile boolean reported;

  void startSuite() {
    startedSuites.incrementAndGet();
  }

  void finishSuite() {
    finishedSuites.incrementAndGet();
  }

  void report() {
    reported = true;
  }

  int getFinishedSuites() {
    return finishedSuites.get();
  }

  /** TestNG 5.14 also makes the reports when an exception stopped the thread of a suite. */
  boolean isCompleted() {
    return reported && startedSuites.get() == finishedSuites.get();
  }
}
