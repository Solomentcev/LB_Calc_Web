#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/../../.." && pwd)"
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
            local xml_directory
            if [[ "$report" = "surefire" ]]; then
                xml_directory="$test_directory/unit"
            else
                xml_directory="$test_directory/integration"
            fi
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

# Отсутствие XML статического анализа после успешного job — ошибка передачи артефактов,
# а не признак нулевого количества замечаний.
for module in lb-calc-web notification-service; do
    for report in checkstyle-result.xml pmd.xml spotbugsXml.xml; do
        source="$PROJECT_ROOT/$module/target/$report"
        if [[ ! -s "$source" ]]; then
            printf '[REPORTS][ERROR] Обязательный отчёт не получен: %s\\n' "$source" >&2
            exit 1
        fi
    done
done

# Сформировать HTML-представления результатов статического анализа.
python3 "$SCRIPT_DIR/generate-html-reports.py" "$REPORT_ROOT"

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
        case "$report" in
            checkstyle) label="Checkstyle — стиль кода" ;;
            pmd) label="PMD — статический анализ" ;;
            spotbugs) label="SpotBugs — анализ байткода" ;;
            jacoco) label="JaCoCo — покрытие тестами" ;;
            tests) label="Surefire / Failsafe — тесты" ;;
        esac
        printf '<tr><th>%s</th>' "$label"
        for module in lb-calc-web notification-service; do
            case "$report" in
                checkstyle) file="checkstyle/$module.html" ;;
                pmd) file="pmd/$module.html" ;;
                spotbugs) file="spotbugs/$module.html" ;;
                jacoco) file="jacoco/$module/index.html" ;;
                tests) file="tests/$module/index.html" ;;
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

python3 "$SCRIPT_DIR/create-summary.py" "$REPORT_ROOT"

printf 'Отчёты качества собраны: %s\n' "$REPORT_ROOT/index.html"
printf 'Сводка CI сформирована: %s\n' "$REPORT_ROOT/summary.md"
