package org.testng.internal.ant;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

/** Reads the name of a class from its file. */
public final class ClassFiles {

  private static final int MAGIC = 0xCAFEBABE;

  private ClassFiles() {}

  /**
   * Returns what TestNG needs to load the class of a file.
   *
   * <p>The path of a file can contain a comma, which separates the classes in the arguments of
   * TestNG. The name of a class cannot.
   *
   * @param path the path of a file.
   * @return the name of the class, or {@code path} if this is not a class file.
   */
  public static String nameOrPath(String path) {
    if (!path.endsWith(".class")) {
      return path;
    }
    try {
      return readName(new File(path));
    } catch (IOException e) {
      return path; // TestNG reports the file that it cannot load.
    }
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
