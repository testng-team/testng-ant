package org.testng.ant.samples.broken;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.testng.annotations.Test;

/** Stops TestNG after the end of another run, which starts after this one. */
public class StopAfterOtherRunSample {

  /** The system property with the directory of the files that tell where each run is. */
  public static final String DIRECTORY = "testng.ant.other.run";

  public StopAfterOtherRunSample() throws Exception {
    Path directory = Paths.get(System.getProperty(DIRECTORY));
    Files.createFile(directory.resolve("first-started"));
    long end = System.nanoTime() + 60_000_000_000L;
    while (!Files.exists(directory.resolve("other-ended")) && System.nanoTime() < end) {
      Thread.sleep(20);
    }
    throw new IllegalStateException("expected");
  }

  @Test
  public void neverRuns() {}
}
