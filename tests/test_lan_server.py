import importlib.util, pathlib, socket, threading, unittest
spec=importlib.util.spec_from_file_location("lan_server",pathlib.Path(__file__).resolve().parents[1]/"tools"/"lan_server.py")
mod=importlib.util.module_from_spec(spec)
spec.loader.exec_module(mod)
class ServerTest(unittest.TestCase):
    def session(self):
        peer,client=socket.socketpair()
        client.settimeout(3)
        def handle():
            with peer:
                mod.handle(peer, "a1b2c3d4")
        t=threading.Thread(target=handle,daemon=True);t.start()
        self.addCleanup(client.close)
        return client,t
    def test_reject_public_bind(self):
        for addr in ('0.0.0.0','127.0.0.1','8.8.8.8','192.168.1.001','::1'):
            self.assertFalse(mod.private_ipv4(addr))
        for addr in ('192.168.1.20','10.1.2.3','172.31.4.5'):
            self.assertTrue(mod.private_ipv4(addr))
    def test_upload(self):
        c,t=self.session(); c.sendall(b'WFD1 a1b2c3d4 U 2097152\n')
        self.assertEqual(c.recv(1),b'K')
        c.sendall(bytes(2097152))
        self.assertEqual(c.recv(1),b'K');t.join(2); self.assertFalse(t.is_alive())
    def test_download(self):
        c,t=self.session();c.sendall(b'WFD1 a1b2c3d4 D 2097152\n')
        self.assertEqual(c.recv(1),b'K')
        data=0
        while True:
            b=c.recv(65536)
            if not b: break
            data+=len(b)
        self.assertEqual(data,2097152); t.join(2)
    def test_invalid(self):
        for header in (b'WFD1 deadbeef U 2097152\n',b'WFD1 a1b2c3d4 D 16777217\n'):
            c,t=self.session();c.sendall(header);self.assertEqual(c.recv(1),b'E');t.join(2)
if __name__=='__main__':unittest.main()
