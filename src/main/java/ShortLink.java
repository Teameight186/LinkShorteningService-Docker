import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.UUID;

public class ShortLink {
    String sourceLink;
    String shortLink;
    UUID ownerId;
    int limit;
    int count = 0;
    ZonedDateTime createdAt;
    Duration duration = Duration.ofHours(1);

    ShortLink(String sourceLink, String shortLink, int limit, UUID ownerId){
        this.sourceLink = sourceLink;
        this.shortLink = shortLink;
        createdAt = ZonedDateTime.now();
        this.limit = limit;
        this.ownerId = ownerId;
    }
}
