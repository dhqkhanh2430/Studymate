"""Measure Statement, Method/Function, and Branch coverage from a coverage.py data file."""
import ast
import os
import sys
from pathlib import Path

from coverage import CoverageData

BACKEND_DIR = Path(__file__).resolve().parent
TARGET_FILES = [
    BACKEND_DIR / "authentication_service.py",
    BACKEND_DIR / "database.py",
    BACKEND_DIR / "firebase_service.py",
] + sorted(
    p
    for p in (BACKEND_DIR / "routers").glob("*.py")
    if p.name not in ("__init__.py", "__innit__.py")
)


def _norm(path: Path | str) -> str:
    return os.path.normcase(os.path.abspath(str(path)))


def _function_body_lines(node: ast.FunctionDef | ast.AsyncFunctionDef) -> set[int]:
    """Return executable statement line numbers inside a function body (excluding docstrings)."""
    lines: set[int] = set()
    body = node.body
    start_idx = 0
    if (
        body
        and isinstance(body[0], ast.Expr)
        and isinstance(body[0].value, ast.Constant)
        and isinstance(body[0].value.value, str)
    ):
        start_idx = 1

    for stmt in body[start_idx:]:
        for child in ast.walk(stmt):
            lineno = getattr(child, "lineno", None)
            if lineno is not None:
                lines.add(lineno)
    return lines


def analyze_coverage(cov_file: Path) -> None:
    if not cov_file.exists():
        print(f"ERROR: Coverage data file not found: {cov_file}")
        sys.exit(1)

    cov_data = CoverageData(basename=str(cov_file))
    cov_data.read()

    measured_map = {_norm(f): f for f in cov_data.measured_files()}

    # Use coverage API to get exact statement and branch totals
    from coverage import Coverage

    cov = Coverage(data_file=str(cov_file))
    cov.load()

    print(f"\n=== Coverage Breakdown ({cov_file.name}) ===")
    print(f"{'Module':<30} {'Stmt %':>8} {'Methods':>12} {'Method %':>9} {'Branch %':>9}")
    print("-" * 74)

    total_stmts = 0
    total_stmts_hit = 0
    total_methods = 0
    total_methods_hit = 0
    total_branches = 0
    total_branches_hit = 0
    missed_methods: list[str] = []

    for path in TARGET_FILES:
        rel_name = path.relative_to(BACKEND_DIR).as_posix()
        norm_p = _norm(path)
        executed = set(cov_data.lines(measured_map[norm_p]) or []) if norm_p in measured_map else set()

        # Statement & branch stats via coverage.py analysis2
        _, statements, _, missing, _ = cov.analysis2(str(path))
        stmts_total = len(statements)
        stmts_hit = stmts_total - len(missing)
        stmt_pct = (stmts_hit / stmts_total * 100) if stmts_total else 100.0

        # Branch stats via coverage.py branch_stats
        b_stats = cov.branch_stats(str(path))
        br_total = sum(total for total, _ in b_stats.values())
        br_hit = sum(taken for _, taken in b_stats.values())
        br_pct = (br_hit / br_total * 100) if br_total else 100.0

        # Method/Function coverage via AST
        tree = ast.parse(path.read_text(encoding="utf-8"), filename=str(path))
        funcs: list[ast.FunctionDef | ast.AsyncFunctionDef] = [
            node
            for node in ast.walk(tree)
            if isinstance(node, (ast.FunctionDef, ast.AsyncFunctionDef))
        ]
        m_total = len(funcs)
        m_hit = 0
        for fn in funcs:
            body_lines = _function_body_lines(fn)
            # Only count executable lines that coverage tracks, falling back to raw body lines
            effective_lines = (body_lines & set(statements)) or body_lines
            if effective_lines & executed:
                m_hit += 1
            else:
                missed_methods.append(f"{rel_name}:{fn.lineno} {fn.name}()")

        m_pct = (m_hit / m_total * 100) if m_total else 100.0

        total_stmts += stmts_total
        total_stmts_hit += stmts_hit
        total_methods += m_total
        total_methods_hit += m_hit
        total_branches += br_total
        total_branches_hit += br_hit

        print(
            f"{rel_name:<30} {stmt_pct:>7.1f}% {f'{m_hit}/{m_total}':>12} {m_pct:>8.1f}% {br_pct:>8.1f}%"
        )

    print("-" * 74)
    tot_stmt_pct = (total_stmts_hit / total_stmts * 100) if total_stmts else 100.0
    tot_m_pct = (total_methods_hit / total_methods * 100) if total_methods else 100.0
    tot_br_pct = (total_branches_hit / total_branches * 100) if total_branches else 100.0
    print(
        f"{'TOTAL':<30} {tot_stmt_pct:>7.1f}% "
        f"{f'{total_methods_hit}/{total_methods}':>12} {tot_m_pct:>8.1f}% {tot_br_pct:>8.1f}%"
    )
    print(
        f"\nStatements: {total_stmts_hit}/{total_stmts} ({tot_stmt_pct:.2f}%) | "
        f"Methods: {total_methods_hit}/{total_methods} ({tot_m_pct:.2f}%) | "
        f"Branches: {total_branches_hit}/{total_branches} ({tot_br_pct:.2f}%)"
    )

    if missed_methods:
        print("\nUncovered methods/functions:")
        for item in missed_methods:
            print(f"  - {item}")


if __name__ == "__main__":
    arg = sys.argv[1] if len(sys.argv) > 1 else ".coverage"
    target = Path(arg)
    if not target.is_absolute():
        target = BACKEND_DIR / target
    analyze_coverage(target)
