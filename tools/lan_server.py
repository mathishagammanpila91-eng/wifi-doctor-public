#!/usr/bin/env python3
"""Wi-Fi Doctor companion local-only bounded transfer responder (MIT OR Apache-2.0)."""
import argparse
import ipaddress
import secrets
import socket
import time
import hmac

PORT = 8765
MIN_BYTES = 2 * 1024 * 1024
MAX_BYTES = 16 * 1024 * 1024
BLOCK = bytes(32768)
PRIVATE = tuple(ipaddress.ip_network(x) for x in ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16"))

def private_ipv4(host):
    try:
        ip = ipaddress.IPv4Address(host)
        return any(ip in route for route in PRIVATE)
    except ValueError:
        return False

def handle(client, token):
    """Read one request, transfer only generated zeros or discard data, and close."""
    deadline = time.monotonic() + 20
    client.settimeout(4)
    try:
        header = bytearray()
        while len(header) < 80:
            if time.monotonic() >= deadline:
                raise TimeoutError()
            ch = client.recv(1)
            if not ch:
                return
            if ch == b"\n":
                break
            header.extend(ch)
        else:
            raise ValueError()
        version, pairing, operation, count = header.decode("ascii").split(" ")
        if version != "WFD1" or not hmac.compare_digest(token, pairing) or operation not in ("U", "D") or not count.isascii() or not count.isdecimal():
            raise ValueError()
        size = int(count)
        if not MIN_BYTES <= size <= MAX_BYTES:
            raise ValueError()
        client.sendall(b"K")
        done = 0
        while done < size:
            left = deadline - time.monotonic()
            if left <= 0:
                return
            client.settimeout(min(4, left))
            wanted = min(len(BLOCK), size - done)
            if operation == "D":
                client.sendall(BLOCK[:wanted])
                done += wanted
            else:
                data = client.recv(wanted)
                if not data:
                    return
                done += len(data)
        if operation == "U":
            client.sendall(b"K")
    except (ValueError, UnicodeError):
        try:
            client.sendall(b"E")
        except OSError:
            pass
    except OSError:
        pass

def main():
    parser = argparse.ArgumentParser(description="Private LAN test server. Never forward its port through a router.")
    parser.add_argument("--bind", required=True, help="PC's own RFC1918 private IPv4 address, e.g. 192.168.1.20")
    args = parser.parse_args()
    if not private_ipv4(args.bind):
        parser.error("Use the PC's own RFC1918 private IPv4 address (not 0.0.0.0, loopback or public IP).")
    token = secrets.token_hex(4)
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as server:
        server.bind((args.bind, PORT))
        server.listen(1)
        print(f"Wi-Fi Doctor LAN server at {args.bind}:{PORT}\nSession pairing code: {token}\nOnly run on trusted Wi-Fi. Press Ctrl+C to stop.", flush=True)
        try:
            while True:
                peer, address = server.accept()
                with peer:
                    if private_ipv4(address[0]):
                        handle(peer, token)
        except KeyboardInterrupt:
            print("\nServer stopped.")
if __name__ == "__main__":
    main()
