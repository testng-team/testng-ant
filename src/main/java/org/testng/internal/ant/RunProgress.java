package org.testng.internal.ant;

import java.util.concurrent.atomic.AtomicInteger;

/** How far a run of TestNG went. */
final class RunProgress {

  /**
   * The run of the command line of TestNG, which creates its listeners from the names of their
   * classes: before 6.10, it has no other way to take a reporter. The task gives each of these runs
   * its own JVM.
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
