#!/usr/bin/env bash
# Runs the deployment of a snapshot and of a release, with a local server in place of Maven Central.
# The server accepts only the credentials of this script, so it finds a Maven, a plugin or settings
# that do not send them. It does not test the signatures: the workflows use the real key.
set -euo pipefail
cd "$(dirname "$0")/.."
settings=$PWD/.github/maven-settings.xml
directory=$(mktemp -d)
server=
trap '[ -z "$server" ] || kill "$server"; rm -rf "$directory"' EXIT

cat > "$directory/server.py" <<'PYTHON'
import base64, http.server, sys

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
export NEXUS_USERNAME=user NEXUS_PASSWORD=password GPG_PASSPHRASE=

deploy() { # version origin: deploys to the local server, with the credentials bound to this origin
  sed "s#https://central.sonatype.com#$2#" "$settings" > settings.xml
  ./mvnw -q org.codehaus.mojo:versions-maven-plugin:2.18.0:set -DnewVersion="$1" -DgenerateBackupPoms=false
  : > "$directory/requests"
  ./mvnw -s settings.xml --no-transfer-progress clean deploy -Pdeploy -DskipTests -DskipITs -Dgpg.skip -Dmaven.install.skip \
    -Dmaven.repository.credentialScope=strict \
    -DcentralBaseUrl="$address" -DcentralSnapshotsUrl="$address/snapshots/" > "$directory/log" 2>&1
}

fail() {
  echo "FAILED: $1"
  cat "$directory/requests"
  tail -n 40 "$directory/log"
  exit 1
}

deploy 9.9.9-SNAPSHOT "$address" || fail "the snapshot was not deployed"
grep -q '^PUT /snapshots/org/testng/testng-ant/9.9.9-SNAPSHOT/.*\.jar accepted$' "$directory/requests" || fail "the server has no snapshot"
echo "The snapshot is deployed"

deploy 9.9.9 "$address" || fail "the release was not deployed"
grep -q '^POST /api/v1/publisher/upload accepted$' "$directory/requests" || fail "the server has no release"
echo "The release is deployed"

# So the test can fail: Maven must not send the credentials to another origin.
if deploy 9.9.9-SNAPSHOT https://central.example.org; then
  fail "the snapshot was deployed with the credentials of another origin"
fi
grep -q '^PUT .* refused$' "$directory/requests" || fail "the deployment stopped before the server"
echo "The credentials of another origin are not sent"
