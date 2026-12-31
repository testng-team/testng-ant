package it;

import java.io.FileWriter;
import java.io.IOException;
import org.testng.SkipException;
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

  @Test
  public void skips() throws IOException {
    ran("skips");
    throw new SkipException("expected");
  }

  private static synchronized void ran(String method) throws IOException {
    try (FileWriter writer = new FileWriter(System.getProperty("ran"), true)) {
      writer.write(method + "\n");
    }
  }
}
