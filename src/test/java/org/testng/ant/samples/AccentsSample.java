package org.testng.ant.samples;

import org.testng.annotations.Test;

public class AccentsSample {

  @Test(groups = "accentué 日本")
  public void runs() {
    System.out.println("[VerboseTestNG] a line like those of the VerboseReporter");
  }
}
