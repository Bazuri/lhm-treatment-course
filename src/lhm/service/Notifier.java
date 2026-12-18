package lhm.service;

import lhm.model.Person;

/** Notification component interface (email, SMS, etc. in a real deployment). */
public interface Notifier {
    void send(Person recipient, String message);
}
