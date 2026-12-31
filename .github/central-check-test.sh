#!/usr/bin/env bash
# Tests central-check.sh with a local server in place of Maven Central, and a Git repository made here.
set -euo pipefail
check=$(cd "$(dirname "$0")" && pwd)/central-check.sh
directory=$(mktemp -d)
server=
trap '[ -z "$server" ] || kill "$server"; rm -rf "$directory"' EXIT

# The repository of the release.
mkdir -p "$directory/repository/src/main/java/a" "$directory/repository/src/main/resources" "$directory/central"
cd "$directory/repository"
echo '<project/>' > pom.xml
echo 'class A {}' > src/main/java/a/A.java
echo 'a=b' > src/main/resources/tasks
git init -q
git add -A
git -c user.name=test -c user.email=test@example.org -c commit.gpgsign=false commit -qm release

sources() { # directory jar
  python3 - "$1" "$2" <<'PYTHON'
import os, sys, zipfile
with zipfile.ZipFile(sys.argv[2], 'w') as jar:
    jar.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\n')
    for root in ('src/main/java', 'src/main/resources'):
        for parent, _, files in os.walk(os.path.join(sys.argv[1], root)):
            for name in files:
                path = os.path.join(parent, name)
                jar.write(path, os.path.relpath(path, os.path.join(sys.argv[1], root)))
PYTHON
}

publish() { # name: puts the files of the release on the server, and prints their directory
  local path=$directory/central/$1/org/testng/testng-ant/1.0.1
  mkdir -p "$path"
  cp pom.xml "$path/testng-ant-1.0.1.pom"
  sources . "$path/testng-ant-1.0.1-sources.jar"
  echo "$path"
}

publish same > /dev/null
echo '<!-- other -->' >> "$(publish other-pom)/testng-ant-1.0.1.pom"
rm "$(publish no-sources)/testng-ant-1.0.1-sources.jar"
other=$(publish other-sources)
cp -r . "$directory/other"
echo 'class B {}' > "$directory/other/src/main/java/a/B.java"
sources "$directory/other" "$other/testng-ant-1.0.1-sources.jar"

cat > "$directory/server.py" <<'PYTHON'
import functools, http.server, sys

class Handler(http.server.SimpleHTTPRequestHandler):
    def do_GET(self):
        status = {'/busy': 429, '/down': 503}.get(self.path[:5])
        self.send_error(status) if status else super().do_GET()

    def log_message(self, *args):
        pass

server = http.server.HTTPServer(('127.0.0.1', 0), functools.partial(Handler, directory=sys.argv[1]))
print(server.server_port, flush=True)
server.serve_forever()
PYTHON
python3 "$directory/server.py" "$directory/central" > "$directory/port" &
server=$!
for _ in $(seq 50); do [ -s "$directory/port" ] && break; sleep 0.1; done
url=http://127.0.0.1:$(cat "$directory/port")

expect() { # name status output [url]
  local output status=0
  output=$(NO_PROXY=127.0.0.1 no_proxy=127.0.0.1 RETRY_DELAY=0 CENTRAL_URL=${4:-$url/$1} bash "$check" 1.0.1 2>&1) || status=$?
  if [ "$status" -ne "$2" ] || [[ $output != *"$3"* ]]; then
    printf 'FAILED %s: status %s\n%s\n' "$1" "$status" "$output" >&2
    exit 1
  fi
  echo "OK     $1"
}

expect absent 0 absent
expect same 0 published
expect other-pom 1 'the POM is different'
expect other-sources 1 'the sources are different'
expect no-sources 1 'but not its sources'
expect busy 1 'HTTP 429'
expect down 1 'HTTP 503'
expect no-connection 1 'HTTP 000' http://127.0.0.1:1
