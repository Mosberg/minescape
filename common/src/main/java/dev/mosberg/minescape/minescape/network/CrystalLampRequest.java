package dev.mosberg.minescape.minescape.network;

/** Loader-neutral network request. Loader modules provide the 26.3 codec and payload wrapper. */
public record CrystalLampRequest(String message) {
    public CrystalLampRequest {
        if (message == null) throw new IllegalArgumentException("message is required");
        message = message.trim();
        if (message.isEmpty() || message.length() > 64) {
            throw new IllegalArgumentException("message must be 1-64 characters");
        }
    }

    public boolean isPing() {
        return "ping".equalsIgnoreCase(message);
    }
}
