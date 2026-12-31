package org.testng.ant.samples.effects;

import java.util.Collection;
import java.util.List;
import org.testng.IClassListener;
import org.testng.IInvokedMethodListener;
import org.testng.ISuite;
import org.testng.ITestObjectFactory;
import org.testng.ITestRunnerFactory;
import org.testng.TestRunner;
import org.testng.internal.Configuration;
import org.testng.internal.IConfiguration;
import org.testng.xml.XmlTest;

public class PrintingTestRunnerFactory implements ITestRunnerFactory {

  @Override
  @SuppressWarnings("NullAway") // TestNG accepts a run without a comparator of invoked methods.
  public TestRunner newTestRunner(
      ISuite suite,
      XmlTest test,
      Collection<IInvokedMethodListener> listeners,
      List<IClassListener> classListeners) {
    System.out.println("runner for " + test.getName());
    IConfiguration configuration = new Configuration();
    configuration.setObjectFactory(new ITestObjectFactory() {});
    return new TestRunner(configuration, suite, test, false, listeners, classListeners, null);
  }
}
