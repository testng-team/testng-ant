package org.testng.ant.samples.effects;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Each group needs one option of the task to pass, or prints something that depends on it. */
public class EffectsSample {

  private static final CountDownLatch METHODS = new CountDownLatch(2);
  private static final CountDownLatch ROWS = new CountDownLatch(2);
  private static final CountDownLatch SUITES = new CountDownLatch(2);

  @Test(groups = "methods")
  public void first() throws InterruptedException {
    meet(METHODS);
  }

  @Test(groups = "methods")
  public void second() throws InterruptedException {
    meet(METHODS);
  }

  @DataProvider(parallel = true)
  public Object[][] rows() {
    return new Object[][] {{1}, {2}};
  }

  @Test(groups = "rows", dataProvider = "rows")
  public void row(int row) throws InterruptedException {
    meet(ROWS);
  }

  @Test(groups = "suites")
  public void suite() throws InterruptedException {
    meet(SUITES);
  }

  @BeforeMethod(groups = "configuration", onlyForGroups = "configuration")
  public void configure() {
    System.out.println("configure called");
    throw new IllegalStateException("expected");
  }

  @Test(groups = "configuration")
  public void configured1() {}

  @Test(groups = "configuration")
  public void configured2() {}

  @Test(groups = "invocations", invocationCount = 3)
  public void invocation() {
    System.out.println("invocation called");
    throw new IllegalStateException("expected");
  }

  /** Passes only if two threads are here at the same time. */
  private static void meet(CountDownLatch latch) throws InterruptedException {
    latch.countDown();
    if (!latch.await(3, TimeUnit.SECONDS)) {
      throw new IllegalStateException("No other thread came");
    }
  }
}
