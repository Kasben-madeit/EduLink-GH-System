package com.edulinkgh.utils;

import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBoxBase;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

public final class FormSubmitUtil {

    private static final String BINDING_KEY =
        "edulink.form.enter.binding";

    private FormSubmitUtil() {
    }

    public static void bind(
        Parent scope,
        Button submitButton
    ) {
        if (
            scope == null ||
            submitButton == null
        ) {
            return;
        }

        Object existing =
            scope.getProperties()
                .get(BINDING_KEY);

        if (existing instanceof Binding binding) {
            scope.removeEventFilter(
                KeyEvent.KEY_PRESSED,
                binding.handler
            );

            binding.button
                .setDefaultButton(false);
        }

        submitButton.setDefaultButton(true);

        EventHandler<KeyEvent> handler =
            event -> {
                if (
                    event.getCode() !=
                        KeyCode.ENTER ||
                    event.isAltDown() ||
                    event.isControlDown() ||
                    event.isMetaDown() ||
                    event.isShiftDown() ||
                    submitButton.isDisabled() ||
                    !submitButton.isVisible()
                ) {
                    return;
                }

                Node focused =
                    scope.getScene() == null
                        ? null
                        : scope.getScene()
                            .getFocusOwner();

                if (
                    focused instanceof TextArea ||
                    focused instanceof ButtonBase
                ) {
                    return;
                }

                if (
                    focused instanceof
                        ComboBoxBase<?> combo &&
                    combo.isShowing()
                ) {
                    return;
                }

                submitButton.fire();
                event.consume();
            };

        scope.addEventFilter(
            KeyEvent.KEY_PRESSED,
            handler
        );

        scope.getProperties().put(
            BINDING_KEY,
            new Binding(
                submitButton,
                handler
            )
        );
    }

    private static final class Binding {
        private final Button button;
        private final EventHandler<KeyEvent> handler;

        private Binding(
            Button button,
            EventHandler<KeyEvent> handler
        ) {
            this.button = button;
            this.handler = handler;
        }
    }
}
