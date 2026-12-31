package org.testng.ant.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.testng.annotations.Test;

/** An inventory: src/it/run.sh tests only the versions of the list. */
public class VersionsIT {

  @Test
  public void theListHasTheVersionOfTheBuild() throws IOException {
    String pom = new String(Files.readAllBytes(Paths.get("pom.xml")), StandardCharsets.UTF_8);
    String version = pom.replaceAll("(?s).*<testng.version>(.*?)</testng.version>.*", "$1");
    assertThat(Files.readAllLines(Paths.get("src/it/versions.txt")))
        .anyMatch(line -> line.startsWith(version + " "));
  }
}
