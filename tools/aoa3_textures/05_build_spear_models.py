#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AoA3 工具/盔甲纹理重绘 · 第 5 步：矛的手持模型 + 资源包骨架

运行：python 05_build_spear_models.py
依赖：01 步的 _sources/（含 32x 手持矛贴图与父模型）、03 步的 output/、common.py
输出：output_pack/ 资源包骨架
      - pack.mcmeta
      - assets/<ns>/textures/item/  19 张 16x 工具贴图 + 5 张 32x 手持矛贴图
      - assets/<ns>/models/item/   5 组矛的物品模型与手持模型 JSON
      - assets/minecraft/models/item/spear_in_hand.json（手持父模型）
      - output/_palettes_spear_hand.json

---------------------------------------------------------------------------
说明
---------------------------------------------------------------------------
1. 1.16.5 的 Backported Spears 用两套贴图：物品栏 16x 贴图，世界手持时用
   32x 的 <material>_spear_in_hand.png（细长独立造型，不是 16x 放大）。
   物品模型通过物品模型谓词 spears:in_gui 做 override 切换。
2. 32x 模板选 diamond 作 base、stone 作 other 求差异：已核实 diff=53 像素、
   7 级色阶、与木柄颜色零重叠，mask 外的木杆/红缠带原样保留。
3. 依赖：这些模型引用 minecraft:item/spear_in_hand 父模型与 spears:in_gui
   谓词（来自 Backported Spears）。新物品需在客户端代码里为它们注册该谓词，
   否则 override 不会触发。详见 README。
---------------------------------------------------------------------------
"""

import json
import shutil

from common import (
    FAMILIES,
    MATERIALS,
    NAMESPACE,
    OUT,
    PACK,
    SRC,
    hexcolor,
    load,
    ordered_colors,
    palette_for,
    pixels,
    recolor,
    save_pixels,
)

HAND_BASE = "spear_diamond_in_hand.png"
HAND_OTHER = "spear_stone_in_hand.png"
GUI_PREDICATE = "spears:in_gui"
HAND_PARENT_MODEL = "minecraft:item/spear_in_hand"


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def main():
    PACK.mkdir(exist_ok=True)
    tex_item = PACK / "assets" / NAMESPACE / "textures/item"
    model_item = PACK / "assets" / NAMESPACE / "models/item"
    mc_model_item = PACK / "assets/minecraft/models/item"
    tex_item.mkdir(parents=True, exist_ok=True)
    model_item.mkdir(parents=True, exist_ok=True)
    mc_model_item.mkdir(parents=True, exist_ok=True)

    # 资源包元信息（1.16.5 = pack_format 6）
    write_json(
        PACK / "pack.mcmeta",
        {"pack": {"pack_format": 6, "description": "AoA3 vanilla-style tool & armor textures"}},
    )

    # 03 步产出的 19 张 16x 贴图一并放入资源包
    copied = 0
    for p in sorted(OUT.glob("*.png")):
        if p.name.startswith("_"):
            continue
        shutil.copy2(p, tex_item / p.name)
        copied += 1

    # 手持父模型（内容与 Backported Spears 内一致；若已安装该 mod 可省略）
    shutil.copy2(SRC / "spear_in_hand.json", mc_model_item / "spear_in_hand.json")

    # 32x 手持矛：模板求 mask 与色阶数
    base_px = pixels(load(HAND_BASE))
    other_px = pixels(load(HAND_OTHER))
    mask = [i for i in range(len(base_px)) if base_px[i] != other_px[i]]
    colors = ordered_colors(base_px, mask)
    n = len(colors)
    if len(base_px) != 1024 or not mask or not colors:
        raise ValueError("32x 手持矛模板异常")

    palettes = {}
    for fam in FAMILIES:
        ramp = palette_for(fam, n)
        out_px = recolor(base_px, mask, ramp, colors)
        save_pixels(out_px, (32, 32), tex_item / "{}_spear_in_hand.png".format(fam))

        # 物品栏模型：默认 16x；世界手持时通过谓词切换到 32x 手持模型
        write_json(
            model_item / "{}_spear.json".format(fam),
            {
                "parent": "minecraft:item/generated",
                "textures": {"layer0": "{}:item/{}_spear".format(NAMESPACE, fam)},
                "overrides": [
                    {
                        "predicate": {GUI_PREDICATE: 1},
                        "model": "{}:item/{}_spear_in_hand".format(NAMESPACE, fam),
                    }
                ],
            },
        )
        # 手持模型：继承带第一/第三人称 display 变换的父模型
        write_json(
            model_item / "{}_spear_in_hand.json".format(fam),
            {
                "parent": HAND_PARENT_MODEL,
                "textures": {
                    "layer0": "{}:item/{}_spear_in_hand".format(NAMESPACE, fam)
                },
            },
        )

        palettes[fam] = {
            "levels": n,
            "ramp": [hexcolor(c) for c in ramp],
            "template": HAND_BASE,
            "mask_pixels": len(mask),
            "anchor": MATERIALS[fam]["anchor"],
        }

    write_json(OUT / "_palettes_spear_hand.json", palettes)

    print("资源包骨架: {}".format(PACK))
    print("  pack.mcmeta, 复制 16x 贴图 {} 张, 父模型 1 份".format(copied))
    print("  手持矛贴图 {} 张 (32x32)，矛模型 JSON {} 份".format(len(FAMILIES), len(FAMILIES) * 2))
    print("  手持色阶 {} 级: {}".format(n, " ".join(hexcolor(c) for c in colors)))
    print("  命名空间: {}（在 common.NAMESPACE 修改）".format(NAMESPACE))
    print("  色阶明细: output/_palettes_spear_hand.json")


if __name__ == "__main__":
    main()
