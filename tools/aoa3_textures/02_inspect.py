#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AoA3 工具纹理重绘 · 第 2 步：生成放大对比图，供人工/AI 复核风格

运行：python 02_inspect.py
依赖：Pillow（仅本步需要）
输出：_inspect/01_anchors.png, 02_oldstyle.png, 03_hoes_spears.png
"""

from math import ceil
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "_sources"
OUT = ROOT / "_inspect"
OUT.mkdir(exist_ok=True)

SCALE = 10
PAD = 10
LABEL_H = 26
CELL_W = 16 * SCALE + 2 * PAD
CELL_H = 16 * SCALE + 2 * PAD + LABEL_H


def font(size):
    candidates = [
        "C:/Windows/Fonts/msyh.ttc",
        "C:/Windows/Fonts/consola.ttf",
        "C:/Windows/Fonts/arial.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    ]
    for path in candidates:
        if Path(path).is_file():
            try:
                return ImageFont.truetype(path, size)
            except OSError:
                continue
    return ImageFont.load_default()


def checker(size):
    """2px 棋盘底，放大后作为透明区背景。"""
    im = Image.new("RGB", (16, 16))
    d = ImageDraw.Draw(im)
    for y in range(16):
        for x in range(16):
            d.point((x, y), fill=(214, 214, 214) if (x // 2 + y // 2) % 2 == 0 else (245, 245, 245))
    return im.resize((size, size), Image.NEAREST)


def sheet(items, filename, cols=4):
    rows = ceil(len(items) / cols)
    canvas = Image.new("RGB", (cols * CELL_W, rows * CELL_H), (250, 250, 250))
    draw = ImageDraw.Draw(canvas)
    bg = checker(16 * SCALE)
    f = font(13)
    for i, (filename_src, label) in enumerate(items):
        cx = (i % cols) * CELL_W
        cy = (i // cols) * CELL_H
        cell = bg.copy()
        im = Image.open(SRC / filename_src).convert("RGBA")
        if im.size != (16, 16):
            im = im.resize((16, 16), Image.NEAREST)
        big = im.resize((16 * SCALE, 16 * SCALE), Image.NEAREST)
        cell.paste(big, (0, 0), big)
        canvas.paste(cell, (cx + PAD, cy + PAD))
        draw.text((cx + PAD, cy + PAD + 16 * SCALE + 4), label, fill=(25, 25, 25), font=f)
    path = OUT / filename
    canvas.save(path)
    print("{}  ({} items)".format(path, len(items)))


def main():
    # 材料锚点 + 新风格工具（1.16.5）+ 1.21.1 同款对照
    sheet(
        [
            ("v116_limonite_ingot.png", "v116 limonite_ingot"),
            ("v116_rosite_ingot.png", "v116 rosite_ingot"),
            ("v116_jade.png", "v116 jade (gem)"),
            ("v116_sapphire.png", "v116 sapphire (gem)"),
            ("v116_amethyst.png", "v116 amethyst (gem)"),
            ("v116_limonite_pickaxe.png", "v116 limonite_pickaxe"),
            ("v116_limonite_shovel.png", "v116 limonite_shovel"),
            ("v116_limonite_axe.png", "v116 limonite_axe"),
            ("v116_jade_pickaxe.png", "v116 jade_pickaxe"),
            ("v116_jade_shovel.png", "v116 jade_shovel"),
            ("v116_jade_axe.png", "v116 jade_axe"),
            ("v121_limonite_pickaxe.png", "v121 limonite_pickaxe"),
            ("v121_jade_pickaxe.png", "v121 jade_pickaxe"),
            ("v121_limonite_axe.png", "v121 limonite_axe"),
            ("v121_jade_axe.png", "v121 jade_axe"),
            ("v116_limonite_ingot.png", "v116 limonite (again)"),
        ],
        "01_anchors.png",
    )

    # 旧风格三家族，用于确认需要重画的对象
    old = []
    for fam in ["amethyst", "sapphire", "rosite"]:
        for tool in ["pickaxe", "shovel", "axe"]:
            old.append(("v116_{}_{}.png".format(fam, tool), "v116 {}_{}".format(fam, tool)))
    old.append(("v116_limonite_pickaxe.png", "NEW limonite_pickaxe"))
    old.append(("v116_jade_pickaxe.png", "NEW jade_pickaxe"))
    sheet(old, "02_oldstyle.png")

    # 锄与矛轮廓
    hoes_spears = [
        ("v121_limonite_hoe.png", "v121 limonite_hoe"),
        ("v121_jade_hoe.png", "v121 jade_hoe"),
        ("v121_emberstone_hoe.png", "v121 emberstone_hoe"),
    ]
    for s in ["wooden", "stone", "iron", "golden", "diamond", "netherite"]:
        hoes_spears.append(("spear_{}_spear.png".format(s), "spear {}_spear".format(s)))
    sheet(hoes_spears, "03_hoes_spears.png", cols=3)


if __name__ == "__main__":
    main()
