package org.testng.ant.samples;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;
import org.testng.annotations.Test;

/** Prints the permissions of the status file, which the task deletes after the run. */
public class PermissionsSample {

  @Test
  public void prints() throws IOException {
    Path status = Paths.get(System.getProperty("testng.ant.status.file"));
    System.out.println(
        "status file: " + PosixFilePermissions.toString(Files.getPosixFilePermissions(status)));
  }
}
