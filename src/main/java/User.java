import java.util.UUID;

public class User {
    private UUID userId;

    public UUID getOrCreateUserId() {
        if (userId == null) {
            userId = UUID.randomUUID();
        }
        return userId;
    }

    public UUID getUserId() {
        return userId;
    }
}
