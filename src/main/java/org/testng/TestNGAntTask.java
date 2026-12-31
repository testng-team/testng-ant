package org.testng;

import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.StringTokenizer;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.apache.tools.ant.AntClassLoader;
import org.apache.tools.ant.BuildException;
import org.apache.tools.ant.Project;
import org.apache.tools.ant.Target;
import org.apache.tools.ant.Task;
import org.apache.tools.ant.launch.Locator;
import org.apache.tools.ant.taskdefs.Execute;
import org.apache.tools.ant.taskdefs.ExecuteWatchdog;
import org.apache.tools.ant.taskdefs.LogOutputStream;
import org.apache.tools.ant.taskdefs.PumpStreamHandler;
import org.apache.tools.ant.types.Commandline;
import org.apache.tools.ant.types.CommandlineJava;
import org.apache.tools.ant.types.Environment;
import org.apache.tools.ant.types.FileSet;
import org.apache.tools.ant.types.Path;
import org.apache.tools.ant.types.PropertySet;
import org.apache.tools.ant.types.Reference;
import org.apache.tools.ant.types.Resource;
import org.apache.tools.ant.types.ResourceCollection;
import org.apache.tools.ant.types.resources.FileProvider;
import org.apache.tools.ant.types.resources.FileResource;
import org.apache.tools.ant.types.selectors.FilenameSelector;
import org.jspecify.annotations.Nullable;
import org.testng.ant.internal.AntReporterConfig;
import org.testng.ant.internal.ClassNames;
import org.testng.ant.internal.CommandLine;
import org.testng.ant.internal.JdkAndAntClassLoader;
import org.testng.ant.internal.NameList;
import org.testng.ant.internal.RunConfiguration;
import org.testng.ant.internal.RunConfigurationCodec;
import org.testng.ant.internal.TestNGLauncher;

/**
 * TestNG settings:
 *
 * <ul>
 *   <li>classfileset (inner)
 *   <li>classfilesetref (attribute)
 *   <li>xmlfileset (inner)
 *   <li>xmlfilesetref (attribute)
 *   <li>enableAssert (attribute)
 *   <li>excludedGroups (attribute)
 *   <li>groups (attribute)
 *   <li>junit (attribute)
 *   <li>listener (attribute)
 *   <li>outputdir (attribute)
 *   <li>parallel (attribute)
 *   <li>reporter (attribute)
 *   <li>sourcedir (attribute)
 *   <li>sourcedirref (attribute)
 *   <li>suitename (attribute)
 *   <li>suiterunnerclass (attribute)
 *   <li>target (attribute)
 *   <li>testjar (attribute)
 *   <li>testname (attribute)
 *   <li>threadcount (attribute)
 *   <li>dataproviderthreadcount (attribute)
 *   <li>verbose (attribute)
 *   <li>testrunfactory (attribute)
 *   <li>configFailurepolicy (attribute)
 *   <li>randomizeSuites (attribute)
 *   <li>methodselectors (attribute)
 * </ul>
 *
 * Ant settings:
 *
 * <ul>
 *   <li>classpath (inner)
 *   <li>classpathref (attribute)
 *   <li>jvm (attribute)
 *   <li>workingDir (attribute)
 *   <li>env (inner)
 *   <li>sysproperty (inner)
 *   <li>propertyset (inner)
 *   <li>jvmarg (inner)
 *   <li>timeout (attribute)
 *   <li>haltonfailure (attribute)
 *   <li>onHaltTarget (attribute)
 *   <li>failureProperty (attribute)
 *   <li>haltonFSP (attribute)
 *   <li>FSPproperty (attribute)
 *   <li>haltonskipped (attribute)
 *   <li>skippedProperty (attribute)
 *   <li>testRunnerFactory (attribute)
 * </ul>
 *
 * Debug information:
 *
 * <ul>
 *   <li>dumpCommand (boolean)
 *   <li>dumpEnv (boolean)
 *   <li>dumpSys (boolean)
 * </ul>
 *
 * @author <a href="mailto:the_mindstorm@evolva.ro">Alexandru Popescu</a>
 * @author Cedric Beust
 * @author Lukas Jungmann
 */
public class TestNGAntTask extends Task {

  // The status of TestNG is a sum of these bits. They are copies: the class of TestNG that has them
  // is
  // internal, and the task must run without TestNG or with any version of it.
  private static final int FAILED = 1;
  private static final int SKIPPED = 2;
  private static final int FAILED_WITHIN_SUCCESS_PERCENTAGE = 4;
  private static final int HAS_NO_TEST = 8;
  private static final int MAX_TESTNG_STATUS = 15;

  /** The start of each line of the {@code VerboseReporter} of TestNG. */
  private static final String VERBOSE_PREFIX = "[VerboseTestNG] ";

  protected @Nullable CommandlineJava m_javaCommand;

  protected List<ResourceCollection> m_xmlFilesets = new ArrayList<>();
  protected List<ResourceCollection> m_classFilesets = new ArrayList<>();
  protected @Nullable File m_outputDir;
  protected @Nullable File m_testjar;
  protected @Nullable File m_workingDir;
  private @Nullable Integer m_timeout;
  private final List<String> m_listeners = new ArrayList<>();
  private final List<String> m_methodselectors = new ArrayList<>();
  private @Nullable String m_objectFactory;
  protected @Nullable String m_testRunnerFactory;
  private boolean m_delegateCommandSystemProperties = false;

  protected Environment m_environment = new Environment();

  /** The name of the main class of the forked JVM. */
  protected String m_mainClass = TestNGLauncher.class.getName();

  /**
   * True if the temporary file created by the Ant Task for command line parameters to TestNG should
   * be preserved after execution.
   */
  protected boolean m_dump;

  private boolean m_dumpEnv;
  private boolean m_dumpSys;

  protected boolean m_assertEnabled = true;
  protected boolean m_haltOnFailure;
  protected @Nullable String m_onHaltTarget;
  protected @Nullable String m_failurePropertyName;
  protected boolean m_haltOnSkipped;
  protected @Nullable String m_skippedPropertyName;
  protected boolean m_haltOnFSP;
  protected @Nullable String m_fspPropertyName;
  protected @Nullable String m_includedGroups;
  protected @Nullable String m_excludedGroups;
  protected @Nullable String m_parallelMode;
  protected @Nullable String m_threadCount;
  protected @Nullable String m_dataproviderthreadCount;
  protected @Nullable String m_configFailurePolicy;
  protected @Nullable Boolean m_randomizeSuites;
  public @Nullable String m_useDefaultListeners;
  private String m_suiteName = "Ant-suite";
  private String m_testName = "Ant-test";
  private @Nullable Boolean m_skipFailedInvocationCounts;
  private @Nullable String m_methods;
  private boolean forkJvm = true;
  private boolean m_ignoreMissedTestNames;

  public enum Mode {
    // lower-case to better look in build scripts
    testng,
    junit,
    mixed
  }

  /** The list of report listeners added via &lt;reporter&gt; sub-element of the Ant task */
  private final List<AntReporterConfig> reporterConfigs = new ArrayList<>();

  private String m_testNames = "";

  public void setParallel(String parallel) {
    m_parallelMode = parallel;
  }

  public void setThreadCount(String threadCount) {
    m_threadCount = threadCount;
  }

  public void setDataProviderThreadCount(String dataproviderthreadCount) {
    m_dataproviderthreadCount = dataproviderthreadCount;
  }

  public void setUseDefaultListeners(String f) {
    m_useDefaultListeners = f;
  }

  // Ant task settings
  public void setHaltonfailure(boolean value) {
    m_haltOnFailure = value;
  }

  public void setOnHaltTarget(String targetName) {
    m_onHaltTarget = targetName;
  }

  public void setFailureProperty(String propertyName) {
    m_failurePropertyName = propertyName;
  }

  public void setHaltonskipped(boolean value) {
    m_haltOnSkipped = value;
  }

  public void setSkippedProperty(String propertyName) {
    m_skippedPropertyName = propertyName;
  }

  public void setHaltonFSP(boolean value) {
    m_haltOnFSP = value;
  }

  public void setFSPProperty(String propertyName) {
    m_fspPropertyName = propertyName;
  }

  public void setDelegateCommandSystemProperties(boolean value) {
    m_delegateCommandSystemProperties = value;
  }

  /**
   * Sets the flag to log the command line.
   *
   * @param verbose the flag. When verbose is set to true the command line parameters are stored in
   *     a temporary file stored in the user's default temporary file directory. The file created is
   *     prefixed with "testng".
   */
  public void setDumpCommand(boolean verbose) {
    m_dump = verbose;
  }

  /**
   * Sets the flag to write on <code>System.out</code> the Ant Environment properties.
   *
   * @param verbose <code>true</code> for printing
   */
  public void setDumpEnv(boolean verbose) {
    m_dumpEnv = verbose;
  }

  /**
   * Sets te flag to write on <code>System.out</code> the system properties.
   *
   * @param verbose <code>true</code> for dumping the info
   */
  public void setDumpSys(boolean verbose) {
    m_dumpSys = verbose;
  }

  public void setEnableAssert(boolean flag) {
    m_assertEnabled = flag;
  }

  /**
   * The directory to invoke the VM in.
   *
   * @param workingDir the directory to invoke the JVM from.
   */
  public void setWorkingDir(File workingDir) {
    m_workingDir = workingDir;
  }

  /**
   * Sets a particular JVM to be used. Default is 'java' and is solved by <code>Runtime.exec()
   * </code>.
   *
   * @param jvm the new jvm
   */
  public void setJvm(String jvm) {
    getJavaCommand().setVm(jvm);
  }

  /**
   * Set the timeout value (in milliseconds).
   *
   * <p>If the tests are running for more than this value, the tests will be canceled.
   *
   * @param value the maximum time (in milliseconds) allowed before declaring the test as
   *     'timed-out'
   */
  public void setTimeout(Integer value) {
    m_timeout = value;
  }

  public Commandline.Argument createJvmarg() {
    return getJavaCommand().createVmArgument();
  }

  public void addSysproperty(Environment.Variable sysp) {
    getJavaCommand().addSysproperty(sysp);
  }

  /**
   * Adds an environment variable; used when forking.
   *
   * @param var The variable
   */
  public void addEnv(Environment.Variable var) {
    m_environment.addVariable(var);
  }

  /**
   * Adds path to classpath used for tests.
   *
   * @return reference to the classpath in the embedded java command line
   */
  public Path createClasspath() {
    return getJavaCommand().createClasspath(getProject()).createPath();
  }

  /**
   * Adds a path to the bootclasspath.
   *
   * @return reference to the bootclasspath in the embedded java command line
   */
  public Path createBootclasspath() {
    return getJavaCommand().createBootclasspath(getProject()).createPath();
  }

  /**
   * Set the classpath to be used when running the Java class
   *
   * @param s an Ant Path object containing the classpath.
   */
  public void setClasspath(Path s) {
    createClasspath().append(s);
  }

  /**
   * Classpath to use, by reference.
   *
   * @param r a reference to an existing classpath
   */
  public void setClasspathRef(Reference r) {
    createClasspath().setRefid(r);
  }

  public void addXmlfileset(FileSet fs) {
    m_xmlFilesets.add(fs);
  }

  public void setXmlfilesetRef(Reference ref) {
    m_xmlFilesets.add(createResourceCollection(ref));
  }

  public void addClassfileset(FileSet fs) {
    m_classFilesets.add(appendClassSelector(fs));
  }

  /**
   * Adds the test classes of any nested resource collection, such as {@code <fileset>} or {@code
   * <union>}. Unlike {@code <classfileset>}, it does not keep only the class files, so it can hold
   * source files.
   *
   * @param resources the class files or the source files of the tests.
   */
  public void add(ResourceCollection resources) {
    m_classFilesets.add(resources);
  }

  public void setClassfilesetRef(Reference ref) {
    m_classFilesets.add(createResourceCollection(ref));
  }

  public void setTestNames(String testNames) {
    m_testNames = testNames;
  }

  public void setIgnoreMissedTestNames(boolean ignoreMissedTestNames) {
    m_ignoreMissedTestNames = ignoreMissedTestNames;
  }

  /**
   * Sets the suite runner class to invoke
   *
   * @param s the name of the suite runner class
   */
  public void setSuiteRunnerClass(String s) {
    m_mainClass = s;
  }

  /**
   * Sets the suite name
   *
   * @param s the name of the suite
   */
  public void setSuiteName(String s) {
    m_suiteName = s;
  }

  /**
   * Sets the test name
   *
   * @param s the name of the test
   */
  public void setTestName(String s) {
    m_testName = s;
  }

  @Deprecated
  // TestNG settings
  public void setJUnit(boolean value) {
    // No Op
  }

  @Deprecated
  // TestNG settings
  public void setMode(Mode mode) {
    // No Op
  }

  public void setForkJvm(boolean forkJvm) {
    this.forkJvm = forkJvm;
  }

  /**
   * Sets the test output directory
   *
   * @param dir the name of directory
   */
  public void setOutputDir(File dir) {
    m_outputDir = dir;
  }

  /**
   * Sets the test jar
   *
   * @param s the name of test jar
   */
  public void setTestJar(File s) {
    m_testjar = s;
  }

  public void setGroups(String groups) {
    m_includedGroups = groups;
  }

  public void setExcludedGroups(String groups) {
    m_excludedGroups = groups;
  }

  private @Nullable Integer m_verbose;

  private @Nullable Integer m_suiteThreadPoolSize;

  private @Nullable String m_xmlPathInJar;

  public void setVerbose(Integer verbose) {
    m_verbose = verbose;
  }

  public void setReporter(String listener) {
    m_listeners.add(listener);
  }

  public void setObjectFactory(String className) {
    m_objectFactory = className;
  }

  public void setTestRunnerFactory(String testRunnerFactory) {
    m_testRunnerFactory = testRunnerFactory;
  }

  public void setSuiteThreadPoolSize(Integer n) {
    m_suiteThreadPoolSize = n;
  }

  public void setListeners(String listeners) {
    StringTokenizer st = new StringTokenizer(listeners, " ,");
    while (st.hasMoreTokens()) {
      m_listeners.add(st.nextToken());
    }
  }

  public void setMethodSelectors(String methodSelectors) {
    StringTokenizer st = new StringTokenizer(methodSelectors, " ,");
    while (st.hasMoreTokens()) {
      m_methodselectors.add(st.nextToken());
    }
  }

  public void setConfigFailurePolicy(String failurePolicy) {
    m_configFailurePolicy = failurePolicy;
  }

  public void setRandomizeSuites(Boolean randomizeSuites) {
    m_randomizeSuites = randomizeSuites;
  }

  public void setMethods(String methods) {
    m_methods = methods;
  }

  /**
   * Launches TestNG in a new JVM.
   *
   * <p>{@inheritDoc}
   */
  @Override
  public void execute() throws BuildException {
    validateOptions();
    if (!hasTests()) {
      actOnResult(HAS_NO_TEST, false);
      return;
    }

    CommandlineJava cmd = getJavaCommand();
    cmd.setClassname(m_mainClass);
    if (m_assertEnabled) {
      cmd.createVmArgument().setValue("-ea");
    }
    if (m_delegateCommandSystemProperties) {
      delegateCommandSystemProperties();
    }
    addTaskToClasspath();
    if (!forkJvm) {
      // The launcher has a method for each of these types.
      actOnResult(
          hasOwnArguments()
              ? runInThisJvm(List.class, createArguments())
              : runInThisJvm(Properties.class, RunConfigurationCodec.encode(createConfiguration())),
          false);
      return;
    }

    // Another main class only knows the file of the arguments, in the default charset.
    boolean ownLauncher = TestNGLauncher.class.getName().equals(m_mainClass);
    printDebugInfo();
    @Nullable File arguments = null;
    @Nullable File status = null;
    try {
      arguments = createTempFile("");
      status = ownLauncher ? createTempFile(".status") : null;
      if (ownLauncher && !hasOwnArguments()) {
        writeConfiguration(arguments);
        cmd.createArgument().setValue(arguments.getAbsolutePath());
      } else {
        writeArguments(arguments, ownLauncher ? StandardCharsets.UTF_8 : Charset.defaultCharset());
        cmd.createArgument().setValue("@" + arguments.getAbsolutePath());
      }
      if (status != null) {
        Environment.Variable property = new Environment.Variable();
        property.setKey(TestNGLauncher.STATUS_FILE);
        property.setValue(status.getAbsolutePath());
        cmd.addSysproperty(property);
      }

      ExecuteWatchdog watchdog = createWatchdog();
      int exitValue = executeAsForked(cmd, watchdog);
      boolean wasKilled = watchdog != null && watchdog.killedProcess();
      actOnResult(status != null ? readStatus(status, exitValue, wasKilled) : exitValue, wasKilled);
    } finally {
      // If the user asked to see the command, preserve the file.
      if (!m_dump) {
        delete(arguments);
      }
      delete(status);
    }
  }

  /** The file can contain secrets, such as a property of a reporter: only its owner can read it. */
  private File createTempFile(String suffix) {
    try {
      return Files.createTempFile("testng", suffix).toFile();
    } catch (IOException e) {
      throw new BuildException("Cannot create a temporary file", e, getLocation());
    }
  }

  private void writeConfiguration(File file) {
    Properties properties = RunConfigurationCodec.encode(createConfiguration());
    dump(file, new TreeMap<>(properties).entrySet());
    try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
      properties.store(writer, null);
    } catch (IOException e) {
      throw new BuildException("Cannot write the configuration of TestNG", e, getLocation());
    }
  }

  private void writeArguments(File file, Charset charset) {
    List<String> arguments = createArguments();
    dump(file, arguments);
    try {
      Files.write(file.toPath(), arguments, charset);
    } catch (IOException e) {
      throw new BuildException("Cannot write the arguments of TestNG", e, getLocation());
    }
  }

  private void delete(@Nullable File file) {
    if (file == null) {
      return;
    }
    try {
      Files.deleteIfExists(file.toPath());
    } catch (IOException e) {
      log("Cannot delete " + file + " before the end of Ant: " + e, Project.MSG_VERBOSE);
      file.deleteOnExit();
    }
  }

  /** Adds the task and its launcher. A subclass of the task can come from another jar. */
  private void addTaskToClasspath() {
    for (Class<?> type : new Class<?>[] {getClass(), TestNGLauncher.class}) {
      File source = Locator.getClassSource(type);
      if (source == null) {
        throw new BuildException("Cannot find the jar or the directory of " + type, getLocation());
      }
      createClasspath().setLocation(source);
    }
  }

  /**
   * Creates a class loader with the classes of a class path, then those of Ant and of the JDK. It
   * does not see the rest of the class path of the task.
   */
  private AntClassLoader createTestClassLoader(Path classPath) {
    AntClassLoader loader = getProject().createClassLoader(new JdkAndAntClassLoader(), classPath);
    loader.setParentFirst(false);
    return loader;
  }

  /**
   * Runs TestNG in the JVM of Ant, in a class loader of its own. So two runs share no state of
   * TestNG, and TestNG cannot come from the class path of the task.
   */
  private <T> int runInThisJvm(Class<T> type, T configuration) {
    AntClassLoader loader = createTestClassLoader(getJavaCommand().getClasspath());
    // As in a new JVM, the options -ea and -da of the JVM of Ant have no effect on the tests.
    loader.clearAssertionStatus();
    loader.setDefaultAssertionStatus(m_assertEnabled);
    loader.setThreadContextLoader();
    try {
      return (Integer)
          Class.forName(TestNGLauncher.class.getName(), true, loader)
              .getMethod("run", type)
              .invoke(null, configuration);
    } catch (InvocationTargetException e) {
      // The launcher handles all but the errors of the JVM.
      if (e.getCause() instanceof Error) {
        throw (Error) e.getCause();
      }
      throw new BuildException(e.getCause());
    } catch (ReflectiveOperationException | LinkageError e) {
      log(
          "Cannot start TestNG. Is it on the class path of the tests? The one of the task does not count.",
          e,
          Project.MSG_ERR);
      return TestNGLauncher.ABORTED;
    } finally {
      loader.resetThreadContextLoader();
      loader.cleanup();
    }
  }

  /**
   * Returns the status that the launcher wrote. Without it, the JVM stopped before the end: for
   * example TestNG is missing, or a test called {@code System.exit}. Then the status of the JVM can
   * be 0, or 1 as for a failed test. The JVM can also stop with another status after the launcher
   * wrote its own, for example in a shutdown hook.
   */
  private int readStatus(File file, int exitValue, boolean wasKilled) {
    try {
      String status = new String(Files.readAllBytes(file.toPath()), StandardCharsets.US_ASCII);
      if (!status.isEmpty()) {
        int result = Integer.parseInt(status);
        if (wasKilled || result == exitValue) {
          return result;
        }
        log("TestNG ended with the status " + status, Project.MSG_ERR);
      }
    } catch (IOException | NumberFormatException e) {
      log(e, Project.MSG_ERR);
    }
    if (!wasKilled) {
      log("The JVM of the tests stopped with the status " + exitValue, Project.MSG_ERR);
    }
    return TestNGLauncher.ABORTED;
  }

  /**
   * Creates the arguments for the command line of TestNG.
   *
   * <p>The task only calls this method for another {@code suiteRunnerClass}, or if a subclass
   * overrides it, for example to add an option. With TestNG 8, which has no command line, the
   * launcher accepts only the options of this task.
   *
   * @return the arguments, one option or one value in each.
   */
  protected List<String> createArguments() {
    return CommandLine.write(createConfiguration());
  }

  /** Tells if a subclass overrides {@link #createArguments()}. */
  private boolean hasOwnArguments() {
    for (Class<?> type = getClass(); type != TestNGAntTask.class; type = type.getSuperclass()) {
      try {
        Method ignored = type.getDeclaredMethod("createArguments");
        return true;
      } catch (NoSuchMethodException e) {
        // Look at the superclass.
      }
    }
    return false;
  }

  private RunConfiguration createConfiguration() {
    RunConfiguration configuration = new RunConfiguration();
    configuration.setSkipFailedInvocationCounts(m_skipFailedInvocationCounts);
    configuration.setVerbose(m_verbose);
    if (m_useDefaultListeners != null) {
      configuration.setUseDefaultListeners(
          "yes".equalsIgnoreCase(m_useDefaultListeners)
              || "true".equalsIgnoreCase(m_useDefaultListeners));
    }
    configuration.setOutputDirectory(createOutputDir());
    if (m_testjar != null && m_testjar.isFile()) {
      configuration.setTestJar(m_testjar.getAbsolutePath());
    }
    configuration.setXmlPathInJar(m_xmlPathInJar);
    configuration.setGroups(blankToNull(m_includedGroups));
    configuration.setExcludedGroups(blankToNull(m_excludedGroups));
    configuration.setClasses(getClassNames());
    configuration.setListeners(
        m_listeners.stream()
            .flatMap(listener -> NameList.split(listener, "[,;]").stream())
            .collect(Collectors.toList()));
    configuration.setMethodSelectors(m_methodselectors);
    configuration.setObjectFactory(m_objectFactory);
    configuration.setTestRunnerFactory(m_testRunnerFactory);
    configuration.setParallel(m_parallelMode);
    configuration.setConfigFailurePolicy(m_configFailurePolicy);
    configuration.setRandomizeSuites(m_randomizeSuites);
    configuration.setThreadCount(m_threadCount);
    configuration.setDataProviderThreadCount(m_dataproviderthreadCount);
    configuration.setSuiteThreadPoolSize(m_suiteThreadPoolSize);
    configuration.setSuiteName(blankToNull(m_suiteName));
    configuration.setTestName(blankToNull(m_testName));
    if (m_testNames != null) {
      configuration.setTestNames(NameList.split(m_testNames, ","));
    }
    configuration.setIgnoreMissedTestNames(m_ignoreMissedTestNames);
    if (m_methods != null) {
      configuration.setMethods(NameList.split(m_methods, ","));
    }
    configuration.setReporters(
        reporterConfigs.stream().map(AntReporterConfig::serialize).collect(Collectors.toList()));
    configuration.setSuiteFiles(getSuiteFileNames());
    return configuration;
  }

  private @Nullable String createOutputDir() {
    if (m_outputDir == null) {
      return null;
    }
    if (!m_outputDir.exists()) {
      m_outputDir.mkdirs();
    }
    if (!m_outputDir.isDirectory()) {
      throw new BuildException("Output directory is not a directory: " + m_outputDir);
    }
    return m_outputDir.getAbsolutePath();
  }

  private List<String> getClassNames() {
    List<FileProvider> files = getFileProviders(m_classFilesets);
    if (files.isEmpty()) {
      return Collections.emptyList();
    }
    Path classPath = new Path(getProject());
    if (getJavaCommand().getClasspath() != null) {
      classPath.append(getJavaCommand().getClasspath());
    }
    AntClassLoader loader = createTestClassLoader(classPath);
    try {
      ClassNames names = new ClassNames(classPath.list(), loader);
      return files.stream()
          .map(file -> names.nameOrPath(file.getFile(), getBaseDirectory(file)))
          .collect(Collectors.toList());
    } catch (IllegalArgumentException e) {
      throw new BuildException(e.getMessage(), e, getLocation());
    } finally {
      loader.cleanup();
    }
  }

  private static @Nullable File getBaseDirectory(FileProvider file) {
    return file instanceof FileResource ? ((FileResource) file).getBaseDir() : null;
  }

  private static @Nullable String blankToNull(@Nullable String value) {
    return value == null || value.trim().isEmpty() ? null : value;
  }

  /** Returns the names of the XML files. A subclass can override this method. */
  protected List<String> getSuiteFileNames() {
    return getFiles(m_xmlFilesets).stream().map(File::getAbsolutePath).collect(Collectors.toList());
  }

  private void delegateCommandSystemProperties() {
    // Iterate over command-line args and pass them through as sysproperty
    // exclude any built-in properties that start with "ant."
    for (Map.Entry<String, Object> propEntry : getProject().getUserProperties().entrySet()) {
      String propName = propEntry.getKey();
      String propVal = (String) propEntry.getValue();
      if (propName.startsWith("ant.")) {
        log("Excluding ant property: " + propName + ": " + propVal, Project.MSG_DEBUG);
      } else {
        log("Including user property: " + propName + ": " + propVal, Project.MSG_DEBUG);
        Environment.Variable var = new Environment.Variable();
        var.setKey(propName);
        var.setValue(propVal);
        addSysproperty(var);
      }
    }
  }

  private void printDebugInfo() {
    if (m_dumpSys) {
      debug("* SYSTEM PROPERTIES *");
      Properties props = System.getProperties();
      Enumeration<?> en = props.propertyNames();
      while (en.hasMoreElements()) {
        String key = (String) en.nextElement();
        debug(key + ": " + props.getProperty(key));
      }
      debug("");
    }
    if (m_dumpEnv) {
      String[] vars = m_environment.getVariables();
      if (null != vars && vars.length > 0) {
        debug("* ENVIRONMENT *");
        for (String v : vars) {
          debug(v);
        }
        debug("");
      }
    }
  }

  private void dump(File file, Collection<?> lines) {
    if (m_dump) {
      log("TESTNG PASSED @" + file + " WHICH CONTAINS:", Project.MSG_INFO);
      lines.forEach(line -> log("  " + line, Project.MSG_INFO));
    }
  }

  private void debug(String message) {
    log("[TestNGAntTask] " + message, Project.MSG_DEBUG);
  }

  protected void actOnResult(int exitValue, boolean wasKilled) {
    if (wasKilled) {
      actOnAbort(exitValue, "The tests timed out and were killed.");
      return;
    }
    if (exitValue < 0 || exitValue > MAX_TESTNG_STATUS) {
      actOnAbort(exitValue, "TestNG stopped before the end of the tests. See its output above.");
      return;
    }

    if ((exitValue & HAS_NO_TEST) == HAS_NO_TEST) {
      if (m_haltOnFailure) {
        executeHaltTarget(exitValue);
        throw new BuildException("No tests were run");
      } else {
        if (null != m_failurePropertyName) {
          getProject().setNewProperty(m_failurePropertyName, "true");
        }

        log("TestNG haven't found any tests to be run", Project.MSG_DEBUG);
      }
    }

    if ((exitValue & FAILED) == FAILED) {
      final String msg = "The tests failed.";
      if (m_haltOnFailure) {
        executeHaltTarget(exitValue);
        throw new BuildException(msg);
      } else {
        if (null != m_failurePropertyName) {
          getProject().setNewProperty(m_failurePropertyName, "true");
        }

        log(msg, Project.MSG_INFO);
      }
    }

    if ((exitValue & SKIPPED) == SKIPPED) {
      if (m_haltOnSkipped) {
        executeHaltTarget(exitValue);
        throw new BuildException("There are TestNG SKIPPED tests");
      } else {
        if (null != m_skippedPropertyName) {
          getProject().setNewProperty(m_skippedPropertyName, "true");
        }

        log("There are TestNG SKIPPED tests", Project.MSG_DEBUG);
      }
    }

    if ((exitValue & FAILED_WITHIN_SUCCESS_PERCENTAGE) == FAILED_WITHIN_SUCCESS_PERCENTAGE) {
      if (m_haltOnFSP) {
        executeHaltTarget(exitValue);
        throw new BuildException("There are TestNG FAILED WITHIN SUCCESS PERCENTAGE tests");
      } else {
        if (null != m_fspPropertyName) {
          getProject().setNewProperty(m_fspPropertyName, "true");
        }

        log("There are TestNG FAILED WITHIN SUCCESS PERCENTAGE tests", Project.MSG_DEBUG);
      }
    }
  }

  /**
   * Acts on a run without reports. The build fails, unless it has a {@code failureproperty} and no
   * {@code haltonfailure}: then it can test the property.
   */
  private void actOnAbort(int exitValue, String message) {
    if (null != m_failurePropertyName) {
      getProject().setNewProperty(m_failurePropertyName, "true");
    }
    if (m_haltOnFailure || null == m_failurePropertyName) {
      executeHaltTarget(exitValue);
      throw new BuildException(message);
    }
    log(message, Project.MSG_ERR);
  }

  /** Executes the target, if any, that user designates executing before failing the test */
  private void executeHaltTarget(int exitValue) {
    if (m_onHaltTarget != null) {
      if (m_outputDir != null) {
        getProject().setProperty("testng.outputdir", m_outputDir.getAbsolutePath());
      }
      getProject().setProperty("testng.returncode", String.valueOf(exitValue));
      Target t = getProject().getTargets().get(m_onHaltTarget);
      if (t != null) {
        t.execute();
      }
    }
  }

  /**
   * Executes the command line as a new process.
   *
   * @param cmd the command to execute
   * @param watchdog - A {@link ExecuteWatchdog} object.
   * @return the exit status of the subprocess or INVALID.
   */
  protected int executeAsForked(CommandlineJava cmd, @Nullable ExecuteWatchdog watchdog) {
    Execute execute =
        new Execute(new TestNGLogSH(this, Project.MSG_INFO, Project.MSG_WARN, isQuiet()), watchdog);
    execute.setCommandline(cmd.getCommandline());
    execute.setAntRun(getProject());
    if (m_workingDir != null) {
      if (m_workingDir.exists() && m_workingDir.isDirectory()) {
        execute.setWorkingDirectory(m_workingDir);
      } else {
        log("Ignoring invalid working directory : " + m_workingDir, Project.MSG_WARN);
      }
    }

    String[] environment = m_environment.getVariables();
    if (null != environment) {
      for (String envEntry : environment) {
        log("Setting environment variable: " + envEntry, Project.MSG_VERBOSE);
      }
    }

    execute.setEnvironment(environment);

    log(cmd.describeCommand(), Project.MSG_VERBOSE);
    int retVal;
    try {
      retVal = execute.execute();
    } catch (IOException e) {
      throw new BuildException("Process fork failed.", e, getLocation());
    }

    return retVal;
  }

  /** Returns the command line of the JVM of the tests, and creates it the first time. */
  protected CommandlineJava getJavaCommand() {
    if (null == m_javaCommand) {
      m_javaCommand = new CommandlineJava();
    }

    return m_javaCommand;
  }

  /**
   * Creates the watchdog that stops the JVM after the timeout.
   *
   * @return <code>null</code> if there is no timeout value, otherwise the watchdog instance.
   * @throws BuildException under unspecified circumstances
   * @since Ant 1.2
   */
  protected @Nullable ExecuteWatchdog createWatchdog() {
    if (m_timeout == null) {
      return null;
    }

    return new ExecuteWatchdog(m_timeout.longValue());
  }

  protected void validateOptions() throws BuildException {
    int suiteCount = getSuiteFileNames().size();
    if (suiteCount == 0
        && m_classFilesets.isEmpty()
        && isEmpty(m_methods)
        && ((null == m_testjar) || !m_testjar.isFile())) {
      throw new BuildException("No suites, classes, methods or jar file was specified.");
    }

    if ((null != m_includedGroups) && (m_classFilesets.isEmpty() && suiteCount == 0)) {
      throw new BuildException("No class filesets or xml file sets specified while using groups");
    }

    if (m_onHaltTarget != null) {
      if (!getProject().getTargets().containsKey(m_onHaltTarget)) {
        throw new BuildException("Target " + m_onHaltTarget + " not found in this project");
      }
    }
  }

  /** Tells if there is something to run. A file set can be empty, and TestNG 7 rejects that. */
  private boolean hasTests() {
    return !getSuiteFileNames().isEmpty()
        || !getFiles(m_classFilesets).isEmpty()
        || !isEmpty(m_methods)
        || (null != m_testjar && m_testjar.isFile());
  }

  private static boolean isEmpty(@Nullable String value) {
    return value == null || value.isEmpty();
  }

  private ResourceCollection createResourceCollection(Reference ref) {
    Object o = ref.getReferencedObject();
    if (!(o instanceof ResourceCollection)) {
      throw new BuildException("Only File based ResourceCollections are supported.");
    }
    ResourceCollection rc = (ResourceCollection) o;
    if (!rc.isFilesystemOnly()) {
      throw new BuildException("Only ResourceCollections from local file system are supported.");
    }
    return rc;
  }

  private FileSet appendClassSelector(FileSet fs) {
    FilenameSelector selector = new FilenameSelector();
    selector.setName("**/*.class");
    selector.setProject(getProject());
    fs.appendSelector(selector);

    return fs;
  }

  /**
   * Returns the list of files corresponding to the resource collection
   *
   * @param resources - A list of {@link ResourceCollection}
   * @return the list of files corresponding to the resource collection
   * @throws BuildException if the resource collection is not a file resource
   */
  private List<File> getFiles(List<ResourceCollection> resources) throws BuildException {
    return getFileProviders(resources).stream()
        .map(FileProvider::getFile)
        .collect(Collectors.toList());
  }

  private List<FileProvider> getFileProviders(List<ResourceCollection> resources) {
    List<FileProvider> files = new ArrayList<>();
    for (ResourceCollection rc : resources) {
      for (Resource o : rc) {
        FileProvider provider = o.as(FileProvider.class);
        if (provider == null) {
          throw new BuildException(
              "Only resources that are files are supported: " + o.toLongString());
        }
        File file = provider.getFile();
        if (file.isDirectory()) {
          throw new BuildException("Directory based FileResources are not supported.");
        }
        if (!file.exists()) {
          log("'" + o.toLongString() + "' does not exist", Project.MSG_VERBOSE);
        }
        files.add(provider);
      }
    }
    return files;
  }

  public void addConfiguredReporter(AntReporterConfig reporterConfig) {
    reporterConfigs.add(reporterConfig);
  }

  public void setSkipFailedInvocationCounts(boolean skip) {
    m_skipFailedInvocationCounts = skip;
  }

  public void setXmlPathInJar(String path) {
    m_xmlPathInJar = path;
  }

  /**
   * Add the referenced property set as system properties for the TestNG JVM.
   *
   * @param sysPropertySet A PropertySet of system properties.
   */
  public void addConfiguredPropertySet(PropertySet sysPropertySet) {
    Properties properties = sysPropertySet.getProperties();
    log(
        properties.keySet().size() + " properties found in nested propertyset",
        Project.MSG_VERBOSE);
    for (Object propKeyObj : properties.keySet()) {
      String propKey = (String) propKeyObj;
      Environment.Variable sysProp = new Environment.Variable();
      sysProp.setKey(propKey);
      if (properties.get(propKey) instanceof String) {
        String propVal = (String) properties.get(propKey);
        sysProp.setValue(propVal);
        getJavaCommand().addSysproperty(sysProp);
        log("Added system property " + propKey + " with value " + propVal, Project.MSG_VERBOSE);
      } else {
        log("Ignoring non-String property " + propKey, Project.MSG_WARN);
      }
    }
  }

  private boolean isQuiet() {
    return m_verbose == null || m_verbose < 5;
  }

  @Override
  protected void handleOutput(String output) {
    if (output.startsWith(VERBOSE_PREFIX)) {
      // send everything from VerboseReporter to verbose level unless log level is > 4
      log(output, isQuiet() ? Project.MSG_VERBOSE : Project.MSG_INFO);
    } else {
      super.handleOutput(output);
    }
  }

  private static class TestNGLogOS extends LogOutputStream {

    private final Task task;
    private final boolean verbose;

    TestNGLogOS(Task task, int level, boolean verbose) {
      super(task, level);
      this.task = task;
      this.verbose = verbose;
    }

    @Override
    protected void processLine(String line, int level) {
      if (line.startsWith(VERBOSE_PREFIX)) {
        task.log(line, verbose ? Project.MSG_VERBOSE : Project.MSG_INFO);
      } else {
        super.processLine(line, level);
      }
    }
  }

  protected static class TestNGLogSH extends PumpStreamHandler {

    public TestNGLogSH(Task task, int outlevel, int errlevel, boolean verbose) {
      super(new TestNGLogOS(task, outlevel, verbose), new LogOutputStream(task, errlevel));
    }
  }
}
