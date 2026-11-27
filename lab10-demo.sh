#!/usr/bin/env bash
# Lab 10 — the requests that must be refused (tasks 3.4, 3.2 and 4.2).
# Start the application first, then run in the IntelliJ terminal:
#     bash lab10-demo.sh
# Teaching passwords only (user123 / admin123). Cookies live in a temp folder and are deleted at the end.

BASE="${BASE:-http://localhost:8080}"
DIR="$(mktemp -d)"
trap 'rm -rf "$DIR"' EXIT

if ! curl -s -o /dev/null "$BASE/"; then
  echo "The application is not running on $BASE — start it in IntelliJ first."; exit 1
fi

# one request: prints the status code and, for a redirect, where it points
show() { # label expected curl-args...
  local label="$1" expected="$2"; shift 2
  local got
  got=$(curl -s -o /dev/null -w '%{http_code} %{redirect_url}' "$@")
  printf '  %-34s %-22s (expected %s)\n' "$label" "$got" "$expected"
}

# the hidden _csrf value that Thymeleaf put into the login page for this session
csrf() { # cookie-jar
  curl -s -b "$1" -c "$1" "$BASE/login" \
    | sed -n 's/.*name="_csrf"[^>]*value="\([^"]*\)".*/\1/p' | head -n 1
}

login() { # cookie-jar username password
  local t; t=$(csrf "$1")
  show "POST /login as $2" "302 -> /" -b "$1" -c "$1" -X POST "$BASE/login" \
       --data-urlencode "username=$2" --data-urlencode "password=$3" --data-urlencode "_csrf=$t"
}

matrix() { # cookie-jar  expected: books admin post
  local jar="$1" t
  show "GET /"            "200"   -b "$jar" "$BASE/"
  show "GET /books"       "$2"    -b "$jar" "$BASE/books"
  t=$(csrf "$jar")   # send a valid token, so only the ROLE decides
  show "POST /books (create, with token)" "$4" -b "$jar" -X POST "$BASE/books" \
       --data-urlencode "title=Matrix test" --data-urlencode "author=Lab 10" \
       --data-urlencode "year=2026" --data-urlencode "_csrf=$t"
  show "GET /admin"       "$3"    -b "$jar" "$BASE/admin"
  show "GET /nowhere"     "$5"    -b "$jar" "$BASE/nowhere"
}

ANON="$DIR/anon.txt"; USER_JAR="$DIR/user.txt"; ADMIN_JAR="$DIR/admin.txt"

echo
echo "=== Task 3.4: access matrix ==="
echo "-- anonymous --"
matrix "$ANON" "302 -> /login" "302 -> /login" "302 -> /login" "302 -> /login"
echo "-- user --"
login "$USER_JAR" user user123
matrix "$USER_JAR" "200" "403" "403" "403"
echo "-- admin --"
login "$ADMIN_JAR" admin admin123
matrix "$ADMIN_JAR" "200" "200" "302 -> /books" "403"

echo
echo "=== Task 3.2: why the URL rule is not enough ==="
echo "-- user goes through a SECOND controller (REST API) to the same BookService --"
show "GET /api/books" "200" -b "$USER_JAR" "$BASE/api/books"
t=$(csrf "$USER_JAR")
show "DELETE /api/books/1 as user" "403" -b "$USER_JAR" -X DELETE -H "X-CSRF-TOKEN: $t" "$BASE/api/books/1"
id=$(curl -s -b "$ADMIN_JAR" "$BASE/api/books?limit=100" \
     | sed -n 's/.*"id":\([0-9]*\),"title":"Matrix test".*/\1/p')
t=$(csrf "$ADMIN_JAR")
show "DELETE /api/books/$id as admin" "204" -b "$ADMIN_JAR" -X DELETE -H "X-CSRF-TOKEN: $t" "$BASE/api/books/$id"
echo "  The URL rule for /api/books/** only asks for 'authenticated', so both requests reached"
echo "  BookService.delete with a valid token. The admin got 204, the user got 403:"
echo "  @PreAuthorize(\"hasRole('ADMIN')\") on the service method made that decision."

echo
echo "=== Task 4.2: CSRF (admin session) ==="
CSRF_JAR="$DIR/csrf.txt"
echo "1) log in and keep the session cookie"
login "$CSRF_JAR" admin admin123
echo "2) POST with the session cookie but WITHOUT the token"
show "POST /books (no _csrf)" "403" -b "$CSRF_JAR" -X POST "$BASE/books" \
     --data-urlencode "title=Forged" --data-urlencode "author=Mallory" --data-urlencode "year=2020"
t=$(csrf "$CSRF_JAR")
echo "3) the same request WITH the token taken from the page (first 8 chars: ${t:0:8})"
show "POST /books (with _csrf)" "302 -> /books" -b "$CSRF_JAR" -X POST "$BASE/books" \
     --data-urlencode "title=Genuine" --data-urlencode "author=Admin" --data-urlencode "year=2020" \
     --data-urlencode "_csrf=$t"
echo
echo "Done. The console of the application shows 'Invalid CSRF token found' for call 2,"
echo "and ExceptionTranslationFilter lines for every refused request above."
