#!/usr/bin/env bash
set -euo pipefail

output=$(printf '1\nhttps://example.com/page\n3\n7\n0\n' | docker run --rm -i "$1")
printf '%s\n' "$output"
grep -Fq 'Короткая ссылка: shrtlink.ru/' <<< "$output"
grep -Fq 'Лимит: 3. Осталось: 3.' <<< "$output"
grep -Fq 'До свидания!' <<< "$output"
# The URL must appear both after creation and in the user's list.
test "$(grep -Fc 'Исходный URL: https://example.com/page' <<< "$output")" -eq 2
