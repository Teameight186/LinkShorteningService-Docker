import java.net.URI;
import java.net.URISyntaxException;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.UUID;

public class Main {
    private final Scanner input = new Scanner(System.in);
    private final LinkService service = new LinkService();
    private final Map<UUID, User> users = new HashMap<>();
    private User currentUser = new User();

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        System.out.println("Сервис коротких ссылок");
        System.out.println("Пользователи и ссылки сохраняются до выхода из программы.");
        System.out.println("UUID появится при создании первой ссылки.");
        while (true) {
            System.out.println("""

                    1. Создать короткую ссылку
                    2. Открыть ссылку
                    3. Изменить лимит переходов
                    4. Удалить ссылку
                    5. Показать мой UUID
                    6. Сменить пользователя
                    7. Мои ссылки
                    0. Выйти""");
            try {
                String command = read("Команда или короткая ссылка: ");
                switch (command) {
                    case "1" -> createLink();
                    case "2" -> service.openLink(read("Короткая ссылка: "));
                    case "3" -> {
                        if (hasUserId()) {
                            String address = read("Короткая ссылка: ");
                            service.editLink(address, currentUser.getUserId(), readLimit());
                        }
                    }
                    case "4" -> {
                        if (hasUserId()) {
                            service.deleteLink(read("Короткая ссылка: "), currentUser.getUserId());
                        }
                    }
                    case "5" -> {
                        if (hasUserId()) {
                            System.out.println("Ваш UUID: " + currentUser.getUserId());
                        }
                    }
                    case "6" -> switchUser();
                    case "7" -> showLinks();
                    case "0" -> {
                        System.out.println("До свидания!");
                        return;
                    }
                    default -> {
                        if (command.startsWith("shrtlink.ru/")) {
                            service.openLink(command);
                        } else {
                            System.out.println("Введите номер из меню или адрес вида shrtlink.ru/Ab12Cd");
                        }
                    }
                }
            } catch (NoSuchElementException e) {
                return;
            } catch (URISyntaxException e) {
                System.out.println("Некорректный адрес. Пример: https://example.com/page");
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private String read(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        return input.nextLine().strip();
    }

    private int readLimit() {
        while (true) {
            String value = read("Лимит переходов: ");
            try {
                int limit = Integer.parseInt(value);
                if (limit > 0) {
                    return limit;
                }
            } catch (NumberFormatException e) {
                // Повторяем ввод и для текста, и для чисел вне диапазона int.
            }
            System.out.println("Введите целое число больше нуля.");
        }
    }

    private void createLink() throws URISyntaxException {
        String source = read("Исходный URL: ");
        URI uri = new URI(source);
        if (uri.getHost() == null || !("https".equalsIgnoreCase(uri.getScheme())
                || "http".equalsIgnoreCase(uri.getScheme()))) {
            System.out.println("Введите полный адрес, например https://example.com/page");
            return;
        }
        int limit = readLimit();
        UUID id = currentUser.getOrCreateUserId();
        if (users.putIfAbsent(id, currentUser) == null) {
            System.out.println("Сохраните UUID для смены пользователя: " + id);
        }
        ShortLink link = service.createLink(source, limit, id);
        System.out.println("При повторном запросе сохраняется прежняя действующая ссылка и её лимит.");
        printLink(link);
    }

    private boolean hasUserId() {
        if (currentUser.getUserId() == null) {
            System.out.println("Сначала создайте ссылку или выберите пользователя по UUID.");
            return false;
        }
        return true;
    }

    private void switchUser() {
        String value = read("Введите UUID, + для нового пользователя или 0 для отмены: ");
        if (value.equals("0")) {
            return;
        }
        if (value.equals("+")) {
            currentUser = new User();
            System.out.println("Новый пользователь. UUID появится при создании первой ссылки.");
            return;
        }
        UUID id;
        try {
            id = UUID.fromString(value);
            if (!id.toString().equalsIgnoreCase(value)) {
                throw new IllegalArgumentException();
            }
        } catch (IllegalArgumentException e) {
            System.out.println("Неверный формат UUID. Пользователь не изменён.");
            return;
        }
        User user = users.get(id);
        if (user == null) {
            System.out.println("Такого UUID нет в текущем сеансе. Пользователь не изменён.");
            return;
        }
        currentUser = user;
        System.out.println("Выбран пользователь " + id);
    }

    private void showLinks() {
        if (!hasUserId()) {
            return;
        }
        List<ShortLink> links = service.getUserLinks(currentUser.getUserId());
        if (links.isEmpty()) {
            System.out.println("У вас нет ссылок.");
        }
        for (ShortLink link : links) {
            printLink(link);
        }
    }

    private void printLink(ShortLink link) {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss z");
        System.out.println("Короткая ссылка: " + link.shortLink);
        System.out.println("Исходный URL: " + link.sourceLink);
        System.out.printf("Переходов: %d. Лимит: %d. Осталось: %d.%n",
                link.count, link.limit, Math.max(0, link.limit - link.count));
        System.out.println("Срок истекает: " + link.createdAt.plus(link.duration).format(format));
    }
}
