#!/usr/bin/env bash
# Tells if Maven Central has a version of testng-ant: prints "absent", or "published" when what it has
# comes from the commit of the current directory. Any other case is an error: no clear answer from
# Central, or a version that comes from other sources.
# Usage: central-check.sh <version>
set -euo pipefail
version=$1
base=${CENTRAL_URL:-https://repo1.maven.org/maven2}/org/testng/testng-ant/$version/testng-ant-$version
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

error() {
  echo "::error::$1" >&2
  exit 1
}

fetch() { # url file: prints the HTTP status, or 000 without a response
  curl -sL --retry 4 --retry-delay "${RETRY_DELAY:-10}" --max-time 60 -o "$2" -w '%{http_code}' "$1" || true
}

status=$(fetch "$base.pom" "$work/pom.xml")
case $status in
  404) echo absent; exit 0 ;;
  200) ;;
  *) error "Maven Central gave no clear answer for $version (HTTP $status). Run the workflow again later." ;;
esac

status=$(fetch "$base-sources.jar" "$work/sources.jar")
[ "$status" = 200 ] || error "Maven Central has $version, but not its sources (HTTP $status). Compare it with the tag by hand."

different="Maven Central has $version, but it does not come from this commit"
git show HEAD:pom.xml | cmp -s - "$work/pom.xml" || error "$different: the POM is different."

# The jar of the sources has the files of src/main/java and src/main/resources.
mkdir "$work/published" "$work/tagged"
unzip -q "$work/sources.jar" -d "$work/published"
rm -rf "$work/published/META-INF"
for directory in src/main/java src/main/resources; do
  if git cat-file -e "HEAD:$directory" 2> /dev/null; then
    git archive "HEAD:$directory" | tar -x -C "$work/tagged"
  fi
done
rm -rf "$work/tagged/META-INF"
diff -r "$work/tagged" "$work/published" >&2 || error "$different: the sources are different."
echo published
