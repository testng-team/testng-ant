package org.testng.ant.samples;

import org.testng.annotations.Test;

public class PercentageSample {

  private int calls;

  @Test(invocationCount = 2, successPercentage = 50)
  public void failsOnce() {
    if (calls++ == 0) {
      throw new IllegalStateException("expected");
    }
  }
}
