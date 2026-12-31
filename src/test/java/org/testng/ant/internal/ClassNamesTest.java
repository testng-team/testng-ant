package org.testng.ant.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.testng.ant.TestFiles;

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
          "other/example/Sample.class",
          "one, two/a/b/First.class",
          "one, two/a/b/Second.class",
          "one, two/src/a/b/Second.class"
        }) {
      Path path = directory.resolve(file);
      Files.createDirectories(path.getParent());
      Files.createFile(path);
    }
  }

  @AfterMethod(alwaysRun = true)
  public void deleteFiles() throws IOException {
    TestFiles.delete(directory);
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
      {"src, main/org/example/other/Sample.java", "org.example.other.Sample"},
      {"src, main/NoPackage.java", "NoPackage"},
      {"copy/org/example/other/Sample.class", "org.example.other.Sample"},
      // The directory is in the class path, so the name is the path in this directory.
      {"one, two/src/a/b/Second.class", "src.a.b.Second"},
      {"src/a/b/First.java", "a.b.First"},
    };
  }

  @Test(dataProvider = "files")
  public void findsTheName(String file, String name) throws IOException {
    try (URLClassLoader loader = classLoader()) {
      assertThat(classNames(loader).nameOrPath(directory.resolve(file).toFile(), null))
          .isEqualTo(name);
    }
  }

  @Test
  public void keepsTheFilesApart() throws IOException {
    try (URLClassLoader loader = classLoader()) {
      ClassNames names = classNames(loader);
      for (Object[] file : files()) {
        File path = directory.resolve((String) file[0]).toFile();
        assertThat(names.nameOrPath(path, null)).isEqualTo(file[1]);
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
      assertThat(classNames(loader).nameOrPath(path, null)).isEqualTo(path.getAbsolutePath());
    }
  }

  @DataProvider
  public Object[][] baseDirectories() {
    return new Object[][] {
      {"src/a/b/Second.java", "src", "a.b.Second"},
      {"src/a/b/Second.java", "", "src.a.b.Second"},
      {"src, main/org/example/Sample.java", "src, main", "org.example.Sample"},
      {"src, main/org/example/Sample.java", "src, main/org", "example.Sample"},
      // These base directories give no class, so the path has to tell.
      {"copy/org/example/other/Sample.java", "copy/org/example", "org.example.other.Sample"},
      {"src/a/b/First.java", "other", "a.b.First"},
    };
  }

  @Test(dataProvider = "baseDirectories")
  public void prefersTheBaseDirectoryOfTheResource(String file, String base, String name)
      throws IOException {
    try (URLClassLoader loader = classLoader()) {
      File path = directory.resolve(file).toFile();
      File baseDirectory = directory.resolve(base).toFile();
      assertThat(classNames(loader).nameOrPath(path, baseDirectory)).isEqualTo(name);
    }
  }

  @Test
  public void givesTheSameAnswerInEachOrder() throws IOException {
    File first = directory.resolve("src/a/b/First.java").toFile();
    File second = directory.resolve("src/a/b/Second.java").toFile();
    try (URLClassLoader loader = classLoader()) {
      ClassNames firstBefore = classNames(loader);
      assertThat(firstBefore.nameOrPath(first, null)).isEqualTo("a.b.First");
      assertAmbiguous(firstBefore, second);

      ClassNames secondBefore = classNames(loader);
      assertAmbiguous(secondBefore, second);
      assertThat(secondBefore.nameOrPath(first, null)).isEqualTo("a.b.First");
    }
  }

  private static void assertAmbiguous(ClassNames names, File second) {
    assertThatThrownBy(() -> names.nameOrPath(second, null))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(second.toString())
        .hasMessageContaining("src.a.b.Second, a.b.Second");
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
