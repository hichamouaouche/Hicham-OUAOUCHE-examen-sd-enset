#!/usr/bin/env bash
# Jeu de données de démonstration (via l'API Gateway). Usage : scripts/seed-demo.sh [http://localhost:8080]
GW="${1:-http://localhost:8080}"
D="$(dirname "$0")"
post() { curl -s -X POST "$GW$1" -H 'Content-Type: application/json' -d "$2"; }
id() { python3 -c "import sys,json;print(json.load(sys.stdin)['id'])"; }
rib() { python3 "$D/rib.py" "$1"; }

B1=$(post /api/beneficiaries "{\"name\":\"Alaoui\",\"firstName\":\"Karim\",\"rib\":\"$(rib 0077800000000000012345)\",\"personType\":\"PHYSICAL\"}" | id)
B2=$(post /api/beneficiaries "{\"name\":\"Benjelloun\",\"firstName\":\"Salma\",\"rib\":\"$(rib 0112500000000000067890)\",\"personType\":\"PHYSICAL\"}" | id)
B3=$(post /api/beneficiaries "{\"name\":\"Maroc Telecom SA\",\"rib\":\"$(rib 0213400000000000099911)\",\"personType\":\"MORAL\"}" | id)
echo "Bénéficiaires : $B1 $B2 $B3"
SRC=$(rib 0077800000000000050000)   # solde simulé : 5 000,00 DH
post /api/transfers "{\"beneficiaryId\":\"$B1\",\"sourceRib\":\"$SRC\",\"amount\":1500,\"description\":\"Loyer décembre\",\"type\":\"NORMAL\"}"; echo
post /api/transfers "{\"beneficiaryId\":\"$B2\",\"sourceRib\":\"$SRC\",\"amount\":250.50,\"description\":\"Remboursement dîner\",\"type\":\"INSTANT\"}"; echo
post /api/transfers "{\"beneficiaryId\":\"$B3\",\"sourceRib\":\"$SRC\",\"amount\":420,\"description\":\"Facture internet\",\"type\":\"NORMAL\"}"; echo
