#!/usr/bin/env bash
# Démarre l'ensemble du back-end en local (hors Docker) dans le bon ordre.
# Pré-requis : Axon Server (localhost:8124) et, pour le chatbot, un serveur Ollama (OLLAMA_URL).
# Usage : scripts/run-local.sh [start|stop]
set -u
cd "$(dirname "$0")/.."
mkdir -p logs
JAVA_OPTS="${JAVA_OPTS:--Xmx256m -XX:+UseSerialGC -XX:TieredStopAtLevel=1}"

wait_http() { # url, name
  for _ in $(seq 1 90); do curl -sf -m 2 "$1" >/dev/null && { echo "  ✔ $2 prêt"; return 0; }; sleep 2; done
  echo "  ✘ $2 ne répond pas (voir logs/$2.log)"; return 1
}
start_svc() { # name port
  [ -f "$1/target/$1-1.0.0.jar" ] || { echo "Jar manquant : lancez 'mvn clean package' d'abord"; exit 1; }
  echo "→ $1"
  nohup java $JAVA_OPTS -jar "$1/target/$1-1.0.0.jar" > "logs/$1.log" 2>&1 &
  echo $! > "logs/$1.pid"
  wait_http "http://localhost:$2/actuator/health" "$1"
}

case "${1:-start}" in
  start)
    start_svc config-service 8888
    start_svc discovery-service 8761
    start_svc beneficiary-service 8081
    start_svc transfer-service 8082
    start_svc gateway-service 8080
    start_svc chat-bot-service 8083
    ;;
  stop)
    for f in logs/*.pid; do [ -f "$f" ] && kill "$(cat "$f")" 2>/dev/null && echo "arrêté : $f"; rm -f "$f"; done
    ;;
esac
