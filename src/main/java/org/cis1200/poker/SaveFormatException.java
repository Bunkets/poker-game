package org.cis1200.poker;

import java.io.IOException;

/** Thrown when a save file is bad. */
public class SaveFormatException extends IOException {
    public SaveFormatException(String message) {
        super(message);
    }

    public SaveFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
