#!/usr/bin/env python3
"""Exercise a running PostgreSQL + Axon Server deployment using only Python's standard library."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timezone
from decimal import Decimal
import json
from pathlib import Path
import threading
import time
from urllib.error import HTTPError
from urllib.request import Request, urlopen


def run(base):
    checks = []

    def request(path, method="GET", payload=None, expected=200):
        body = None if payload is None else json.dumps(payload).encode()
        req = Request(base + path, data=body, method=method, headers={"Content-Type": "application/json"})
        try:
            response = urlopen(req, timeout=15)
        except HTTPError as error:
            response = error
        with response:
            raw = response.read().decode()
            assert response.status == expected, (method, path, response.status, raw)
            return json.loads(raw, parse_float=Decimal) if raw else None

    def wait_statement(account_id, predicate):
        deadline = time.monotonic() + 20
        while time.monotonic() < deadline:
            try:
                value = request(f"/queries/accounts/{account_id}/statement")
                if predicate(value):
                    return value
            except AssertionError:
                pass
            time.sleep(0.2)
        raise AssertionError(f"Projection did not catch up for {account_id}")

    def record(label):
        checks.append(label)
        print("PASS", label, flush=True)

    assert request("/actuator/health")["status"] == "UP"
    assert "/commands/accounts" in request("/v3/api-docs")["paths"]
    record("Application health and OpenAPI")
    account_id = request("/commands/accounts", "POST", {"initialBalance": "1000.00", "currency": "MAD"}, 201)["id"]
    command = f"/commands/accounts/{account_id}"
    wait_statement(account_id, lambda s: s["account"]["status"] == "ACTIVE")
    record("Account creation and automatic activation")
    request(command + "/credit", "POST", {"amount": "250.50"}, 204)
    wait_statement(account_id, lambda s: len(s["operations"]) == 1)

    received, stream_errors = [], []
    history_received, live_received = threading.Event(), threading.Event()

    def watch():
        try:
            with urlopen(base + f"/queries/accounts/{account_id}/watch", timeout=20) as response:
                assert response.headers.get_content_type() == "text/event-stream"
                for line in response:
                    if line.startswith(b"data:"):
                        operation = json.loads(line[5:], parse_float=Decimal)
                        assert operation["accountId"] == account_id
                        received.append(operation)
                        history_received.set()
                        if operation["type"] == "DEBIT":
                            live_received.set()
                            return
        except Exception as error:
            stream_errors.append(str(error))
            history_received.set()
            live_received.set()

    reader = threading.Thread(target=watch, daemon=True)
    reader.start()
    assert history_received.wait(15), "SSE did not send existing history"
    assert not stream_errors, stream_errors
    other_id = request("/commands/accounts", "POST", {"initialBalance": 0, "currency": "EUR"}, 201)["id"]
    request(f"/commands/accounts/{other_id}/credit", "POST", {"amount": 999}, 204)
    request(command + "/debit", "POST", {"amount": "125.25"}, 204)
    assert live_received.wait(15), "SSE did not send the new debit"
    assert not stream_errors, stream_errors
    assert [item["type"] for item in received] == ["CREDIT", "DEBIT"], received
    assert Decimal(received[-1]["balanceAfter"]) == Decimal("1125.25")
    record("SSE initial history, live debit, and filtering by account")
    statement = wait_statement(account_id, lambda s: len(s["operations"]) == 2)
    assert Decimal(statement["account"]["balance"]) == Decimal("1125.25")
    record("Credit/debit projection and ordered statement")

    request(command + "/debit", "POST", {"amount": 99999}, 400)
    for amount in ("0", "-1", "0.001", "100000000000000000.00"):
        request(command + "/credit", "POST", {"amount": amount}, 400)
    request(command + "/status", "PATCH", {"status": "CREATED"}, 400)
    request("/commands/accounts", "POST", {"initialBalance": -1, "currency": "MAD"}, 400)
    request("/commands/accounts", "POST", {"initialBalance": 0, "currency": "ABC"}, 400)
    record("Overdraft, amount precision, currency, and status validation")
    request(command + "/status", "PATCH", {"status": "SUSPENDED"}, 204)
    request(command + "/credit", "POST", {"amount": 1}, 400)
    request(command + "/debit", "POST", {"amount": 1}, 400)
    wait_statement(account_id, lambda s: s["account"]["status"] == "SUSPENDED")
    request(command + "/status", "PATCH", {"status": "ACTIVE"}, 204)
    record("Suspension blocks writes and reactivation succeeds")
    request("/queries/accounts/missing/statement", expected=404)
    request("/commands/accounts/missing/debit", "POST", {"amount": 1}, 404)
    record("Missing accounts return HTTP 404")

    race_id = request("/commands/accounts", "POST", {"initialBalance": 150, "currency": "MAD"}, 201)["id"]

    def debit_once(_):
        req = Request(base + f"/commands/accounts/{race_id}/debit", data=b'{"amount":100}',
                      headers={"Content-Type": "application/json"}, method="POST")
        try:
            with urlopen(req, timeout=15) as response:
                return response.status
        except HTTPError as error:
            error.close()
            return error.code

    with ThreadPoolExecutor(max_workers=2) as pool:
        statuses = sorted(pool.map(debit_once, range(2)))
    assert statuses == [204, 400], statuses
    race = wait_statement(race_id, lambda s: len(s["operations"]) == 1)
    assert Decimal(race["account"]["balance"]) == Decimal("50.00")
    record("Concurrent debits cannot overdraw the account")
    statement = wait_statement(account_id, lambda s: s["account"]["status"] == "ACTIVE")
    assert len(statement["operations"]) == 2, "Rejected commands must not produce operations"
    assert Decimal(statement["account"]["balance"]) == Decimal("1125.25")
    record("Rejected commands leave balance and history unchanged")
    return {"testedAt": datetime.now(timezone.utc).isoformat(), "baseUrl": base,
            "accountId": account_id, "checks": checks, "sseOperations": received, "statement": statement}


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://localhost:8080")
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    report = run(args.base_url.rstrip("/"))
    if args.output:
        args.output.write_text(json.dumps(report, indent=2, default=str) + "\n")
    print(f"All {len(report['checks'])} checks passed. Account: {report['accountId']}")
