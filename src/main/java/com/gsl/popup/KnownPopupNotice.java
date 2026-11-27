package com.gsl.popup;

/**
 * Informational application notices that are safe to dismiss with OK and carry on: such a dialog is logged as a MAYBE
 * popup, never a failure. Kept in code (not an editable file) so the list can only change through a reviewed change.
 * A new notice is one new constant.
 */
public enum KnownPopupNotice {

    SOFTWARE_UPDATE("You have not updated the software for more than 3 months");

    private final String messageContains;

    KnownPopupNotice(String messageContains) {
        this.messageContains = messageContains.toLowerCase();
    }

    /** The known notice whose text the {@code message} contains (case-insensitive), or {@code null} when it matches none. */
    public static KnownPopupNotice match(String message) {
        if (message == null || message.isBlank()) {
            return null;
        }
        String text = message.toLowerCase();
        for (KnownPopupNotice n : values()) {
            if (text.contains(n.messageContains)) {
                return n;
            }
        }
        return null;
    }
}
