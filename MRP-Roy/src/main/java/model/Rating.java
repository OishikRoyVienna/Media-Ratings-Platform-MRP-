package model;

import java.time.Instant;

public class Rating {
    private Integer id;
    private Integer mediaId;
    private String username;
    private Integer stars; // 1–5
    private String comment;
    private Instant timestamp;
    private boolean isConfirmed;

    public Rating() {
        this.timestamp = Instant.now();
        this.isConfirmed = false;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getMediaId() { return mediaId; }
    public void setMediaId(Integer mediaId) { this.mediaId = mediaId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public Integer getStars() { return stars; }
    public void setStars(Integer stars) {
        if (stars != null && (stars < 1 || stars > 5)) {
            throw new IllegalArgumentException("Stars must be between 1 and 5");
        }
        this.stars = stars;
    }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public boolean isConfirmed() { return isConfirmed; }
    public void setConfirmed(boolean confirmed) { isConfirmed = confirmed; }
}