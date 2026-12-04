#!/usr/bin/env bash
# Lab 13 — the requests for tasks 1, 2, 4 and 5. Run in the IntelliJ terminal:
#   bash lab13-demo.sh cache        task 1: two reads, an update, a read; then /actuator/caches
#   bash lab13-demo.sh async        task 2: POST /api/loans and the self-invocation endpoint, timed by curl
#   bash lab13-demo.sh load URL     tasks 4-5: warm-up (oha -n 500 -c 50), then the measurement (oha -n 2000 -c 200)
# Teaching passwords only (user123 / admin123). Cookies live in a temp folder and are deleted at the end.

BASE="${BASE:-http://localhost:8080}"
DIR="$(mktemp -d)"
trap 'rm -rf "$DIR"' EXIT

# the hidden _csrf value that Thymeleaf put into the login page for this session
csrf() { # cookie-jar
  curl -s -b "$1" -c "$1" "$BASE/login" \
    | sed -n 's/.*name="_csrf"[^>]*value="\([^"]*\)".*/\1/p' | head -n 1
}

login() { # cookie-jar username password
  local t code; t=$(csrf "$1")
  code=$(curl -s -o /dev/null -w '%{http_code} %{redirect_url}' -b "$1" -c "$1" -X POST "$BASE/login" \
         --data-urlencode "username=$2" --data-urlencode "password=$3" --data-urlencode "_csrf=$t")
  echo "  logged in as $2: $code"
}

running() {
  if ! curl -s -o /dev/null "$BASE/login"; then
    echo "The catalogue is not running on $BASE — start it first."; exit 1
  fi
}

field() { # json name  -> the value of a string or number field
  echo "$1" | sed -n "s/.*\"$2\":\"\{0,1\}\([^\",}]*\)\"\{0,1\}.*/\1/p"
}

metric() { # cookie-jar  name?tags  label   -> the value, or the raw answer if there is none
  local json value
  json=$(curl -s -b "$1" "$BASE/actuator/metrics/$2")
  value=$(echo "$json" | sed -n 's/.*"value":\([0-9.]*\).*/\1/p')
  echo "  $3 ${value:-(no value) $json}"
}

cache() {
  running
  local jar="$DIR/admin.txt" book t title new body
  echo "=== Task 1: the cache. Watch the application console for 'select ... from books' ==="
  login "$jar" admin admin123
  echo; echo "$(date +%T)  1) first read of book 1  -> the log shows a select"
  book=$(curl -s -b "$jar" "$BASE/api/books/1"); echo "    $book"
  sleep 1
  echo "$(date +%T)  2) second read of book 1 -> NO select: answered from the Caffeine cache"
  curl -s -b "$jar" "$BASE/api/books/1"; echo
  sleep 1
  title=$(field "$book" title)
  if [ "$title" = "Effective Java" ]; then new="Effective Java (3rd edition)"; else new="Effective Java"; fi
  body="{\"title\":\"$new\",\"author\":\"$(field "$book" author)\",\"year\":$(field "$book" year)}"
  t=$(csrf "$jar")
  echo "$(date +%T)  3) PUT /api/books/1 (title -> \"$new\") -> @CacheEvict removes the entry"
  curl -s -o /dev/null -w '    status %{http_code}\n' -b "$jar" -X PUT -H "X-CSRF-TOKEN: $t" \
       -H "Content-Type: application/json" -d "$body" "$BASE/api/books/1"
  sleep 1
  echo "$(date +%T)  4) read of book 1 again   -> the select is back, and the new title comes back"
  curl -s -b "$jar" "$BASE/api/books/1"; echo
  echo; echo "=== The cache seen from outside: GET /actuator/caches (as admin) ==="
  curl -s -b "$jar" "$BASE/actuator/caches"; echo
  echo; echo "=== Cache metrics of 'books' (Caffeine recordStats): hits and misses ==="
  metric "$jar" "cache.gets?tag=cache:books&tag=result:hit"  "hits:  "
  metric "$jar" "cache.gets?tag=cache:books&tag=result:miss" "misses:"
}

lend() { # cookie-jar path label
  local t; t=$(csrf "$1")
  printf '  %-34s' "$3"
  curl -s -o "$DIR/body.json" -w 'status %{http_code}, time_total %{time_total} s\n' -b "$1" -X POST \
       -H "X-CSRF-TOKEN: $t" -H "Content-Type: application/json" -d '{"bookId":1}' "$BASE$2"
  echo "    $(cat "$DIR/body.json")"
}

async() {
  running
  local jar="$DIR/user.txt"
  echo "=== Task 2: the loan confirmation e-mail (2 s). Watch the thread names in the console ==="
  login "$jar" user user123
  lend "$jar" /api/loans                 "POST /api/loans"
  lend "$jar" /api/loans/self-invocation "POST /api/loans/self-invocation"
  echo "  With @Async: the first answers in milliseconds (e-mail on async-N), the second takes ~2 s"
  echo "  (self-invocation: the e-mail runs on the request thread http-nio-8080-exec-N)."
}

load() { # url
  # oha (the load generator of the assignment): HTTP/1.1 keep-alive, so the 200 connections are
  # opened once and reused, and an error is counted instead of stopping the run. The first attempt
  # used Apache Bench, which opens a new connection for every request and stops at the first reset.
  local url="${1:?usage: bash lab13-demo.sh load http://localhost:8080/api/slow}"
  local OHA; OHA="$(command -v oha || echo "$HOME/bin/oha")"
  [ -x "$OHA" ] || { echo "oha not found: see the instructions (~/bin/oha)"; exit 1; }
  url="${url/localhost/127.0.0.1}"
  echo "load generator: $("$OHA" --version)"
  echo "warm-up, discarded:  oha --no-tui -n 500 -c 50 $url"
  "$OHA" --no-tui -n 500 -c 50 "$url" > /dev/null && echo "  done"
  echo "measurement:         oha --no-tui -n 2000 -c 200 $url"
  "$OHA" --no-tui -n 2000 -c 200 "$url"
  echo "one response (look at the thread):"
  curl -s "$url"; echo
}

case "$1" in
  cache) cache ;;
  async) async ;;
  load)  load "$2" ;;
  *) sed -n '2,5p' "$0"; exit 1 ;;
esac
