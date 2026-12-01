import zipfile
import io
import numpy as np
from PIL import Image

jar = r"C:\Users\admin\Documents\GitHub\.gradle-home\caches\forge_gradle\minecraft_repo\versions\1.16.5\client-extra.jar"
files = {
    "iron_layer_1": "assets/minecraft/textures/models/armor/iron_layer_1.png",
    "iron_layer_2": "assets/minecraft/textures/models/armor/iron_layer_2.png",
    "diamond_layer_1": "assets/minecraft/textures/models/armor/diamond_layer_1.png",
    "diamond_layer_2": "assets/minecraft/textures/models/armor/diamond_layer_2.png",
}

with zipfile.ZipFile(jar) as z:
    for name, path in files.items():
        data = z.read(path)
        im = Image.open(io.BytesIO(data)).convert("RGBA")
        a = np.array(im).astype(int)
        mask = a[:, :, 3] > 128
        px = a[mask][:, :3]
        keys, counts = np.unique(px, axis=0, return_counts=True)
        order = np.argsort(-counts)
        print("=== {} ({} pixels) ===".format(name, len(px)))
        for i in order[:10]:
            c = keys[i]
            print("  ({:3d},{:3d},{:3d}) x{}".format(c[0], c[1], c[2], counts[i]))
