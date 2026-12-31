package org.testng.internal.ant;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the name of a class from its class file or its source file. */
public final class ClassFiles {

  private static final int MAGIC = 0xCAFEBABE;
  private static final Pattern COMMENTS = Pattern.compile("(?s)/\\*.*?\\*/|//[^\r\n]*");
  // An annotation can come before, in package-info.java only.
  private static final Pattern PACKAGE = Pattern.compile("^\\s*package\\s+([^;]+);");

  private ClassFiles() {}

  /**
   * Returns what TestNG needs to load the class of a file.
   *
   * <p>The path of a file can contain a comma, which separates the classes in the arguments of
   * TestNG. The name of a class cannot.
   *
   * @param path the path of a file.
   * @return the name of the class, or {@code path} if the file does not tell it.
   */
  public static String nameOrPath(String path) {
    try {
      if (path.endsWith(".class")) {
        return readName(new File(path));
      }
      return path.endsWith(".java") ? readSourceName(new File(path)) : path;
    } catch (IOException e) {
      return path; // TestNG reports the file that it cannot load.
    }
  }

  // As javac does for a public class, this takes the simple name from the name of the file.
  private static String readSourceName(File file) throws IOException {
    String source = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    String name = file.getName().substring(0, file.getName().length() - ".java".length());
    Matcher matcher = PACKAGE.matcher(COMMENTS.matcher(source).replaceAll(" "));
    return matcher.find() ? matcher.group(1).replaceAll("\\s", "") + "." + name : name;
  }

  private static String readName(File file) throws IOException {
    try (DataInputStream in =
        new DataInputStream(new BufferedInputStream(new FileInputStream(file)))) {
      if (in.readInt() != MAGIC) {
        throw new IOException("Not a class file: " + file);
      }
      in.readInt(); // the version
      int count = in.readUnsignedShort();
      Object[] constants = new Object[count];
      for (int i = 1; i < count; i++) {
        int tag = in.readUnsignedByte();
        switch (tag) {
          case 1: // Utf8
            constants[i] = in.readUTF();
            break;
          case 7: // Class: the index of its name
            constants[i] = in.readUnsignedShort();
            break;
          case 8: // String
          case 16: // MethodType
          case 19: // Module
          case 20: // Package
            in.readUnsignedShort();
            break;
          case 15: // MethodHandle
            in.readUnsignedByte();
            in.readUnsignedShort();
            break;
          case 3: // Integer
          case 4: // Float
          case 9: // Fieldref
          case 10: // Methodref
          case 11: // InterfaceMethodref
          case 12: // NameAndType
          case 17: // Dynamic
          case 18: // InvokeDynamic
            in.readInt();
            break;
          case 5: // Long
          case 6: // Double
            in.readLong();
            i++; // These two take two entries.
            break;
          default:
            throw new IOException("Unknown constant " + tag + " in " + file);
        }
      }
      in.readUnsignedShort(); // the access flags
      Object nameIndex = constants[in.readUnsignedShort()];
      if (!(nameIndex instanceof Integer)) {
        throw new IOException("No class name in " + file);
      }
      return ((String) constants[(Integer) nameIndex]).replace('/', '.');
    } catch (RuntimeException e) {
      throw new IOException("Malformed class file: " + file, e);
    }
  }
}
