FROM jenkins/jenkins:lts

USER root

# ----------------------------------------------------------------------
# 1. Основные инструменты для сборки и работы Jenkins Pipeline
# ----------------------------------------------------------------------
# git           — получение исходного кода проекта из Git-репозитория.
# maven         — сборка Java-проекта и запуск автоматических тестов.
# python3       — выполнение вспомогательных Python-скриптов.
# python3-pip   — установка Python-пакетов.
# python3-venv  — создание изолированных окружений Python.
# curl          — загрузка файлов и обращение к HTTP API.
# wget          — загрузка файлов по HTTP/HTTPS.
# unzip         — распаковка ZIP-архивов.
# gnupg         — проверка и обработка ключей и подписей репозиториев.
# ca-certificates — проверка TLS-сертификатов при HTTPS-подключениях.
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        git \
        maven \
        python3 \
        python3-pip \
        python3-venv \
        curl \
        wget \
        unzip \
        gnupg \
        ca-certificates && \
    rm -rf /var/lib/apt/lists/*

# ----------------------------------------------------------------------
# 2. SSH и инструменты для подключения к DEV/TEST-серверам
# ----------------------------------------------------------------------
# openssh-client — SSH-клиент и утилиты ssh, scp, sftp, ssh-keygen,
#                  ssh-agent, ssh-add и ssh-keyscan.
#                  Нужен для выполнения команд на удалённых серверах,
#                  передачи файлов и работы с SSH-ключами.
# rsync          — синхронизация каталогов и файлов с удалённым сервером
#                  через SSH. Полезен для передачи больших наборов файлов.
# netcat-openbsd — проверка доступности TCP-порта сервера, например SSH:
#                  nc -vz <хост> 22.
# dnsutils       — диагностика DNS с помощью dig и nslookup.
# iputils-ping   — проверка сетевой доступности хоста через ICMP.
# jq             — разбор и обработка JSON в shell-скриптах Pipeline.
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        openssh-client \
        rsync \
        netcat-openbsd \
        dnsutils \
        iputils-ping \
        jq && \
    rm -rf /var/lib/apt/lists/*

# ----------------------------------------------------------------------
# 3. Docker CLI и Docker Compose
# ----------------------------------------------------------------------
# Устанавливаются только клиентские инструменты Docker.
# Docker Engine внутри Jenkins-контейнера не запускается:
# команды Docker работают с Engine хоста через смонтированный
# /var/run/docker.sock.
RUN install -m 0755 -d /etc/apt/keyrings && \
    curl -fsSL https://download.docker.com/linux/debian/gpg \
        -o /etc/apt/keyrings/docker.asc && \
    chmod a+r /etc/apt/keyrings/docker.asc && \
    echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/debian $(. /etc/os-release && echo "$VERSION_CODENAME") stable" \
        > /etc/apt/sources.list.d/docker.list && \
    apt-get update && \
    apt-get install -y --no-install-recommends docker-ce-cli docker-compose-plugin && \
    rm -rf /var/lib/apt/lists/*

# ----------------------------------------------------------------------
# 4. Google Chrome
# ----------------------------------------------------------------------
# Chrome используется для запуска браузерных UI-тестов.
# Добавляется официальный репозиторий Google и устанавливается
# актуальная стабильная версия браузера.
RUN wget -q -O - https://dl.google.com/linux/linux_signing_key.pub \
    | gpg --dearmor -o /usr/share/keyrings/google-chrome.gpg

RUN echo "deb [arch=amd64 signed-by=/usr/share/keyrings/google-chrome.gpg] http://dl.google.com/linux/chrome/deb/ stable main" \
    > /etc/apt/sources.list.d/google-chrome.list

RUN apt-get update && \
    apt-get install -y --no-install-recommends google-chrome-stable && \
    rm -rf /var/lib/apt/lists/*

# ----------------------------------------------------------------------
# 5. ChromeDriver для установленной версии Google Chrome
# ----------------------------------------------------------------------
# Определяется основная версия установленного Chrome.
# Затем загружается соответствующий ChromeDriver из Chrome for Testing.
RUN CHROME_MAJOR_VERSION=$(google-chrome --product-version | cut -d. -f1) && \
    DRIVER_VERSION=$(curl -fsSL "https://googlechromelabs.github.io/chrome-for-testing/LATEST_RELEASE_${CHROME_MAJOR_VERSION}") && \
    wget -q "https://storage.googleapis.com/chrome-for-testing-public/${DRIVER_VERSION}/linux64/chromedriver-linux64.zip" && \
    unzip -q chromedriver-linux64.zip && \
    install -m 0755 chromedriver-linux64/chromedriver /usr/local/bin/chromedriver && \
    rm -rf chromedriver-linux64.zip chromedriver-linux64

# ----------------------------------------------------------------------
# 6. Allure CLI
# ----------------------------------------------------------------------
# Allure CLI формирует HTML-отчёты по результатам автоматических тестов.
# Версия пока оставлена такой, как была в исходном Dockerfile.
RUN curl -fsSLo allure.tgz -L https://github.com/allure-framework/allure2/releases/download/2.29.0/allure-2.29.0.tgz && \
    tar -xzf allure.tgz -C /opt && \
    ln -s /opt/allure-2.29.0/bin/allure /usr/local/bin/allure && \
    rm allure.tgz

# ----------------------------------------------------------------------
# 7. Jenkins-плагины
# ----------------------------------------------------------------------
# Список плагинов поддерживается в plugins.txt.
# jenkins-plugin-cli устанавливает перечисленные плагины
# и необходимые им зависимости.
# Метаданные Update Center и версии плагинов загружаются через основной адрес Jenkins.
# Файлы плагинов загружаются напрямую с проверенного зеркала Belnet.
ENV JENKINS_UC=https://updates.jenkins.io/update-center.actual.json \
    JENKINS_PLUGIN_INFO=https://updates.jenkins.io/current/plugin-versions.json \
    JENKINS_UC_DOWNLOAD_URL=https://ftp.belnet.be/mirror/jenkins/plugins
COPY plugins.txt /usr/share/jenkins/ref/plugins.txt
RUN jenkins-plugin-cli --plugin-file /usr/share/jenkins/ref/plugins.txt

# ----------------------------------------------------------------------
# 8. Проверка установленных инструментов
# ----------------------------------------------------------------------
# Вывод версий в процессе сборки позволяет сразу увидеть,
# какие версии инструментов попали в итоговый образ.
RUN java -version && \
    mvn -version && \
    python3 --version && \
    git --version && \
    ssh -V && \
    rsync --version | head -n 1 && \
    nc -h 2>&1 | head -n 1 && \
    jq --version && \
    docker --version && \
    docker compose version && \
    google-chrome --version && \
    chromedriver --version && \
    allure --version

USER jenkins
