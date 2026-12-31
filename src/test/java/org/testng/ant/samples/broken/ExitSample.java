package org.testng.ant.samples.broken;

import org.testng.annotations.Test;

public class ExitSample {

  @Test
  public void exits() {
    System.exit(0);
  }
}
