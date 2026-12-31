package org.testng.ant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.testng.annotations.Test;

public class AntBuildFixtureTest {

  @Test
  public void deletesTheDirectoryOfABuildThatCannotStart() throws IOException {
    List<Path> before = directories();
    assertThatThrownBy(() -> new AntBuild("missing.xml")).isInstanceOf(RuntimeException.class);
    assertThat(directories()).isEqualTo(before);
  }

  private static List<Path> directories() throws IOException {
    try (Stream<Path> files = Files.list(Files.createDirectories(Paths.get("target/ant")))) {
      return files.sorted().collect(Collectors.toList());
    }
  }
}
