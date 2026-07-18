package com.edulinkgh.utils;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

/** Announces profile-picture updates to dashboard avatar controls. */
public final class ProfilePhotoEvents {

    private static final IntegerProperty REVISION =
        new SimpleIntegerProperty(0);

    private ProfilePhotoEvents() {
    }

    public static ReadOnlyIntegerProperty revisionProperty() {
        return REVISION;
    }

    public static void notifyChanged() {
        REVISION.set(REVISION.get() + 1);
    }
}
