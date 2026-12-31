package org.testng.ant.internal;

import java.util.List;
import org.testng.IReporter;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.xml.XmlSuite;

/**
 * Tells {@link TestNGLauncher} that TestNG reached the reports, the last step of a run, and which
 * suites it started and finished.
 *
 * <p>TestNG creates the instance from the name of the class: before 6.10, its command line has no
 * other way to take a reporter.
 */
public final class CompletionReporter implements IReporter, ISuiteListener {

  @Override
  public void onStart(ISuite suite) {
    TestNGLauncher.startedSuite();
  }

  @Override
  public void onFinish(ISuite suite) {
    TestNGLauncher.finishedSuite();
  }

  @Override
  public void generateReport(
      List<XmlSuite> xmlSuites, List<ISuite> suites, String outputDirectory) {
    TestNGLauncher.completed();
  }
}
