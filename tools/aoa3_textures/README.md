# AoA3 工具 / 盔甲纹理重绘

## 做了什么

以 AoA3 1.16.5 中褐铁 / 翡翠的镐、锹、斧（官方新风格）为形状与风格锚点，按「材料物品 → 主题色阶 → 工具家族」的参数化流程，产出一套可直接放进资源包的 1.16.5 成品：

- **19 张 16x16 工具 / 锄 / 矛贴图**：褐铁、翡翠各锄 + 矛；紫晶、蓝宝石、玫石各镐 / 锹 / 斧 / 锄 / 矛。
- **5 张 32x32 手持矛贴图 + 10 份矛模型 JSON**：物品栏用 16x，世界手持时通过 `spears:in_gui` 切换到独立的 32x 细长造型。
- **20 张 16x16 盔甲物品贴图 + 20 份模型 JSON + 10 张 64x32 身上纹理**：五个家族各头盔 / 胸甲 / 护腿 / 靴子，以及 layer_1 / layer_2，均以原版 1.16.5 钻石盔甲轮廓换色。
- **资源包骨架**：`output_pack/` 含 `pack.mcmeta`（pack_format 6）与完整 `assets/` 目录结构。

剑未处理。褐铁 / 翡翠已有的镐锹斧保持官方原样，未重复产出。工具和矛统一为「原版轮廓 + 棕色木柄不变色 + 材料色工具头」；盔甲整体换色，透明形状与明暗层次保持原版。

## 颜色锚点

| 家族 | 锚点贴图 | 形式 |
|---|---|---|
| 褐铁 limonite | `limonite_ingot` | ingot |
| 玫石 rosite | `rosite_ingot` | ingot |
| 翡翠 jade | `jade` | gem |
| 蓝宝石 sapphire | `sapphire` | gem |
| 紫晶 amethyst | `amethyst` | gem |

`jade_ingot.png` / `sapphire_ingot.png` 是 1.16.5 遗留的死资源：有贴图，但没有 model、没有 lang 条目，3.7.16 中已移除。`01_extract_sources.py` 会校验这一点，并把误提取的副本隔离到 `_sources/_deprecated/`，不参与流程。

## 素材来源

| 来源 | 用途 |
|---|---|
| `AoA3-1.16.5-3.6.11.jar` | 五个家族的材料物品、工具贴图、锚点校验 |
| `AoA3-1.21.1-3.7.16.1.jar` | 褐铁 / 翡翠锄轮廓，残余文件移除的佐证 |
| 原版 1.16.5 `client-extra.jar` | 钻石盔甲 4 件物品贴图 + layer_1 / layer_2（ForgeGradle 缓存：`~/.gradle/caches/forge_gradle/minecraft_repo/versions/1.16.5/client-extra.jar`） |
| Backported-Spears-1.16.5 工程 | 6 把 16x 矛、3 张 32x 手持矛贴图、`spear_in_hand.json` 父模型 |

共提取 43 个源文件，`_sources/manifest.json` 记录来源 jar / entry / sha256 / 用途。

## 复现流程

环境：Python 3.8+、Pillow。jar 与素材目录可用 `--jar116` / `--jar121` / `--vanilla-jar` / `--spear-dir` / `--spear-model-dir` 覆盖。

```
python 01_extract_sources.py   # 提取 43 个源素材、校验锚点、生成 manifest.json
python 02_inspect.py           # 放大对比图，复核风格（可选）
python 03_build_textures.py    # 19 张 16x 工具 / 锄 / 矛 + _palettes.json
python 04_verify.py            # 校验工具贴图 + output/_preview.png
python 05_build_spear_models.py # 资源包骨架 + 5 张 32x 手持矛 + 10 份矛模型 JSON
python 06_build_armor.py       # 20 张盔甲物品 + 10 张 layer + 20 份盔甲模型 JSON
python 07_verify_extra.py      # 校验新增产物 + 3 张预览图
```

依赖顺序：01 → 03 → 04；05 依赖 01 与 03；06 依赖 01 与 05 建立的目录；07 最后运行。02 为人工复核用，其它步骤不依赖它的产出。

## 生成原理

1. **模板只提供「形」**：褐铁 / 翡翠新风格镐锹斧、1.21.1 锄、石矛、钻石盔甲贴图提供轮廓、木柄 / 透明区、重着色像素位置与明暗层次数量。已核实 1.16.5 与 1.21.1 的褐铁 / 翡翠镐斧像素级相同。
2. **工具头 mask**：同轮廓且仅头色不同的一对贴图（jade ↔ limonite、16x 石矛 ↔ 钻石矛、32x 钻石矛 ↔ 石矛）逐像素求差异，差异集合即工具头 mask。已核实与木柄颜色零重叠，因此不漏头、不误伤柄。mask 外的像素原样复制。
3. **主题色阶**：从材料锚点贴图的非透明像素按感知亮度分 N 级，每级取中位色，得到 dark → light 的色阶。工具取 N = 模板头部唯一颜色数；盔甲统一取 7 级，让同一家族的物品栏贴图与穿戴效果颜色一致。
4. **替换**：模板颜色按亮度排序后与色阶建立 LUT（工具一一对应；盔甲按亮度就近映射到统一 7 级），仅替换 mask 内像素，保留 alpha。
5. **公共配置**：`common.py` 是唯一配置源（材料锚点、命名空间、色阶与重着色算法），03 / 05 / 06 / 07 全部共用。

## 参数位置

| 位置 | 内容 |
|---|---|
| `common.py` → `MATERIALS` | 家族 → 锚点贴图、形式 |
| `common.py` → `NAMESPACE` | 资源包命名空间，默认 `aoa3`；若物品注册在 minecraft 命名空间改成 `minecraft` |
| `common.py` → `PALETTE_OVERRIDES` | 手工色阶覆盖，dark → light 十六进制列表，长度须等于对应 `levels` |
| `03_build_textures.py` → `TEMPLATES` / `OUTPUTS` | 工具形状模板（base / other）与每个家族的产出列表 |
| `05_build_spear_models.py` | 32x 手持模板、`GUI_PREDICATE`、`HAND_PARENT_MODEL` |
| `06_build_armor.py` | 盔甲模板文件名、`UNIFIED_LEVELS` |

新增家族：加 `MATERIALS` 与 `OUTPUTS` 条目即可。更换轮廓：替换 `TEMPLATES` 的 base / other，两张必须同轮廓且仅头色不同。

## 产物

`output/`（平铺，便于单独取用）

| 路径 | 内容 |
|---|---|
| `output/<family>_<tool>.png` | 19 张 16x16 RGBA 纹理 |
| `output/_palettes.json` / `_palettes_spear_hand.json` / `_palettes_armor.json` | 三套色阶明细 |
| `output/_preview*.png` | 4 张放大预览（工具 / 矛 / 盔甲 / layer） |

`output_pack/`（可直接放进资源包）

```
output_pack/
  pack.mcmeta
  assets/aoa3/textures/item/            44 张（19 工具 + 5 手持矛 + 20 盔甲物品）
  assets/aoa3/textures/models/armor/    10 张 64x32 身上纹理
  assets/aoa3/models/item/              30 份 JSON（10 矛 + 20 盔甲）
  assets/minecraft/models/item/spear_in_hand.json
```

`_sources/manifest.json`、`_inspect/01~05*.png`、`01~07_*.py`、`common.py` 一同交付，保证流程可复现。

## 校验结果

- 工具：19 张 16x16 RGBA；4235 个手柄 / 透明区像素与模板逐像素一致；629 个工具头像素 100% 来自材料色阶。与官方 3.7.16 褐铁锄 / 翡翠锄差异 9 / 8 像素。
- 新增产物：72 个结构文件齐全；40 张贴图尺寸与模式正确；4855 个手持矛木杆像素未改动；6600 个盔甲不透明像素全部来自色阶、alpha 形状与钻石模板完全一致；35 条模型 JSON 引用全部有效。
- 重构后 19 张原纹理 sha256 与重构前完全一致（回归通过）。

## 已知边界

- **矛模型依赖 Backported Spears**：父模型 `minecraft:item/spear_in_hand` 与物品模型谓词 `spears:in_gui` 来自该 mod。新物品需在客户端代码中为它们注册 `in_gui` 谓词（1.16.5 中 GUI 的 `World` 为 null 时返回 0，世界手持返回 1），否则 override 不会触发，游戏里只会显示 16x 贴图。若已安装该 mod，`output_pack/assets/minecraft/models/item/spear_in_hand.json` 可省略。
- **AoA3 原本没有这五个家族的盔甲**，属于按用户要求用原版钻石甲新做；物品与模型命名沿用 AoA3 现有格式。若 `NAMESPACE` 与实际注册的不一致，改 `common.NAMESPACE` 后重跑 05 / 06 / 07 即可。
- 身上纹理按原版钻石甲的明暗关系换色，因此会比同家族物品栏贴图略暗（原版钻石甲本身也是这个关系）。
- 矛的轮廓取自 Backported Spears 1.16.5 的石矛（AoA3 本身没有矛贴图）；32x 手持贴图是独立的细长造型，不是 16x 的放大。
- 若要求褐铁 / 翡翠锄与官方逐像素一致，可直接用 1.21.1 的 `limonite_hoe` / `jade_hoe` 覆盖对应产出。
- 未处理剑；未做配方、语言文件与物品注册代码（只交付纹理、模型与脚本）。
