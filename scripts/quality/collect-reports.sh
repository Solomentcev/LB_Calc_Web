#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
REPORT_ROOT="$PROJECT_ROOT/.quality-reports/latest"

rm -rf "$REPORT_ROOT"
mkdir -p "$REPORT_ROOT"/{checkstyle,pmd,spotbugs,jacoco,tests}

copy_file() {
    local source="$1"
    local destination="$2"

    if [[ -f "$source" ]]; then
        mkdir -p "$(dirname "$destination")"
        cp "$source" "$destination"
    fi
}

copy_directory() {
    local source="$1"
    local destination="$2"

    if [[ -d "$source" ]]; then
        mkdir -p "$destination"
        cp -R "$source"/. "$destination"/
    fi
}

create_test_index() {
    local module="$1"
    local test_directory="$REPORT_ROOT/tests/$module"
    local index_file="$test_directory/index.html"

    mkdir -p "$test_directory"

    {
        cat <<'HTML'
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Результаты тестирования</title>
    <style>
        body { font: 15px system-ui, sans-serif; margin: 32px auto; padding: 0 20px;
               max-width: 1100px; color: CanvasText; background: Canvas; }
        table { border-collapse: collapse; width: 100%; margin: 20px 0; }
        th, td { border-bottom: 1px solid GrayText; padding: 10px; text-align: left; }
        a { color: LinkText; }
        .muted { color: GrayText; }
    </style>
</head>
<body>
<h1>Результаты тестирования</h1>
<table>
<thead><tr><th>Вид тестов</th><th>HTML-отчёт</th><th>XML-данные</th></tr></thead>
<tbody>
HTML
        local report
        for report in surefire failsafe; do
            local html_report="$report-report.html"
            local xml_directory="$test_directory/$([ "$report" = "surefire" ] && echo unit || echo integration)"
            if [[ -f "$test_directory/$html_report" ]]; then
                printf '<tr><td>%s</td><td><a href="%s">Открыть HTML-отчёт</a></td>' \
                    "$([ "$report" = "surefire" ] && echo "Модульные тесты" || echo "Интеграционные тесты")" \
                    "$html_report"
            else
                printf '<tr><td>%s</td><td>HTML-отчёт не сформирован</td>' \
                    "$([ "$report" = "surefire" ] && echo "Модульные тесты" || echo "Интеграционные тесты")"
            fi

            if [[ -d "$xml_directory" ]] && find "$xml_directory" -type f -name 'TEST-*.xml' -print -quit | grep -q .; then
                printf '<td>Сохранены исходные XML-результаты</td></tr>\n'
            else
                printf '<td>Нет данных</td></tr>\n'
            fi
        done
        cat <<'HTML'
</tbody>
</table>
<p class="muted">XML-файлы сохранены для автоматической обработки. Для просмотра результатов используйте HTML-отчёты.</p>
</body>
</html>
HTML
    } > "$index_file"
}

for module in lb-calc-web notification-service; do
    target="$PROJECT_ROOT/$module/target"

    copy_file "$target/checkstyle-result.xml" \
        "$REPORT_ROOT/checkstyle/$module.xml"
    copy_file "$target/pmd.xml" \
        "$REPORT_ROOT/pmd/$module.xml"
    copy_file "$target/site/pmd.html" \
        "$REPORT_ROOT/pmd/$module.html"
    copy_file "$target/spotbugsXml.xml" \
        "$REPORT_ROOT/spotbugs/$module.xml"
    copy_file "$target/site/spotbugs.html" \
        "$REPORT_ROOT/spotbugs/$module.html"
    copy_directory "$target/site/jacoco" \
        "$REPORT_ROOT/jacoco/$module"
    copy_directory "$target/surefire-reports" \
        "$REPORT_ROOT/tests/$module/unit"
    copy_directory "$target/failsafe-reports" \
        "$REPORT_ROOT/tests/$module/integration"
    # Surefire Report Plugin по умолчанию сохраняет HTML в target/reports.
    # target/site оставлен как резервный путь для конфигураций Maven Site Plugin.
    for report in surefire-report.html surefire.html; do
        for directory in "$target/reports" "$target/site"; do
            if [[ -f "$directory/$report" ]]; then
                copy_file "$directory/$report" \
                    "$REPORT_ROOT/tests/$module/surefire-report.html"
                break 2
            fi
        done
    done

    for report in failsafe-report.html failsafe.html; do
        for directory in "$target/reports" "$target/site"; do
            if [[ -f "$directory/$report" ]]; then
                copy_file "$directory/$report" \
                    "$REPORT_ROOT/tests/$module/failsafe-report.html"
                break 2
            fi
        done
    done

    create_test_index "$module"
done


# Преобразовать машинные XML-результаты статического анализа в читаемые HTML-отчёты.
python3 - "$REPORT_ROOT" <<'PY'
from collections import Counter
from html import escape
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

root = Path(sys.argv[1])

STYLE = """
<style>
:root { color-scheme: light dark; }
body { font: 14px system-ui, sans-serif; margin: 28px auto; padding: 0 18px;
       max-width: 1400px; color: CanvasText; background: Canvas; }
h1 { margin-bottom: 6px; }
.muted { color: GrayText; }
.summary { display: flex; flex-wrap: wrap; gap: 10px; margin: 20px 0; }
.metric { border: 1px solid GrayText; border-radius: 8px; padding: 10px 14px; }
.metric strong { display: block; font-size: 22px; }
input { box-sizing: border-box; width: 100%; max-width: 560px; padding: 10px;
        margin: 12px 0 18px; border: 1px solid GrayText; border-radius: 6px; }
table { border-collapse: collapse; width: 100%; }
th, td { border-bottom: 1px solid GrayText; padding: 9px 10px; text-align: left;
         vertical-align: top; }
th { position: sticky; top: 0; background: Canvas; }
td.path { overflow-wrap: anywhere; min-width: 180px; }
td.message { min-width: 280px; white-space: pre-wrap; }
.badge { display: inline-block; border: 1px solid GrayText; border-radius: 5px;
         padding: 2px 7px; white-space: nowrap; }
a { color: LinkText; }
</style>
<script>
function filterRows() {
  const value = document.getElementById('filter').value.toLowerCase();
  document.querySelectorAll('tbody tr').forEach(row => {
    row.hidden = !row.innerText.toLowerCase().includes(value);
  });
}
</script>
"""

def write_report(path, title, description, headers, rows, summary, xml_name):
    path.parent.mkdir(parents=True, exist_ok=True)
    header_html = "".join(f"<th>{escape(str(header))}</th>" for header in headers)
    body_html = []
    for row in rows:
        cells = []
        for index, value in enumerate(row):
            css = ' class="message"' if index == len(row) - 1 else ''
            cells.append(f"<td{css}>{escape(str(value if value not in (None, '') else '—'))}</td>")
        body_html.append("<tr>" + "".join(cells) + "</tr>")
    if not body_html:
        body_html.append(f'<tr><td colspan="{len(headers)}">Нарушений не найдено.</td></tr>')
    metrics = "".join(
        f'<div class="metric"><span>{escape(str(label))}</span><strong>{escape(str(value))}</strong></div>'
        for label, value in summary
    )
    document = f"""<!DOCTYPE html>
<html lang="ru"><head><meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>{escape(title)}</title>{STYLE}</head><body>
<h1>{escape(title)}</h1><p class="muted">{escape(description)}</p>
<div class="summary">{metrics}</div>
<label for="filter">Фильтр по файлу, правилу или описанию</label><br>
<input id="filter" type="search" oninput="filterRows()" placeholder="Начните вводить текст…">
<p><a href="{escape(xml_name)}">Исходный XML для автоматической обработки</a></p>
<table><thead><tr>{header_html}</tr></thead><tbody>{''.join(body_html)}</tbody></table>
</body></html>"""
    path.write_text(document, encoding="utf-8")

def parse_xml(path):
    try:
        return ET.parse(path).getroot()
    except (ET.ParseError, OSError):
        return None

for module in ("lb-calc-web", "notification-service"):
    check_xml = root / "checkstyle" / f"{module}.xml"
    check_root = parse_xml(check_xml)
    if check_root is not None:
        rows = []
        severities = Counter()
        for file_node in check_root.findall("file"):
            filename = file_node.get("name", "")
            for error in file_node.findall("error"):
                severity = error.get("severity", "unknown")
                severities[severity] += 1
                rows.append((
                    filename,
                    error.get("line", ""),
                    error.get("column", ""),
                    severity,
                    error.get("source", "").rsplit(".", 1)[-1],
                    error.get("message", ""),
                ))
        write_report(
            root / "checkstyle" / f"{module}.html",
            f"Checkstyle — {module}",
            "Нарушения правил оформления и структуры исходного кода.",
            ("Файл", "Строка", "Столбец", "Уровень", "Проверка", "Описание"),
            rows,
            (("Всего нарушений", len(rows)),) + tuple((name, count) for name, count in sorted(severities.items())),
            f"{module}.xml",
        )

    pmd_xml = root / "pmd" / f"{module}.xml"
    pmd_root = parse_xml(pmd_xml)
    if pmd_root is not None:
        rows = []
        priorities = Counter()
        priority_names = {"1": "Критический", "2": "Высокий", "3": "Средний", "4": "Низкий", "5": "Информационный"}
        for file_node in pmd_root.findall("file"):
            filename = file_node.get("name", "")
            for violation in file_node.findall("violation"):
                priority = violation.get("priority", "")
                priorities[priority_names.get(priority, f"Приоритет {priority or 'не указан'}")] += 1
                rows.append((
                    filename,
                    violation.get("beginline", ""),
                    violation.get("endline", ""),
                    priority_names.get(priority, priority),
                    violation.get("ruleset", ""),
                    violation.get("rule", ""),
                    (violation.text or "").strip(),
                ))
        write_report(
            root / "pmd" / f"{module}.html",
            f"PMD — {module}",
            "Результаты статического анализа исходного кода.",
            ("Файл", "Строка от", "Строка до", "Приоритет", "Набор правил", "Правило", "Описание"),
            rows,
            (("Всего нарушений", len(rows)),) + tuple((name, count) for name, count in sorted(priorities.items())),
            f"{module}.xml",
        )

    bugs_xml = root / "spotbugs" / f"{module}.xml"
    bugs_root = parse_xml(bugs_xml)
    if bugs_root is not None:
        rows = []
        priorities = Counter()
        priority_names = {"1": "Высокий", "2": "Средний", "3": "Низкий"}
        for bug in bugs_root.findall(".//BugInstance"):
            priority = bug.get("priority", "")
            priorities[priority_names.get(priority, f"Приоритет {priority or 'не указан'}")] += 1
            class_node = bug.find("Class")
            source_node = bug.find(".//SourceLine")
            class_name = class_node.get("classname", "") if class_node is not None else ""
            source_file = source_node.get("sourcefile", "") if source_node is not None else ""
            line = source_node.get("start", "") if source_node is not None else ""
            short_message = bug.findtext("ShortMessage", default="")
            long_message = bug.findtext("LongMessage", default="")
            rows.append((
                bug.get("type", ""),
                priority_names.get(priority, priority),
                bug.get("rank", ""),
                bug.get("category", ""),
                class_name,
                f"{source_file}:{line}" if source_file else line,
                short_message or long_message,
            ))
        write_report(
            root / "spotbugs" / f"{module}.html",
            f"SpotBugs — {module}",
            "Потенциальные дефекты, обнаруженные статическим анализом байткода.",
            ("Тип дефекта", "Приоритет", "Ранг", "Категория", "Класс", "Исходный файл", "Описание"),
            rows,
            (("Всего дефектов", len(rows)),) + tuple((name, count) for name, count in sorted(priorities.items())),
            f"{module}.xml",
        )
PY

{
    cat <<'HTML'
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>LB_Calc_Web — отчёты качества</title>
    <style>
        :root { color-scheme: light dark; }
        body { font: 15px system-ui, sans-serif; margin: 32px auto; padding: 0 20px;
               max-width: 1100px; color: CanvasText; background: Canvas; }
        h1 { margin-bottom: 8px; }
        .muted { color: GrayText; margin-top: 0; }
        table { border-collapse: collapse; width: 100%; margin: 24px 0; }
        th, td { border-bottom: 1px solid GrayText; padding: 12px; text-align: left; }
        th { font-weight: 650; }
        a { color: LinkText; }
        code { font-family: ui-monospace, monospace; }
    </style>
</head>
<body>
<h1>LB_Calc_Web — отчёты качества</h1>
<p class="muted">Единая точка входа в локальные отчёты статического анализа, покрытия и тестирования.</p>
<table>
<thead><tr><th>Проверка</th><th>lb-calc-web</th><th>notification-service</th></tr></thead>
<tbody>
HTML

    for report in checkstyle pmd spotbugs jacoco tests; do
        printf '<tr><th>%s</th>' "$report"
        for module in lb-calc-web notification-service; do
            case "$report" in
                checkstyle)
                    label="Checkstyle — стиль кода"
                    file="checkstyle/$module.html"
                    ;;
                pmd)
                    label="PMD — статический анализ"
                    file="pmd/$module.html"
                    ;;
                spotbugs)
                    label="SpotBugs — анализ байткода"
                    file="spotbugs/$module.html"
                    ;;
                jacoco)
                    label="JaCoCo — покрытие тестами"
                    file="jacoco/$module/index.html"
                    ;;
                tests)
                    label="Surefire / Failsafe — тесты"
                    file="tests/$module/index.html"
                    ;;
            esac

            if [[ -f "$REPORT_ROOT/$file" ]]; then
                printf '<td><a href="%s">Открыть HTML-отчёт</a></td>' "$file"
            else
                printf '<td>HTML-отчёт не сформирован</td>'
            fi
        done
        printf '</tr>\n'
    done

    cat <<'HTML'
</tbody>
</table>
<p class="muted">Отсутствие отчёта означает, что соответствующий этап сборки не успел его сформировать.</p>
<p class="muted">HTML-отчёты предназначены для просмотра. Исходные XML сохранены рядом с ними для автоматической обработки.</p>
</body>
</html>
HTML
} > "$REPORT_ROOT/index.html"

python3 "$PROJECT_ROOT/scripts/quality/create-summary.py" "$REPORT_ROOT"

printf 'Отчёты качества собраны: %s\n' "$REPORT_ROOT/index.html"
printf 'Сводка CI сформирована: %s\n' "$REPORT_ROOT/summary.md"
