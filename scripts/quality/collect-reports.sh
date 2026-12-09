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
        body { font: 15px system-ui, sans-serif; margin: 32px; color: #202124; }
        table { border-collapse: collapse; width: 100%; }
        th, td { border-bottom: 1px solid #ddd; padding: 10px; text-align: left; }
    </style>
</head>
<body>
<h1>Результаты тестирования</h1>
<table>
<thead><tr><th>Файл отчёта</th><th>Результат</th></tr></thead>
<tbody>
HTML
        for summary in surefire-report.html failsafe-report.html; do
            if [[ -f "$test_directory/$summary" ]]; then
                printf '<tr><td><a href="%s">%s</a></td><td>HTML</td></tr>\n' \
                    "$summary" "$summary"
            fi
        done

        local report
        local found=false
        while IFS= read -r report; do
            [[ -n "$report" ]] || continue
            found=true
            relative_report="${report#"$test_directory"/}"
            printf '<tr><td><a href="%s">%s</a></td><td>XML</td></tr>\n' \
                "$relative_report" "$relative_report"
        done < <(find "$test_directory" -type f -name 'TEST-*.xml' -print | sort)
        if [[ "$found" == false ]]; then
            printf '<tr><td colspan="2">XML-отчёты тестов не сформированы.</td></tr>\n'
        fi
        cat <<'HTML'
</tbody>
</table>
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
<h1>LB_Calc_Web — Quality Reports</h1>
<p class="muted">Единая точка входа в локальные отчёты статического анализа, покрытия и тестирования.</p>
<table>
<thead><tr><th>Проверка</th><th>lb-calc-web</th><th>notification-service</th></tr></thead>
<tbody>
HTML

    for report in checkstyle pmd spotbugs jacoco tests; do
        printf '<tr><th>%s</th>' "$report"
        for module in lb-calc-web notification-service; do
            case "$report" in
                checkstyle) file="checkstyle/$module.xml" ;;
                pmd) file="pmd/$module.html"; [[ -f "$REPORT_ROOT/$file" ]] || file="pmd/$module.xml" ;;
                spotbugs) file="spotbugs/$module.html"; [[ -f "$REPORT_ROOT/$file" ]] || file="spotbugs/$module.xml" ;;
                jacoco) file="jacoco/$module/index.html" ;;
                tests) file="tests/$module/index.html" ;;
            esac

            if [[ -f "$REPORT_ROOT/$file" ]]; then
                printf '<td><a href="%s">Открыть отчёт</a></td>' "$file"
            else
                printf '<td>Отчёт не сформирован</td>'
            fi
        done
        printf '</tr>\n'
    done

    cat <<'HTML'
</tbody>
</table>
<p class="muted">Отсутствие отчёта означает, что соответствующий этап сборки не успел его сформировать.</p>
<p class="muted">Исходные XML-отчёты сохранены рядом с HTML-страницами для детального анализа.</p>
</body>
</html>
HTML
} > "$REPORT_ROOT/index.html"

python3 "$PROJECT_ROOT/scripts/quality/create-summary.py" "$REPORT_ROOT"

printf 'Отчёты качества собраны: %s\n' "$REPORT_ROOT/index.html"
printf 'Сводка CI сформирована: %s\n' "$REPORT_ROOT/summary.md"
