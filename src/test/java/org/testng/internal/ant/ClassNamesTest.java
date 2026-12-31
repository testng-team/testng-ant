package org.testng.internal.ant;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class ClassNamesTest {

  private Path directory;

  @BeforeMethod
  public void createFiles() throws IOException {
    directory = Files.createTempDirectory(Files.createDirectories(Paths.get("target")), "names ");
    for (String file :
        new String[] {
          "one, two/org/example/Sample.class",
          "one, two/org/example/Sample$Nested.class",
          "one, two/NoPackage.class",
          "other/org/example/other/Sample.class",
          "other/example/Sample.class"
        }) {
      Path path = directory.resolve(file);
      Files.createDirectories(path.getParent());
      Files.createFile(path);
    }
  }

  @AfterMethod(alwaysRun = true)
  public void deleteFiles() throws IOException {
    try (Stream<Path> files = Files.walk(directory)) {
      List<Path> deepestFirst =
          files.sorted(Comparator.reverseOrder()).collect(Collectors.toList());
      for (Path file : deepestFirst) {
        Files.delete(file);
      }
    }
  }

  @DataProvider
  public Object[][] files() {
    return new Object[][] {
      {"one, two/org/example/Sample.class", "org.example.Sample"},
      {"one, two/org/example/Sample$Nested.class", "org.example.Sample$Nested"},
      {"one, two/NoPackage.class", "NoPackage"},
      // A class has the name of its directory in the class path, not a longer one.
      {"other/example/Sample.class", "example.Sample"},
      {"other/org/example/other/Sample.class", "org.example.other.Sample"},
      // The files of these directories need not exist. The class path has the compiled classes.
      {"src, main/org/example/Sample.java", "org.example.Sample"},
      {"src, main/org/example/other/Sample.java", "org.example.other.Sample"},
      {"src, main/NoPackage.java", "NoPackage"},
      {"copy/org/example/Sample.class", "org.example.Sample"},
    };
  }

  @Test(dataProvider = "files")
  public void findsTheName(String file, String name) throws IOException {
    try (URLClassLoader loader = classLoader()) {
      assertThat(classNames(loader).nameOrPath(directory.resolve(file).toFile())).isEqualTo(name);
    }
  }

  @Test
  public void keepsTheFilesApart() throws IOException {
    try (URLClassLoader loader = classLoader()) {
      ClassNames names = classNames(loader);
      for (Object[] file : files()) {
        File path = directory.resolve((String) file[0]).toFile();
        assertThat(names.nameOrPath(path)).isEqualTo(file[1]);
      }
    }
  }

  @DataProvider
  public Object[][] unknownFiles() {
    return new Object[][] {{"src/org/example/Missing.java"}, {"suite.xml"}, {"Sample"}};
  }

  @Test(dataProvider = "unknownFiles")
  public void keepsThePathOfAnUnknownClass(String file) throws IOException {
    File path = directory.resolve(file).toFile();
    try (URLClassLoader loader = classLoader()) {
      assertThat(classNames(loader).nameOrPath(path)).isEqualTo(path.getAbsolutePath());
    }
  }

  private ClassNames classNames(ClassLoader loader) {
    return new ClassNames(
        new String[] {
          directory.resolve("one, two").toString(), directory.resolve("other").toString()
        },
        loader);
  }

  private URLClassLoader classLoader() throws IOException {
    URL[] urls = {
      directory.resolve("one, two").toUri().toURL(), directory.resolve("other").toUri().toURL()
    };
    return new URLClassLoader(urls, null);
  }
}
