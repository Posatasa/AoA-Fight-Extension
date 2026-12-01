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
        a = np.array(im).astype(float)
        mask = a[:, :, 3] > 128
        px = a[mask][:, :3]
        mx = px.max(axis=1)
        mn = px.min(axis=1)
        sat = (mx - mn) / np.maximum(mx, 1.0)
        val = mx / 255.0
        # the lit body: reasonably saturated and not dark, not blown out
        keep = (sat > 0.3) & (val >= 0.55) & (val <= 0.98)
        body = px[keep]
        if len(body) < 4:
            body = px[val >= px[:, 0].max() * 0.7]
        c = body.mean(axis=0)
        print("{:10s} n={:3d} body=({:.0f},{:.0f},{:.0f})  # {:02x}{:02x}{:02x}".format(
            name, len(body), c[0], c[1], c[2], int(c[0]), int(c[1]), int(c[2])))
