import importlib.util
from pathlib import Path

import pytest


AGENT_PATH = Path(__file__).resolve().parents[2] / "studymate-backend" / "testing_agent.py"
SPEC = importlib.util.spec_from_file_location("testing_agent_under_test", AGENT_PATH)
assert SPEC is not None and SPEC.loader is not None
testing_agent = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(testing_agent)


def test_module_import_name_uses_python_package_path(tmp_path):
    backend_dir = tmp_path / "studymate-backend"
    source = backend_dir / "routers" / "tasks.py"

    assert testing_agent.module_import_name(source, backend_dir) == "routers.tasks"


def test_default_paths_are_independent_of_current_directory(monkeypatch, tmp_path):
    monkeypatch.chdir(tmp_path)
    monkeypatch.setattr("sys.argv", ["testing_agent.py"])

    args = testing_agent.parse_args()

    assert args.backend_dir == testing_agent.REPO_ROOT / "studymate-backend"
    assert args.unit_test_dir == testing_agent.REPO_ROOT / "tests" / "unit"


def test_discover_targets_skips_agent_and_non_modules(tmp_path):
    backend_dir = tmp_path / "studymate-backend"
    backend_dir.mkdir()
    for filename in ("service.py", "testing_agent.py", "__innit__.py", "__init__.py"):
        (backend_dir / filename).write_text("", encoding="utf-8")

    assert testing_agent.discover_targets(backend_dir) == [backend_dir / "service.py"]


def test_validate_generated_tests_requires_test_assertions():
    testing_agent.validate_generated_tests("def test_valid():\n    assert 1 == 1\n")

    with pytest.raises(ValueError, match="no assertions"):
        testing_agent.validate_generated_tests("def test_empty():\n    pass\n")

    with pytest.raises(ValueError, match="no pytest test functions"):
        testing_agent.validate_generated_tests("def helper():\n    assert True\n")


def test_process_targets_does_not_write_fallback_when_generation_fails(tmp_path, monkeypatch):
    backend_dir = tmp_path / "backend"
    backend_dir.mkdir()
    source = backend_dir / "service.py"
    source.write_text("def calculate(value):\n    return value + 1\n", encoding="utf-8")
    test_dir = tmp_path / "tests"
    monkeypatch.setattr(
        testing_agent,
        "call_ai_generator",
        lambda module_import, source_code: (None, "missing_env_credentials"),
    )

    records = testing_agent.process_targets(
        [source], backend_dir, test_dir, generate=True, overwrite=False
    )

    assert records[0]["generation_status"] == "generation_failed"
    assert records[0]["module_import"] == "service"
    assert records[0]["note"] == "missing_env_credentials"
    assert not (test_dir / "test_service.py").exists()


def test_process_targets_regenerates_known_stub_without_overwriting_manual_tests(tmp_path, monkeypatch):
    backend_dir = tmp_path / "backend"
    backend_dir.mkdir()
    source = backend_dir / "service.py"
    source.write_text("def calculate(value):\n    return value + 1\n", encoding="utf-8")
    test_dir = tmp_path / "tests"
    test_dir.mkdir()
    test_file = test_dir / "test_service.py"
    test_file.write_text(
        f"# {testing_agent.FALLBACK_STUB_MARKER}\n",
        encoding="utf-8",
    )
    generated = "def test_calculate_normal():\n    assert 2 == 2\n"
    monkeypatch.setattr(
        testing_agent,
        "call_ai_generator",
        lambda module_import, source_code: (generated, None),
    )

    records = testing_agent.process_targets(
        [source], backend_dir, test_dir, generate=True, overwrite=False
    )

    assert records[0]["generation_status"] == "generated_ai"
    assert test_file.read_text(encoding="utf-8") == generated


def test_parse_coverage_json_reports_the_eighty_percent_gate(tmp_path):
    coverage_file = tmp_path / "coverage.json"
    coverage_file.write_text(
        '{"totals":{"num_statements":10,"covered_lines":8,"num_branches":4,'
        '"covered_branches":2},"files":{}}',
        encoding="utf-8",
    )

    summary = testing_agent.parse_coverage_json(coverage_file)

    assert summary["available"] is True
    assert summary["statement_coverage_pct"] == 80.0
    assert summary["meets_target_80"] is True
    assert summary["branch_coverage_pct"] == 50.0


def test_parse_functional_coverage_counts_tested_use_cases_and_failures(tmp_path):
    feature_map = tmp_path / "feature_map.json"
    feature_map.write_text(
        '{"features":[{"id":"UC01","name":"Registration","scenario_ids":["UC01-01"]},'
        '{"id":"UC02","name":"Login","scenario_ids":["UC02-01"]}]}',
        encoding="utf-8",
    )
    junit_summary = {
        "available": True,
        "cases": [
            {"name": "UC01-01-valid-registration", "status": "Passed"},
            {"name": "UC02-01-login", "status": "Failed"},
        ],
    }

    summary = testing_agent.parse_functional_coverage(feature_map, junit_summary)

    assert summary["coverage_pct"] == 100.0
    assert summary["covered_features"] == 2
    assert summary["features"][1]["failed_scenarios"] == 1


def test_parse_functional_coverage_is_unavailable_without_junit_results(tmp_path):
    feature_map = tmp_path / "feature_map.json"
    feature_map.write_text('{"features":[]}', encoding="utf-8")

    summary = testing_agent.parse_functional_coverage(
        feature_map, {"available": False, "cases": []}
    )

    assert summary["available"] is False


def test_parse_functional_coverage_supports_android_test_names(tmp_path):
    feature_map = tmp_path / "feature_map.json"
    feature_map.write_text(
        '{"features":[{"id":"UC01","name":"Registration",'
        '"scenario_ids":[],"ui_test_names":["uc01_registration"]}]}',
        encoding="utf-8",
    )
    junit_summary = {
        "available": True,
        "cases": [{"name": "uc01_registration", "status": "Passed"}],
    }

    summary = testing_agent.parse_functional_coverage(
        feature_map, junit_summary, mapping_key="ui_test_names"
    )

    assert summary["covered_features"] == 1
    assert summary["coverage_pct"] == 100.0


def test_parse_junit_directory_merges_test_result_files(tmp_path):
    results_dir = tmp_path / "android-results"
    results_dir.mkdir()
    (results_dir / "TEST-one.xml").write_text(
        '<testsuite><testcase name="first" classname="UiTest"/></testsuite>',
        encoding="utf-8",
    )
    (results_dir / "TEST-two.xml").write_text(
        '<testsuite><testcase name="second" classname="UiTest">'
        '<failure message="assertion failed"/></testcase></testsuite>',
        encoding="utf-8",
    )

    summary = testing_agent.parse_junit_directory(results_dir)

    assert summary["summary"]["total"] == 2
    assert summary["summary"]["passed"] == 1
    assert summary["summary"]["failed"] == 1
