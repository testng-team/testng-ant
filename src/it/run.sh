#!/usr/bin/env bash
# Runs the tests of this directory with the TestNG versions that versions.txt gives for the current
# Java, or with the versions of the command line. Build the jar first: ./mvnw package
set -u
cd "$(dirname "$0")"
root=$(cd ../.. && pwd)
mvn=${MVN:-$root/mvnw}

copy() { # groupId artifactId version directory [classifier] [excluded dependencies]
  "$mvn" -B -q -f "$root/src/it/pom.xml" org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies \
    "-Dit.groupId=$1" "-Dit.artifactId=$2" "-Dit.version=$3" "-DoutputDirectory=$4" \
    "-Dit.classifier=${5:-}" "-Dit.excluded=${6:-none}"
}

java=$(java -XshowSettings:properties -version 2>&1 | sed -n 's/^ *java.specification.version = //p')
java=${java#1.}
versions=("$@")
if [ ${#versions[@]} -eq 0 ]; then
  mapfile -t versions < <(awk -v java="$java" '!/^#/ && $2 == java { print $1 }' versions.txt)
fi
jar=$(ls "$root"/target/testng-ant-*.jar | grep -vE 'sources|javadoc')
if [ ${#versions[@]} -eq 0 ] || [ ! -f "$jar" ]; then
  echo "No TestNG version for Java $java, or no jar of testng-ant in target/." >&2
  exit 1
fi

ant=$(sed -n 's:.*<ant.version>\(.*\)</ant.version>.*:\1:p' "$root/pom.xml")
target=$root/target/it/java-$java
rm -rf "$target"
mkdir -p "$target"
copy org.apache.ant ant "$ant" "$target/ant" || exit 1

copy_all() { # directory groupId:artifactId:version...
  local directory=$1 dependency
  shift
  for dependency in "$@"; do
    # shellcheck disable=SC2086
    copy ${dependency//:/ } "$directory" || return
  done
}

# TestNG 8 has its command line in other artifacts, and the task must not need them.
without_command_line() { # version directory
  case $1 in
    [4-7].*) ;;
    *) [ -z "$(find "$2" -name '*testng-cli*' -o -name '*jcommander*' | tee /dev/stderr)" ] ;;
  esac
}

# build.xml makes this file at its end. The status is not enough: a test can stop Ant with the status 0.
finished() { # file
  [ -e "$1" ] || { echo "Ant stopped before the end of build.xml."; return 1; }
}

check() { # version
  local work=$target/$1 classifier dependencies
  read -r _ _ classifier dependencies < <(awk -v version="$1" '$1 == version' versions.txt)
  mkdir -p "$work"
  if { copy org.testng testng "$1" "$work/lib" "${classifier#-}" ${dependencies:+'*'} &&
    copy_all "$work/lib" $dependencies &&
    without_command_line "$1" "$work/lib" &&
    java "-Dran=$work/ant-jvm.txt" -cp "$target/ant/*" org.apache.tools.ant.Main -f build.xml \
      "-Dtestng-ant.jar=$jar" "-Dtestng.version=$1" "-Dwork=$work" &&
    finished "$work/finished"; } > "$work/log.txt" 2>&1; then
    # Only a run that reaches this line is a success.
    touch "$work/passed"
    echo "OK     TestNG $1, Java $java"
  else
    echo "FAILED TestNG $1, Java $java"
  fi
}

for version in "${versions[@]}"; do
  while [ "$(jobs -rp | wc -l)" -ge "$(nproc)" ]; do wait -n; done
  check "$version" &
done
wait

passed=0
for version in "${versions[@]}"; do
  if [ -e "$target/$version/passed" ]; then
    passed=$((passed + 1))
  else
    echo "== TestNG $version"
    tail -60 "$target/$version/log.txt"
  fi
done
echo "$passed of ${#versions[@]} versions passed."
[ "$passed" -eq "${#versions[@]}" ]
