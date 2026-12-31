package org.testng.internal.ant;

import org.testng.ISuite;
import org.testng.ISuiteListener;

/**
 * Does the work of {@link CompletionReporter} with TestNG 4.6.1 and older, where {@code IReporter}
 * is missing or has another method.
 */
public final class CompletionSuiteListener implements ISuiteListener {

  @Override
  public void onStart(ISuite suite) {}

  @Override
  public void onFinish(ISuite suite) {
    RunProgress.COMMAND_LINE.finishSuite();
  }
}
