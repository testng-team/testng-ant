package org.testng.ant.samples.effects;

import java.util.List;
import org.testng.IMethodSelector;
import org.testng.IMethodSelectorContext;
import org.testng.ITestNGMethod;

/** Excludes the method {@code skips}, and lets the next selectors decide on the others. */
public class WithoutSkips implements IMethodSelector {

  @Override
  public boolean includeMethod(
      IMethodSelectorContext context, ITestNGMethod method, boolean isTestMethod) {
    if (method.getMethodName().equals("skips")) {
      context.setStopped(true);
      return false;
    }
    return true;
  }

  @Override
  public void setTestMethods(List<ITestNGMethod> testMethods) {}
}
