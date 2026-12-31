package org.testng.internal.ant;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Finds the names of the test classes from the paths of their class files or source files.
 *
 * <p>A path does not say where the package starts. So this looks for a directory of the class path
 * that has the file, or else for a class of the class path that has the end of the path as its
 * name. The directories must follow the packages. It does not read the files.
 */
public final class ClassNames {

  private static final Comparator<String> DEEPEST_FIRST =
      Comparator.comparingInt(String::length).reversed();

  private final ClassLoader classLoader;
  private final List<String> roots = new ArrayList<>();

  /**
   * @param classPath the class path of the tests.
   * @param classLoader a class loader with this class path. Only its resources are used.
   */
  public ClassNames(String[] classPath, ClassLoader classLoader) {
    this.classLoader = classLoader;
    for (String entry : classPath) {
      if (new File(entry).isDirectory()) {
        addRoot(new File(entry).getAbsolutePath());
      }
    }
  }

  /**
   * Returns what TestNG needs to load the class of a file.
   *
   * @param file a class file or a source file.
   * @return the name of the class, or the path if the class path does not have this class. TestNG
   *     then reports it.
   */
  public String nameOrPath(File file) {
    String path = file.getAbsolutePath();
    int extension = path.lastIndexOf('.');
    if (extension < 0 || !path.substring(extension).matches("\\.(class|java)")) {
      return path;
    }
    String withoutExtension = path.substring(0, extension);
    for (String root : roots) {
      if (withoutExtension.startsWith(root)) {
        String name = findClass(withoutExtension.substring(root.length()));
        if (name != null) {
          return name;
        }
      }
    }
    // The longest name first: org.example.Sample and not a class Sample without a package.
    int separator = withoutExtension.indexOf(File.separatorChar);
    while (separator >= 0) {
      String name = findClass(withoutExtension.substring(separator + 1));
      if (name != null) {
        // The other files of this directory do not need the search.
        addRoot(withoutExtension.substring(0, separator));
        return name;
      }
      separator = withoutExtension.indexOf(File.separatorChar, separator + 1);
    }
    return path;
  }

  private void addRoot(String directory) {
    roots.add(directory.endsWith(File.separator) ? directory : directory + File.separator);
    roots.sort(DEEPEST_FIRST);
  }

  private @Nullable String findClass(String relativePath) {
    String resource = relativePath.replace(File.separatorChar, '/');
    return classLoader.getResource(resource + ".class") != null ? resource.replace('/', '.') : null;
  }
}
