package org.testng.internal.ant;

import java.io.File;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * Finds the names of the test classes from the paths of their class files or source files.
 *
 * <p>A path does not say where the package starts. So the name is, in this order:
 *
 * <ol>
 *   <li>the path in the deepest directory of the class path that has the file;
 *   <li>the path in the base directory of the resource, such as the {@code dir} of a file set;
 *   <li>the only end of the path that is the name of a class.
 * </ol>
 *
 * <p>Each name must be the one of a class of the class path. The result for a file never depends on
 * the other files. This class does not read the files: a source file, or a copy of a class file,
 * stands for the class of the class path that has its name.
 */
public final class ClassNames {

  private static final Comparator<String> DEEPEST_FIRST =
      Comparator.comparingInt(String::length).reversed();

  private final ClassLoader classLoader;
  private final List<String> roots;

  /**
   * @param classPath the class path of the tests.
   * @param classLoader a class loader with this class path. Only its resources are used.
   */
  public ClassNames(String[] classPath, ClassLoader classLoader) {
    this.classLoader = classLoader;
    this.roots =
        Arrays.stream(classPath)
            .map(File::new)
            .filter(File::isDirectory)
            .map(ClassNames::withSeparator)
            .sorted(DEEPEST_FIRST)
            .collect(Collectors.toList());
  }

  /**
   * Returns what TestNG needs to load the class of a file.
   *
   * @param file a class file or a source file.
   * @param baseDirectory the base directory of the resource, or null.
   * @return the name of the class, or the path if the class path does not have this class. TestNG
   *     then reports it.
   * @throws IllegalArgumentException if the file can be the one of several classes.
   */
  public String nameOrPath(File file, @Nullable File baseDirectory) {
    String path = file.getAbsolutePath();
    int extension = path.lastIndexOf('.');
    if (extension < 0 || !path.substring(extension).matches("\\.(class|java)")) {
      return path;
    }
    String withoutExtension = path.substring(0, extension);
    for (String root : roots) {
      String name = findClassIn(root, withoutExtension);
      if (name != null) {
        return name;
      }
    }
    if (baseDirectory != null) {
      String name = findClassIn(withSeparator(baseDirectory), withoutExtension);
      if (name != null) {
        return name;
      }
    }
    Set<String> names = findClassesAtTheEndOf(withoutExtension);
    if (names.size() > 1) {
      throw new IllegalArgumentException(
          path
              + " can be the file of several classes: "
              + String.join(", ", names)
              + ". Use a file set whose directory is the root of the packages.");
    }
    return names.isEmpty() ? path : names.iterator().next();
  }

  private Set<String> findClassesAtTheEndOf(String path) {
    Set<String> names = new LinkedHashSet<>();
    int separator = path.indexOf(File.separatorChar);
    while (separator >= 0) {
      String name = findClass(path.substring(separator + 1));
      if (name != null) {
        names.add(name);
      }
      separator = path.indexOf(File.separatorChar, separator + 1);
    }
    return names;
  }

  private @Nullable String findClassIn(String directory, String path) {
    return path.startsWith(directory) ? findClass(path.substring(directory.length())) : null;
  }

  private static String withSeparator(File directory) {
    String path = directory.getAbsolutePath();
    return path.endsWith(File.separator) ? path : path + File.separator;
  }

  private @Nullable String findClass(String relativePath) {
    String resource = relativePath.replace(File.separatorChar, '/');
    return classLoader.getResource(resource + ".class") != null ? resource.replace('/', '.') : null;
  }
}
