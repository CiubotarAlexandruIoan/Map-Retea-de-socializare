package domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Community {
    private final List<Long> members;
    private final int longestPath;
    public Community(List<Long> members, int longestPath) {
        this.members= Collections.unmodifiableList(new ArrayList<>(members));
        this.longestPath = longestPath;
    }
    public List<Long> getMembers() {
        return members;
    }
    public int getLongestPath() {
        return longestPath;
    }
    public int size() {
        return members.size();
    }
    @Override
    public String toString() {
        return "Community{" + "members=" + members + ", longestPath=" + longestPath + '}';
    }
}
