#!/usr/bin/env python3
"""Формирование краткой сводки Maven-проверок для GitHub Actions."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

REPORT_ROOT = Path(sys.argv[1]).resolve()
MODULES = ("lb-calc-web", "notification-service")


def parse_xml(path):
    if not path.is_file():
        return None

    try:
        return ET.parse(path).getroot()
    except (ET.ParseError, OSError) as error:
        raise RuntimeError(f"Не удалось прочитать XML-отчёт {path}: {error}") from error


def count_findings(path, tag):
    root = parse_xml(path)
    if root is None:
        return None
    return sum(1 for item in root.iter() if item.tag.rsplit("}", 1)[-1] == tag)


def test_totals(module, test_type):
    directory = REPORT_ROOT / "tests" / module / test_type
    files = sorted(directory.glob("TEST-*.xml")) if directory.exists() else []
    if not files:
        return None

    totals = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
    for path in files:
        root = parse_xml(path)
        if root is not None:
            for key in totals:
                totals[key] += int(root.attrib.get(key, 0))
    return totals


def coverage(module, counter_type):
    root = parse_xml(REPORT_ROOT / "jacoco" / module / "jacoco.xml")
    if root is None:
        return None
    for counter in root.findall("counter"):
        if counter.attrib.get("type") == counter_type:
            covered = int(counter.attrib.get("covered", 0))
            missed = int(counter.attrib.get("missed", 0))
            total = covered + missed
            return covered * 100 / total if total else 0.0
    return None


def findings_text(value):
    return "отчёт отсутствует" if value is None else str(value)


def test_text(values):
    if values is None:
        return "отчёт отсутствует"

    passed = values["tests"] - values["failures"] - values["errors"] - values["skipped"]
    return (
        f"{passed} пройдено, {values['failures']} failures, "
        f"{values['errors']} errors, {values['skipped']} skipped"
    )


lines = [
    "## Сводка проверок качества и тестирования",
    "",
    "| Проверка | lb-calc-web | notification-service |",
    "|---|---:|---:|",
]

for title, folder, tag in (
    ("Checkstyle — нарушения", "checkstyle", "error"),
    ("PMD — замечания", "pmd", "violation"),
    ("SpotBugs — ошибки", "spotbugs", "BugInstance"),
):
    values = [
        findings_text(count_findings(REPORT_ROOT / folder / (module + ".xml"), tag))
        for module in MODULES
    ]
    lines.append(f"| {title} | {values[0]} | {values[1]} |")

lines.extend([
    "",
    "### Тестирование",
    "",
    "| Модуль | Модульные тесты | Интеграционные тесты | Всего |",
    "|---|---:|---:|---:|",
])

overall = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
has_test_reports = False

for module in MODULES:
    unit = test_totals(module, "unit")
    integration = test_totals(module, "integration")
    available = [values for values in (unit, integration) if values is not None]
    combined = {
        key: sum(values[key] for values in available)
        for key in overall
    }

    for key in overall:
        overall[key] += combined[key]
    has_test_reports = has_test_reports or bool(available)

    total_text = str(combined["tests"]) if available else "нет данных"
    lines.append(
        f"| {module} | {test_text(unit)} | {test_text(integration)} | {total_text} |"
    )

lines.append("")

if has_test_reports:
    passed = overall["tests"] - overall["failures"] - overall["errors"] - overall["skipped"]
    lines.append(
        f"**Всего по доступным XML-отчётам:** {overall['tests']} тестов; "
        f"{passed} пройдено, {overall['failures']} failures, "
        f"{overall['errors']} errors, {overall['skipped']} skipped."
    )
else:
    lines.append("**Результаты тестирования отсутствуют:** XML-отчёты не сформированы.")

lines.extend([
    "",
    "### Покрытие JaCoCo",
    "",
    "| Модуль | Строки | Ветвления |",
    "|---|---:|---:|",
])

for module in MODULES:
    line_rate = coverage(module, "LINE")
    branch_rate = coverage(module, "BRANCH")
    line_text = "не сформировано" if line_rate is None else f"{line_rate:.2f}%"
    branch_text = "не сформировано" if branch_rate is None else f"{branch_rate:.2f}%"
    lines.append(f"| {module} | {line_text} | {branch_text} |")

lines.extend([
    "",
    "Подробные HTML-отчёты и исходные XML сохранены в артефакте "
    "**java-quality-reports**. Скачайте артефакт в разделе Artifacts "
    "этого запуска и откройте файл index.html.",
    "",
    "Отсутствующий отчёт означает, что соответствующий этап не запускался, "
    "завершился до формирования отчёта или плагин не создал выходной файл.",
])

(REPORT_ROOT / "summary.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
