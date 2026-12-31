#!/usr/bin/env bash
# Runs the deployment of a snapshot and of a release, with a local server in place of Maven Central.
# The server accepts only the credentials of this script, so it finds a Maven, a plugin or settings
# that do not send them. It tests the credentials and the files that are sent, not the signatures,
# which need the real key, nor the rules of the real Maven Central.
set -euo pipefail
cd "$(dirname "$0")/.."
settings=$PWD/.github/maven-settings.xml
directory=$(mktemp -d)
server=
cleanup() {
  if [ -n "$server" ]; then
    kill "$server" 2> /dev/null || true
    wait "$server" 2> /dev/null || true
  fi
  rm -rf "$directory"
}
trap cleanup EXIT

cat > "$directory/server.py" <<'PYTHON'
import base64, http.server, io, sys, zipfile

basic = base64.b64encode(b'user:password').decode()

class Central(http.server.BaseHTTPRequestHandler):
    def answer(self):
        body = self.rfile.read(int(self.headers.get('Content-Length') or 0))
        if self.command == 'GET':  # The metadata of the snapshots, which anybody can read.
            return self.send(404)
        # The snapshots use the scheme Basic, and the API of the releases its own one.
        allowed = self.headers.get('Authorization') in ('Basic ' + basic, 'UserToken ' + basic, 'Bearer ' + basic)
        print(self.command, self.path.split('?')[0], 'accepted' if allowed else 'refused', flush=True)
        if not allowed:
            return self.send(401)
        if self.path.startswith('/api/v1/publisher/upload'):
            try:  # The archive is in a multipart body: zipfile ignores what is around it.
                with zipfile.ZipFile(io.BytesIO(body)) as bundle:
                    damaged = bundle.testzip()
                    names = bundle.namelist()
            except zipfile.BadZipFile as e:
                damaged, names = e, []
            if damaged:
                print('BUNDLE damaged:', damaged, flush=True)
                return self.send(400)
            for name in names:
                print('BUNDLE', name, flush=True)
            return self.send(201, 'text/plain', b'deployment')
        if self.path.startswith('/api/v1/publisher/status'):
            return self.send(200, 'application/json', b'{"deploymentId": "deployment", "deploymentName": "Deployment", "deploymentState": "PUBLISHED", "purls": [], "errors": {}}')
        self.send(201)

    def send(self, status, content_type='text/plain', body=b''):
        self.send_response(status)
        if status == 401:
            self.send_header('WWW-Authenticate', 'Basic realm="central"')
        self.send_header('Content-Type', content_type)
        self.send_header('Content-Length', str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    do_GET = do_PUT = do_POST = answer

    def log_message(self, *args):
        pass

server = http.server.ThreadingHTTPServer(('127.0.0.1', 0), Central)
print(server.server_port, file=open(sys.argv[1], 'w'), flush=True)
server.serve_forever()
PYTHON
python3 "$directory/server.py" "$directory/port" >> "$directory/requests" &
server=$!
for _ in $(seq 50); do [ -s "$directory/port" ] && break; sleep 0.1; done
address="http://127.0.0.1:$(cat "$directory/port")"

mkdir "$directory/project"
cp -R pom.xml mvnw .mvn src "$directory/project"
cd "$directory/project"
# Nothing here can reach the real Maven Central, even if the plugin ignores the options of deploy().
sed "s#https://central.sonatype.com#$address#" pom.xml > pom.local
mv pom.local pom.xml
if grep -q 'https://central.sonatype.com' pom.xml; then
  echo "FAILED: the POM still has the address of Maven Central"
  exit 1
fi
export NEXUS_USERNAME=user NEXUS_PASSWORD=password GPG_PASSPHRASE=

# Bash ignores "set -e" in a function that a condition calls, so each command says what to do.
deploy() { # version origin: deploys to the local server, with the credentials bound to this origin
  sed "s#https://central.sonatype.com#$2#" "$settings" > settings.xml || prepare_failed
  ./mvnw -q org.codehaus.mojo:versions-maven-plugin:2.18.0:set -DnewVersion="$1" -DgenerateBackupPoms=false > "$directory/log" 2>&1 || prepare_failed
  : > "$directory/requests" || prepare_failed
  ./mvnw -s settings.xml --no-transfer-progress clean deploy -Pdeploy -DskipTests -DskipITs -Dgpg.skip -Dmaven.install.skip \
    -Dmaven.repository.credentialScope=strict \
    -DcentralBaseUrl="$address" -DcentralSnapshotsUrl="$address/snapshots/" > "$directory/log" 2>&1
}

fail() {
  echo "FAILED: $1"
  cat "$directory/requests"
  tail -n 40 "$directory/log" 2> /dev/null || true
  exit 1
}

prepare_failed() {
  fail "the project could not be prepared"
}

requested() { # regular expression of a whole line
  grep -Eq "^$1\$" "$directory/requests" || fail "the server has not: $1"
}

files='\.jar \.pom -sources\.jar -javadoc\.jar'

deploy 9.9.9-SNAPSHOT "$address" || fail "the snapshot was not deployed"
for file in $files; do
  requested "PUT /snapshots/org/testng/testng-ant/9\.9\.9-SNAPSHOT/testng-ant-9\.9\.9-[0-9.]+-[0-9]+$file accepted"
done
requested 'PUT /snapshots/org/testng/testng-ant/9\.9\.9-SNAPSHOT/maven-metadata\.xml accepted'
echo "The snapshot is deployed"

deploy 9.9.9 "$address" || fail "the release was not deployed"
requested 'POST /api/v1/publisher/upload accepted'
for file in $files; do
  requested "BUNDLE org/testng/testng-ant/9\.9\.9/testng-ant-9\.9\.9$file"
done
requested 'POST /api/v1/publisher/status accepted'
echo "The release is deployed"

# So the test can fail: Maven must not send the credentials to another origin.
if deploy 9.9.9-SNAPSHOT https://central.example.org; then
  fail "the snapshot was deployed with the credentials of another origin"
fi
requested 'PUT .* refused'
if grep -q ' accepted$' "$directory/requests"; then
  fail "the server accepted a request without the credentials"
fi
echo "The credentials of another origin are not sent"
