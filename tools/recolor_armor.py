import zipfile
import io
import os
import numpy as np
from PIL import Image

jar = r"C:\Users\admin\Documents\GitHub\.gradle-home\caches\forge_gradle\minecraft_repo\versions\1.16.5\client-extra.jar"
root = r"C:\Users\admin\Documents\GitHub\armor-trans-table\src\main\resources\assets\afe"
armor_dir = os.path.join(root, "textures", "models", "armor")
item_dir = os.path.join(root, "textures", "item")

sets = {
    "limonite": ("iron", (239, 145, 74)),
    "rosite": ("iron", (244, 108, 90)),
    "jade": ("diamond", (98, 170, 71)),
    "amethyst": ("diamond", (133, 0, 179)),
    "sapphire": ("diamond", (60, 42, 200)),
}
pieces = ("helmet", "chestplate", "leggings", "boots")


def recolor(data, tint, shadow_f, highlight_f):
    """
    Learn the vanilla texture's per-pixel shading, then rebuild each pixel from a palette derived
    from the theme colour. shadow_f/highlight_f set how far the darks/lights are pushed.
    """
    im = Image.open(io.BytesIO(data)).convert("RGBA")
    a = np.array(im).astype(float)
    rgb = a[:, :, :3]
    mask = a[:, :, 3] > 128
    lum = rgb[:, :, 0] * 0.299 + rgb[:, :, 1] * 0.587 + rgb[:, :, 2] * 0.114
    if mask.sum() == 0:
        return im
    lo = lum[mask].min()
    hi = lum[mask].max()
    t = np.clip((lum - lo) / max(hi - lo, 1.0), 0.0, 1.0)

    theme = np.array(tint, dtype=float)
    shadow = theme * shadow_f
    highlight = theme + (255.0 - theme) * highlight_f

    out = np.zeros_like(rgb)
    for y in range(rgb.shape[0]):
        for x in range(rgb.shape[1]):
            tt = t[y, x]
            if tt < 0.5:
                c = shadow + (theme - shadow) * (tt / 0.5)
            else:
                c = theme + (highlight - theme) * ((tt - 0.5) / 0.5)
            out[y, x] = c
    a[:, :, :3] = np.clip(out, 0.0, 255.0)
    return Image.fromarray(a.astype(np.uint8), "RGBA")


with zipfile.ZipFile(jar) as z:
    for name, (base, tint) in sets.items():
        for layer in (1, 2):
            data = z.read("assets/minecraft/textures/models/armor/{}_layer_{}.png".format(base, layer))
            # armor layers are already bright and flat: keep them softer
            recolor(data, tint, 0.72, 0.22).save(os.path.join(armor_dir, "{}_layer_{}.png".format(name, layer)))
        for piece in pieces:
            data = z.read("assets/minecraft/textures/item/{}_{}.png".format(base, piece))
            # icons have a dark outline; push darks down and lights up for readability
            recolor(data, tint, 0.22, 0.80).save(os.path.join(item_dir, "{}_{}.png".format(name, piece)))

print("done")
