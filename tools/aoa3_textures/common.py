#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AoA3 工具/盔甲纹理重绘 · 公共配置与色阶工具

所有生成脚本（03 / 05 / 06）共用这一份配置与算法，保证：
- 单一材料锚点来源（MATERIALS）；
- 单一「模板明暗结构 -> 材料主题色阶」映射算法（recolor）。
"""

from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "_sources"
OUT = ROOT / "output"
PACK = ROOT / "output_pack"
INSPECT = ROOT / "_inspect"

ALPHA_THRESHOLD = 128  # 判定「不透明」的 alpha 下限

# 资源包命名空间。若物品注册在 minecraft 命名空间，改成 "minecraft" 即可。
NAMESPACE = "aoa3"

# 颜色锚点：褐铁/玫石是 ingot，翡翠/蓝宝石/紫晶是 gem（文件名无 ingot）。
MATERIALS = {
    "limonite": {"anchor": "v116_limonite_ingot.png", "kind": "ingot"},
    "jade": {"anchor": "v116_jade.png", "kind": "gem"},
    "sapphire": {"anchor": "v116_sapphire.png", "kind": "gem"},
    "amethyst": {"anchor": "v116_amethyst.png", "kind": "gem"},
    "rosite": {"anchor": "v116_rosite_ingot.png", "kind": "ingot"},
}
FAMILIES = list(MATERIALS)

# 可选：手工覆盖某家族的色阶（dark -> light 的十六进制列表），长度须等于模板级数。
PALETTE_OVERRIDES = {}


def load(name):
    """从 _sources/ 读取贴图，统一转 RGBA（原版盔甲贴图是 P 模式）。"""
    return Image.open(SRC / name).convert("RGBA")


def pixels(im):
    return list(im.getdata())


def luminance(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def hexcolor(c):
    return "#{:02x}{:02x}{:02x}".format(c[0], c[1], c[2])


def parse_hex(h):
    return tuple(int(h[j : j + 2], 16) for j in (1, 3, 5))


def ordered_colors(px, mask=None):
    """需要重着色的唯一颜色，按亮度稳定排序，作为 LUT 的键。"""
    indices = mask if mask is not None else range(len(px))
    colors = {px[i][:3] for i in indices if px[i][3] >= ALPHA_THRESHOLD}
    return sorted(colors, key=lambda c: (luminance(c), c[0], c[1], c[2]))


def opaque_mask(px):
    """全部不透明像素的索引（盔甲整体换色用，没有需要保护的手柄）。"""
    return [i for i, c in enumerate(px) if c[3] >= ALPHA_THRESHOLD]


def palette_from_anchor(anchor_name, n):
    """材料贴图 -> n 级主题色阶（dark -> light），每级取亮度分位的中位色。"""
    px = [c[:3] for c in pixels(load(anchor_name)) if c[3] >= ALPHA_THRESHOLD]
    if not px:
        raise ValueError("锚点贴图为空白: {}".format(anchor_name))
    px.sort(key=lambda c: (luminance(c), c[0], c[1], c[2]))
    ramp = []
    for k in range(n):
        lo = k * len(px) // n
        hi = (k + 1) * len(px) // n
        bucket = px[lo:hi] or [px[-1]]
        ramp.append(bucket[len(bucket) // 2])
    return ramp


def palette_for(family, n):
    if family in PALETTE_OVERRIDES:
        ramp = [parse_hex(h) for h in PALETTE_OVERRIDES[family]]
        if len(ramp) != n:
            raise ValueError(
                "{} 的手工色阶长度应为 {}，实际 {}".format(family, n, len(ramp))
            )
        return ramp
    return palette_from_anchor(MATERIALS[family]["anchor"], n)


def recolor(base_px, mask, ramp, colors=None):
    """
    只替换 mask 内的像素：colors（按亮度排序）与 ramp 一一对应。
    mask 外的像素（木柄、透明区）原样复制，绝不改动。
    """
    if colors is None:
        colors = ordered_colors(base_px, mask)
    if len(colors) != len(ramp):
        raise ValueError(
            "色阶级数 {} 与模板颜色数 {} 不一致".format(len(ramp), len(colors))
        )
    lut = dict(zip(colors, ramp))
    out = list(base_px)
    for i in mask:
        c = out[i]
        if c[3] < ALPHA_THRESHOLD:
            continue
        key = c[:3]
        if key not in lut:
            raise ValueError("像素 {} 的颜色 {} 不在 LUT 中".format(i, key))
        r, g, b = lut[key]
        out[i] = (r, g, b, c[3])
    return out


def recolor_to_ramp(base_px, mask, ramp):
    """
    把模板的任意颜色数按亮度就近映射到一套固定级数的色阶。
    用于让同一家族的不同产物（物品贴图 / 身上纹理）共用同一套主题色阶。
    mask 外像素原样保留。
    """
    colors = ordered_colors(base_px, mask)
    if not colors:
        raise ValueError("mask 内没有不透明像素")
    lo = luminance(colors[0])
    hi = luminance(colors[-1])
    n = len(ramp)
    lut = {}
    for c in colors:
        t = 0.0 if hi == lo else (luminance(c) - lo) / (hi - lo)
        idx = min(n - 1, max(0, int(round(t * (n - 1)))))
        lut[c] = ramp[idx]
    out = list(base_px)
    for i in mask:
        c = out[i]
        if c[3] < ALPHA_THRESHOLD:
            continue
        r, g, b = lut[c[:3]]
        out[i] = (r, g, b, c[3])
    return out


def save_pixels(px, size, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    im = Image.new("RGBA", size)
    im.putdata(px)
    im.save(path)
