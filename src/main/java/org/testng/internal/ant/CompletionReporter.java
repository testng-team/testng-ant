package org.testng.internal.ant;

import java.util.List;
import org.testng.IReporter;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.xml.XmlSuite;

/**
 * Tells a {@link RunProgress} that TestNG reached the reports, the last step of a run, and which
 * suites it started and finished.
 */
public final class CompletionReporter implements IReporter, ISuiteListener {

  private final RunProgress progress;

  /** For the command line of TestNG. */
  public CompletionReporter() {
    this(RunProgress.COMMAND_LINE);
  }

  CompletionReporter(RunProgress progress) {
    this.progress = progress;
  }

  @Override
  public void onStart(ISuite suite) {
    progress.startSuite();
  }

  @Override
  public void onFinish(ISuite suite) {
    progress.finishSuite();
  }

  @Override
  public void generateReport(
      List<XmlSuite> xmlSuites, List<ISuite> suites, String outputDirectory) {
    progress.report();
  }
}
