package vrscb.views;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.Region;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

final class KeyboardNavigation {

    private KeyboardNavigation() {
    }

    static void installLinear(Parent container, KeyCode previous, KeyCode next) {
        for (Node node : container.getChildrenUnmodifiable()) {
            if (!(node instanceof ButtonBase button)) {
                continue;
            }

            button.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
                if (!button.isVisible() || button.isDisabled()) {
                    return;
                }

                if (event.getCode() == KeyCode.ENTER
                    && button instanceof ToggleButton toggleButton && toggleButton.isSelected()) {
                    event.consume();
                    return;
                }

                if (!isArrowKey(event.getCode())) {
                    return;
                }
                if (event.getCode() != previous && event.getCode() != next) {
                    event.consume();
                    return;
                }

                List<ButtonBase> buttons = new ArrayList<>();
                for (Node child : container.getChildrenUnmodifiable()) {
                    if (child instanceof ButtonBase candidate && candidate.isVisible()
                        && candidate.isManaged() && !candidate.isDisabled()) {
                        buttons.add(candidate);
                    }
                }

                int index = buttons.indexOf(button);
                int targetIndex = index + (event.getCode() == next ? 1 : -1);
                if (index >= 0 && targetIndex >= 0 && targetIndex < buttons.size()) {
                    ButtonBase target = buttons.get(targetIndex);
                    target.requestFocus();
                    if (target instanceof ToggleButton toggleButton) {
                        toggleButton.fire();
                    }
                }
                event.consume();
            });
        }
    }

    static void installFocusIndicator(Region control) {
        String[] baseStyle = {control.getStyle()};
        boolean[] updatingStyle = {false};

        control.styleProperty().addListener((obs, oldStyle, newStyle) -> {
            if (updatingStyle[0]) {
                return;
            }
            baseStyle[0] = newStyle;
            if (control.isFocused()) {
                applyFocusStyle(control, baseStyle[0], updatingStyle);
            }
        });
        control.focusedProperty().addListener((obs, wasFocused, isFocused) -> {
            updatingStyle[0] = true;
            try {
                control.setStyle(isFocused
                    ? focusedStyle(baseStyle[0]) : baseStyle[0]);
            } finally {
                updatingStyle[0] = false;
            }
        });
    }

    private static void applyFocusStyle(Region control, String baseStyle, boolean[] updatingStyle) {
        updatingStyle[0] = true;
        try {
            control.setStyle(focusedStyle(baseStyle));
        } finally {
            updatingStyle[0] = false;
        }
    }

    private static String focusedStyle(String baseStyle) {
        String style = baseStyle == null ? "" : baseStyle;
        return (style.isEmpty() ? "" : style + "; ") + "-fx-border-color: #ffffff"
            + "; -fx-border-width: 2px; -fx-border-radius: 6px;";
    }

    private static boolean isArrowKey(KeyCode code) {
        return code == KeyCode.LEFT || code == KeyCode.RIGHT
            || code == KeyCode.UP || code == KeyCode.DOWN;
    }
}
