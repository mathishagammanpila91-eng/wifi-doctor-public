# Private LAN test and path analyser

A LAN test compares the data transfer between your phone and your own computer, bypassing the internet speed-test service. A PC connected by Ethernet is preferable to a second Wi-Fi device.

1. On the computer, install Python 3 if not already present. Download the repository's `tools/lan_server.py`.
2. Find your own PC's private IPv4 address (Windows: `ipconfig` in Command Prompt). On a trusted home network, run `python tools/lan_server.py --bind 192.168.1.20`, replacing the sample address with your PC's actual private IPv4 address.
3. If prompted by the firewall, allow the process **only on private networks**. Do not disable your firewall or forward port 8765 to the internet.
4. In Wi-Fi Doctor, enter that same private IPv4 and the server's random session pairing code. Tap Start LAN transfer test. 8 MiB are transferred each way, within a 20-second timeout per direction.
5. Stop the server with Ctrl+C after testing.

The companion accepts only fixed, bounded upload/download requests, exchanges generated dummy bytes and discards received bytes, authenticates the session code, and binds to a specified private interface. It never reads, writes, or shares your files. It is not encrypted; use only a trusted home network and do not reuse the pairing code elsewhere.

The path analyser shows the measured Wi-Fi RSSI, local gateway TCP response, system DNS lookup and remote HTTPS response from the most recent Wi-Fi speed test. They are separate probes, not actual traceroute hops. No fault attribution is certain. A slow local test can also reflect the test computer, adapter, Ethernet connection, or competing traffic.
