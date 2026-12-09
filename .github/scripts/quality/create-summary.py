#!/usr/bin/env python3
"""Формирование сводки Maven-проверок для GitHub Actions и локальных отчётов."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

REPORT_ROOT = Path(sys.argv[1]).resolve()
MODULES = ("lb-calc-web", "notification-service")


def parse_xml(path):
    try:
        return ET.parse(path).getroot()
    except (ET.ParseError, OSError):
        return None


def count_findings(path, tag):
    root = parse_xml(path)
    if root is None:
        return None
    return sum(1 for item in root.iter() if item.tag.rsplit("}", 1)[-1] == tag)


def test_totals(module, test_type):
    directory = REPORT_ROOT / "tests" / module / test_type
    totals = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
    if directory.exists():
        for path in sorted(directory.glob("TEST-*.xml")):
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


def show(value):
    return "отчёт отсутствует" if value is None else str(value)


def report_link(relative_path, label="Открыть HTML"):
    if (REPORT_ROOT / relative_path).is_file():
        return f"[{label}]({relative_path})"
    return "не сформирован"


def xml_source(relative_path):
    return relative_path if (REPORT_ROOT / relative_path).exists() else "нет данных"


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
        show(count_findings(REPORT_ROOT / folder / (module + ".xml"), tag))
        for module in MODULES
    ]
    lines.append("| " + title + " | " + values[0] + " | " + values[1] + " |")

lines.extend([
    "",
    "### Тестирование",
    "",
    "| Модуль | Модульные тесты | Интеграционные тесты | Всего |",
    "|---|---:|---:|---:|",
])
overall = {"tests": 0, "failures": 0, "errors": 0, "skipped": 0}
for module in MODULES:
    unit = test_totals(module, "unit")
    integration = test_totals(module, "integration")
    combined = {key: unit[key] + integration[key] for key in overall}
    for key in overall:
        overall[key] += combined[key]

    def cell(values):
        passed = values["tests"] - values["failures"] - values["errors"] - values["skipped"]
        failed = values["failures"] + values["errors"]
        return (
            str(passed) + " пройдено, " + str(failed) + " ошибок, "
            + str(values["skipped"]) + " пропущено"
        )

    lines.append(
        "| " + module + " | " + cell(unit) + " | " + cell(integration)
        + " | " + str(combined["tests"]) + " |"
    )

lines.extend([
    "",
    "**Всего:** " + str(overall["tests"]) + " тестов; "
    + str(overall["failures"]) + " failures, " + str(overall["errors"])
    + " errors, " + str(overall["skipped"]) + " skipped.",
    "",
    "### Покрытие JaCoCo",
    "",
    "| Модуль | Строки | Ветвления |",
    "|---|---:|---:|",
])
for module in MODULES:
    line_rate = coverage(module, "LINE")
    branch_rate = coverage(module, "BRANCH")
    line_text = "не сформировано" if line_rate is None else format(line_rate, ".2f") + "%"
    branch_text = "не сформировано" if branch_rate is None else format(branch_rate, ".2f") + "%"
    lines.append("| " + module + " | " + line_text + " | " + branch_text + " |")

lines.extend([
    "",
    "### Подробные HTML-отчёты",
    "",
    "| Отчёт | lb-calc-web | notification-service |",
    "|---|---|---|",
])
html_reports = (
    ("Checkstyle", "checkstyle/{module}.html"),
    ("PMD", "pmd/{module}.html"),
    ("SpotBugs", "spotbugs/{module}.html"),
    ("Обзор тестов (Surefire / Failsafe)", "tests/{module}/index.html"),
    ("JaCoCo", "jacoco/{module}/index.html"),
)
for title, path_template in html_reports:
    cells = [report_link(path_template.format(module=module)) for module in MODULES]
    lines.append("| " + title + " | " + cells[0] + " | " + cells[1] + " |")

lines.extend([
    "",
    "### Исходные данные XML",
    "",
    "| Проверка | lb-calc-web | notification-service |",
    "|---|---|---|",
])
for title, path_template in (
    ("Checkstyle", "checkstyle/{module}.xml"),
    ("PMD", "pmd/{module}.xml"),
    ("SpotBugs", "spotbugs/{module}.xml"),
):
    cells = [xml_source(path_template.format(module=module)) for module in MODULES]
    lines.append("| " + title + " | " + cells[0] + " | " + cells[1] + " |")

lines.extend([
    "",
    "XML-результаты тестов находятся в tests/<модуль>/unit/ и "
    "tests/<модуль>/integration/.",
    "",
    "### Общая страница",
    "",
    report_link("index.html", "Открыть общую HTML-страницу"),
    "",
    "Отсутствующий отчёт означает, что соответствующий этап не запускался, "
    "завершился до формирования отчёта или плагин не создал выходной файл. "
    "Наличие XML-данных не гарантирует наличие отдельного HTML-отчёта.",
])

(REPORT_ROOT / "summary.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
