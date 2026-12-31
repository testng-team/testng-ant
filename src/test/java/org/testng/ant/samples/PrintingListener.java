package org.testng.ant.samples;

import org.testng.ITestListener;
import org.testng.ITestResult;

/** Prints the result of each method. The tests read these lines in the log of Ant. */
public class PrintingListener implements ITestListener {

  @Override
  public void onTestSuccess(ITestResult result) {
    print(result, "passed");
  }

  @Override
  public void onTestFailure(ITestResult result) {
    print(result, "failed");
  }

  @Override
  public void onTestFailedButWithinSuccessPercentage(ITestResult result) {
    print(result, "failed-within-percentage");
  }

  @Override
  public void onTestSkipped(ITestResult result) {
    print(result, "skipped");
  }

  private static void print(ITestResult result, String status) {
    System.out.println(
        "result "
            + result.getTestClass().getRealClass().getSimpleName()
            + "."
            + result.getName()
            + " "
            + status
            + " in "
            + result.getTestContext().getSuite().getName()
            + "/"
            + result.getTestContext().getName()
            + ";");
  }
}
