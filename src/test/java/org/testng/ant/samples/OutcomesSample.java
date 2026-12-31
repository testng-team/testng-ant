package org.testng.ant.samples;

import org.testng.SkipException;
import org.testng.annotations.Test;

public class OutcomesSample {

  @Test(groups = "passes")
  public void passes() {}

  @Test(groups = "fails")
  public void fails() {
    throw new IllegalStateException("expected");
  }

  @Test(groups = "skips")
  public void skips() {
    throw new SkipException("expected");
  }
}
