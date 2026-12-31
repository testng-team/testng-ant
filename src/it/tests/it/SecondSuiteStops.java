package it;

import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.TestNGException;

/** Stops TestNG at the start of the second suite, when the first one is at its end. */
public class SecondSuiteStops implements ISuiteListener {

  @Override
  public void onStart(ISuite suite) {
    if (suite.getName().equals("suite 2")) {
      throw new TestNGException("The second suite stops TestNG");
    }
  }

  @Override
  public void onFinish(ISuite suite) {}
}
