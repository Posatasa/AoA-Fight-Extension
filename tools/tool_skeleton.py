"""
AoA 矿物工具换色骨架生成器
==========================

对比原版各材质工具的调色板后确认的规律：
  * 木柄：所有材质完全相同（4 级明度 0.16 / 0.29 / 0.41 / 0.54），永不改色
  * 头部：整块都是材质本色，包含最暗的两级（同色相深色轮廓，约亮部的 0.1~0.2 倍）
    钻石 0.15/0.25/0.70/0.78/0.92，铁 0.09/0.27/0.76/0.85/1.00，石 0.09/0.29/0.50/0.54/0.60
    三者像素数完全相同（37），说明是同形状、5 级明度的一一对应关系

因此骨架 = 木柄 + 空出的头部；遮罩 = 头部 5 级明度。
填充时按明度还原成主题色的深浅（含深色轮廓），与木柄组合即为成品。

产物（每个工具一组，放在 tools/skeletons/）：
  <tool>_base.png   骨架：只有木柄，头部透明
  <tool>_mask.png   遮罩：头部的明度（灰度）
"""

import os

import numpy as np
from PIL import Image

SRC = r"C:\Users\admin\Documents\GitHub\.cache\vanilla_tools"
OUT = r"C:\Users\admin\Documents\GitHub\armor-trans-table\tools\skeletons"

# 木柄的 4 个确切颜色（所有原版工具共用），命中即保留
WOOD_COLORS = {
    (0x28, 0x1e, 0x0b),
    (0x49, 0x36, 0x15),
    (0x68, 0x4e, 0x1e),
    (0x89, 0x67, 0x27),
}

# 明度 -> 主题色强度。暗部映射到 0.12（还原原版深色轮廓约 0.1~0.2 倍亮部），亮部到 1.0
DARK_STRENGTH = 0.12
LIGHT_STRENGTH = 1.0

TOOLS = ("pickaxe", "axe", "sword", "hoe", "shovel")


def is_wood(r, g, b):
    return (int(r), int(g), int(b)) in WOOD_COLORS


def build(src_path, base_path, mask_path):
    rgba = np.array(Image.open(src_path).convert("RGBA")).astype(float)
    h, w = rgba.shape[0], rgba.shape[1]

    base = rgba.copy()
    mask = np.zeros((h, w, 4), dtype=float)

    for y in range(h):
        for x in range(w):
            r, g, b, a = rgba[y, x]
            if a < 128:
                continue
            if is_wood(r, g, b):
                continue  # 木柄留在骨架上，永不变色
            # 头部：从骨架挖掉，明度写进遮罩
            base[y, x] = [0, 0, 0, 0]
            luma = int(round(max(r, g, b) / 255.0 * 255.0))
            mask[y, x] = [luma, luma, luma, 255]

    Image.fromarray(base.astype(np.uint8), "RGBA").save(base_path)
    Image.fromarray(mask.astype(np.uint8), "RGBA").save(mask_path)


def fill(base_path, mask_path, out_path, theme):
    base = np.array(Image.open(base_path).convert("RGBA")).astype(float)
    mask = np.array(Image.open(mask_path).convert("RGBA")).astype(float)
    out = base.copy()
    th = np.array(theme, dtype=float)

    for y in range(mask.shape[0]):
        for x in range(mask.shape[1]):
            if mask[y, x, 3] < 128:
                continue
            luma = mask[y, x, 0] / 255.0
            strength = DARK_STRENGTH + (LIGHT_STRENGTH - DARK_STRENGTH) * luma
            out[y, x] = [min(255.0, th[0] * strength),
                         min(255.0, th[1] * strength),
                         min(255.0, th[2] * strength), 255]
    Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA").save(out_path)


def main():
    os.makedirs(OUT, exist_ok=True)
    for tool in TOOLS:
        src = os.path.join(SRC, "diamond_{}.png".format(tool))
        if not os.path.exists(src):
            continue
        build(src,
              os.path.join(OUT, "{}_base.png".format(tool)),
              os.path.join(OUT, "{}_mask.png".format(tool)))
        print("built skeleton:", tool)

    themes = {
        "limonite": (239, 145, 74),
        "amethyst": (133, 0, 179),
        "jade": (98, 170, 71),
    }
    for name, theme in themes.items():
        fill(os.path.join(OUT, "pickaxe_base.png"),
             os.path.join(OUT, "pickaxe_mask.png"),
             os.path.join(OUT, "_preview_{}_pickaxe.png".format(name)),
             theme)
    print("previews written")


if __name__ == "__main__":
    main()
