import zipfile
import io
import numpy as np
from PIL import Image

jar = r"D:\ao0a\AoA3-1.16.5-3.6.11.jar"
items = {
    "limonite": "limonite_ingot",
    "rosite": "rosite_ingot",
    "jade": "jade",
    "amethyst": "amethyst",
    "sapphire": "sapphire",
}

with zipfile.ZipFile(jar) as z:
    for name, path in items.items():
        data = z.read("assets/aoa3/textures/item/{}.png".format(path))
        im = Image.open(io.BytesIO(data)).convert("RGBA")
        a = np.array(im).astype(int)
        mask = a[:, :, 3] > 128
        px = a[mask][:, :3]
        keys, counts = np.unique(px, axis=0, return_counts=True)
        order = np.argsort(-counts)
        print("=== {} ===".format(name))
        for i in order[:8]:
            c = keys[i]
            print("  ({:3d},{:3d},{:3d}) x{}".format(c[0], c[1], c[2], counts[i]))
