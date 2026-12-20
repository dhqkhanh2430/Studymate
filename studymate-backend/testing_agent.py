from __future__ import annotations

import argparse
import ast
import json
import os
import re
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from datetime import datetime
from pathlib import Path
from urllib import request as urlrequest
from urllib.error import HTTPError, URLError


COVERAGE_TARGET_PCT = 80.0
SCRIPT_PATH = Path(__file__).resolve()
REPO_ROOT = SCRIPT_PATH.parent.parent
FALLBACK_STUB_MARKER = "Fallback stub: pending concrete assertions"


def load_env(repo_root: Path = REPO_ROOT) -> None:
    """Nạp các biến môi trường từ file .env (nếu có) trong backend hoặc root."""
    for env_path in [repo_root / "studymate-backend" / ".env", repo_root / ".env"]:
        if env_path.exists():
            content = env_path.read_text(encoding="utf-8", errors="replace")
            for line in content.splitlines():
                line = line.strip()
                if line and not line.startswith("#") and "=" in line:
                    key, val = line.split("=", 1)
                    key = key.strip()
                    val = val.strip().strip("'\"")
                    if key and key not in os.environ:
                        os.environ[key] = val


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="PA5 Automated Unit Testing Agent")
    default_backend = REPO_ROOT / "studymate-backend"
    default_android = REPO_ROOT / "studymate-frontend"

    parser.add_argument("--backend-dir", default=default_backend, help="Thư mục mã nguồn Python cần test")
    parser.add_argument("--unit-test-dir", default=REPO_ROOT / "tests" / "unit", help="Thư mục lưu/chạy unit test")
    parser.add_argument(
        "--system-test-dir",
        default=REPO_ROOT / "tests" / "system",
        help="Thư mục chứa API system tests",
    )
    parser.add_argument(
        "--feature-map",
        default=REPO_ROOT / "tests" / "system" / "feature_map.json",
        help="JSON ánh xạ system-test scenarios tới use cases",
    )
    parser.add_argument("--report-dir", default=REPO_ROOT / "reports" / "agent", help="Thư mục xuất báo cáo")
    parser.add_argument(
        "--no-generate",
        action="store_true",
        help="Chỉ chạy test hiện có, không tự sinh file test cho module còn thiếu",
    )
    parser.add_argument(
        "--overwrite",
        action="store_true",
        help="Ghi đè file test đã tồn tại (mặc định giữ nguyên test thủ công)",
    )
    parser.add_argument(
        "--run-android",
        action="store_true",
        help="Chạy thêm ./gradlew testDebugUnitTestCoverage",
    )
    parser.add_argument("--android-dir", default=default_android, help="Thư mục dự án Android (nếu có)")
    return parser.parse_args()


def discover_targets(backend_dir: Path) -> list[Path]:
    if not backend_dir.exists():
        return []
    targets = []
    for path in sorted(backend_dir.rglob("*.py")):
        if "__pycache__" in path.parts:
            continue
        if (
            path.name in {"__init__.py", "__innit__.py", "testing_agent.py"}
            or path.name.startswith("test_")
            or path.name.endswith("_test.py")
        ):
            continue
        targets.append(path)
    return targets


def module_import_name(src_path: Path, backend_dir: Path) -> str:
    """Return a Python import path rooted at the backend directory."""
    relative = src_path.relative_to(backend_dir)
    return ".".join(relative.with_suffix("").parts)


def extract_symbols(source_code: str) -> tuple[list[str], list[str], dict[str, list[str]]]:
    """Trích xuất class, hàm top-level (cả sync/async) và method công khai bằng AST."""
    classes: list[str] = []
    public_funcs: list[str] = []
    class_methods: dict[str, list[str]] = {}
    try:
        tree = ast.parse(source_code)
    except SyntaxError:
        classes = re.findall(r"^class\s+([A-Za-z_][A-Za-z0-9_]*)\s*[:(]", source_code, re.M)
        funcs = re.findall(r"^(?:async\s+)?def\s+([A-Za-z_][A-Za-z0-9_]*)\s*\(", source_code, re.M)
        return classes, [f for f in funcs if not f.startswith("_")], {}

    for node in tree.body:
        if isinstance(node, ast.ClassDef):
            classes.append(node.name)
            methods = [
                item.name
                for item in node.body
                if isinstance(item, (ast.FunctionDef, ast.AsyncFunctionDef))
                and (not item.name.startswith("_") or item.name == "__init__")
            ]
            class_methods[node.name] = methods
        elif isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)) and not node.name.startswith("_"):
            public_funcs.append(node.name)

    return classes, public_funcs, class_methods


def extract_python_code(raw_content: str) -> str:
    """Tách code Python từ markdown fence nếu model trả về kèm giải thích."""
    fenced = re.findall(r"```(?:python)?\s*\n(.*?)```", raw_content, flags=re.S | re.I)
    if fenced:
        return max(fenced, key=len).strip()
    return raw_content.strip()


def validate_generated_tests(code: str) -> None:
    """Reject generated files that are syntactically valid but contain no real tests."""
    tree = ast.parse(code)
    tests = [
        node for node in ast.walk(tree)
        if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef))
        and node.name.startswith("test_")
    ]
    if not tests:
        raise ValueError("AI response contains no pytest test functions")
    if not any(isinstance(node, ast.Assert) for test in tests for node in ast.walk(test)):
        raise ValueError("AI response contains no assertions")


def call_ai_generator(module_import: str, source_code: str) -> tuple[str | None, str | None]:
    """Gọi Groq AI (dùng gói groq hoặc HTTP endpoint mặc định) nếu có GROQ_API_KEY. Trả về (code, error_reason)."""
    load_env()

    api_key = (
        os.getenv("GROQ_API_KEY")
        or os.getenv("OPENAI_API_KEY")
        or os.getenv("TEST_AGENT_API_KEY")
        or ""
    )
    base_url = (
        os.getenv("GROQ_BASE_URL")
        or os.getenv("OPENAI_BASE_URL")
        or os.getenv("TEST_AGENT_BASE_URL")
        or "https://api.groq.com/openai/v1"
    ).rstrip("/")

    model = (
        os.getenv("GROQ_MODEL")
        or os.getenv("AI_MODEL")
        or "openai/gpt-oss-120b"
    )

    if not api_key:
        return None, "missing_env_credentials"

    prompt = (
        f"Write pytest unit tests for Python module `{module_import}`.\n"
        "Requirements:\n"
        "1. Cover Normal cases, Boundary Value Analysis (BVA), and Error/Exception cases.\n"
        "2. Use unittest.mock (patch, MagicMock) to isolate databases, network, and external dependencies.\n"
        "3. Every test must contain meaningful assertions on real functions/classes from the module.\n"
        "4. Return ONLY valid, runnable Python code.\n\n"
        f"SOURCE:\n{source_code[:8000]}"
    )

    # 1. Thử sử dụng thư viện Groq chính thức (giống studymate-backend/routers/chatbot.py)
    try:
        from groq import Groq
        client = Groq(api_key=api_key)
        completion = client.chat.completions.create(
            model=model,
            messages=[
                {"role": "system", "content": "You are a senior QA engineer writing deterministic pytest suites."},
                {"role": "user", "content": prompt},
            ],
            temperature=0.2,
        )
        raw = completion.choices[0].message.content or ""
        code = extract_python_code(raw)
        validate_generated_tests(code)
        return code, None
    except ImportError:
        pass  # Nếu chưa cài package `groq`, tự động chuyển sang urllib bên dưới
    except Exception as exc:
        return None, f"groq_sdk_error: {type(exc).__name__}: {str(exc)}"

    # 2. Fallback sang HTTP request với urllib nếu chưa cài thư viện `groq`
    endpoint = base_url if base_url.endswith("/chat/completions") else f"{base_url}/chat/completions"
    payload = json.dumps(
        {
            "model": model,
            "temperature": 0.2,
            "messages": [
                {"role": "system", "content": "You are a senior QA engineer writing deterministic pytest suites."},
                {"role": "user", "content": prompt},
            ],
        }
    ).encode("utf-8")

    req = urlrequest.Request(
        endpoint,
        data=payload,
        headers={"Content-Type": "application/json", "Authorization": f"Bearer {api_key}"},
        method="POST",
    )
    try:
        with urlrequest.urlopen(req, timeout=60) as resp:
            data = json.loads(resp.read().decode("utf-8"))
        raw = data["choices"][0]["message"]["content"]
        code = extract_python_code(raw)
        validate_generated_tests(code)
        return code, None
    except SyntaxError as exc:
        return None, f"ai_syntax_error: {exc.msg} (line {exc.lineno})"
    except ValueError as exc:
        return None, f"ai_invalid_tests: {exc}"
    except HTTPError as exc:
        return None, f"http_error_{exc.code}"
    except (URLError, KeyError, IndexError, json.JSONDecodeError, TimeoutError) as exc:
        return None, f"api_error: {type(exc).__name__}"


def resolve_test_file(
    src_path: Path,
    backend_dir: Path,
    unit_test_dir: Path,
    stem_counts: Counter[str],
) -> Path:
    """Tránh ghi đè khi các thư mục con có file trùng tên, vẫn giữ tương thích test thủ công."""
    rel = src_path.relative_to(backend_dir)
    flat_name = f"test_{'_'.join(rel.with_suffix('').parts)}.py"
    candidates = [
        unit_test_dir / rel.parent / f"test_{rel.stem}.py",
        unit_test_dir / flat_name,
    ]
    if stem_counts[rel.stem] == 1:
        candidates.append(unit_test_dir / f"test_{rel.stem}.py")

    for existing in candidates:
        if existing.exists():
            return existing

    if stem_counts[rel.stem] == 1 and len(rel.parts) == 1:
        return unit_test_dir / f"test_{rel.stem}.py"
    return unit_test_dir / flat_name


def process_targets(
    targets: list[Path],
    backend_dir: Path,
    unit_test_dir: Path,
    generate: bool,
    overwrite: bool,
) -> list[dict]:
    records = []
    unit_test_dir.mkdir(parents=True, exist_ok=True)
    stem_counts = Counter(p.stem for p in targets)

    for src_path in targets:
        module_import = module_import_name(src_path, backend_dir)
        test_file = resolve_test_file(src_path, backend_dir, unit_test_dir, stem_counts)

        source_code = src_path.read_text(encoding="utf-8", errors="replace")
        classes, funcs, _ = extract_symbols(source_code)
        existing_code = (
            test_file.read_text(encoding="utf-8", errors="replace")
            if test_file.exists()
            else ""
        )
        existing_is_stub = FALLBACK_STUB_MARKER in existing_code

        status = "existing_only"
        note = ""
        if generate:
            if overwrite or not test_file.exists() or existing_is_stub:
                test_file.parent.mkdir(parents=True, exist_ok=True)
                ai_code, err = call_ai_generator(module_import, source_code)
                if ai_code:
                    test_file.write_text(ai_code, encoding="utf-8")
                    status = "generated_ai"
                elif existing_is_stub:
                    status = "incomplete_existing_stub"
                    note = err or "Existing fallback test needs real assertions"
                else:
                    status = "generation_failed"
                    note = err or ""
            else:
                status = "skipped_existing"
        elif not test_file.exists():
            status = "missing_test"
        else:
            existing_code = test_file.read_text(encoding="utf-8", errors="replace")
            if FALLBACK_STUB_MARKER in existing_code:
                status = "incomplete_existing_stub"
                note = "Existing test file contains skipped fallback placeholders"

        records.append(
            {
                "component": module_import,
                "source_file": str(src_path),
                "test_file": str(test_file),
                "classes": classes,
                "functions": funcs,
                "module_import": module_import,
                "generation_status": status,
                "note": note,
            }
        )
    return records


def run_cmd(
    cmd: list[str],
    cwd: Path | None = None,
    env: dict[str, str] | None = None,
) -> tuple[int, str]:
    try:
        proc = subprocess.run(
            cmd,
            cwd=str(cwd) if cwd else None,
            env=env,
            capture_output=True,
            text=True,
            encoding="utf-8",
            errors="replace",
        )
        output = (proc.stdout or "") + ("\n" + proc.stderr if proc.stderr else "")
        return proc.returncode, output.strip()
    except OSError as exc:
        return -1, f"Failed to execute command {cmd[0]}: {exc}"


def _ast_method_coverage_fallback(files_data: dict) -> tuple[int, int]:
    """Fallback tính Method/Function Coverage bằng AST nếu coverage.py bản cũ không có mục 'functions'."""
    total_funcs = 0
    covered_funcs = 0
    for file_key, fdata in files_data.items():
        path = Path(file_key)
        if not path.exists():
            continue
        executed = set(fdata.get("executed_lines", []))
        try:
            tree = ast.parse(path.read_text(encoding="utf-8", errors="replace"))
        except SyntaxError:
            continue
        for node in ast.walk(tree):
            if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef)) and node.body:
                total_funcs += 1
                body_nodes = node.body
                if (
                    len(body_nodes) > 1
                    and isinstance(body_nodes[0], ast.Expr)
                    and isinstance(body_nodes[0].value, ast.Constant)
                    and isinstance(body_nodes[0].value.value, str)
                ):
                    body_nodes = body_nodes[1:]
                start_ln = body_nodes[0].lineno
                end_ln = getattr(node, "end_lineno", start_ln) or start_ln
                if any(ln in executed for ln in range(start_ln, end_ln + 1)):
                    covered_funcs += 1
    return covered_funcs, total_funcs


def parse_coverage_json(cov_path: Path) -> dict:
    if not cov_path.exists():
        return {"available": False}

    data = json.loads(cov_path.read_text(encoding="utf-8"))
    totals = data.get("totals", {})
    num_stmts = totals.get("num_statements", 0)
    covered_stmts = totals.get("covered_lines", 0)
    num_branches = totals.get("num_branches", 0)
    covered_branches = totals.get("covered_branches", 0)

    files = data.get("files", {})
    total_funcs = 0
    covered_funcs = 0
    has_native_funcs = False
    for fdata in files.values():
        funcs = fdata.get("functions")
        if isinstance(funcs, dict):
            named_funcs = {k: v for k, v in funcs.items() if k != ""}
            if named_funcs:
                has_native_funcs = True
                total_funcs += len(named_funcs)
                covered_funcs += sum(
                    1 for v in named_funcs.values() if v.get("summary", {}).get("covered_lines", 0) > 0
                )

    if not has_native_funcs:
        covered_funcs, total_funcs = _ast_method_coverage_fallback(files)

    stmt_pct = round((covered_stmts / num_stmts * 100) if num_stmts else 0.0, 2)
    branch_pct = round((covered_branches / num_branches * 100) if num_branches else 0.0, 2)
    method_pct = round((covered_funcs / total_funcs * 100) if total_funcs else 0.0, 2)

    return {
        "available": True,
        "statement_coverage_pct": stmt_pct,
        "meets_target_80": stmt_pct >= COVERAGE_TARGET_PCT,
        "branch_coverage_pct": branch_pct,
        "method_coverage_pct": method_pct,
        "covered_methods": covered_funcs,
        "total_methods": total_funcs,
        "raw_totals": totals,
    }


def parse_junit_xml(junit_path: Path) -> dict:
    """Parse JUnit XML để liệt kê từng test case (Tên, Script/Class, Passed/Failed/Skipped) cho báo cáo PA5 c.4."""
    if not junit_path.exists():
        return {"available": False, "summary": {}, "cases": []}

    tree = ET.parse(junit_path)
    root = tree.getroot()
    cases = []
    counts = {"total": 0, "passed": 0, "failed": 0, "error": 0, "skipped": 0}

    for tc in root.iter("testcase"):
        name = tc.attrib.get("name", "")
        classname = tc.attrib.get("classname", "")
        duration = tc.attrib.get("time", "0")
        status = "Passed"
        detail = ""

        failure = tc.find("failure")
        error = tc.find("error")
        skipped = tc.find("skipped")

        if failure is not None:
            status = "Failed"
            detail = (failure.attrib.get("message") or (failure.text or "")).strip().splitlines()[0][:160]
            counts["failed"] += 1
        elif error is not None:
            status = "Error"
            detail = (error.attrib.get("message") or (error.text or "")).strip().splitlines()[0][:160]
            counts["error"] += 1
        elif skipped is not None:
            status = "Skipped"
            detail = (skipped.attrib.get("message") or (skipped.text or "")).strip()[:160]
            counts["skipped"] += 1
        else:
            counts["passed"] += 1

        counts["total"] += 1
        cases.append(
            {
                "name": name,
                "script": classname,
                "status": status,
                "time_sec": duration,
                "detail": detail,
            }
        )

    return {"available": True, "summary": counts, "cases": cases}


def parse_functional_coverage(
    feature_map_path: Path,
    junit_summary: dict,
    mapping_key: str = "scenario_ids",
) -> dict:
    if not feature_map_path.exists() or not junit_summary.get("available"):
        return {"available": False, "covered_features": 0, "total_features": 0}

    feature_map = json.loads(feature_map_path.read_text(encoding="utf-8"))
    cases = junit_summary.get("cases", [])
    features = []
    for feature in feature_map.get("features", []):
        scenario_ids = feature.get(mapping_key, [])
        matched_cases = [
            case for case in cases
            if any(scenario_id in case.get("name", "") for scenario_id in scenario_ids)
        ]
        features.append(
            {
                "id": feature["id"],
                "name": feature["name"],
                "scenario_ids": scenario_ids,
                "executed_scenarios": len(matched_cases),
                "covered": bool(matched_cases),
                "failed_scenarios": sum(case["status"] in {"Failed", "Error"} for case in matched_cases),
            }
        )

    total_features = len(features)
    covered_features = sum(feature["covered"] for feature in features)
    return {
        "available": True,
        "covered_features": covered_features,
        "total_features": total_features,
        "coverage_pct": round(
            covered_features / total_features * 100 if total_features else 0.0, 2
        ),
        "features": features,
    }


def parse_junit_directory(results_dir: Path) -> dict:
    result_files = sorted(results_dir.rglob("TEST-*.xml")) if results_dir.exists() else []
    if not result_files:
        return {"available": False, "summary": {}, "cases": []}

    summaries = [parse_junit_xml(result_file) for result_file in result_files]
    counts = Counter()
    cases = []
    for summary in summaries:
        counts.update(summary.get("summary", {}))
        cases.extend(summary.get("cases", []))
    return {"available": True, "summary": dict(counts), "cases": cases}


def parse_jacoco_xml(android_dir: Path, report_name: str | None = None) -> dict | None:
    """Tìm và đọc báo cáo JaCoCo XML của Android (nếu Gradle đã xuất)."""
    if report_name:
        xml_candidates = [android_dir / "app" / "build" / "reports" / "jacoco" / report_name]
    else:
        xml_candidates = sorted(android_dir.rglob("*jacoco*.xml")) + sorted(
            android_dir.rglob("*testDebugUnitTestCoverage*.xml")
        )
    for xml_path in xml_candidates:
        try:
            root = ET.parse(xml_path).getroot()
        except ET.ParseError:
            continue
        metrics = {}
        for counter in root.findall("counter"):
            ctype = counter.attrib.get("type")
            missed = int(counter.attrib.get("missed", 0))
            covered = int(counter.attrib.get("covered", 0))
            total = missed + covered
            pct = round((covered / total * 100) if total else 0.0, 2)
            metrics[ctype] = pct
        if "LINE" in metrics:
            statement_pct = metrics.get("LINE", 0.0)
            return {
                "report_file": str(xml_path),
                "statement_coverage_pct": statement_pct,
                "meets_target_80": statement_pct >= COVERAGE_TARGET_PCT,
                "branch_coverage_pct": metrics.get("BRANCH", 0.0),
                "method_coverage_pct": metrics.get("METHOD", 0.0),
            }
    return None


def resolve_project_path(value: str | Path) -> Path:
    path = Path(value)
    return path.resolve() if path.is_absolute() else (REPO_ROOT / path).resolve()


def main() -> int:
    load_env()
    args = parse_args()
    backend_dir = resolve_project_path(args.backend_dir)
    unit_test_dir = resolve_project_path(args.unit_test_dir)
    system_test_dir = resolve_project_path(args.system_test_dir)
    feature_map_path = resolve_project_path(args.feature_map)
    report_dir = resolve_project_path(args.report_dir)
    report_dir.mkdir(parents=True, exist_ok=True)

    targets = discover_targets(backend_dir)
    gen_records = process_targets(
        targets=targets,
        backend_dir=backend_dir,
        unit_test_dir=unit_test_dir,
        generate=not args.no_generate,
        overwrite=args.overwrite,
    )

    cov_json = report_dir / "coverage_unit.json"
    junit_xml = report_dir / "junit_unit.xml"
    if cov_json.exists():
        cov_json.unlink()
    pytest_cmd = [
        sys.executable,
        "-m",
        "pytest",
        str(unit_test_dir),
        f"--cov={backend_dir}",
        "--cov-branch",
        f"--cov-report=json:{cov_json}",
        f"--cov-report=html:{report_dir / 'htmlcov_unit'}",
        f"--junitxml={junit_xml}",
    ]

    env = os.environ.copy()
    extra_paths = [str(REPO_ROOT), str(backend_dir), str(backend_dir.parent)]
    existing_pp = env.get("PYTHONPATH", "")
    env["PYTHONPATH"] = os.pathsep.join(extra_paths + ([existing_pp] if existing_pp else []))
    env["COVERAGE_FILE"] = str(report_dir / ".coverage_unit")

    pytest_rc, pytest_out = run_cmd(pytest_cmd, cwd=REPO_ROOT, env=env)
    cov_summary = parse_coverage_json(cov_json)
    junit_summary = parse_junit_xml(junit_xml)

    system_cov_json = report_dir / "coverage_system_api.json"
    system_junit_xml = report_dir / "junit_system_api.xml"
    system_rc = -1
    system_out = "System-test directory not found or contains no Python tests."
    system_cov_summary = {"available": False}
    system_junit_summary = {"available": False, "summary": {}, "cases": []}
    if system_test_dir.exists() and any(system_test_dir.rglob("test_*.py")):
        system_cmd = [
            sys.executable,
            "-m",
            "pytest",
            str(system_test_dir),
            f"--cov={backend_dir}",
            "--cov-branch",
            f"--cov-report=json:{system_cov_json}",
            f"--cov-report=html:{report_dir / 'htmlcov_system_api'}",
            f"--junitxml={system_junit_xml}",
        ]
        system_env = env.copy()
        system_env["COVERAGE_FILE"] = str(report_dir / ".coverage_system_api")
        system_rc, system_out = run_cmd(system_cmd, cwd=REPO_ROOT, env=system_env)
        system_cov_summary = parse_coverage_json(system_cov_json)
        system_junit_summary = parse_junit_xml(system_junit_xml)
    functional_coverage = parse_functional_coverage(feature_map_path, system_junit_summary)

    android_result = None
    if args.run_android:
        android_dir = Path(args.android_dir).resolve()
        gradlew = android_dir / ("gradlew.bat" if os.name == "nt" else "gradlew")
        gradle_command = [str(gradlew)] if gradlew.exists() else (
            [shutil.which("gradle")] if shutil.which("gradle") else None
        )
        if gradle_command:
            unit_rc, unit_out = run_cmd(
                gradle_command + [":app:testDebugUnitTestCoverage"], cwd=android_dir
            )
            unit_coverage = parse_jacoco_xml(
                android_dir,
                "testDebugUnitTestCoverage/testDebugUnitTestCoverage.xml",
            )
            system_rc, system_out = run_cmd(
                gradle_command + [":app:connectedDebugAndroidTestCoverage"], cwd=android_dir
            )
            system_coverage = parse_jacoco_xml(
                android_dir, "systemTestCoverage/systemTestCoverage.xml"
            )
            android_junit = parse_junit_directory(
                android_dir / "app" / "build" / "outputs" / "androidTest-results"
            )
            android_result = {
                "unit": {
                    "exit_code": unit_rc,
                    "coverage": unit_coverage,
                    "output_tail": unit_out[-2000:],
                },
                "ui_system": {
                    "exit_code": system_rc,
                    "coverage": system_coverage,
                    "test_summary": android_junit.get("summary", {}),
                    "test_cases": android_junit.get("cases", []),
                    "functional_coverage": parse_functional_coverage(
                        feature_map_path, android_junit, "ui_test_names"
                    ),
                    "output_tail": system_out[-2000:],
                },
            }
        else:
            unavailable_message = (
                f"Không tìm thấy Gradle wrapper {gradlew} và lệnh gradle "
                "không có trong PATH."
            )
            android_result = {
                "unit": {
                    "exit_code": -1,
                    "coverage": None,
                    "output_tail": unavailable_message,
                },
                "ui_system": {
                    "exit_code": -1,
                    "coverage": None,
                    "test_summary": {},
                    "test_cases": [],
                    "functional_coverage": {"available": False},
                    "output_tail": unavailable_message,
                },
            }

    incomplete_statuses = {
        "generation_failed",
        "incomplete_existing_stub",
        "missing_test",
    }
    generation_complete = not any(
        record["generation_status"] in incomplete_statuses for record in gen_records
    )
    coverage_passed = bool(cov_summary.get("available") and cov_summary.get("meets_target_80"))
    system_cases = system_junit_summary.get("summary", {})
    system_coverage_passed = bool(
        system_cov_summary.get("available")
        and system_cov_summary.get("meets_target_80")
    )
    quality_gates = {
        "pytest_passed": pytest_rc == 0,
        "unit_coverage_available": bool(cov_summary.get("available")),
        "unit_statement_coverage_at_least_80": coverage_passed,
        "component_tests_complete": generation_complete,
        "api_system_tests_passed": system_rc == 0,
        "api_system_coverage_available": bool(system_cov_summary.get("available")),
        "api_system_statement_coverage_at_least_80": system_coverage_passed,
        "android_unit_tests_passed": android_result is None or (
            android_result.get("unit", {}).get("exit_code") == 0
        ),
        "android_unit_statement_coverage_at_least_80": android_result is None or bool(
            android_result.get("unit", {}).get("coverage")
            and android_result["unit"]["coverage"]["meets_target_80"]
        ),
        "android_system_tests_passed": android_result is None or (
            android_result.get("ui_system", {}).get("exit_code") == 0
            and bool(android_result.get("ui_system", {}).get("test_summary", {}).get("total"))
        ),
        "android_system_statement_coverage_at_least_80": android_result is None or bool(
            android_result.get("ui_system", {}).get("coverage")
            and android_result["ui_system"]["coverage"]["meets_target_80"]
        ),
    }

    report_payload = {
        "generated_at": datetime.now().isoformat(timespec="seconds"),
        "pytest_exit_code": pytest_rc,
        "test_summary": junit_summary.get("summary", {}),
        "coverage_unit": cov_summary,
        "android_unit_test": android_result,
        "android_ui_system_test": (
            android_result.get("ui_system") if android_result else None
        ),
        "pytest_system_exit_code": system_rc,
        "system_test_summary": system_cases,
        "coverage_system_api": system_cov_summary,
        "system_testing": {
            "available": system_junit_summary.get("available", False),
            "suite": "FastAPI API system tests",
            "exit_code": system_rc,
            "test_summary": system_cases,
            "coverage": system_cov_summary,
            "functional_coverage": functional_coverage,
            "test_cases": system_junit_summary.get("cases", []),
        },
        "components": gen_records,
        "test_cases": junit_summary.get("cases", []),
        "quality_gates": quality_gates,
    }
    (report_dir / "testing_agent_report.json").write_text(
        json.dumps(report_payload, indent=2, ensure_ascii=False), encoding="utf-8"
    )

    stmt_pct = cov_summary.get("statement_coverage_pct", "N/A")
    target_badge = "PASS" if coverage_passed else "FAIL"
    ts = junit_summary.get("summary", {})

    md_lines = [
        "# PA5 Testing Agent Report",
        f"- **Generated at:** {report_payload['generated_at']}",
        f"- **Pytest exit code:** {pytest_rc}",
        f"- **Test cases:** Total {ts.get('total', 0)} | Passed: {ts.get('passed', 0)} | "
        f"Failed: {ts.get('failed', 0)} | Error: {ts.get('error', 0)} | Skipped: {ts.get('skipped', 0)}",
        f"- **Statement coverage:** {stmt_pct}% (Target >= 80%: **{target_badge}**)",
        f"- **Branch coverage:** {cov_summary.get('branch_coverage_pct', 'N/A')}%",
        f"- **Method coverage:** {cov_summary.get('method_coverage_pct', 'N/A')}% "
        f"({cov_summary.get('covered_methods', 0)}/{cov_summary.get('total_methods', 0)})",
        f"- **HTML Coverage Report:** `{report_dir / 'htmlcov_unit' / 'index.html'}`",
        f"- **Component test generation complete:** {generation_complete}",
        f"- **API system tests:** {system_cases.get('passed', 0)} passed, "
        f"{system_cases.get('failed', 0) + system_cases.get('error', 0)} failed "
        f"(exit code {system_rc})",
        f"- **Use-case functional coverage:** "
        f"{functional_coverage.get('covered_features', 0)}/"
        f"{functional_coverage.get('total_features', 0)} "
        f"({functional_coverage.get('coverage_pct', 'N/A')}%)",
        "- **Use-case ID note:** The supplied specification has no UC IDs; UC01–UC06 "
        "are mapped to its first six use cases in document order.",
        "",
        "## 1. Components & Generated/Executed Test Files",
        "| Component | Source | Test File | Status | Note |",
        "| --- | --- | --- | --- | --- |",
    ]
    for r in gen_records:
        md_lines.append(
            f"| `{r['component']}` | `{r['source_file']}` | `{r['test_file']}` | "
            f"{r['generation_status']} | {r['note']} |"
        )

    md_lines.extend(
        [
            "",
            "## 2. Test Case Execution Details (PA5 c.4)",
            "| Test Case Name | Test Script / Module | Result | Time (s) | Detail |",
            "| --- | --- | --- | --- | --- |",
        ]
    )
    for tc in junit_summary.get("cases", []):
        safe_detail = tc["detail"].replace("|", "\\|")
        md_lines.append(
            f"| `{tc['name']}` | `{tc['script']}` | **{tc['status']}** | {tc['time_sec']} | {safe_detail} |"
        )

    if android_result:
        unit_android = android_result.get("unit", {})
        ui_android = android_result.get("ui_system", {})
        md_lines.extend(
            ["", "## 3. Android Unit Test", f"- **Exit code:** {unit_android.get('exit_code')}"]
        )
        if unit_android.get("coverage"):
            acov = unit_android["coverage"]
            md_lines.extend(
                [
                    f"- **Statement (Line) coverage:** {acov['statement_coverage_pct']}%",
                    f"- **Branch coverage:** {acov['branch_coverage_pct']}%",
                    f"- **Method coverage:** {acov['method_coverage_pct']}%",
                    f"- **Statement target >= 80%:** {'PASS' if acov['meets_target_80'] else 'FAIL'}",
                    f"- **JaCoCo XML:** `{acov['report_file']}`",
                ]
            )
        md_lines.extend(
            [
                "",
                "## 4. Android UI System Test",
                f"- **Exit code:** {ui_android.get('exit_code')}",
                f"- **Test cases:** Total {ui_android.get('test_summary', {}).get('total', 0)} | "
                f"Passed: {ui_android.get('test_summary', {}).get('passed', 0)} | "
                f"Failed: {ui_android.get('test_summary', {}).get('failed', 0)} | "
                f"Error: {ui_android.get('test_summary', {}).get('error', 0)}",
                f"- **UI use-case coverage:** "
                f"{ui_android.get('functional_coverage', {}).get('covered_features', 0)}/"
                f"{ui_android.get('functional_coverage', {}).get('total_features', 0)} "
                f"({ui_android.get('functional_coverage', {}).get('coverage_pct', 'N/A')}%)",
            ]
        )
        if ui_android.get("coverage"):
            ui_cov = ui_android["coverage"]
            md_lines.extend(
                [
                    f"- **Statement (Line) coverage:** {ui_cov['statement_coverage_pct']}%",
                    f"- **Branch coverage:** {ui_cov['branch_coverage_pct']}%",
                    f"- **Method coverage:** {ui_cov['method_coverage_pct']}%",
                    f"- **JaCoCo XML:** `{ui_cov['report_file']}`",
                ]
            )
        if ui_android.get("test_cases"):
            md_lines.extend(
                [
                    "",
                    "| Android UI Test | Result | Time (s) | Detail |",
                    "| --- | --- | ---: | --- |",
                ]
            )
            for tc in ui_android["test_cases"]:
                safe_detail = tc["detail"].replace("|", "\\|")
                md_lines.append(
                    f"| `{tc['name']}` | **{tc['status']}** | {tc['time_sec']} | "
                    f"{safe_detail} |"
                )
        md_lines.extend(
            [
                "",
                "### Android UI Test Output (tail)",
                "```text",
                ui_android.get("output_tail", ""),
                "```",
            ]
        )

    md_lines.extend(
        [
            "",
            "## 5. API System Test Results",
            f"- **Exit code:** {system_rc}",
            f"- **Test cases:** Total {system_cases.get('total', 0)} | "
            f"Passed: {system_cases.get('passed', 0)} | "
            f"Failed: {system_cases.get('failed', 0)} | "
            f"Error: {system_cases.get('error', 0)} | "
            f"Skipped: {system_cases.get('skipped', 0)}",
            f"- **API statement coverage:** "
            f"{system_cov_summary.get('statement_coverage_pct', 'N/A')}%",
            f"- **Use-case coverage:** {functional_coverage.get('covered_features', 0)}/"
            f"{functional_coverage.get('total_features', 0)} "
            f"({functional_coverage.get('coverage_pct', 'N/A')}%)",
            "- **Use-case ID note:** UC01–UC06 are inferred from the first six use cases "
            "in document order; the specification itself does not assign these IDs.",
            "",
            "| Use case | Scenarios executed | Failed scenarios | Coverage |",
            "| --- | ---: | ---: | --- |",
        ]
    )
    for feature in functional_coverage.get("features", []):
        md_lines.append(
            f"| {feature['id']} {feature['name']} | {feature['executed_scenarios']} | "
            f"{feature['failed_scenarios']} | {'Covered' if feature['covered'] else 'Not covered'} |"
        )
    md_lines.extend(
        [
            "",
            "### API System Test Cases",
            "| Test Case Name | Test Script / Module | Result | Time (s) | Detail |",
            "| --- | --- | --- | --- | --- |",
        ]
    )
    for tc in system_junit_summary.get("cases", []):
        safe_detail = tc["detail"].replace("|", "\\|")
        md_lines.append(
            f"| `{tc['name']}` | `{tc['script']}` | **{tc['status']}** | "
            f"{tc['time_sec']} | {safe_detail} |"
        )

    md_lines.extend(
        [
            "",
            "## 6. API System Test Output (tail)",
            "```text",
            system_out[-3000:],
            "```",
            "",
            "## 7. Unit Pytest Output (tail)",
            "```text",
            pytest_out[-3000:],
            "```",
        ]
    )

    md_report_path = report_dir / "testing_agent_report.md"
    md_report_path.write_text("\n".join(md_lines), encoding="utf-8")

    print(f"=== PA5 Testing Agent Summary ===")
    print(f"Pytest exit code   : {pytest_rc}")
    print(f"Statement coverage : {stmt_pct}% (Target >= 80%: {target_badge})")
    print(f"Branch coverage    : {cov_summary.get('branch_coverage_pct', 'N/A')}%")
    print(f"Method coverage    : {cov_summary.get('method_coverage_pct', 'N/A')}%")
    print(f"Unit coverage >=80% : {'PASS' if coverage_passed else 'FAIL'}")
    print(f"Test generation    : {'complete' if generation_complete else 'INCOMPLETE'}")
    print(
        f"API system tests   : {system_cases.get('passed', 0)} passed, "
        f"{system_cases.get('failed', 0) + system_cases.get('error', 0)} failed"
    )
    print(
        f"Functional coverage: {functional_coverage.get('coverage_pct', 'N/A')}% "
        f"({functional_coverage.get('covered_features', 0)}/"
        f"{functional_coverage.get('total_features', 0)} use cases)"
    )
    if android_result:
        print(
            "Android unit tests  : "
            f"{android_result.get('unit', {}).get('exit_code')} "
            f"(coverage: {bool(android_result.get('unit', {}).get('coverage'))})"
        )
        print(
            "Android UI tests    : "
            f"{android_result.get('ui_system', {}).get('exit_code')} "
            f"(coverage: {bool(android_result.get('ui_system', {}).get('coverage'))})"
        )
    print(f"Markdown report    : {md_report_path}")
    print(f"HTML coverage      : {report_dir / 'htmlcov_unit' / 'index.html'}")

    gate_passed = all(quality_gates.values())
    return 0 if gate_passed else (pytest_rc if pytest_rc != 0 else 1)


if __name__ == "__main__":
    raise SystemExit(main())