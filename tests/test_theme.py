from pathlib import Path
import re, unittest

ROOT = Path(__file__).resolve().parents[1]
MAIN = (ROOT / "src/com/vector/wifidoctor/MainActivity.java").read_text()
SPEED = (ROOT / "src/com/vector/wifidoctor/SpeedScreen.java").read_text()
STYLE = (ROOT / "res/values/styles.xml").read_text()
ICON = (ROOT / "res/drawable/ic_wifi.xml").read_text()

def rgb(n):
    return [(n >> shift & 255) / 255 for shift in (16, 8, 0)]
def lum(n):
    return sum(x*y for x,y in zip((v/12.92 if v<=.04045 else ((v+.055)/1.055)**2.4 for v in rgb(n)), (.2126,.7152,.0722)))
def contrast(a,b):
    hi,lo=sorted((lum(a),lum(b)),reverse=True)
    return (hi+.05)/(lo+.05)
def swatch(name):
    return int(re.search(r'\b'+name+r'=0x([0-9A-Fa-f]{8})',MAIN).group(1),16)

class ThemeTests(unittest.TestCase):
    def test_reference_colours_and_native_accent(self):
        self.assertEqual(swatch("BLUE"),0xFF033236)
        self.assertEqual(swatch("WHITE"),0xFFFFFFFF)
        self.assertEqual(swatch("BG"),0xFFF6F6F6)
        self.assertIn("#033236",STYLE)
        self.assertIn("#033236",ICON)
    def test_readable_text_on_cards_and_filled_buttons(self):
        for fore,back in [("INK","WHITE"),("MUTED","WHITE"),("MUTED","BG"),("WHITE","BLUE"),("BLUE","PALE"),("INK","PALE")]:
            with self.subTest(fore=fore,back=back):
                self.assertGreaterEqual(contrast(swatch(fore),swatch(back)),4.5)
    def test_mint_canvas_and_pill_navigation(self):
        self.assertIn("root.setBackground(pageGradient())",MAIN)
        self.assertIn("nav.setBackground(bg(BLUE,32))",MAIN)
        self.assertIn("if(i==tab)n.setBackground(bg(WHITE,24))",MAIN)
        self.assertIn("i==tab?BLUE:NAV_TEXT",MAIN)
        self.assertIn("Home\",\"Diag\",\"Rooms\",\"History\",\"Router\",\"Speed",MAIN)
    def test_existing_speed_and_router_entrypoints_kept(self):
        self.assertIn('RouterConfigScreen.render(this,body);settings();TopologyScreen.render',MAIN)
        self.assertIn('action=a.button("Start test",true,this::confirm)',SPEED)
        self.assertIn('down=metricCard(boxes,"↓ Download");up=metricCard(boxes,"↑ Upload")',SPEED)
        self.assertIn('acknowledged-post-chunks-v2',SPEED)
        self.assertIn('meter=new Meter()',SPEED)

if __name__ == "__main__":
    unittest.main()
