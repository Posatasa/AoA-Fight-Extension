"""
把 AoA3-ToolTextures 交付件整合进 afe。

做四件事：
  1. 工具/矛/盔甲贴图 -> assets/afe/textures/item/ 与 models/armor/
  2. 矛的模型 JSON 按 afe 命名空间重写（aoa3: -> afe:，spears:in_gui -> afe:in_gui）
  3. 盔甲模型 JSON 同步重写
  4. 资源包只打包 玫石 / 紫晶 / 蓝宝石 的 斧、镐、锹
"""

import json
import os
import shutil
import zipfile

PROJ = r"C:\Users\admin\Documents\GitHub\armor-trans-table"
DELIV = os.path.join(PROJ, r"tools\aoa3_textures")
PACK = os.path.join(DELIV, "output_pack", "assets", "aoa3")
OUT = os.path.join(DELIV, "output")
AFE = os.path.join(PROJ, r"src\main\resources\assets\afe")
DIST = os.path.join(PROJ, "dist")

FAMILIES = ["limonite", "rosite", "amethyst", "jade", "sapphire"]
PIECES = ["helmet", "chestplate", "leggings", "boots"]

# --- 1) 贴图 ---
item_dst = os.path.join(AFE, r"textures\item")
armor_dst = os.path.join(AFE, r"textures\models\armor")
os.makedirs(item_dst, exist_ok=True)
os.makedirs(armor_dst, exist_ok=True)

copied_items = 0
for fam in FAMILIES:
    for suffix in ["hoe", "spear", "spear_in_hand"] + PIECES:
        src = os.path.join(PACK, r"textures\item", "{}_{}.png".format(fam, suffix))
        if os.path.exists(src):
            shutil.copyfile(src, os.path.join(item_dst, "{}_{}.png".format(fam, suffix)))
            copied_items += 1
print("item textures copied:", copied_items)

copied_layers = 0
for fam in FAMILIES:
    for layer in ("1", "2"):
        src = os.path.join(PACK, r"textures\models\armor", "{}_layer_{}.png".format(fam, layer))
        if os.path.exists(src):
            shutil.copyfile(src, os.path.join(armor_dst, "{}_layer_{}.png".format(fam, layer)))
            copied_layers += 1
print("armor layer textures copied:", copied_layers)

# --- 2) 矛模型 ---
model_dst = os.path.join(AFE, r"models\item")
os.makedirs(model_dst, exist_ok=True)


def rewrite_model(src_path, dst_path):
    data = json.load(open(src_path, encoding="utf-8"))
    text = json.dumps(data)
    text = text.replace('"aoa3:', '"afe:')
    text = text.replace('"spears:in_gui"', '"afe:in_gui"')
    # 交付件的 in-hand 模型继承 minecraft:item/spear_in_hand（参考 mod 把这个父模型放在
    # minecraft 命名空间）。afe 把它放在 afe:item/spear_in_hand，漏掉这一步整把手持模型
    # 都会解析失败，游戏里显示成紫黑缺失模型。
    text = text.replace('"minecraft:item/spear_in_hand"', '"afe:item/spear_in_hand"')
    with open(dst_path, "w", encoding="utf-8") as f:
        f.write(json.dumps(json.loads(text), indent=2, ensure_ascii=False))
        f.write("\n")


models = 0
for fam in FAMILIES:
    for suffix in ("spear", "spear_in_hand"):
        src = os.path.join(PACK, r"models\item", "{}_{}.json".format(fam, suffix))
        if os.path.exists(src):
            rewrite_model(src, os.path.join(model_dst, "{}_{}.json".format(fam, suffix)))
            models += 1
print("spear models rewritten:", models)

# --- 3) 资源包：玫石 / 紫晶 / 蓝宝石 的 斧 镐 锹 ---
PACK_NAME = "afe_aoa3_tools"
PACK_DIR = os.path.join(PROJ, "build", "pack_" + PACK_NAME)
if os.path.isdir(PACK_DIR):
    shutil.rmtree(PACK_DIR)
os.makedirs(os.path.join(PACK_DIR, "assets", "aoa3", "textures", "item"), exist_ok=True)
with open(os.path.join(PACK_DIR, "pack.mcmeta"), "w", encoding="utf-8") as f:
    json.dump({"pack": {"pack_format": 6,
                        "description": "AoA3 vanilla-style textures: rosite / amethyst / sapphire tools"}},
              f, indent=2)
    f.write("\n")

pack_count = 0
for fam in ("rosite", "amethyst", "sapphire"):
    for tool in ("axe", "pickaxe", "shovel"):
        src = os.path.join(OUT, "{}_{}.png".format(fam, tool))
        if os.path.exists(src):
            shutil.copyfile(src, os.path.join(PACK_DIR, "assets", "aoa3", "textures", "item",
                                              "{}_{}.png".format(fam, tool)))
            pack_count += 1
print("resource pack textures:", pack_count)

zip_path = os.path.join(DIST, "{}.zip".format(PACK_NAME))
if os.path.exists(zip_path):
    os.remove(zip_path)
with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as z:
    for root, _, files in os.walk(PACK_DIR):
        for fn in files:
            full = os.path.join(root, fn)
            z.write(full, os.path.relpath(full, PACK_DIR).replace(os.sep, "/"))
print("pack:", zip_path)
