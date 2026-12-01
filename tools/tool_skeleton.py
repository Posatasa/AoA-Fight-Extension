"""
AoA 矿物工具换色骨架生成器
==========================

思路（用户要求）：
  * 木柄 / 深色轮廓 -> 原样保留，永不改色
  * 钻石（浅蓝青）部分 -> 抠成「遮罩」，日后只填颜色

产物（每个工具一组，放在 tools/skeletons/）：
  <tool>_base.png   骨架：木柄 + 轮廓，钻石部分为透明
  <tool>_mask.png   遮罩：钻石部分的明度（灰度），用于保留立体感

填充：
  fill(base, mask, theme) -> 成品
      out = theme * (SHADOW + (1 - SHADOW) * mask_luma)
"""

import os

import colorsys

import numpy as np
from PIL import Image

SRC = r"C:\Users\admin\Documents\GitHub\.cache\diamond_tools"
OUT = r"C:\Users\admin\Documents\GitHub\armor-trans-table\tools\skeletons"

# 钻石部分的明度阈值：
#   v >= CUT_MIN  -> 算「浅蓝主体」，抠掉并可换色
#   v <  CUT_MIN  -> 算「深色轮廓」，保留
CUT_MIN = 0.40

# 填充时暗部下限，避免纯黑
SHADOW = 0.45


def classify(r, g, b):
    """返回 'D'（钻石/青蓝）或 'K'（保留：木柄/轮廓/中性）。"""
    h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
    if s < 0.15:
        return "K"
    hue = h * 360.0
    return "D" if 120.0 < hue < 210.0 else "K"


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
            if classify(r, g, b) != "D":
                continue
            v = max(r, g, b) / 255.0
            if v < CUT_MIN:
                # 深色轮廓留在骨架上
                continue
            # 从骨架里挖掉
            base[y, x] = [0, 0, 0, 0]
            # 遮罩记录明度（灰度 + 不透明）
            luma = int(round(v * 255.0))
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
            # 用遮罩的明度还原原图的 5 级明暗
            luma = mask[y, x, 0] / 255.0
            strength = SHADOW + (1.0 - SHADOW) * luma
            out[y, x] = [th[0] * strength, th[1] * strength, th[2] * strength, 255]
    Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), "RGBA").save(out_path)


def main():
    os.makedirs(OUT, exist_ok=True)
    for tool in ("pickaxe", "axe", "sword", "hoe", "shovel"):
        src = os.path.join(SRC, "diamond_{}.png".format(tool))
        if not os.path.exists(src):
            continue
        build(src,
              os.path.join(OUT, "{}_base.png".format(tool)),
              os.path.join(OUT, "{}_mask.png".format(tool)))
        print("built skeleton:", tool)

    # 用褐铁色试填一把镐，验证效果
    fill(os.path.join(OUT, "pickaxe_base.png"),
         os.path.join(OUT, "pickaxe_mask.png"),
         os.path.join(OUT, "_preview_limonite_pickaxe.png"),
         (239, 145, 74))
    fill(os.path.join(OUT, "pickaxe_base.png"),
         os.path.join(OUT, "pickaxe_mask.png"),
         os.path.join(OUT, "_preview_amethyst_pickaxe.png"),
         (133, 0, 179))
    print("previews written")


if __name__ == "__main__":
    main()
