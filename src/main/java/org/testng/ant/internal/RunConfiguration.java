package org.testng.ant.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * What the task asks TestNG to run. A value is null, or an empty list, when the task does not set
 * it.
 *
 * <p>To add an option, add it here, in {@link RunConfigurationCodec}, in {@link TestNGConfigurer}
 * and in {@link CommandLine}.
 */
public final class RunConfiguration {

  private Boolean skipFailedInvocationCounts;
  private Integer verbose;
  private Boolean useDefaultListeners;
  private String outputDirectory;
  private String testJar;
  private String xmlPathInJar;
  private String groups;
  private String excludedGroups;
  private List<String> classes = Collections.emptyList();
  private List<String> listeners = Collections.emptyList();
  private List<String> methodSelectors = Collections.emptyList();
  private String objectFactory;
  private String testRunnerFactory;
  private String parallel;
  private String configFailurePolicy;
  private Boolean randomizeSuites;
  private String threadCount;
  private String dataProviderThreadCount;
  private Integer suiteThreadPoolSize;
  private String suiteName;
  private String testName;
  private List<String> testNames = Collections.emptyList();
  private Boolean ignoreMissedTestNames;
  private List<String> methods = Collections.emptyList();
  private List<String> reporters = Collections.emptyList();
  private List<String> suiteFiles = Collections.emptyList();

  /** Null keeps the value of each suite file. False replaces it, as true does. */
  public Boolean getSkipFailedInvocationCounts() {
    return skipFailedInvocationCounts;
  }

  public void setSkipFailedInvocationCounts(Boolean skipFailedInvocationCounts) {
    this.skipFailedInvocationCounts = skipFailedInvocationCounts;
  }

  public Integer getVerbose() {
    return verbose;
  }

  public void setVerbose(Integer verbose) {
    this.verbose = verbose;
  }

  public Boolean getUseDefaultListeners() {
    return useDefaultListeners;
  }

  public void setUseDefaultListeners(Boolean useDefaultListeners) {
    this.useDefaultListeners = useDefaultListeners;
  }

  public String getOutputDirectory() {
    return outputDirectory;
  }

  public void setOutputDirectory(String outputDirectory) {
    this.outputDirectory = outputDirectory;
  }

  public String getTestJar() {
    return testJar;
  }

  public void setTestJar(String testJar) {
    this.testJar = testJar;
  }

  public String getXmlPathInJar() {
    return xmlPathInJar;
  }

  public void setXmlPathInJar(String xmlPathInJar) {
    this.xmlPathInJar = xmlPathInJar;
  }

  /** Separated by commas, as in the public API of TestNG. */
  public String getGroups() {
    return groups;
  }

  public void setGroups(String groups) {
    this.groups = groups;
  }

  /** Separated by commas, as in the public API of TestNG. */
  public String getExcludedGroups() {
    return excludedGroups;
  }

  public void setExcludedGroups(String excludedGroups) {
    this.excludedGroups = excludedGroups;
  }

  /** The names of the classes, or the paths of those that the task did not find. */
  public List<String> getClasses() {
    return classes;
  }

  public void setClasses(List<String> classes) {
    this.classes = copy(classes);
  }

  public List<String> getListeners() {
    return listeners;
  }

  public void setListeners(List<String> listeners) {
    this.listeners = copy(listeners);
  }

  /** Each one with its priority, for example {@code org.example.Selector:1}. */
  public List<String> getMethodSelectors() {
    return methodSelectors;
  }

  public void setMethodSelectors(List<String> methodSelectors) {
    this.methodSelectors = copy(methodSelectors);
  }

  public String getObjectFactory() {
    return objectFactory;
  }

  public void setObjectFactory(String objectFactory) {
    this.objectFactory = objectFactory;
  }

  public String getTestRunnerFactory() {
    return testRunnerFactory;
  }

  public void setTestRunnerFactory(String testRunnerFactory) {
    this.testRunnerFactory = testRunnerFactory;
  }

  public String getParallel() {
    return parallel;
  }

  public void setParallel(String parallel) {
    this.parallel = parallel;
  }

  public String getConfigFailurePolicy() {
    return configFailurePolicy;
  }

  public void setConfigFailurePolicy(String configFailurePolicy) {
    this.configFailurePolicy = configFailurePolicy;
  }

  public Boolean getRandomizeSuites() {
    return randomizeSuites;
  }

  public void setRandomizeSuites(Boolean randomizeSuites) {
    this.randomizeSuites = randomizeSuites;
  }

  /** The value of the attribute. The launcher reads the number, so a wrong one is a failed run. */
  public String getThreadCount() {
    return threadCount;
  }

  public void setThreadCount(String threadCount) {
    this.threadCount = threadCount;
  }

  /** See {@link #getThreadCount()}. */
  public String getDataProviderThreadCount() {
    return dataProviderThreadCount;
  }

  public void setDataProviderThreadCount(String dataProviderThreadCount) {
    this.dataProviderThreadCount = dataProviderThreadCount;
  }

  public Integer getSuiteThreadPoolSize() {
    return suiteThreadPoolSize;
  }

  public void setSuiteThreadPoolSize(Integer suiteThreadPoolSize) {
    this.suiteThreadPoolSize = suiteThreadPoolSize;
  }

  public String getSuiteName() {
    return suiteName;
  }

  public void setSuiteName(String suiteName) {
    this.suiteName = suiteName;
  }

  public String getTestName() {
    return testName;
  }

  public void setTestName(String testName) {
    this.testName = testName;
  }

  public List<String> getTestNames() {
    return testNames;
  }

  public void setTestNames(List<String> testNames) {
    this.testNames = copy(testNames);
  }

  public Boolean getIgnoreMissedTestNames() {
    return ignoreMissedTestNames;
  }

  public void setIgnoreMissedTestNames(Boolean ignoreMissedTestNames) {
    this.ignoreMissedTestNames = ignoreMissedTestNames;
  }

  public List<String> getMethods() {
    return methods;
  }

  public void setMethods(List<String> methods) {
    this.methods = copy(methods);
  }

  /** Each one as TestNG reads it, for example {@code org.example.Reporter:property=value}. */
  public List<String> getReporters() {
    return reporters;
  }

  public void setReporters(List<String> reporters) {
    this.reporters = copy(reporters);
  }

  /** The paths of the suite files. */
  public List<String> getSuiteFiles() {
    return suiteFiles;
  }

  public void setSuiteFiles(List<String> suiteFiles) {
    this.suiteFiles = copy(suiteFiles);
  }

  private static List<String> copy(List<String> values) {
    return Collections.unmodifiableList(new ArrayList<>(values));
  }
}
