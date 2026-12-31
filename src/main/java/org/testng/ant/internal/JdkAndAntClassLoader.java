package org.testng.ant.internal;

import java.io.IOException;
import java.net.URL;
import java.util.Collections;
import java.util.Enumeration;
import org.apache.tools.ant.Project;
import org.jspecify.annotations.Nullable;

/**
 * The parent of the class loader of the tests, when they run in the JVM of Ant. It has only the
 * classes of the JDK and of Ant, so a class that is missing in the class path of the tests does not
 * come from the class path of the task, or from the libraries of Ant.
 *
 * <p>{@code AntClassLoader.setIsolated} is not enough: it also hides some packages of the JDK, such
 * as {@code com.sun.net.httpserver}.
 */
public final class JdkAndAntClassLoader extends ClassLoader {

  // Some modules of the JDK, such as jdk.compiler, are in the class loader of the applications.
  private static final String MODULE_PROTOCOL = "jrt";

  public JdkAndAntClassLoader() {
    super(getPlatformClassLoader());
  }

  /** The last one before the boot class loader, in Java 8 too. */
  private static ClassLoader getPlatformClassLoader() {
    ClassLoader loader = ClassLoader.getSystemClassLoader();
    while (loader.getParent() != null) {
      loader = loader.getParent();
    }
    return loader;
  }

  @Override
  protected Class<?> findClass(String name) throws ClassNotFoundException {
    String resource = name.replace('.', '/') + ".class";
    if (isAnt(resource)) {
      return Class.forName(name, false, Project.class.getClassLoader());
    }
    if (findInModules(resource) != null) {
      return Class.forName(name, false, ClassLoader.getSystemClassLoader());
    }
    throw new ClassNotFoundException(name);
  }

  @Override
  protected @Nullable URL findResource(String name) {
    return isAnt(name) ? Project.class.getClassLoader().getResource(name) : findInModules(name);
  }

  @Override
  protected Enumeration<URL> findResources(String name) throws IOException {
    if (isAnt(name)) {
      return Project.class.getClassLoader().getResources(name);
    }
    URL resource = findInModules(name);
    return resource == null
        ? Collections.emptyEnumeration()
        : Collections.enumeration(Collections.singleton(resource));
  }

  private static boolean isAnt(String resource) {
    return resource.startsWith("org/apache/tools/");
  }

  private static @Nullable URL findInModules(String resource) {
    URL url = ClassLoader.getSystemResource(resource);
    return url != null && url.getProtocol().equals(MODULE_PROTOCOL) ? url : null;
  }
}
