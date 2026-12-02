#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AoA3 工具纹理重绘 · 第 4 步：校验 + 总览图

运行：python 04_verify.py
输出：output/_preview.png（与官方锚点并排的放大总览）、控制台校验报告

校验项：
1. 19 张文件齐全、16x16、RGBA；
2. 「手柄不变色」：工具头 mask 之外的像素与形状模板逐像素完全一致；
3. 头部像素全部来自该家族色阶，无模板残留色；
4. 与官方已有的褐铁/翡翠锄对比，报告像素差异与平均色差（风格校准参考）。
"""

import json
from math import ceil
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "_sources"
OUT = ROOT / "output"

TOOLS = ["pickaxe", "shovel", "axe", "hoe", "spear"]
FAMILIES = ["limonite", "jade", "amethyst", "sapphire", "rosite"]

TEMPLATES = {
    "pickaxe": ("v116_jade_pickaxe.png", "v116_limonite_pickaxe.png"),
    "shovel": ("v116_jade_shovel.png", "v116_limonite_shovel.png"),
    "axe": ("v116_jade_axe.png", "v116_limonite_axe.png"),
    "hoe": ("v121_jade_hoe.png", "v121_limonite_hoe.png"),
    "spear": ("spear_stone_spear.png", "spear_diamond_spear.png"),
}

SCALE, PAD, LABEL_H = 10, 10, 26
CELL_W = 16 * SCALE + 2 * PAD
CELL_H = 16 * SCALE + 2 * PAD + LABEL_H


def font(size):
    candidates = [
        "C:/Windows/Fonts/msyh.ttc",
        "C:/Windows/Fonts/consola.ttf",
        "C:/Windows/Fonts/arial.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    ]
    for p in candidates:
        if Path(p).is_file():
            try:
                return ImageFont.truetype(p, size)
            except OSError:
                continue
    return ImageFont.load_default()


def checker(size):
    im = Image.new("RGB", (16, 16))
    d = ImageDraw.Draw(im)
    for y in range(16):
        for x in range(16):
            d.point((x, y), fill=(214, 214, 214) if (x // 2 + y // 2) % 2 == 0 else (245, 245, 245))
    return im.resize((size, size), Image.NEAREST)


def px(path):
    return list(Image.open(path).convert("RGBA").getdata())


def mask_of(base, other):
    return {i for i in range(256) if base[i] != other[i]}


def preview():
    # 每行前 4 格：官方已有工具/锄作为风格参照；后 2 格：本次产出
    rows = [
        ("官方 + 褐铁产出", [
            (SRC / "v116_limonite_pickaxe.png", "OFF limonite_pickaxe"),
            (SRC / "v116_limonite_axe.png", "OFF limonite_axe"),
            (SRC / "v121_limonite_hoe.png", "OFF limonite_hoe"),
            (OUT / "limonite_hoe.png", "NEW limonite_hoe"),
            (OUT / "limonite_spear.png", "NEW limonite_spear"),
        ]),
        ("官方 + 翡翠产出", [
            (SRC / "v116_jade_pickaxe.png", "OFF jade_pickaxe"),
            (SRC / "v116_jade_axe.png", "OFF jade_axe"),
            (SRC / "v121_jade_hoe.png", "OFF jade_hoe"),
            (OUT / "jade_hoe.png", "NEW jade_hoe"),
            (OUT / "jade_spear.png", "NEW jade_spear"),
        ]),
    ]
    for fam in ["amethyst", "sapphire", "rosite"]:
        rows.append((fam + " 产出", [
            (OUT / "{}_{}.png".format(fam, t), "{} {}".format(fam, t)) for t in TOOLS
        ]))

    cols = 5
    canvas = Image.new("RGB", (cols * CELL_W, len(rows) * CELL_H + 30 * len(rows)), (250, 250, 250))
    draw = ImageDraw.Draw(canvas)
    f = font(13)
    ftitle = font(15)
    bg = checker(16 * SCALE)
    y0 = 0
    for title, items in rows:
        draw.text((PAD, y0 + 4), title, fill=(20, 20, 20), font=ftitle)
        y0 += 30
        for idx, (path, label) in enumerate(items):
            cx = (idx % cols) * CELL_W
            cy = y0 + (idx // cols) * CELL_H
            cell = bg.copy()
            im = Image.open(path).convert("RGBA")
            big = im.resize((16 * SCALE, 16 * SCALE), Image.NEAREST)
            cell.paste(big, (0, 0), big)
            canvas.paste(cell, (cx + PAD, cy + PAD))
            draw.text((cx + PAD, cy + PAD + 16 * SCALE + 4), label, fill=(25, 25, 25), font=f)
        y0 += ceil(len(items) / cols) * CELL_H
    path = OUT / "_preview.png"
    canvas.save(path)
    print("总览图: {}".format(path))


def main():
    palettes = json.loads((OUT / "_palettes.json").read_text(encoding="utf-8"))
    errors = []

    expected = []
    for fam in FAMILIES:
        tools = ["hoe", "spear"] if fam in ("limonite", "jade") else TOOLS
        expected += ["{}_{}.png".format(fam, t) for t in tools]

    # 1) 文件完整性
    for name in expected:
        p = OUT / name
        if not p.is_file():
            errors.append("缺少 {}".format(name))
            continue
        im = Image.open(p)
        if im.size != (16, 16) or im.mode != "RGBA":
            errors.append("{} 尺寸/模式异常: {} {}".format(name, im.size, im.mode))

    # 2)(3) 手柄一致性 + 头部颜色归属
    handle_checked = 0
    head_checked = 0
    for tool, (base_name, other_name) in TEMPLATES.items():
        base = px(SRC / base_name)
        other = px(SRC / other_name)
        mask = mask_of(base, other)
        for name in expected:
            if not name.endswith("_{}.png".format(tool)):
                continue
            fam = name.split("_")[0]
            ramp = {tuple(int(h[j : j + 2], 16) for j in (1, 3, 5))
                    for h in palettes[fam]["by_tool"][tool]["ramp"]}
            out = px(OUT / name)
            for i in range(256):
                if i in mask:
                    head_checked += 1
                    if out[i][3] >= 128 and out[i][:3] not in ramp:
                        errors.append("{} 头部残留非色阶颜色 @{}: {}".format(name, i, out[i]))
                else:
                    handle_checked += 1
                    if out[i] != base[i]:
                        errors.append("{} 手柄/透明区被改动 @{}: {} -> {}".format(name, i, base[i], out[i]))

    print("校验：{} 张文件，{} 个手柄像素、{} 个工具头像素".format(
        len(expected), handle_checked, head_checked))

    # 4) 与官方锄对比
    print("\n与官方锄的差异（校准参考，非错误）：")
    for fam in ["limonite", "jade"]:
        a = px(OUT / "{}_hoe.png".format(fam))
        b = px(SRC / "v121_{}_hoe.png".format(fam))
        diff = [i for i in range(256) if a[i] != b[i]]
        dist = sum(sum(abs(a[i][k] - b[i][k]) for k in range(3)) for i in diff)
        mean = dist / (3 * len(diff)) if diff else 0.0
        print("  {:<10} 差异像素 {:>3}/256  平均通道色差 {:.1f}".format(fam, len(diff), mean))

    preview()

    if errors:
        print("\n校验失败 {} 项：".format(len(errors)))
        for e in errors[:20]:
            print("  - " + e)
        raise SystemExit(1)
    print("\n校验通过：手柄像素 100% 未改动，工具头像素 100% 来自材料色阶。")


if __name__ == "__main__":
    main()
