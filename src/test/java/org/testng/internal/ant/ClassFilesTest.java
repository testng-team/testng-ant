package org.testng.internal.ant;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.ant.SimpleSample;

public class ClassFilesTest {

  /** Its class file has a long and a double, which take two entries of the constant pool. */
  static class Nested {
    static long number(int i) {
      return i + 1_234_567_890_123L;
    }

    static double decimal(int i) {
      return i + 1.234567890123;
    }
  }

  @DataProvider
  public Object[][] classes() {
    return new Object[][] {
      {SimpleSample.class}, {Nested.class}, {Map.Entry.class}, {String.class}, {ClassFiles.class}
    };
  }

  @Test(dataProvider = "classes")
  public void readsTheNameOfTheClass(Class<?> type) throws IOException {
    Path file = Files.createTempFile("a, b", ".class");
    try (InputStream in =
        type.getResourceAsStream("/" + type.getName().replace('.', '/') + ".class")) {
      Files.write(file, in.readAllBytes());
      assertThat(ClassFiles.nameOrPath(file.toString())).isEqualTo(type.getName());
    } finally {
      Files.delete(file);
    }
  }

  @Test
  public void keepsThePathOfAnotherFile() throws IOException {
    Path file = Files.createTempFile("broken", ".class");
    try {
      assertThat(ClassFiles.nameOrPath(file.toString())).isEqualTo(file.toString());
      Files.write(file, new byte[] {(byte) 0xCA, (byte) 0xFE, (byte) 0xBA, (byte) 0xBE, 0, 0});
      assertThat(ClassFiles.nameOrPath(file.toString())).isEqualTo(file.toString());
    } finally {
      Files.delete(file);
    }
    assertThat(ClassFiles.nameOrPath("missing.class")).isEqualTo("missing.class");
    assertThat(ClassFiles.nameOrPath("a/ATest.java")).isEqualTo("a/ATest.java");
  }
}
