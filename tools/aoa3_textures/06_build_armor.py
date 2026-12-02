#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AoA3 工具/盔甲纹理重绘 · 第 6 步：五个家族的盔甲物品纹理与身上纹理

运行：python 06_build_armor.py
依赖：01 步提取的原版 1.16.5 钻石盔甲模板、common.py
输出：output_pack/assets/<ns>/textures/item/<fam>_<piece>.png       (20 张 16x16)
      output_pack/assets/<ns>/textures/models/armor/<fam>_layer_N.png (10 张 64x32)
      output_pack/assets/<ns>/models/item/<fam>_<piece>.json          (20 份模型)
      output/_palettes_armor.json

---------------------------------------------------------------------------
说明
---------------------------------------------------------------------------
1. AoA3 1.16.5 中这五个主世界工具家族没有盔甲资源，因此按用户要求
   直接以原版 1.16.5 钻石盔甲的轮廓换色：
   - 4 件物品栏贴图（16x16，7 色离散色阶）；
   - 2 层身上纹理 layer_1 / layer_2（64x32，10 / 8 色离散色阶）。
2. 盔甲没有需要保护的木柄，因此 mask = 全部不透明像素，整体换色；
   透明区（alpha=0）原样保留。
3. 换色算法与工具完全一致：模板唯一颜色按亮度排序 -> 材料锚点取同 N 级
   主题色阶 -> LUT 一一映射。原版钻石甲的描边、高光、明暗层次全部保留。
4. 物品模型沿用 AoA3 现有格式：parent=minecraft:item/generated，
   layer0=<ns>:item/<name>。
---------------------------------------------------------------------------
"""

import json

from common import (
    FAMILIES,
    MATERIALS,
    NAMESPACE,
    OUT,
    PACK,
    hexcolor,
    load,
    opaque_mask,
    ordered_colors,
    palette_for,
    pixels,
    recolor_to_ramp,
    save_pixels,
)

ARMOR_PIECES = ["helmet", "chestplate", "leggings", "boots"]
LAYERS = ["layer_1", "layer_2"]

# 原版钻石盔甲物品贴图是 7 色离散色阶。身上纹理（10 / 8 色）也统一映射到
# 同一套 7 级主题色阶，保证同一家族的物品栏贴图与穿戴效果颜色一致。
UNIFIED_LEVELS = 7

ITEM_TEMPLATE = "v116_diamond_{}.png"
LAYER_TEMPLATE = "v116_diamond_{}.png"


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def recolor_template(template_name, family, size):
    """按模板的离散色阶数取材料色阶，返回 (输出像素, 色阶明细)。"""
    base_px = pixels(load(template_name))
    if len(base_px) != size[0] * size[1]:
        raise ValueError("{} 尺寸不是 {}".format(template_name, size))
    mask = opaque_mask(base_px)
    template_colors = ordered_colors(base_px, mask)
    ramp = palette_for(family, UNIFIED_LEVELS)
    out_px = recolor_to_ramp(base_px, mask, ramp)
    detail = {
        "template": template_name,
        "levels": UNIFIED_LEVELS,
        "template_colors": len(template_colors),
        "ramp": [hexcolor(c) for c in ramp],
        "mask_pixels": len(mask),
    }
    return out_px, detail


def main():
    tex_item = PACK / "assets" / NAMESPACE / "textures/item"
    tex_armor = PACK / "assets" / NAMESPACE / "textures/models/armor"
    model_item = PACK / "assets" / NAMESPACE / "models/item"
    for d in (tex_item, tex_armor, model_item):
        d.mkdir(parents=True, exist_ok=True)

    palettes = {}
    count_png = 0
    count_json = 0

    for fam in FAMILIES:
        palettes[fam] = {"anchor": MATERIALS[fam]["anchor"], "kind": MATERIALS[fam]["kind"], "items": {}}

        # 4 件物品栏贴图 + 4 份物品模型
        for piece in ARMOR_PIECES:
            template = ITEM_TEMPLATE.format(piece)
            out_px, detail = recolor_template(template, fam, (16, 16))
            save_pixels(out_px, (16, 16), tex_item / "{}_{}.png".format(fam, piece))
            write_json(
                model_item / "{}_{}.json".format(fam, piece),
                {
                    "parent": "minecraft:item/generated",
                    "textures": {
                        "layer0": "{}:item/{}_{}".format(NAMESPACE, fam, piece)
                    },
                },
            )
            palettes[fam]["items"][piece] = detail
            count_png += 1
            count_json += 1

        # 2 层身上纹理（穿戴模型）
        for layer in LAYERS:
            template = LAYER_TEMPLATE.format(layer)
            out_px, detail = recolor_template(template, fam, (64, 32))
            save_pixels(out_px, (64, 32), tex_armor / "{}_{}.png".format(fam, layer))
            palettes[fam]["items"][layer] = detail
            count_png += 1

    write_json(OUT / "_palettes_armor.json", palettes)

    print("盔甲产出: {} 张 PNG + {} 份模型 JSON -> {}".format(count_png, count_json, PACK))
    for fam in FAMILIES:
        d = palettes[fam]["items"]
        print("  {:<10} 物品 {} 级色阶 / layer_1 {} 级 / layer_2 {} 级".format(
            fam, d["helmet"]["levels"], d["layer_1"]["levels"], d["layer_2"]["levels"]
        ))
    print("  命名空间: {}（common.NAMESPACE）".format(NAMESPACE))
    print("  色阶明细: output/_palettes_armor.json")


if __name__ == "__main__":
    main()
