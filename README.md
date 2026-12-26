# Сервис коротких ссылок

Я написал консольное приложение на Java 25. В нём можно создать короткую ссылку, задать лимит переходов и посмотреть свои ссылки. Программа хранит данные в памяти до выхода.

## Как запустить готовый образ

Для запуска я использовал Docker Desktop в режиме Linux-контейнеров. Команды для первой сборки можно выполнить в PowerShell.

```powershell
docker pull ghcr.io/teameight186/linkshorteningservice-docker:build-1
docker run --rm -it ghcr.io/teameight186/linkshorteningservice-docker:build-1
```

Если пакет закрыт, понадобится доступ на чтение и вход через `docker login ghcr.io`.

Для проверки я выбрал пункт `1`, ввёл `https://example.com/page` и указал лимит `3`. Затем выбрал пункт `7` и проверил, что в списке появилась та же ссылка с тремя доступными переходами. Команда `0` завершает программу.

В контейнере нет графического браузера. При попытке открыть ссылку программа сообщает об этом и сохраняет число оставшихся переходов.

## Как собрать образ самостоятельно

Из корня проекта я выполнил две команды.

```powershell
docker build -t link-shortening-service:local .
docker run --rm -it link-shortening-service:local
```

В [Dockerfile](Dockerfile) я разделил сборку на два этапа. Сначала Maven и JDK 25 собирают исполняемый файл links.jar. Затем я копирую только этот файл в образ с JRE 25 и запускаю его от обычного пользователя.

## Как работает публикация

В [GitHub Actions](.github/workflows/ci-cd.yml) я настроил задачу `docker` для событий `push` и `pull_request`. При сборке образ получает тег `build-N`, где N — номер запуска. По нему можно найти соответствующий коммит в [истории запусков](https://github.com/Teameight186/LinkShorteningService-Docker/actions).

После проверки контейнера при push в main GitHub Actions входит в GHCR с помощью встроенного GITHUB_TOKEN и публикует образ. Затем задача удаляет локальный образ, скачивает его из GHCR и повторяет проверку с помощью [check-container.sh](check-container.sh).
