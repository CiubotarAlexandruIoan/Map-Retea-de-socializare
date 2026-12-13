package util.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Keeps the list of observers, so that a service only has to extend this class and call
 * {@link #notifyObservers()} after it changed something.
 */
public abstract class AbstractObservable implements Observable {
    private final List<Observer> observers = new CopyOnWriteArrayList<>();

    @Override
    public void addObserver(Observer observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers() {
        observers.forEach(Observer::update);
    }
}