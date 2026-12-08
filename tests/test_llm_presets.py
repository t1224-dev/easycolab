"""Unit tests for Huihui-Qwen3.5-9B GGUF preset registration and notebook sync."""

import ast
import json
import os
from typing import Any, Dict, List, Optional, Tuple
import unittest

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
APP_PY_PATH = os.path.join(REPO_ROOT, "app.py")
NOTEBOOK_PATH = os.path.join(REPO_ROOT, "EasyColab_Server.ipynb")


def _extract_app_constants():
    with open(APP_PY_PATH, "r", encoding="utf-8") as f:
        source = f.read()
    tree = ast.parse(source, filename=APP_PY_PATH)
    wanted = {
        "SELECTED_MODEL_ID",
        "QWEN_CONTEXT_LENGTH",
        "MINIMAX_H3_BF16_FILES",
        "MODEL_CATALOG",
    }
    selected = []
    for node in tree.body:
        if isinstance(node, ast.Assign):
            if any(isinstance(t, ast.Name) and t.id in wanted for t in node.targets):
                selected.append(node)
        elif isinstance(node, ast.AnnAssign) and isinstance(node.target, ast.Name) and node.target.id in wanted:
            selected.append(node)

    mod = ast.Module(body=selected, type_ignores=[])
    ast.fix_missing_locations(mod)
    ns = {
        "Any": Any,
        "Dict": Dict,
        "List": List,
        "Optional": Optional,
        "Tuple": Tuple,
    }
    exec(compile(mod, APP_PY_PATH, "exec"), ns)
    return ns, source


class LlmPresetsTest(unittest.TestCase):
    def test_huihui_9b_preset_and_defaults(self):
        ns, _ = _extract_app_constants()
        self.assertEqual(ns["SELECTED_MODEL_ID"], "huihui_qwen35_9b_gguf")
        self.assertEqual(ns["QWEN_CONTEXT_LENGTH"], 32768)

        catalog = ns["MODEL_CATALOG"]
        self.assertIn("huihui_qwen35_9b_gguf", catalog)
        spec = catalog["huihui_qwen35_9b_gguf"]
        self.assertEqual(spec["repo_id"], "mradermacher/Huihui-Qwen3.5-9B-abliterated-GGUF")
        self.assertEqual(spec["modality"], "llm_vlm")
        self.assertEqual(spec["pipeline_arch"], "gguf")
        self.assertIs(spec["default_enable_thinking"], False)

        files = [fn for fn, _ in spec["files"]]
        self.assertEqual(files, ["Huihui-Qwen3.5-9B-abliterated.Q4_K_M.gguf"])
        self.assertFalse(any("mmproj" in fn.lower() or "mtp" in fn.lower() for fn in files))

    def test_notebook_cell5_matches_app_py(self):
        with open(APP_PY_PATH, "r", encoding="utf-8") as f:
            app_source = f.read()
        with open(NOTEBOOK_PATH, "r", encoding="utf-8") as f:
            nb = json.load(f)
        cell5_source = "".join(nb["cells"][5]["source"])
        self.assertEqual(cell5_source, app_source)


if __name__ == "__main__":
    unittest.main()
