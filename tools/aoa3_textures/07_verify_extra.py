#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AoA3 工具/盔甲纹理重绘 · 第 7 步：校验新增产物 + 生成预览图

运行：python 07_verify_extra.py
输出：output/_preview_spears.png、_preview_armor.png、_preview_armor_layers.png
      控制台校验报告

校验项：
1. 资源包结构齐全：pack.mcmeta、贴图、模型 JSON、父模型；
2. 尺寸与模式：16x16 / 32x32 / 64x32，RGBA；
3. 手持矛：mask 外像素与 32x 模板逐像素一致（木杆不变色），
   mask 内像素全部来自该家族 7 级色阶；
4. 盔甲：alpha 通道与钻石模板完全一致（透明形状不变），
   不透明像素全部来自对应色阶；
5. 模型 JSON 内所有纹理 / 模型引用都能在资源包中找到对应文件。
"""

import json
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

from common import (
    FAMILIES,
    NAMESPACE,
    OUT,
    PACK,
    SRC,
    hexcolor,
    load,
    opaque_mask,
    ordered_colors,
    pixels,
)

ARMOR_PIECES = ["helmet", "chestplate", "leggings", "boots"]
LAYERS = ["layer_1", "layer_2"]
HAND_BASE = "spear_diamond_in_hand.png"
HAND_OTHER = "spear_stone_in_hand.png"


def read_px(path):
    """读取资源包内的 PNG（不经过 _sources）。"""
    return list(Image.open(path).convert("RGBA").getdata())


def font(size):
    for p in ["C:/Windows/Fonts/msyh.ttc", "C:/Windows/Fonts/consola.ttf", "C:/Windows/Fonts/arial.ttf"]:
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


def sheet(items, cols, filename, scale=8):
    """items: [(path, label)]，把不同尺寸贴图放大到 <=128 后居中显示。"""
    pad, label_h = 10, 24
    cw = 128 + 2 * pad
    ch = 128 + 2 * pad + label_h
    rows = (len(items) + cols - 1) // cols
    canvas = Image.new("RGB", (cols * cw, rows * ch), (250, 250, 250))
    draw = ImageDraw.Draw(canvas)
    f = font(12)
    bg = checker(128)
    for idx, (path, label) in enumerate(items):
        cx = (idx % cols) * cw
        cy = (idx // cols) * ch
        cell = bg.copy()
        im = Image.open(path).convert("RGBA")
        w, h = im.size
        big = im.resize((w * scale, h * scale), Image.NEAREST)
        if big.size[0] > 128 or big.size[1] > 128:
            big.thumbnail((128, 128), Image.NEAREST)
        ox = (128 - big.size[0]) // 2
        oy = (128 - big.size[1]) // 2
        cell.paste(big, (ox, oy), big)
        canvas.paste(cell, (cx + pad, cy + pad))
        draw.text((cx + pad, cy + pad + 128 + 3), label, fill=(25, 25, 25), font=f)
    out = OUT / filename
    canvas.save(out)
    print("预览图: {}".format(out))


def ramp_set(detail):
    return {tuple(int(h[j : j + 2], 16) for j in (1, 3, 5)) for h in detail["ramp"]}


def main():
    errors = []
    tex_item = PACK / "assets" / NAMESPACE / "textures/item"
    tex_armor = PACK / "assets" / NAMESPACE / "textures/models/armor"
    model_item = PACK / "assets" / NAMESPACE / "models/item"
    mc_model_item = PACK / "assets/minecraft/models/item"

    pal_hand = json.loads((OUT / "_palettes_spear_hand.json").read_text(encoding="utf-8"))
    pal_armor = json.loads((OUT / "_palettes_armor.json").read_text(encoding="utf-8"))

    # 1) 结构齐全
    required = [PACK / "pack.mcmeta", mc_model_item / "spear_in_hand.json"]
    for fam in FAMILIES:
        required += [
            tex_item / "{}_spear.png".format(fam),
            tex_item / "{}_spear_in_hand.png".format(fam),
            model_item / "{}_spear.json".format(fam),
            model_item / "{}_spear_in_hand.json".format(fam),
        ]
        required += [tex_item / "{}_{}.png".format(fam, p) for p in ARMOR_PIECES]
        required += [model_item / "{}_{}.json".format(fam, p) for p in ARMOR_PIECES]
        required += [tex_armor / "{}_{}.png".format(fam, l) for l in LAYERS]
    for p in required:
        if not p.is_file():
            errors.append("缺少 {}".format(p.relative_to(PACK)))
    try:
        json.loads((PACK / "pack.mcmeta").read_text(encoding="utf-8"))
    except Exception as e:
        errors.append("pack.mcmeta 无效: {}".format(e))

    # 2) 尺寸 / 模式
    size_specs = []
    for fam in FAMILIES:
        size_specs += [(tex_item / "{}_spear.png".format(fam), (16, 16))]
        size_specs += [(tex_item / "{}_spear_in_hand.png".format(fam), (32, 32))]
        size_specs += [(tex_item / "{}_{}.png".format(fam, p), (16, 16)) for p in ARMOR_PIECES]
        size_specs += [(tex_armor / "{}_{}.png".format(fam, l), (64, 32)) for l in LAYERS]
    for p, size in size_specs:
        if not p.is_file():
            continue
        im = Image.open(p)
        if im.size != size or im.mode != "RGBA":
            errors.append("{} 尺寸/模式异常: {} {}".format(p.name, im.size, im.mode))

    # 3) 手持矛：木杆不变色 + 头部颜色归属
    base_px = pixels(load(HAND_BASE))
    other_px = pixels(load(HAND_OTHER))
    mask = {i for i in range(len(base_px)) if base_px[i] != other_px[i]}
    hand_checked = 0
    for fam in FAMILIES:
        ramp = ramp_set(pal_hand[fam])
        out = read_px(tex_item / "{}_spear_in_hand.png".format(fam))
        for i in range(len(out)):
            if i in mask:
                if out[i][3] >= 128 and out[i][:3] not in ramp:
                    errors.append("{}_spear_in_hand 头部残留色 @{}: {}".format(fam, i, out[i]))
            else:
                hand_checked += 1
                if out[i] != base_px[i]:
                    errors.append("{}_spear_in_hand 木杆被改动 @{}".format(fam, i))

    # 4) 盔甲：alpha 形状不变 + 颜色归属
    armor_checked = 0
    for fam in FAMILIES:
        for piece in ARMOR_PIECES:
            tpl = pixels(load("v116_diamond_{}.png".format(piece)))
            out = read_px(tex_item / "{}_{}.png".format(fam, piece))
            ramp = ramp_set(pal_armor[fam]["items"][piece])
            for i in range(len(out)):
                if out[i][3] != tpl[i][3]:
                    errors.append("{}_{} alpha 形状改变 @{}".format(fam, piece, i))
                if out[i][3] >= 128:
                    armor_checked += 1
                    if out[i][:3] not in ramp:
                        errors.append("{}_{} 残留非色阶颜色 @{}".format(fam, piece, i))
        for layer in LAYERS:
            tpl = pixels(load("v116_diamond_{}.png".format(layer)))
            out = read_px(tex_armor / "{}_{}.png".format(fam, layer))
            ramp = ramp_set(pal_armor[fam]["items"][layer])
            for i in range(len(out)):
                if out[i][3] != tpl[i][3]:
                    errors.append("{}_{} alpha 形状改变 @{}".format(fam, layer, i))
                if out[i][3] >= 128:
                    armor_checked += 1
                    if out[i][:3] not in ramp:
                        errors.append("{}_{} 残留非色阶颜色 @{}".format(fam, layer, i))

    # 5) 模型 JSON 引用有效性
    refs_checked = 0
    for jf in sorted(model_item.glob("*.json")):
        obj = json.loads(jf.read_text(encoding="utf-8"))
        layer0 = obj.get("textures", {}).get("layer0")
        if layer0:
            ns, _, rel = layer0.partition(":")
            target = PACK / "assets" / ns / "textures" / (rel + ".png")
            refs_checked += 1
            if not target.is_file():
                errors.append("{} 的 layer0 指向不存在的 {}".format(jf.name, target))
        for ov in obj.get("overrides", []):
            ref = ov.get("model")
            if ref:
                ns, _, rel = ref.partition(":")
                target = PACK / "assets" / ns / "models" / (rel + ".json")
                refs_checked += 1
                if not target.is_file():
                    errors.append("{} 的 override 指向不存在的 {}".format(jf.name, target))

    print("结构文件 {} 个，尺寸校验 {} 张贴图".format(len(required), len(size_specs)))
    print("手持矛木杆像素 {} 个，盔甲不透明像素 {} 个，模型引用 {} 条".format(
        hand_checked, armor_checked, refs_checked
    ))

    # 6) 预览图
    spear_items = []
    for f in FAMILIES:
        spear_items.append((OUT / "{}_spear.png".format(f), "{} 16x".format(f)))
        spear_items.append((tex_item / "{}_spear_in_hand.png".format(f), "{} 32x hand".format(f)))
    sheet(spear_items, 2, "_preview_spears.png", scale=4)

    armor_items = []
    for f in FAMILIES:
        for p in ARMOR_PIECES:
            armor_items.append((tex_item / "{}_{}.png".format(f, p), "{} {}".format(f, p)))
    sheet(armor_items, 4, "_preview_armor.png", scale=8)

    layer_items = []
    for f in FAMILIES:
        for l in LAYERS:
            layer_items.append((tex_armor / "{}_{}.png".format(f, l), "{} {}".format(f, l)))
    sheet(layer_items, 2, "_preview_armor_layers.png", scale=2)

    if errors:
        print("\n校验失败 {} 项：".format(len(errors)))
        for e in errors[:20]:
            print("  - " + e)
        raise SystemExit(1)
    print("\n校验通过：木杆与透明形状 100% 未改动，重着色像素 100% 来自材料色阶，模型引用全部有效。")


if __name__ == "__main__":
    main()
