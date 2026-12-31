package org.testng.ant.samples.broken;

import java.util.concurrent.TimeUnit;
import org.testng.annotations.Test;

public class EndlessSample {

  @Test
  public void test() throws InterruptedException {
    TimeUnit.MINUTES.sleep(5);
  }
}
