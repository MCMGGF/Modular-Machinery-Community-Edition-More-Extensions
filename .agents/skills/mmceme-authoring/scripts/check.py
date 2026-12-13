"""Read-only checks for the MMCEME pack configurations."""

import argparse
import json
import math
import re
import sys
from pathlib import Path


HATCHES = "custom_hatches"
ITEMS = "custom_ae_item_input_buses"
MIXED_IN = "custom_ae_mixed_input_buses"
MIXED_OUT = "custom_ae_mixed_output_buses"
BLOCKS = {HATCHES, ITEMS, MIXED_IN, MIXED_OUT}
FOLDERS = BLOCKS | {"capacity_cards", "styles", "machinery", "subgui", "recipes"}
LONG_TYPES = {"mmceguiext:fluid_long": "fluid", "mmceguiext:gas_long": "gas"}
TEXT_STYLES = ("textStyle", "titleTextStyle", "infoTextStyle", "inputTextStyle",
               "controlTextStyle", "labelTextStyle", "valueTextStyle")
MODAL_FLAGS = ("modalMask", "closeOnOutsideClick", "consumeOutsideClick", "clampToScreen")
GUI_150 = {*TEXT_STYLES, *MODAL_FLAGS, "modalMaskColor", "threadSlots", "threadLayout"}
GUI_CHILDREN = {
    "machineController", "machine_controller", "machine", "factoryController", "factory_controller",
    "factory", "style", "subGuis", "texts", "buttons", "cycleStates", "sliders", "smartInterfaceEditors",
}


def unique_keys(pairs):
    result = {}
    for key, value in pairs:
        if key in result:
            raise ValueError(f"重复键 {key}")
        result[key] = value
    return result


def finite_number(raw):
    value = float(raw)
    if not math.isfinite(value):
        raise ValueError(f"无效或超出范围的数字 {raw}")
    return value


def require(condition, message):
    if not condition:
        raise ValueError(message)


def objects(value, label):
    require(isinstance(value, list) and all(isinstance(row, dict) for row in value),
            f"{label} 应为对象数组")
    return value


def text(node, key):
    value = node.get(key)
    return value.strip() if isinstance(value, str) else ""


def machine_key(name):
    name = name.strip().lower()
    return name if ":" in name else "modularmachinery:" + name


def script_handlers(paths):
    """Collect simple literal registrations only. Other dispatch styles need review."""
    handlers = {}
    registration = re.compile(r'\bMMCEGEEvents\.onControllerButtonClick\s*\(\s*("[^"]+"|\w+)\s*,')
    for path in paths:
        script = path.read_text(encoding="utf-8-sig")
        constants = dict(re.findall(r'\b(?:val|var)\s+(\w+)(?:\s+as\s+string)?\s*=\s*"([^"]+)"', script))
        calls = list(registration.finditer(script))
        for pos, call in enumerate(calls):
            token = call.group(1)
            name = token.strip('"') if token.startswith('"') else constants.get(token)
            if not name:
                continue
            end = calls[pos + 1].start() if pos + 1 < len(calls) else len(script)
            ids = re.findall(r'\.buttonId\s*(?:==|!=)\s*"([^"]+)"', script[call.end():end])
            handlers.setdefault(machine_key(name), set()).update(ids)
    return handlers


def check_recipe(root):
    for pos, req in enumerate(objects(root.get("requirements", []), "requirements")):
        label = f"requirements[{pos}]"
        kind = text(req, "type")
        raw = str(req.get("amount", ""))
        if kind in {"fluid", "gas", "modularmachinery:fluid", "modularmachinery:gas"}:
            if re.fullmatch("[0-9]+", raw) and int(raw) > 2147483647:
                raise ValueError(f"{label} 超过 int，请改用 mmceguiext:{kind.split(':')[-1]}_long")
        if kind not in LONG_TYPES:
            if kind.startswith("mmceguiext:") and "long" in kind:
                raise ValueError(f"{label} 此版本无法识别 {kind}")
            continue
        require(root.get("machine") and (root.get("registryName") or root.get("registryname"))
                and "recipeTime" in root, "Long 配方缺少 machine、registryName 或 recipeTime")
        require(req.get("io-type") in ("input", "output"), f"{label} 检查 io-type")
        require(text(req, LONG_TYPES[kind]), f"{label} 缺少 {LONG_TYPES[kind]} 名称")
        require(re.fullmatch("[0-9]+", raw) and int(raw) <= 9223372036854775807,
                f"{label}.amount 须为非负十进制 long 整数或数字字符串")
        chance = req.get("chance", 1)
        require(type(chance) in (int, float) and 0 <= chance <= 1, f"{label}.chance 须为 0–1 的数值")


def check_hatch(root):
    for part in objects(root.get("components", []), "components"):
        require(text(part, "type") and part.get("io") in ("input", "output"),
                "根 components[] 用 type 和 io 声明机器接口")
    for name in ("fluidCapacity", "gasCapacity", "energyCapacity", "energyTransfer", "capacity"):
        if name in root:
            raw = str(root[name])
            require(re.fullmatch("[0-9]+", raw) and 0 < int(raw) <= 9223372036854775807,
                    f"{name} 须为正整数且在 long 范围内")
    gui = root.get("gui", {})
    require(isinstance(gui, dict), "gui 应为对象")
    for part in objects(gui.get("components", []), "gui.components"):
        if part.get("type") in ("slot_grid", "slots"):
            rows, cols = part.get("rows", 1), part.get("columns", part.get("cols", 1))
            require(type(rows) is int and type(cols) is int and 1 <= rows <= 256
                    and 1 <= cols <= 256 and rows * cols <= 4096, "网格行列各 1–256，总数最多 4096")


def gui_features(node):
    """Inspect only GUI containers. Item NBT and recipe data can have unrelated keys."""
    if isinstance(node, list):
        for item in node:
            yield from gui_features(item)
    elif isinstance(node, dict):
        for key, value in node.items():
            if key in GUI_150:
                yield key
            elif key in GUI_CHILDREN:
                yield from gui_features(value)


def check_version(root, folder, ext, target):
    if target == "1.5.0":
        return
    problems = []
    if folder in (ITEMS, MIXED_IN, MIXED_OUT):
        fields = {"styleFile", "guiStyleFile", "gui_style_file"}.intersection(root)
        if folder == MIXED_OUT and target in ("1.4.1", "1.4.2-beta.1"):
            gui = root.get("gui")
            parts = gui.get("components") if isinstance(gui, dict) else None
            if isinstance(parts, list) and any(isinstance(part, dict) and text(part, "role") == "capacity_card"
                                               for part in parts):
                problems.append("混合输出 capacity_card 需要 1.4.2 或更高版本")
    elif ext is not None or folder in ("subgui", "styles"):
        fields = set(gui_features(ext if ext is not None else root))
    else:
        return
    if fields:
        problems.append("、".join(sorted(fields)) + " 需要 1.5.0")
    require(not problems, f"目标 {target}，" + "，".join(problems))


def check_bus(root, kind, warnings):
    if kind == ITEMS:
        config = objects(root.get("configSlots", []), "configSlots")
        storage = objects(root.get("storageSlots", []), "storageSlots")
        require(config and len(config) == len(storage), "物品输入要求顶层 configSlots 与 storageSlots 成对")
        return
    gui = root.get("gui", {})
    require(isinstance(gui, dict), "gui 应为对象")
    parts = objects(gui.get("components", []), "gui.components")
    if not parts and kind == MIXED_IN:
        warnings.append("未找到混合输入组件，请核对旧式顶层槽位和储罐字段")
        return
    require(0 < len(parts) <= 2048, "混合总线应提供 1–2048 个 gui.components")
    roles = {"item_storage": "slot", "fluid_storage": "tank", "gas_storage": "tank", "capacity_card": "slot"}
    if kind == MIXED_IN:
        roles.update(item_config="slot", fluid_config="slot", gas_config="slot")
    seen = {role: set() for role in roles}
    for pos, part in enumerate(parts):
        label = f"gui.components[{pos}]"
        if part.get("type") == "player_inventory":
            continue
        role = text(part, "role")
        if role == "item_output":
            role = "item_storage"
        require(role in roles and part.get("type") == roles[role], f"{label} 总线 type/role 组合无效")
        require("slotIndices" not in part, f"{label} 总线组件请用 index")
        indexes = seen[role]
        index = part.get("index", max(indexes, default=-1) + 1)
        require(type(index) is int and 0 <= index <= 4095 and index not in indexes,
                f"{label} {role} 下标重复或超出 0–4095")
        indexes.add(index)
    if kind == MIXED_IN:
        for medium in ("item", "fluid", "gas"):
            if seen[medium + "_config"] != seen[medium + "_storage"]:
                warnings.append(f"{medium} 的配置与存储 index 未配对")


def check_color(value, label):
    number = type(value) is int and -(2**31) <= value < 2**32
    hex_color = isinstance(value, str) and re.fullmatch(r"(?:#|0[xX])?(?:[0-9a-fA-F]{2}){3,4}", value.strip())
    require(number or hex_color, f"{label} 请用 32 位整数、RRGGBB 或 AARRGGBB")


def check_text_styles(node, label):
    for key in TEXT_STYLES:
        if key not in node:
            continue
        path = f"{label}.{key}"
        style = node[key]
        require(isinstance(style, dict), f"{path} 应为对象")
        if "color" in style:
            check_color(style["color"], f"{path}.color")
        for name in ("scale", "charSpacing", "lineSpacing"):
            if name in style:
                require(type(style[name]) in (int, float), f"{path}.{name} 应为数值")
        if "scale" in style:
            require(0.05 <= style["scale"] <= 8, f"{path}.scale 范围为 0.05–8")
        if "align" in style:
            require(style["align"] in ("left", "center", "right"), f"{path}.align 应为 left、center 或 right")
        for name in ("shadow", "wrap"):
            if name in style:
                require(type(style[name]) is bool, f"{path}.{name} 应为布尔值")
        if "maxWidth" in style:
            width = style["maxWidth"]
            require(type(width) is int and 0 <= width <= 8192, f"{path}.maxWidth 范围为 0–8192")


def check_layout(node, owner, warnings):
    for key in MODAL_FLAGS:
        if key in node:
            require(type(node[key]) is bool, f"{key} 应为布尔值")
    if "modalMaskColor" in node:
        check_color(node["modalMaskColor"], "modalMaskColor")
    if "threadSlots" not in node and "threadLayout" not in node:
        return
    require(owner[1] == "factory", "线程槽需要 factoryController")
    if "threadLayout" in node:
        require(node["threadLayout"] in ("slots", "queue"), "threadLayout 应为 slots 或 queue")
    slots = objects(node.get("threadSlots", []), "threadSlots")
    require(len(slots) <= 512, "单份 threadSlots 最多 512 项")
    if bool(slots) != (node.get("threadLayout") == "slots"):
        warnings.append("请核对 threadLayout、threadSlots 和全局配置合并后的布局")
    for index, slot in enumerate(slots):
        label = f"threadSlots[{index}]"
        match = slot.get("match", "auto")
        require(match in ("index", "normal_index", "core", "core_name", "auto"), f"{label}.match 无效")
        if match == "core_name":
            require(text(slot, "threadName") or text(slot, "coreName") or text(slot, "name"),
                    f"{label} 缺少核心线程名 threadName")
        if match in ("index", "normal_index") or "index" in slot:
            value = slot.get("index")
            require(type(value) is int and (-1 if match in ("auto", "core") else 0) <= value <= 512,
                    f"{label}.index 缺失或超出范围")
        for key, minimum in (("x", 0), ("y", 0), ("width", 24), ("height", 16)):
            value = slot.get(key, slot.get(key[0]))
            require(type(value) is int and minimum <= value <= 4096,
                    f"{label}.{key} 需要 {minimum}–4096 的整数")
        for key in ("visible", "showBackground", "showProgress", "showText"):
            if key in slot:
                require(type(slot[key]) is bool, f"{label}.{key} 应为布尔值")


def check_controls(node, owner, targets, links, warnings, handlers):
    require(isinstance(node, dict), "控制器或子窗口应为对象")
    check_layout(node, owner, warnings)
    for name in ("texts", "buttons", "sliders", "smartInterfaceEditors"):
        for index, item in enumerate(objects(node.get(name, []), name)):
            check_text_styles(item, f"{name}[{index}]")
            if name == "buttons":
                for state in objects(item.get("cycleStates", []), "cycleStates"):
                    check_text_styles(state, f"buttons[{index}].cycleStates")
    for sub in objects(node.get("subGuis", []), "subGuis"):
        require(text(sub, "id"), "缺少子窗口 id")
        targets.add((*owner, sub["id"]))
        check_controls(sub, owner, targets, links, warnings, handlers)
    if "style" in node and "id" in node:
        check_controls(node["style"], owner, targets, links, warnings, handlers)
    for kind in ("buttons", "hotkeys"):
        for pos, button in enumerate(objects(node.get(kind, []), kind)):
            label = f"{kind}[{pos}]"
            action = text(button, "action")
            if kind == "buttons":
                require("x" in button and "y" in button, f"{label} 缺少 x/y")
            if action == "event":
                event_id = text(button, "buttonId")
                if not event_id:
                    warnings.append(f"{label} 请显式给出 buttonId 并核对脚本")
                elif handlers is not None and event_id not in handlers.get(owner[0], set()):
                    warnings.append(f"{label} 脚本未找到 {owner[0]} 的按钮字面值 {event_id}，请核对事件分派")
            if action == "page":
                require(button.get("targetPage") or button.get("targetState"), f"{label} 缺少目标页")
            if action == "subgui" or "targetSubGui" in button:
                require(text(button, "targetSubGui"), f"{label} 缺少 targetSubGui")
                links.append((*owner, button["targetSubGui"]))
            if action in ("smart_set", "smart_add"):
                key = text(button, "dataPortKey") or (kind == "buttons" and text(button, "key"))
                require(key and "value" in button, f"{label} 缺少数据键或 value")
                if action == "smart_add":
                    require(type(button["value"]) in (float, int), f"{label} smart_add 要用数值")
    for editor in objects(node.get("smartInterfaceEditors", []), "smartInterfaceEditors"):
        require("x" in editor and "y" in editor and (editor.get("virtualKey") or editor.get("key")),
                "smartInterfaceEditors 需要 x、y 和 virtualKey")
    for kind in ("progressBars", "dynamicVisuals", "sliders"):
        for item in objects(node.get(kind, []), kind):
            require("x" in item and "y" in item and ("width" in item or "w" in item)
                    and ("height" in item or "h" in item), f"{kind} 需要 x、y、width 和 height")
            if kind == "progressBars":
                require(isinstance(item.get("source", ""), str), "progressBars.source 用字符串")
            elif kind == "dynamicVisuals":
                require(isinstance(item.get("source", {}), dict), "dynamicVisuals.source 用对象")
                require(item.get("renderer") or item.get("rendererSwitchByValue"), "dynamicVisuals 缺少 renderer")
            elif not any(text(item, key) for key in ("key", "virtualKey", "dataPortKey", "interfaceType")):
                warnings.append("请核对 sliders 的数据键 key")


def check_file(path, folder, blocks, targets, links, warnings, handlers, target):
    root = json.loads(path.read_text(encoding="utf-8-sig"), object_pairs_hook=unique_keys,
                      parse_constant=finite_number, parse_float=finite_number)
    if folder in BLOCKS | {"capacity_cards"}:
        require(path.parent.name == folder, f"请直接放在 {folder}/ 下，游戏不会递归扫描此目录")
    if folder == "capacity_cards":
        cards = objects(root if isinstance(root, list) else [root], "容量卡")
        require(cards and all(text(card, "item") for card in cards), "容量卡缺少 item")
        return
    require(isinstance(root, dict), "配置根节点应为对象")
    ext = root.get("mmce_gui_ext", root.get("mmceGuiExt", root.get("mmce-gui-ext")))
    check_version(root, folder, ext, target)
    if folder in BLOCKS:
        block = text(root, "id").split(":", 1)[-1].lower()
        require(block and len(block) <= 128 and re.fullmatch("[a-z0-9_./-]+", block)
                and ".." not in block and all(s not in ("", ".") for s in block.split("/")), "方块 id 路径无效")
        require(block not in blocks, f"注册路径 {block} 与 {blocks.get(block)} 冲突")
        blocks[block] = path
        if folder == HATCHES:
            check_hatch(root)
        else:
            check_bus(root, folder, warnings)
        return
    if folder == "recipes" or "requirements" in root:
        check_recipe(root)
        return
    name = text(root, "registryname") or text(root, "registryName")
    machine = machine_key(name)
    if folder == "subgui" and ext is None:
        require(name and text(root, "id"), "独立子窗口缺少 registryname 或 id")
        owner = (machine, "factory" if text(root, "controller").lower().startswith("factory") else "machine")
        targets.add((*owner, root["id"]))
        check_controls(root, owner, targets, links, warnings, handlers)
    elif ext is not None:
        require(name and isinstance(ext, dict), "需要 registryname 与 mmce_gui_ext 对象")
        if path.name.endswith(".var.json"):
            warnings.append("机器样式加载会跳过 .var.json")
        for kind in ("machine", "factory"):
            for key in (kind + "Controller", kind + "_controller", kind):
                if key in ext:
                    check_controls(ext[key], (machine, kind), targets, links, warnings, handlers)
                    break
        if not any(key in ext for key in ("machineController", "factoryController")):
            warnings.append("请核对控制器节点名称或旧别名")
    elif folder == "styles" and any(key in root for key in ("textStyle", "texts", "layers", "background", "tank")):
        check_text_styles(root, "style")
        for pos, line in enumerate(objects(root.get("texts", []), "texts")):
            require(text(line, "value"), f"texts[{pos}] 缺少 value")
            check_text_styles(line, f"texts[{pos}]")
    elif folder != "machinery":
        warnings.append("仅检查了 JSON 语法，请核对相对目录和实际用途")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("paths", nargs="+", type=Path, help="JSON 文件或包含目标配置子目录的文件夹")
    parser.add_argument("--zs", action="append", type=Path, help="可重复指定，提示可能缺失的 ZS 按钮处理")
    parser.add_argument("--target", choices=("1.4.1", "1.4.2-beta.1", "1.4.2", "1.5.0"), default="1.5.0",
                        help="目标 MMCEME 版本，默认 1.5.0")
    args = parser.parse_args()
    try:
        handlers = script_handlers(args.zs) if args.zs else None
    except (OSError, UnicodeError) as exc:
        parser.error(str(exc))
    files = {}
    for path in args.paths:
        if path.is_file() and path.suffix.lower() == ".json":
            candidates = [path.resolve()]
        elif path.is_dir():
            candidates = path.resolve().rglob("*.json")
        else:
            parser.error(f"需要已有目录或 JSON 文件 {path}")
        for file in candidates:
            folder = next((p.name for p in file.parents if p.name in FOLDERS), None)
            if folder or path.is_file():
                files[file] = folder
    if not files:
        parser.error("未找到已知目录中的配置，请直接指定 JSON 文件")
    blocks, targets, missing = {}, set(), []
    errors = 0
    for file, folder in sorted(files.items()):
        links, warnings = [], []
        try:
            check_file(file, folder, blocks, targets, links, warnings, handlers, args.target)
            missing.extend((file, link) for link in links)
        except (ValueError, OSError, RecursionError) as exc:
            print(f"ERROR {file}  {exc}")
            errors += 1
        for warning in warnings:
            print(f"WARN {file}  {warning}")
    for file, link in missing:
        if link not in targets:
            print(f"WARN {file}  本次输入未找到子窗口 {' / '.join(link)}")
    print(f"检查 {len(files)} 个 JSON，{errors} 个文件有错误")
    return int(errors > 0)


if __name__ == "__main__":
    sys.exit(main())
