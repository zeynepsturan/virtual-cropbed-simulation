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

    // Marks the button that Enter presses in its dialog. JavaFX's setDefaultButton is not used,
    // because a scene keeps only one Enter shortcut: with several dialogs, only the last one worked.
    private static final String DEFAULT_BUTTON = "vrscb.defaultButton";

    private KeyboardNavigation() {
    }

    static void setDefaultButton(ButtonBase button, boolean isDefault) {
        if (isDefault) {
            button.getProperties().put(DEFAULT_BUTTON, Boolean.TRUE);
        } else {
            button.getProperties().remove(DEFAULT_BUTTON);
        }
    }

    /** Returns the visible, enabled default button inside the given screen or dialog, or null. */
    static ButtonBase findDefaultButton(Parent root) {
        for (Node node : root.getChildrenUnmodifiable()) {
            if (!node.isVisible()) {
                continue;
            }
            if (node instanceof ButtonBase button && button.getProperties().containsKey(DEFAULT_BUTTON)
                && button.isManaged() && !button.isDisabled()) {
                return button;
            }
            if (node instanceof Parent parent) {
                ButtonBase found = findDefaultButton(parent);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** Moves the keyboard focus into a screen or dialog: to its default button, else to its first button. */
    static void focusInside(Parent root) {
        ButtonBase target = findDefaultButton(root);
        if (target == null) {
            target = findFirstButton(root);
        }
        if (target != null) {
            target.requestFocus();
        }
    }

    static boolean contains(Parent root, Node node) {
        for (Node current = node; current != null; current = current.getParent()) {
            if (current == root) {
                return true;
            }
        }
        return false;
    }

    private static ButtonBase findFirstButton(Parent root) {
        for (Node node : root.getChildrenUnmodifiable()) {
            if (!node.isVisible()) {
                continue;
            }
            if (node instanceof ButtonBase button && button.isManaged() && !button.isDisabled()) {
                return button;
            }
            if (node instanceof Parent parent) {
                ButtonBase found = findFirstButton(parent);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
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
