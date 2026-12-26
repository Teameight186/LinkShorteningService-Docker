import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public class LinkService {
    ArrayList<ShortLink> linkArrayList = new ArrayList<>();
    Map<String, String> unavailableReasons = new HashMap<>();

    public List<ShortLink> getUserLinks(UUID ownerId) {
        removeExpiredLinks();
        return linkArrayList.stream()
                .filter(link -> link.ownerId.equals(ownerId))
                .toList();
    }

    private void removeExpiredLinks() {
        ZonedDateTime now = ZonedDateTime.now();
        Iterator<ShortLink> iterator = linkArrayList.iterator();
        while (iterator.hasNext()) {
            ShortLink link = iterator.next();
            if (!now.isBefore(link.createdAt.plus(link.duration))) {
                unavailableReasons.put(link.shortLink, "Срок действия ссылки истёк");
                iterator.remove();
            }
        }
    }

    public ShortLink createLink(String sourceLink, int limit, UUID ownerId) {

        if (sourceLink == null || sourceLink.isBlank()) {
            throw new IllegalArgumentException("Исходный URL не должен быть пустым");
        }
        if (ownerId == null) {
            throw new IllegalArgumentException("UUID владельца обязателен");
        }
        if (limit <= 0) {
            throw new IllegalArgumentException("Лимит переходов должен быть положительным");
        }

        removeExpiredLinks();

        for (ShortLink link : linkArrayList) {
            if (link.ownerId.equals(ownerId)
                    && link.sourceLink.equals(sourceLink)
                    && link.count < link.limit) {
                return link;
            }
        }

        String shortLink;
        boolean exists;

        do {
            shortLink = "shrtlink.ru/" + generateShortLink();
            exists = unavailableReasons.containsKey(shortLink);
            for (ShortLink link : linkArrayList) {
                if (link.shortLink.equals(shortLink)) {
                    exists = true;
                    break;
                }
            }
        } while (exists);


        ShortLink link = new ShortLink(sourceLink, shortLink, limit, ownerId);
        linkArrayList.add(link);
        return link;
    }

    private String generateShortLink() {
        String characters = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
        StringBuilder shortLink = new StringBuilder();
        Random random = new Random();

        for (int i = 0; i < 6; i++) {
            shortLink.append(characters.charAt(random.nextInt(characters.length())));
        }

        return shortLink.toString();
    }

    public void openLink(String shortLink) throws URISyntaxException {
        Iterator<ShortLink> iterator = linkArrayList.iterator();
        ZonedDateTime now = ZonedDateTime.now();
        while (iterator.hasNext()) {
            ShortLink link = iterator.next();
            if (link.shortLink.equals(shortLink)) {
                if (!now.isBefore(link.createdAt.plus(link.duration))) {
                    unavailableReasons.put(link.shortLink, "Срок действия ссылки истёк");
                    System.out.println("Срок действия ссылки истёк");
                    iterator.remove();
                    return;
                } else if (link.limit <= link.count) {
                    unavailableReasons.put(link.shortLink, "Достигнут лимит переходов по ссылке");
                    System.out.println("Достигнут лимит переходов по ссылке");
                    return;
                }

                try {
                    if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                        System.out.println("Открытие браузера недоступно на этом устройстве");
                        return;
                    }
                    Desktop.getDesktop().browse(new URI(link.sourceLink));
                    link.count += 1;
                    System.out.println("Адрес передан браузеру. Осталось переходов: " + (link.limit - link.count));
                    if (link.count == link.limit) {
                        System.out.println("Лимит переходов исчерпан");
                    }
                    return;
                } catch (IOException | UnsupportedOperationException | SecurityException e) {
                    System.out.println("Не удалось открыть браузер. Переход не засчитан.");
                    return;
                }
            }
        }
        String reason = unavailableReasons.get(shortLink);
        if (reason != null) {
            System.out.println(reason);
        } else {
            System.out.println("Адрес не найден");
        }
    }

    public void deleteLink(String shortLink, UUID ownerId) {
        Iterator<ShortLink> iterator = linkArrayList.iterator();
        ZonedDateTime now = ZonedDateTime.now();
        while (iterator.hasNext()) {
            ShortLink link = iterator.next();
            if (link.shortLink.equals(shortLink)) {
                if (!link.ownerId.equals(ownerId)) {
                    System.out.println("У вас нет прав на удаление этой ссылки");
                    return;
                }
                if (!now.isBefore(link.createdAt.plus(link.duration))) {
                    unavailableReasons.put(link.shortLink, "Срок действия ссылки истёк");
                    System.out.println("Срок действия ссылки истёк");
                    iterator.remove();
                    return;
                }
                iterator.remove();
                unavailableReasons.put(link.shortLink, "Ссылка удалена владельцем");
                System.out.println("Ссылка успешно удалена");
                return;
            }
        }

        String reason = unavailableReasons.get(shortLink);
        if (reason != null) {
            System.out.println(reason);
        } else {
            System.out.println("Ссылка не найдена");
        }
    }

    public void editLink(String shortLink, UUID ownerId, int newLimit) {
        if (newLimit <= 0) {
            throw new IllegalArgumentException("Лимит переходов должен быть положительным");
        }
        Iterator<ShortLink> iterator = linkArrayList.iterator();
        ZonedDateTime now = ZonedDateTime.now();
        while (iterator.hasNext()) {
            ShortLink link = iterator.next();
            if (link.shortLink.equals(shortLink)) {
                if (!link.ownerId.equals(ownerId)) {
                    System.out.println("У вас нет прав на редактирование этой ссылки");
                    return;
                }
                if (!now.isBefore(link.createdAt.plus(link.duration))) {
                    unavailableReasons.put(link.shortLink, "Срок действия ссылки истёк");
                    System.out.println("Срок действия ссылки истёк");
                    iterator.remove();
                    return;
                }
                link.limit = newLimit;
                if (link.count >= link.limit) {
                    unavailableReasons.put(link.shortLink, "Достигнут лимит переходов по ссылке");
                } else {
                    unavailableReasons.remove(link.shortLink);
                }
                System.out.println("Лимит переходов изменён");
                return;
            }
        }
        String reason = unavailableReasons.get(shortLink);
        if (reason != null) {
            System.out.println(reason);
        } else {
            System.out.println("Ссылка не найдена");
        }
    }
}
