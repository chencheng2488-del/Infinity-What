#!/usr/bin/env python3
"""Automated 2.3.0 governance smoke test for one version project.

Example:
  python tools/verify-governance-server.py \
    --project "core/Forge Ver/1.20.1" --port 25611 --rcon-port 25612 \
    --java-home "D:\\Java\\jdk 17"

The project must already be built. The script starts runServer, waits for
"Done (", drives RCON commands, asserts the governance output, and stops it.
It intentionally checks the default-off behaviour, so the run config must have
dedicatedServerInfinite=false and an empty dimension blacklist.
"""
import argparse
import os
import re
import socket
import struct
import subprocess
import sys
import time
from pathlib import Path


def rcon_packet(request_id, packet_type, body):
    payload = struct.pack("<ii", request_id, packet_type) + body.encode("utf-8") + b"\0\0"
    return struct.pack("<i", len(payload)) + payload


def rcon_read(sock):
    raw = sock.recv(4)
    if len(raw) != 4:
        raise RuntimeError("RCON connection closed")
    length = struct.unpack("<i", raw)[0]
    data = b""
    while len(data) < length:
        chunk = sock.recv(length - len(data))
        if not chunk:
            raise RuntimeError("RCON connection closed")
        data += chunk
    return data[8:-2].decode("utf-8", "replace")


def rcon(port, password, command):
    with socket.create_connection(("127.0.0.1", port), timeout=10) as sock:
        sock.sendall(rcon_packet(1, 3, password))
        rcon_read(sock)
        sock.sendall(rcon_packet(2, 2, command))
        return rcon_read(sock)


def wait_for_done(log_path, timeout):
    deadline = time.time() + timeout
    while time.time() < deadline:
        if log_path.is_file():
            text = log_path.read_text(encoding="utf-8", errors="replace")
            if "Done (" in text:
                return True
            if "Exception in server tick loop" in text or "Failed to start the minecraft server" in text:
                return False
        time.sleep(2)
    return False


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True)
    parser.add_argument("--port", type=int, required=True)
    parser.add_argument("--rcon-port", type=int, required=True)
    parser.add_argument("--rcon-password", default="topolibtest")
    parser.add_argument("--java-home", required=True)
    parser.add_argument("--timeout", type=int, default=180)
    args = parser.parse_args()

    project = Path(args.project).resolve()
    if not project.is_dir():
        print(f"FAIL: project not found: {project}")
        return 2

    config = project / "run" / "config" / "infwhat.toml"
    if not config.is_file():
        print(f"FAIL: missing config (start the server once first): {config}")
        return 2
    config_text = config.read_text(encoding="utf-8", errors="replace")
    if not re.search(r"^\s*dedicatedServerInfinite\s*=\s*false\s*$", config_text, re.M):
        print("FAIL: test requires dedicatedServerInfinite=false in " + str(config))
        return 2
    if not re.search(r"^\s*dimensionBlacklist\s*=\s*\[\s*\]\s*$", config_text, re.M):
        print("FAIL: test requires an empty dimensionBlacklist in " + str(config))
        return 2

    # The server port must match the run directory's server.properties.
    props = project / "run" / "server.properties"
    if not props.is_file():
        print("FAIL: missing run/server.properties")
        return 2
    props_text = props.read_text(encoding="utf-8", errors="replace")
    props_text = re.sub(r"^server-port=.*$", f"server-port={args.port}", props_text, flags=re.M)
    props_text = re.sub(r"^rcon.port=.*$", f"rcon.port={args.rcon_port}", props_text, flags=re.M)
    props_text = re.sub(r"^enable-rcon=.*$", "enable-rcon=true", props_text, flags=re.M)
    props.write_text(props_text, encoding="ascii")

    log_path = project / "run-server-verify.log"
    if log_path.exists():
        log_path.unlink()
    log = log_path.open("w", encoding="utf-8", errors="replace")
    env = dict(os.environ)
    env["JAVA_HOME"] = args.java_home
    env["GRADLE_OPTS"] = "-Dnet.minecraftforge.gradle.check.certs=false"
    proc = subprocess.Popen(
        [str(project / "gradlew.bat"), "--no-daemon", "runServer", "--console=plain"],
        cwd=str(project), stdout=log, stderr=subprocess.STDOUT, env=env,
    )

    failures = []
    try:
        if not wait_for_done(log_path, args.timeout):
            print("FAIL: server did not reach Done")
            return 1
        time.sleep(2)

        checks = [
            ("stats", "infwhat stats", "dedicatedInfinite=false"),
            ("forceload", "forceload add 0 0", ""),
            ("place", "setblock 0 100 0 infwhat:inf_item_generator", ""),
            ("merge", 'data merge block 0 100 0 {Item:{id:"minecraft:stone",Count:1b},InfiniteMode:1b}', ""),
            ("inspect", "infwhat inspect 0 100 0", "infinite=false"),
            ("forceoff-on", "infwhat forceoff", "forceOff=true"),
            ("forceoff-stats", "infwhat stats", "forceOff=true"),
            ("forceoff-off", "infwhat forceoff", "forceOff=false"),
        ]
        for name, command, expected in checks:
            response = rcon(args.rcon_port, args.rcon_password, command)
            ok = expected in response if expected else True
            print(f"{'PASS' if ok else 'FAIL'} {name}: {response.strip()}")
            if not ok:
                failures.append(name)
        rcon(args.rcon_port, args.rcon_password, "stop")
    finally:
        try:
            proc.wait(timeout=30)
        except subprocess.TimeoutExpired:
            proc.kill()
        log.close()

    if failures:
        print("RESULT: FAIL " + ", ".join(failures))
        return 1
    print("RESULT: PASS")
    return 0


if __name__ == "__main__":
    sys.exit(main())
