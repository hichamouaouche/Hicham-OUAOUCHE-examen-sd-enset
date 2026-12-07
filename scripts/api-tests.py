#!/usr/bin/env python3
"""Scénarios de test de bout en bout via l'API Gateway.
Usage : api-tests.py beneficiaries|transfers|mcp [http://localhost:8080]"""
import json, sys, time, urllib.request, urllib.error, subprocess, os

GW = sys.argv[2] if len(sys.argv) > 2 else "http://localhost:8080"
HERE = os.path.dirname(os.path.abspath(__file__))
failures = 0

def rib(first22):
    return first22 + "%02d" % (97 - (int(first22) * 100) % 97)

def call(method, path, body=None):
    req = urllib.request.Request(GW + path, method=method, headers={"Content-Type": "application/json"},
                                 data=None if body is None else json.dumps(body).encode())
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            raw = r.read().decode()
            return r.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        return e.code, json.loads(raw) if raw else None

def check(label, expected, result):
    global failures
    status, body = result
    ok = status == expected
    failures += not ok
    detail = (body or {}).get("message") or (body or {}).get("status") or ((body or {}).get("id", "")[:8]) if isinstance(body, dict) else ""
    print(f"[{'OK' if ok else 'KO'}] {label:<46} HTTP {status}")
    if detail:
        print(f"      -> {str(detail)[:92]}")
    return body

def beneficiaries():
    good = rib("0077800000000000012345")
    check("Créer : RIB invalide (clé fausse)", 422, call("POST", "/api/beneficiaries", dict(name="Test", firstName="A", rib=good[:22] + "00", personType="PHYSICAL")))
    check("Créer : RIB trop court", 422, call("POST", "/api/beneficiaries", dict(name="Test", firstName="A", rib="12345", personType="PHYSICAL")))
    check("Créer : personne physique sans prénom", 422, call("POST", "/api/beneficiaries", dict(name="Test", rib=good, personType="PHYSICAL")))
    b = check("Créer : bénéficiaire valide", 201, call("POST", "/api/beneficiaries", dict(name="Tazi", firstName="Omar", rib=good, personType="PHYSICAL")))
    time.sleep(1)
    check("Consulter le bénéficiaire (Query)", 200, call("GET", f"/api/beneficiaries/{b['id']}"))
    check("Modifier le bénéficiaire", 200, call("PUT", f"/api/beneficiaries/{b['id']}", dict(name="Tazi", firstName="Omar Amine", rib=good, personType="PHYSICAL")))
    check("Supprimer le bénéficiaire", 204, call("DELETE", f"/api/beneficiaries/{b['id']}"))
    _, events = call("GET", f"/api/beneficiaries/{b['id']}/events")
    print("      Event Store :", " -> ".join(e["type"] for e in events))
    check("Modifier après suppression", 422, call("PUT", f"/api/beneficiaries/{b['id']}", dict(name="X", firstName="Y", rib=good, personType="PHYSICAL")))

def transfers():
    src = rib("0077800000000000050000")  # solde simulé 5 000 DH
    _, bens = call("GET", "/api/beneficiaries")
    bid = bens[0]["id"]
    def new(amount, kind="NORMAL"):
        return call("POST", "/api/transfers", dict(beneficiaryId=bid, sourceRib=src, amount=amount, description="Test API", type=kind))
    check("Montant 100 DH (non strictement supérieur)", 422, new(100))
    check("Montant 5000.01 DH > solde 5000 DH", 422, new(5000.01))
    a = check("Virement normal 100.01 DH", 201, new(100.01))["id"]
    check("PENDING -> EXECUTED", 200, call("POST", f"/api/transfers/{a}/execute"))
    check("EXECUTED -> CANCELED (interdit)", 409, call("POST", f"/api/transfers/{a}/cancel"))
    check("EXECUTED -> REJECTED (interdit)", 409, call("POST", f"/api/transfers/{a}/reject", {"reason": "x"}))
    r = check("Virement normal 200 DH", 201, new(200))["id"]
    check("PENDING -> REJECTED", 200, call("POST", f"/api/transfers/{r}/reject", {"reason": "Contrôle conformité"}))
    check("REJECTED -> EXECUTED (interdit)", 409, call("POST", f"/api/transfers/{r}/execute"))
    c = check("Virement normal 300 DH", 201, new(300))["id"]
    check("PENDING -> CANCELED", 200, call("POST", f"/api/transfers/{c}/cancel"))
    i = check("Virement instantané 150 DH", 201, new(150, "INSTANT"))["id"]
    time.sleep(2)
    t = check("Instantané relu (exécution automatique)", 200, call("GET", f"/api/transfers/{i}"))
    _, events = call("GET", f"/api/transfers/{i}/events")
    print("      Event Store :", " -> ".join(e["type"] for e in events))

def mcp():
    for name, port in (("beneficiary", 8081), ("transfer", 8082)):
        url = f"http://localhost:{port}/mcp"
        def rpc(payload, session=None):
            h = {"Content-Type": "application/json", "Accept": "application/json, text/event-stream"}
            if session: h["Mcp-Session-Id"] = session
            with urllib.request.urlopen(urllib.request.Request(url, data=json.dumps(payload).encode(), headers=h), timeout=30) as r:
                text = r.read().decode()
                data = [l[5:] for l in text.splitlines() if l.startswith("data:")]
                return r.headers.get("Mcp-Session-Id"), json.loads(data[0] if data else text or "null")
        sid, init = rpc({"jsonrpc": "2.0", "id": 1, "method": "initialize", "params": {"protocolVersion": "2025-06-18", "capabilities": {}, "clientInfo": {"name": "test", "version": "1"}}})
        rpc({"jsonrpc": "2.0", "method": "notifications/initialized"}, sid)
        _, tools = rpc({"jsonrpc": "2.0", "id": 2, "method": "tools/list"}, sid)
        print(f"Serveur MCP « {init['result']['serverInfo']['name']} »  POST {url}")
        for t in tools["result"]["tools"]:
            print(f"   - {t['name']}")

{"beneficiaries": beneficiaries, "transfers": transfers, "mcp": mcp}[sys.argv[1]]()
if sys.argv[1] != "mcp":
    print(f"\n{'Tous les scénarios sont conformes.' if not failures else f'{failures} écart(s) !'}")
sys.exit(1 if failures else 0)
