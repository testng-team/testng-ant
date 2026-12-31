package org.testng.ant.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.util.Collections;
import org.apache.tools.ant.Project;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class JdkAndAntClassLoaderTest {

  private final ClassLoader loader = new JdkAndAntClassLoader();

  @DataProvider
  public Object[][] jdkClasses() {
    return new Object[][] {
      {"java.util.List"}, {"java.sql.Driver"}, {"com.sun.net.httpserver.HttpServer"},
    };
  }

  @Test(dataProvider = "jdkClasses")
  public void hasTheClassesOfTheJdk(String name) throws ClassNotFoundException {
    assertThat(loader.loadClass(name)).isSameAs(Class.forName(name));
  }

  @Test
  public void hasTheModulesOfTheApplicationClassLoader() throws ClassNotFoundException {
    if (System.getProperty("java.specification.version").startsWith("1.")) {
      throw new SkipException("Java 8 has no modules, and this class is in tools.jar");
    }
    assertThat(loader.loadClass("com.sun.source.tree.Tree")).isNotNull();
  }

  @Test
  public void sharesTheClassesOfAnt() throws ClassNotFoundException, IOException {
    assertThat(loader.loadClass(Project.class.getName())).isSameAs(Project.class);
    String resource = "org/apache/tools/ant/version.txt";
    assertThat(loader.getResource(resource)).isNotNull();
    assertThat(Collections.list(loader.getResources(resource))).isNotEmpty();
  }

  @Test
  public void hasNothingElse() throws IOException {
    for (Class<?> type : new Class<?>[] {Test.class, TestNGLauncher.class, getClass()}) {
      assertThatThrownBy(() -> loader.loadClass(type.getName()))
          .isInstanceOf(ClassNotFoundException.class);
      String resource = type.getName().replace('.', '/') + ".class";
      assertThat(loader.getResource(resource)).isNull();
      assertThat(Collections.list(loader.getResources(resource))).isEmpty();
    }
  }
}
