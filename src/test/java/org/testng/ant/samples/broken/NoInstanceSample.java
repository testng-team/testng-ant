package org.testng.ant.samples.broken;

import org.testng.annotations.Test;

public class NoInstanceSample {

  public NoInstanceSample() {
    throw new IllegalStateException("expected");
  }

  @Test
  public void test() {}
}
