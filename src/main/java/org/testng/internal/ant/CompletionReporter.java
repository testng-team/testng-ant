package org.testng.internal.ant;

import java.util.List;
import org.testng.IReporter;
import org.testng.ISuite;
import org.testng.xml.XmlSuite;

/**
 * Knows if TestNG reached the reports, the last step of a run.
 *
 * <p>The state is static, because TestNG creates the instance from the name of the class: before
 * 6.10, its command line has no other way to take a reporter. The task gives each run its own JVM or
 * class loader, so each run has its own state.
 */
public final class CompletionReporter implements IReporter {

  private static volatile boolean completed;

  static boolean isCompleted() {
    return completed;
  }

  @Override
  public void generateReport(
      List<XmlSuite> xmlSuites, List<ISuite> suites, String outputDirectory) {
    completed = true;
  }
}
