package org.testng.ant;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.testng.annotations.Test;

public class TaskRegistrationTest extends AntBuildTest {

  public TaskRegistrationTest() {
    super("build-taskdef-resource.xml");
  }

  @Test(description = "testng-ant#13")
  public void runsWithTheDefaultsOfTheTask() throws Exception {
    build.run("testng");
    assertThat(build.directory().resolve("Ant-suite/Ant-test.html")).isRegularFile();
    byte[] results = Files.readAllBytes(build.directory().resolve("testng-results.xml"));
    assertThat(new String(results, StandardCharsets.UTF_8))
        .contains("passed=\"1\"", "failed=\"0\"", "skipped=\"0\"")
        .contains("<class name=\"org.testng.ant.SimpleSample\">");
  }
}
