package util.observer;

/**
 * An object that tells its {@link Observer}s when its data changes (in this project: a service).
 */
public interface Observable {
    /**
     * Registers an observer.
     *
     * @param observer the observer to notify from now on
     */
    void addObserver(Observer observer);

    /**
     * Unregisters an observer.
     *
     * @param observer the observer that no longer wants to be notified
     */
    void removeObserver(Observer observer);

    /**
     * Calls {@link Observer#update()} on every registered observer.
     */
    void notifyObservers();
}