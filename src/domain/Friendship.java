package domain;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Friendship extends Entity<Tuple<Long,Long>>{
    private final LocalDateTime date;

    public Friendship(Long firstUserId, Long secondUserId){
        this(firstUserId,secondUserId, LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
    }
    public Friendship(Long firstUserId,Long secondUserId,LocalDateTime date) {
        if(firstUserId != null && secondUserId != null) {
            setId(new Tuple<>(Math.min(firstUserId,secondUserId), Math.max(firstUserId,secondUserId)));
        } else {
            setId(new Tuple<>(firstUserId,secondUserId));
        }
        this.date=date;
    }
    public Long getFirstUserId() { return getId().getLeft();}
    public Long getSecondUserId() { return getId().getRight();}
    public LocalDateTime getDate() {return date;}
    public boolean involves(Long userId) {
        return getFirstUserId().equals(userId) || getSecondUserId().equals(userId);
    }
    public Long getOtherUserId(Long userId) {
        return getFirstUserId().equals(userId) ? getSecondUserId() : getFirstUserId();
    }
}
