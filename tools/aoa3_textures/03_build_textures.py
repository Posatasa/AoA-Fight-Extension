#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AoA3 工具纹理重绘 · 第 3 步：参数化生成工具/锄/矛的 16x16 物品贴图

运行：python 03_build_textures.py
依赖：Pillow、01_extract_sources.py 产出的 _sources/、common.py
输出：output/<family>_<tool>.png（19 张 16x16）、output/_palettes.json、
      _inspect/04_masks.png（头部 mask 可视化）

---------------------------------------------------------------------------
核心思路（供其他 AI 复现）
---------------------------------------------------------------------------
1. 模板只提供「形」：
   - 1.16.5 的褐铁/翡翠镐锹斧、1.21.1 的褐铁/翡翠锄，已经是官方的
     「原版轮廓 + 棕色木柄 + 主题色工具头」新风格，1.16.5 与 1.21.1 像素级相同。
   - Backported Spears 的石矛提供矛的轮廓（灰阶矛头 + 木杆）。
   模板贡献：轮廓、木柄像素、工具头像素位置、工具头的明暗层次数量。

2. 颜色只来自「材料锚点」（common.MATERIALS）：
   - 褐铁、玫石 -> ingot 贴图；翡翠、蓝宝石、紫晶 -> gem 贴图（无 ingot 后缀）。
   - 从锚点贴图的非透明像素按感知亮度分 N 级，取每级中位色，得到 dark->light 色阶。
   - N 自动等于该模板头部的唯一颜色数，因此明暗层次被完整保留。

3. 工具头 mask（保证「手柄不变色」）：
   同轮廓的两个官方贴图（jade vs limonite / stone vs diamond）只有工具头
   颜色不同。逐像素求差异即得到工具头 mask。02 步已核实：
   差异像素集合 == 按颜色扩展集合，且与木柄颜色零重叠，即不漏、不误伤。
   mask 外的像素（木柄、透明区）原样复制，绝不改动。

4. 映射：模板头部颜色按亮度排序 T[0..N-1]，色阶 P[0..N-1]，
   建立 LUT: T[k] -> P[k]，逐像素替换。结构不变、只换色相与色阶。
---------------------------------------------------------------------------
"""

import json

from PIL import Image, ImageDraw

from common import (
    ALPHA_THRESHOLD,
    INSPECT,
    MATERIALS,
    OUT,
    ROOT,
    SRC,
    hexcolor,
    load,
    ordered_colors,
    palette_for,
    pixels,
    recolor,
)

OUT.mkdir(exist_ok=True)
INSPECT.mkdir(exist_ok=True)

# ---------------------------------------------------------------------------
# 配置区：改动这里即可复现 / 扩展到别的家族
# ---------------------------------------------------------------------------

# 形状模板：base 提供轮廓与木柄，other 仅用于求差异得到头部 mask。
# 选 jade/stone 作 base：头部色相与棕色木柄差异最大，色阶数量也更完整。
TEMPLATES = {
    "pickaxe": {"base": "v116_jade_pickaxe.png", "other": "v116_limonite_pickaxe.png"},
    "shovel": {"base": "v116_jade_shovel.png", "other": "v116_limonite_shovel.png"},
    "axe": {"base": "v116_jade_axe.png", "other": "v116_limonite_axe.png"},
    "hoe": {"base": "v121_jade_hoe.png", "other": "v121_limonite_hoe.png"},
    "spear": {"base": "spear_stone_spear.png", "other": "spear_diamond_spear.png"},
}

# 需要产出的纹理。褐铁/翡翠的镐锹斧官方已有，不在产出范围内。
OUTPUTS = {
    "limonite": ["hoe", "spear"],
    "jade": ["hoe", "spear"],
    "amethyst": ["pickaxe", "shovel", "axe", "hoe", "spear"],
    "sapphire": ["pickaxe", "shovel", "axe", "hoe", "spear"],
    "rosite": ["pickaxe", "shovel", "axe", "hoe", "spear"],
}


def head_mask(base_px, other_px):
    """同轮廓双贴图逐像素差异 = 工具头 mask。"""
    return [i for i in range(len(base_px)) if base_px[i] != other_px[i]]


def render_mask_preview(templates_info):
    """把 5 个模板的头部 mask 画成红色，便于人工复核 mask 是否完整。"""
    scale, pad = 10, 10
    cw = 16 * scale + 2 * pad
    ch = 16 * scale + 2 * pad + 26
    canvas = Image.new("RGB", (5 * cw, ch), (250, 250, 250))
    draw = ImageDraw.Draw(canvas)
    for idx, (tool, info) in enumerate(templates_info.items()):
        base = info["base_px"]
        mask = set(info["mask"])
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(im)
        for y in range(16):
            for x in range(16):
                i = y * 16 + x
                c = base[i]
                if c[3] < ALPHA_THRESHOLD:
                    continue
                d.point((x, y), fill=(230, 40, 40, 255) if i in mask else (c[0], c[1], c[2], 255))
        big = im.resize((16 * scale, 16 * scale), Image.NEAREST)
        cx = idx * cw
        canvas.paste(big, (cx + pad, pad), big)
        draw.text((cx + pad, pad + 16 * scale + 4), "{} mask".format(tool), fill=(25, 25, 25))
    path = INSPECT / "04_masks.png"
    canvas.save(path)
    print("mask 预览: {}".format(path))


def main():
    # 1) 预计算每个模板：base 像素、mask、头部颜色表
    templates_info = {}
    for tool, spec in TEMPLATES.items():
        base_px = pixels(load(spec["base"]))
        other_px = pixels(load(spec["other"]))
        mask = head_mask(base_px, other_px)
        head_colors = ordered_colors(base_px, mask)
        if not mask or not head_colors:
            raise ValueError("{}: 无法得到有效的工具头 mask".format(tool))
        templates_info[tool] = {
            "base_px": base_px,
            "mask": mask,
            "head_colors": head_colors,
            "n": len(head_colors),
            "source": spec,
        }
    render_mask_preview(templates_info)

    palettes = {}
    generated = []

    for family, spec in MATERIALS.items():
        palettes[family] = {"kind": spec["kind"], "anchor": spec["anchor"], "by_tool": {}}
        for tool in OUTPUTS[family]:
            info = templates_info[tool]
            n = info["n"]
            ramp = palette_for(family, n)
            out_px = recolor(info["base_px"], info["mask"], ramp, info["head_colors"])

            filename = "{}_{}.png".format(family, tool)
            save_path = OUT / filename
            im = Image.new("RGBA", (16, 16))
            im.putdata(out_px)
            im.save(save_path)
            generated.append(filename)

            palettes[family]["by_tool"][tool] = {
                "levels": n,
                "ramp": [hexcolor(c) for c in ramp],
                "template": info["source"]["base"],
                "mask_pixels": len(info["mask"]),
            }

    (OUT / "_palettes.json").write_text(
        json.dumps(palettes, ensure_ascii=False, indent=2), encoding="utf-8"
    )

    print("\n生成 {} 张纹理 -> output/".format(len(generated)))
    for family, spec in MATERIALS.items():
        tools = OUTPUTS[family]
        print("  {:<10} {:>2} 张  anchor={:<24} {}".format(
            family, len(tools), spec["anchor"], ", ".join(tools)
        ))
    print("\n色阶示例（dark -> light）：")
    for family in MATERIALS:
        first = next(iter(palettes[family]["by_tool"].values()))
        print("  {:<10} {}".format(family, " ".join(first["ramp"])))
    print("\n色阶明细: output/_palettes.json")


if __name__ == "__main__":
    main()
