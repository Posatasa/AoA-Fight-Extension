"""
为 5 种 AoA 矿物生成全套工具纹理（镐/斧/锹/剑/锄，共 25 张）。

技术路线（参考新版 AoA3 的 limonite / jade 套件）：
  * 骨架来自原版钻石工具，只把「工具头」抠成遮罩，木柄保持原样
  * 填充时不再用 5 级量化，而是按遮罩明度做连续映射：
        strength = DARK + (LIGHT - DARK) * luma
    这样能复现新版那种 8~10 级的细腻渐变
  * 木柄的 4 个确切颜色原样保留

输出到 src/main/resources/assets/afe/textures/item/<material>_<tool>.png
"""

import os

import numpy as np
from PIL import Image

VANILLA = r"C:\Users\admin\Documents\GitHub\.cache\vanilla_tools"
OUT = r"C:\Users\admin\Documents\GitHub\armor-trans-table\src\main\resources\assets\afe\textures\item"

TOOLS = ("pickaxe", "axe", "shovel", "sword", "hoe")

MATERIALS = {
    "limonite": (239, 145, 74),
    "rosite": (244, 108, 90),
    "amethyst": (133, 0, 179),
    "jade": (98, 170, 71),
    "sapphire": (60, 42, 200),
}

# 木柄的 4 个确切颜色（原版所有工具共用），命中即原样保留
WOOD_COLORS = {
    (0x28, 0x1e, 0x0b),
    (0x49, 0x36, 0x15),
    (0x68, 0x4e, 0x1e),
    (0x89, 0x67, 0x27),
}

# 明暗映射范围：暗部到主题色 0.10 倍（还原深色轮廓），亮部到 1.0
DARK_STRENGTH = 0.10
LIGHT_STRENGTH = 1.0


def is_wood(r, g, b):
    return (int(r), int(g), int(b)) in WOOD_COLORS


def recolor(src_path, out_path, theme):
    rgba = np.array(Image.open(src_path).convert("RGBA")).astype(float)
    h, w = rgba.shape[0], rgba.shape[1]
    out = rgba.copy()
    th = np.array(theme, dtype=float)

    for y in range(h):
        for x in range(w):
            r, g, b, a = rgba[y, x]
            if a < 128:
                continue
            if is_wood(r, g, b):
                continue  # 木柄永不变色
            luma = max(r, g, b) / 255.0
            strength = DARK_STRENGTH + (LIGHT_STRENGTH - DARK_STRENGTH) * luma
            out[y, x] = [min(255.0, th[0] * strength),
                         min(255.0, th[1] * strength),
                         min(255.0, th[2] * strength), 255]

    Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA").save(out_path)


def main():
    os.makedirs(OUT, exist_ok=True)
    made = 0
    for material, theme in MATERIALS.items():
        for tool in TOOLS:
            src = os.path.join(VANILLA, "diamond_{}.png".format(tool))
            if not os.path.exists(src):
                print("MISSING SOURCE", tool)
                continue
            dst = os.path.join(OUT, "{}_{}.png".format(material, tool))
            recolor(src, dst, theme)
            made += 1
    print("generated", made, "tool textures")


if __name__ == "__main__":
    main()
