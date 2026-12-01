import zipfile
import io
import numpy as np
from PIL import Image

jar = r"D:\ao0a\AoA3-1.16.5-3.6.11.jar"
items = {"limonite": "limonite_ingot", "rosite": "rosite_ingot"}

with zipfile.ZipFile(jar) as z:
    for name, path in items.items():
        data = z.read("assets/aoa3/textures/item/{}.png".format(path))
        im = Image.open(io.BytesIO(data)).convert("RGBA")
        a = np.array(im).astype(int)
        print("=== {} (hex: RRGGBB, alpha) ===".format(name))
        print("     " + " ".join("{:6d}".format(x) for x in range(16)))
        for y in range(16):
            row = []
            for x in range(16):
                r, g, b, al = a[y, x]
                if al < 128:
                    row.append("   .  ")
                else:
                    row.append("{:02x}{:02x}{:02x}".format(r, g, b))
            print("y{:2d}: ".format(y) + " ".join(row))
