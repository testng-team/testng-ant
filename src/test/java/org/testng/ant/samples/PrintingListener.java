package org.testng.ant.samples;

import org.testng.ITestListener;
import org.testng.ITestResult;

public class PrintingListener implements ITestListener {

  @Override
  public void onTestStart(ITestResult result) {
    System.out.println(
        "started "
            + result.getName()
            + " in "
            + result.getTestContext().getSuite().getName()
            + "/"
            + result.getTestContext().getName());
  }
}
