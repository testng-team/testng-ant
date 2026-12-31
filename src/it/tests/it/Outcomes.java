package it;

import java.io.FileWriter;
import java.io.IOException;
import org.testng.annotations.Test;

/** Writes the name of each method that runs to the file of the system property {@code ran}. */
public class Outcomes {

  @Test(groups = "passes")
  public void passes() throws IOException {
    ran("passes");
  }

  @Test
  public void fails() throws IOException {
    ran("fails");
    throw new AssertionError("expected");
  }

  // TestNG 5.5 has no SkipException.
  @Test(dependsOnMethods = "fails")
  public void skips() throws IOException {
    ran("skips");
  }

  private static synchronized void ran(String method) throws IOException {
    try (FileWriter writer = new FileWriter(System.getProperty("ran"), true)) {
      writer.write(method + "\n");
    }
  }
}
