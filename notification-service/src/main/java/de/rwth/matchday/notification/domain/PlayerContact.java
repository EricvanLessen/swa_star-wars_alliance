package de.rwth.matchday.notification.domain;

/** Internal contact directory aggregate owned by notification-service. */
public final class PlayerContact {
    private final PlayerId playerId;
    private String playerName;
    private ContactInfo contactInfo;
    private ContactChannel preferredChannel;

    public PlayerContact(
            PlayerId playerId,
            String playerName,
            ContactInfo contactInfo,
            ContactChannel preferredChannel) {
        if (playerId == null) throw new IllegalArgumentException("playerId is required");
        this.playerId = playerId;
        update(playerName, contactInfo, preferredChannel);
    }

    public synchronized void update(
            String playerName, ContactInfo contactInfo, ContactChannel preferredChannel) {
        if (playerName == null || playerName.isBlank()) {
            throw new IllegalArgumentException("playerName is required");
        }
        if (contactInfo == null) {
            throw new IllegalArgumentException("contactInfo is required");
        }
        if (preferredChannel == null) {
            throw new IllegalArgumentException("preferredChannel is required");
        }
        if (!contactInfo.supports(preferredChannel)) {
            throw new IllegalArgumentException(
                    "Missing contact details required for preferredChannel " + preferredChannel);
        }
        this.playerName = playerName.strip();
        this.contactInfo = contactInfo;
        this.preferredChannel = preferredChannel;
    }

    public PlayerId getPlayerId() { return playerId; }
    public synchronized String getPlayerName() { return playerName; }
    public synchronized ContactInfo getContactInfo() { return contactInfo; }
    public synchronized ContactChannel getPreferredChannel() { return preferredChannel; }
}