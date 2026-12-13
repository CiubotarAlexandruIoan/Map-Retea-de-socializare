package util.observer;

/**
 * Something that wants to know when an {@link Observable} changed (in this project: a controller
 * that reloads its list).
 */
public interface Observer {
    /**
     * Called after the observed object changed its data.
     */
    void update();
}