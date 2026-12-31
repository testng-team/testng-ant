package org.testng.ant.samples;

import java.util.Objects;
import org.testng.ITestContext;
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
    ITestContext context = Objects.requireNonNull(result.getTestContext());
    System.out.println(
        "result "
            + result.getTestClass().getRealClass().getSimpleName()
            + "."
            + result.getName()
            + " "
            + status
            + " in "
            + context.getSuite().getName()
            + "/"
            + context.getName()
            + ";");
  }
}
