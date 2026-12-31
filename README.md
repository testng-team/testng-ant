# TestNG Ant Integration

This repository houses the code related to TestNG Ant integration so as to help run TestNG tests via an Ant build file.

## Pre-requisites

* JDK11 (or) Higher
* TestNG `v.7.10.2` or higher on the CLASSPATH, with its dependencies.
* With TestNG 8: JDK 21 or higher, for Ant and for the tests. You do not need `testng-cli` or `testng-cli-jcommander`.

## Jar location

The TestNG Ant jar can be downloaded from [here](https://repo1.maven.org/maven2/org/testng/testng-ant/1.0.0/)

This jar contains ONLY the TestNG Ant integration code alone. It is NOT a fat/uber jar that includes TestNG within it.
TestNG jar needs to be explicitly provided in the CLASSPATH for the integration to work fine.

## Publishing

### Snapshots

Each push to `main` publishes the snapshot to `https://central.sonatype.com/repository/maven-snapshots/`, with the workflow `deploy.yml`. A push that changes only Markdown files does not. The workflow only runs from `main`, and skips a version that is not a snapshot.

### Releases

In the *Actions* tab, select **Release**, then **Run workflow**. Every field is optional:

* `releaseVersion`: the version to release. The default is the current version without `-SNAPSHOT`.
* `nextVersion`: the next development version. The default is the next minor version on `main`, and the next patch version on a branch such as `1.0.x`.
* `resumeTag`: the tag of a release that stopped after its push, such as `v1.0.1`. The workflow then does only what is missing.
* `nothingInPortal`: only with `resumeTag`, see below.

The workflow first runs all the tests of the CI. Then it builds and signs the release, pushes its commit and its tag, publishes it to Maven Central, creates the GitHub release, and sets the next development version. Maven Central publishes the release without a manual step, and nobody can remove it afterwards.

If a run stops after the push of the tag, do not delete the tag:

1. Look at the [deployments in the Central Portal](https://central.sonatype.com/publishing/deployments).
2. If a deployment of this version is in progress or published, wait until `https://repo1.maven.org/maven2/org/testng/testng-ant/<version>/` exists. Then run the workflow again from the same branch, with `resumeTag`. It checks that the published POM and sources are those of the tag, and does not deploy again.
3. If there is no deployment, or if it failed, run the workflow again with `resumeTag` and `nothingInPortal`.

The workflow stops when Maven Central gives no clear answer, for example a timeout. Run it again later.

The workflow pushes to the branch with the `GITHUB_TOKEN`. Two things follow:

* A rule that protects `main` must let this workflow push.
* This push does not start `deploy.yml`. To publish the first snapshot of the next version, run `deploy.yml` by hand, or wait for the next change on `main`.

### Secrets

* `NEXUS_USERNAME` and `NEXUS_PASSWORD`: a [user token of the Central Portal](https://central.sonatype.com/account), not the old OSSRH account.
* `GPG_PRIVATE_KEY` and `GPG_PASSPHRASE`: the key that signs the artifacts.
