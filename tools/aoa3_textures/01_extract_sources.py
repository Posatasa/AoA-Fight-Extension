#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
AoA3 工具纹理重绘 · 第 1 步：提取并校验源素材

只做素材层，不生成任何最终纹理。
运行：python 01_extract_sources.py

设计要点（供后续 AI 复现）：
1. 颜色锚点按「该材料在 1.16.5 中真实存在的物品」定义，不按名字猜。
   - 褐铁 limonite、玫石 rosite  -> 锭 (ingot)
   - 翡翠 jade、蓝宝石 sapphire、紫晶 amethyst -> 宝石 (gem)
2. jade_ingot.png / sapphire_ingot.png 是 1.16.5 遗留的死资源：
   有 texture，但没有 model、没有 lang 条目，3.7.16 中已彻底移除。
   脚本会主动校验这一点，并把它们隔离到 _sources/_deprecated/，
   避免被后续脚本当成颜色锚点误读。
3. 所有产出写入 _sources/，并生成 manifest.json 记录来源 jar、entry、
   sha256 和用途，保证流程可复现、可审计。
"""

import argparse
import hashlib
import json
import shutil
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
DEFAULT_JAR_116 = Path("D:/ao0a/AoA3-1.16.5-3.6.11.jar")
DEFAULT_JAR_121 = Path("D:/ao0a/AoA3-1.21.1-3.7.16.1.jar")
DEFAULT_SPEAR_DIR = (
    ROOT.parent
    / "Backported-Spears-1.16.5"
    / "src/main/resources/assets/minecraft/textures/item"
)
# 原版 1.16.5 资源来自 ForgeGradle 缓存的 client-extra.jar（含 assets/minecraft）。
DEFAULT_VANILLA_JAR = Path(
    "C:/Users/admin/.gradle/caches/forge_gradle/minecraft_repo/versions/1.16.5/client-extra.jar"
)
DEFAULT_SPEAR_MODEL_DIR = (
    ROOT.parent
    / "Backported-Spears-1.16.5"
    / "src/main/resources/assets/minecraft/models/item"
)

# 原版钻石盔甲模板：4 件物品贴图 + 2 层身上纹理
VANILLA_ARMOR_SOURCES = [
    ("assets/minecraft/textures/item/diamond_helmet.png", "v116_diamond_helmet.png"),
    ("assets/minecraft/textures/item/diamond_chestplate.png", "v116_diamond_chestplate.png"),
    ("assets/minecraft/textures/item/diamond_leggings.png", "v116_diamond_leggings.png"),
    ("assets/minecraft/textures/item/diamond_boots.png", "v116_diamond_boots.png"),
    ("assets/minecraft/textures/models/armor/diamond_layer_1.png", "v116_diamond_layer_1.png"),
    ("assets/minecraft/textures/models/armor/diamond_layer_2.png", "v116_diamond_layer_2.png"),
]
SPEAR_HAND_STEMS = ["diamond", "stone", "golden"]

TEX = "assets/aoa3/textures/item/{}.png"
MODEL = "assets/aoa3/models/item/{}.json"
LANG = "assets/aoa3/lang/en_us.json"


# ---------------------------------------------------------------------------
# 材料定义：颜色锚点（这是整条流程最关键的一张表）
# ---------------------------------------------------------------------------
MATERIALS = {
    "limonite": {
        "anchor": "limonite_ingot",
        "kind": "ingot",
        "note": "褐铁，真锭；镐/锹/斧已是新风格，作为风格锚点",
    },
    "jade": {
        "anchor": "jade",
        "kind": "gem",
        "note": "翡翠，1.16.5 已是宝石形式；镐/锹/斧已是新风格",
    },
    "sapphire": {
        "anchor": "sapphire",
        "kind": "gem",
        "note": "蓝宝石，1.16.5 已是宝石形式；工具仍是旧风格",
    },
    "amethyst": {
        "anchor": "amethyst",
        "kind": "gem",
        "note": "紫晶，宝石形式；工具仍是旧风格",
    },
    "rosite": {
        "anchor": "rosite_ingot",
        "kind": "ingot",
        "note": "玫石，真锭；工具仍是旧风格",
    },
}

# 已确认的残余资源：绝不可作为颜色锚点
RESIDUAL = {
    "jade_ingot": "1.16.5 遗留贴图，无 model / 无 lang；3.7.16 已移除",
    "sapphire_ingot": "1.16.5 遗留贴图，无 model / 无 lang；3.7.16 已移除",
}

FAMILIES = list(MATERIALS.keys())
TOOLS_OLD = ["pickaxe", "shovel", "axe"]
HOE_121 = ["limonite_hoe", "jade_hoe"]
SPEAR_STEMS = [
    "wooden_spear",
    "stone_spear",
    "iron_spear",
    "golden_spear",
    "diamond_spear",
    "netherite_spear",
]


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def entry(z, name, label):
    """读取 jar 内条目，缺失时给出明确报错。"""
    if name not in z.namelist():
        raise FileNotFoundError("{}: 缺少 {}".format(label, name))
    return z.read(name)


def validate_anchor(z116, stem, label):
    """锚点必须同时具备 texture / model / lang，否则说明选错了材料物品。"""
    names = set(z116.namelist())
    problems = []
    if TEX.format(stem) not in names:
        problems.append("no texture")
    if MODEL.format(stem) not in names:
        problems.append("no model")
    lang = json.loads(entry(z116, LANG, label))
    if "item.aoa3.{}".format(stem) not in lang:
        problems.append("no lang entry")
    if problems:
        raise ValueError(
            "{}: 锚点 {} 不可用（{}）".format(label, stem, ", ".join(problems))
        )
    return lang["item.aoa3.{}".format(stem)]


def validate_residual(z116, z121, label116, label121):
    """确认残余判断仍然成立；若上游 jar 变了，脚本会立刻提醒。"""
    names116 = set(z116.namelist())
    names121 = set(z121.namelist())
    lang116 = json.loads(entry(z116, LANG, label116))
    report = {}
    for stem, reason in RESIDUAL.items():
        has_tex = TEX.format(stem) in names116
        has_model = MODEL.format(stem) in names116
        has_lang = "item.aoa3.{}".format(stem) in lang116
        still_there = TEX.format(stem) in names121
        if has_model or has_lang or still_there:
            raise ValueError(
                "{}: 残余判断可能已失效，请重新核实（model={}, lang={}, in_3.7.16={}）".format(
                    stem, has_model, has_lang, still_there
                )
            )
        report[stem] = {
            "reason": reason,
            "has_texture_116": has_tex,
            "has_model_116": has_model,
            "has_lang_116": has_lang,
            "exists_in_3716": still_there,
        }
    return report


def main():
    ap = argparse.ArgumentParser(description="AoA3 工具纹理：提取并校验源素材")
    ap.add_argument("--jar116", type=Path, default=DEFAULT_JAR_116)
    ap.add_argument("--jar121", type=Path, default=DEFAULT_JAR_121)
    ap.add_argument("--spear-dir", type=Path, default=DEFAULT_SPEAR_DIR)
    ap.add_argument("--vanilla-jar", type=Path, default=DEFAULT_VANILLA_JAR)
    ap.add_argument("--spear-model-dir", type=Path, default=DEFAULT_SPEAR_MODEL_DIR)
    args = ap.parse_args()

    for p, label in [
        (args.jar116, "1.16.5"),
        (args.jar121, "1.21.1"),
        (args.vanilla_jar, "原版 1.16.5 client-extra"),
    ]:
        if not p.is_file():
            raise SystemExit("找不到 {} jar: {}".format(label, p))

    out = ROOT / "_sources"
    deprecated = out / "_deprecated"
    out.mkdir(parents=True, exist_ok=True)
    deprecated.mkdir(parents=True, exist_ok=True)

    manifest = {
        "generated_by": "01_extract_sources.py",
        "jars": {
            "1165": str(args.jar116),
            "1211": str(args.jar121),
            "vanilla1165": str(args.vanilla_jar),
        },
        "materials": {},
        "residual": {},
        "files": [],
    }

    records = []  # (输出文件名, 字节, 来源描述, role)

    with zipfile.ZipFile(args.jar116) as z116, zipfile.ZipFile(args.jar121) as z121:
        # 1) 校验颜色锚点
        for family, spec in MATERIALS.items():
            stem = spec["anchor"]
            display = validate_anchor(z116, stem, "1.16.5")
            manifest["materials"][family] = {
                "anchor_texture": TEX.format(stem),
                "kind": spec["kind"],
                "display_name": display,
                "note": spec["note"],
            }
            data = entry(z116, TEX.format(stem), "1.16.5")
            records.append(
                (
                    "v116_{}.png".format(stem),
                    data,
                    "1.16.5:" + TEX.format(stem),
                    "color_anchor",
                )
            )

        # 2) 校验残余文件
        manifest["residual"] = validate_residual(z116, z121, "1.16.5", "1.21.1")

        # 3) 1.16.5 全家族镐/锹/斧：褐铁与翡翠是新风格锚点，其余为待重着色对象
        for family in FAMILIES:
            for tool in TOOLS_OLD:
                stem = "{}_{}".format(family, tool)
                data = entry(z116, TEX.format(stem), "1.16.5")
                role = (
                    "style_reference"
                    if family in ("limonite", "jade")
                    else "recolor_target"
                )
                records.append(
                    (
                        "v116_{}.png".format(stem),
                        data,
                        "1.16.5:" + TEX.format(stem),
                        role,
                    )
                )

        # 4) 1.21.1 的锄，作为锄轮廓参考
        for stem in HOE_121:
            data = entry(z121, TEX.format(stem), "1.21.1")
            records.append(
                (
                    "v121_{}.png".format(stem),
                    data,
                    "1.21.1:" + TEX.format(stem),
                    "hoe_reference",
                )
            )

        # 5) 1.21.1 新风格镐/斧（与 1.16.5 对照，可选）
        for stem in ["limonite_pickaxe", "jade_pickaxe", "limonite_axe", "jade_axe"]:
            data = entry(z121, TEX.format(stem), "1.21.1")
            records.append(
                (
                    "v121_{}.png".format(stem),
                    data,
                    "1.21.1:" + TEX.format(stem),
                    "style_reference",
                )
            )
        for stem in ["emberstone_hoe"]:
            if TEX.format(stem) in z121.namelist():
                data = entry(z121, TEX.format(stem), "1.21.1")
                records.append(
                    (
                        "v121_{}.png".format(stem),
                        data,
                        "1.21.1:" + TEX.format(stem),
                        "hoe_reference",
                    )
                )

    # 6) 原版材质矛（轮廓模板来源）
    for stem in SPEAR_STEMS:
        src = args.spear_dir / "{}.png".format(stem)
        if not src.is_file():
            raise SystemExit("找不到矛贴图: {}".format(src))
        records.append(
            (
                "spear_{}.png".format(stem),
                src.read_bytes(),
                str(src),
                "spear_silhouette",
            )
        )

    # 6a) 原版 1.16.5 钻石盔甲：4 件物品贴图 + 2 层身上纹理（换色模板）
    with zipfile.ZipFile(args.vanilla_jar) as vz:
        for src_entry, out_name in VANILLA_ARMOR_SOURCES:
            data = entry(vz, src_entry, "vanilla 1.16.5")
            records.append(
                (out_name, data, "vanilla1165:" + src_entry, "armor_template")
            )

    # 6b) 32x 手持矛贴图（独立细长轮廓）与手持父模型
    for stem in SPEAR_HAND_STEMS:
        src = args.spear_dir / "{}_spear_in_hand.png".format(stem)
        if not src.is_file():
            raise SystemExit("找不到手持矛贴图: {}".format(src))
        records.append(
            (
                "spear_{}_in_hand.png".format(stem),
                src.read_bytes(),
                str(src),
                "spear_hand_template",
            )
        )
    model_src = args.spear_model_dir / "spear_in_hand.json"
    if not model_src.is_file():
        raise SystemExit("找不到手持矛父模型: {}".format(model_src))
    records.append(
        (
            "spear_in_hand.json",
            model_src.read_bytes(),
            str(model_src),
            "spear_hand_parent_model",
        )
    )

    # 7) 写出
    for filename, data, origin, role in records:
        target = out / filename
        target.write_bytes(data)
        manifest["files"].append(
            {
                "path": "_sources/{}".format(filename),
                "origin": origin,
                "bytes": len(data),
                "sha256": sha256(data),
                "role": role,
            }
        )

    # 8) 把先前误提取的残余贴图移出参与目录（保留证据，不参与流程）
    moved = []
    for stem in RESIDUAL:
        stale = out / "v116_{}.png".format(stem)
        if stale.is_file():
            dest = deprecated / stale.name
            if dest.is_file():
                dest.unlink()
            shutil.move(str(stale), str(dest))
            moved.append("_sources/_deprecated/{}".format(stale.name))

    (out / "manifest.json").write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8"
    )

    print("颜色锚点（1.16.5 真实物品）：")
    for family, info in manifest["materials"].items():
        print("  {:<10} {:<18} {:>5}  {}".format(
            family, Path(info["anchor_texture"]).stem, info["kind"], info["display_name"]
        ))
    print("\n已排除残余：")
    for stem, info in manifest["residual"].items():
        print("  {:<18} {}".format(stem, info["reason"]))
    if moved:
        print("\n隔离旧文件：" + ", ".join(moved))
    print("\n源文件 {} 个 -> _sources/，清单 _sources/manifest.json".format(len(records)))


if __name__ == "__main__":
    main()
