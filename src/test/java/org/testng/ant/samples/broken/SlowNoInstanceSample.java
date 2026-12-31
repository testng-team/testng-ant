package org.testng.ant.samples.broken;

import org.testng.annotations.Test;

/** Stops TestNG after the end of a shorter run. */
public class SlowNoInstanceSample {

  public SlowNoInstanceSample() throws InterruptedException {
    Thread.sleep(2_000);
    throw new IllegalStateException("expected");
  }

  @Test
  public void neverRuns() {}
}
