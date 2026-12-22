package foundustry.ui.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;
import foundustry.core.EventType;
import foundustry.core.Events;
import foundustry.core.game.GameState;
import foundustry.core.game.data.database.UserManager;
import foundustry.graphics.Fonts;
import foundustry.ui.UI;
import foundustry.ui.uiItems.Button;
import foundustry.ui.uiItems.TextField;

public class MainMenu extends UI {

    private static final float PANEL_WIDTH = 460f;
    private static final float PANEL_HEIGHT = 620f;
    private static final float BUTTON_WIDTH = 300f;
    private static final float BUTTON_HEIGHT = 55f;
    private static final float BUTTON_GAP = 12f;
    private static final float TITLE_GAP = 42f;

    private static final float FIELD_WIDTH = 320f;
    private static final float FIELD_HEIGHT = 48f;
    private static final float FIELD_GAP = 12f;
    private static final float AUTH_BUTTON_WIDTH = 320f;
    private static final float AUTH_BUTTON_HEIGHT = 48f;
    private static final float TOGGLE_BUTTON_HEIGHT = 44f;
    private static final float BOTTOM_BUTTON_HEIGHT = 44f;

    private enum AuthMode {
        LOGIN,
        REGISTER
    }

    private final GameState state;
    private final UserManager userManager;

    private final MenuBackground background = new MenuBackground();
    private final SpriteBatch batch = new SpriteBatch();

    private final Button continueButton;
    private final Button newGameButton;
    private final Button settingsButton;
    private final Button exitButton;
    private final Button logoutButton;

    private final Button loginButton;
    private final Button registerToggleButton;
    private final Button registerSubmitButton;
    private final Button backToLoginButton;

    private final TextField loginNickname;
    private final TextField loginPassword;
    private final TextField registerNickname;
    private final TextField registerPassword;
    private final TextField registerConfirm;

    private final Array<TextField> allFields = new Array<>();

    private AuthMode authMode = AuthMode.LOGIN;
    private TextField focusedField;

    private String status = "";
    private boolean statusError;

    private Boolean hasSave;

    private int screenWidth = -1;
    private int screenHeight = -1;
    private float panelX;
    private float panelY;
    private float panelWidth;
    private float panelHeight;
    private float titleCenterY;
    private float headerCenterY;
    private float statusCenterY;

    public MainMenu(GameState state, boolean hasSave) {
        this(state, hasSave, new UserManager());
    }

    public MainMenu(GameState state, boolean hasSave, UserManager userManager) {
        this.state = state;
        this.userManager = userManager;

        continueButton = createButton("ПРОДОЛЖИТЬ ИГРУ", true);
        newGameButton = createButton("НОВАЯ ИГРА", false);
        settingsButton = createButton("НАСТРОЙКИ", false);
        logoutButton = createButton("ВЫЙТИ ИЗ АККАУНТА", false);
        exitButton = createButton("ВЫХОД", false);

        loginButton = createButton("ВОЙТИ", true, AUTH_BUTTON_WIDTH, AUTH_BUTTON_HEIGHT);
        registerToggleButton = createButton(
                "РЕГИСТРАЦИЯ",
                false,
                AUTH_BUTTON_WIDTH,
                TOGGLE_BUTTON_HEIGHT
        );
        registerSubmitButton = createButton(
                "ЗАРЕГИСТРИРОВАТЬСЯ",
                true,
                AUTH_BUTTON_WIDTH,
                AUTH_BUTTON_HEIGHT
        );
        backToLoginButton = createButton(
                "НАЗАД КО ВХОДУ",
                false,
                AUTH_BUTTON_WIDTH,
                TOGGLE_BUTTON_HEIGHT
        );

        loginNickname = new TextField(
                0f, 0f, FIELD_WIDTH, FIELD_HEIGHT,
                "Никнейм", false, 20
        );
        loginPassword = new TextField(
                0f, 0f, FIELD_WIDTH, FIELD_HEIGHT,
                "Пароль", true, 64
        );
        registerNickname = new TextField(
                0f, 0f, FIELD_WIDTH, FIELD_HEIGHT,
                "Никнейм", false, 20
        );
        registerPassword = new TextField(
                0f, 0f, FIELD_WIDTH, FIELD_HEIGHT,
                "Пароль", true, 64
        );
        registerConfirm = new TextField(
                0f, 0f, FIELD_WIDTH, FIELD_HEIGHT,
                "Повторите пароль", true, 64
        );

        allFields.add(loginNickname);
        allFields.add(loginPassword);
        allFields.add(registerNickname);
        allFields.add(registerPassword);
        allFields.add(registerConfirm);

        continueButton.onClick(button -> {
            if (userManager.isLoggedIn()) {
                state.requestContinueGame();
            }
        });
        newGameButton.onClick(button -> {
            if (userManager.isLoggedIn()) {
                state.requestNewWorld();
            }
        });
        settingsButton.onClick(button -> state.requestSettings());

        logoutButton.onClick(button -> {
            userManager.logout();
            clearInputs();
            status = "";
            statusError = false;
            authMode = AuthMode.LOGIN;
            applyState();
        });

        exitButton.onClick(button -> {
            Events.go(new EventType.GameExitEvent());
            Gdx.app.exit();
        });

        loginButton.onClick(button -> submitLogin());
        registerToggleButton.onClick(button -> {
            authMode = AuthMode.REGISTER;
            status = "";
            statusError = false;
            clearFocus();
            applyState();
        });
        registerSubmitButton.onClick(button -> submitRegister());
        backToLoginButton.onClick(button -> {
            authMode = AuthMode.LOGIN;
            status = "";
            statusError = false;
            clearFocus();
            applyState();
        });

        items.add(loginNickname);
        items.add(loginPassword);
        items.add(registerNickname);
        items.add(registerPassword);
        items.add(registerConfirm);

        items.add(loginButton);
        items.add(registerToggleButton);
        items.add(registerSubmitButton);
        items.add(backToLoginButton);
        items.add(continueButton);
        items.add(newGameButton);
        items.add(settingsButton);
        items.add(logoutButton);
        items.add(exitButton);

        applyState();
        setHasSave(hasSave);
    }

    public boolean isLoggedIn() {
        return userManager.isLoggedIn();
    }

    public void setHasSave(boolean hasSave) {
        if (this.hasSave != null && this.hasSave == hasSave) return;

        this.hasSave = hasSave;
        updateEnabledState();
    }

    private Button createButton(String text, boolean primary) {
        return createButton(text, primary, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    private Button createButton(
            String text,
            boolean primary,
            float width,
            float height
    ) {
        Button button = new Button(0f, 0f, width, height, text);

        button.setTextCentered(true);
        UiStyle.styleButton(button, primary);

        return button;
    }

    private void applyState() {
        boolean loggedIn = userManager.isLoggedIn();
        boolean loginVisible = !loggedIn && authMode == AuthMode.LOGIN;
        boolean registerVisible = !loggedIn && authMode == AuthMode.REGISTER;

        loginNickname.setVisible(loginVisible);
        loginPassword.setVisible(loginVisible);
        loginButton.setVisible(loginVisible);
        registerToggleButton.setVisible(loginVisible);

        registerNickname.setVisible(registerVisible);
        registerPassword.setVisible(registerVisible);
        registerConfirm.setVisible(registerVisible);
        registerSubmitButton.setVisible(registerVisible);
        backToLoginButton.setVisible(registerVisible);

        continueButton.setVisible(loggedIn);
        newGameButton.setVisible(loggedIn);
        logoutButton.setVisible(loggedIn);
        settingsButton.setVisible(true);
        exitButton.setVisible(true);

        updateEnabledState();

        if (loggedIn) {
            clearFocus();
        }

        layout();
    }

    private void updateEnabledState() {
        boolean loggedIn = userManager.isLoggedIn();
        boolean hasSavedWorld = Boolean.TRUE.equals(hasSave);

        continueButton.setEnabled(loggedIn && hasSavedWorld);
        newGameButton.setEnabled(loggedIn);
    }

    private void submitLogin() {
        String error = userManager.login(
                loginNickname.getText(),
                loginPassword.getText()
        );

        if (error != null) {
            status = error;
            statusError = true;
            return;
        }

        status = "";
        statusError = false;
        clearInputs();
        applyState();
    }

    private void submitRegister() {
        String nickname = registerNickname.getText();
        String password = registerPassword.getText();
        String confirm = registerConfirm.getText();

        if (!password.equals(confirm)) {
            status = "Пароли не совпадают";
            statusError = true;
            return;
        }

        String error = userManager.register(nickname, password);

        if (error != null) {
            status = error;
            statusError = true;
            return;
        }

        status = "";
        statusError = false;
        clearInputs();
        applyState();
    }

    private void clearInputs() {
        for (TextField field : allFields) {
            field.clear();
        }
    }

    private void clearFocus() {
        focusedField = null;
        for (TextField field : allFields) {
            field.setFocused(false);
        }
    }

    private Array<TextField> activeFields() {
        Array<TextField> active = new Array<>();
        if (userManager.isLoggedIn()) return active;

        if (authMode == AuthMode.LOGIN) {
            active.add(loginNickname);
            active.add(loginPassword);
        } else {
            active.add(registerNickname);
            active.add(registerPassword);
            active.add(registerConfirm);
        }
        return active;
    }

    private void cycleFocus() {
        Array<TextField> active = activeFields();
        if (active.size == 0) return;

        int current = active.indexOf(focusedField, true);
        int next = (current + 1) % active.size;

        focusedField = active.get(next);
        for (TextField field : active) {
            field.setFocused(field == focusedField);
        }
    }

    public boolean keyDown(int keycode) {
        if (!isVisible() || userManager.isLoggedIn()) return false;

        if (keycode == Input.Keys.TAB) {
            cycleFocus();
            return true;
        }

        if (keycode == Input.Keys.ENTER
                || keycode == Input.Keys.NUMPAD_ENTER) {
            if (authMode == AuthMode.LOGIN) {
                submitLogin();
            } else {
                submitRegister();
            }
            return true;
        }

        return focusedField != null && focusedField.handleKeyDown(keycode);
    }

    public boolean keyTyped(char character) {
        if (!isVisible() || userManager.isLoggedIn()) return false;
        return focusedField != null && focusedField.handleTyped(character);
    }

    private void updateFocusFromMouse() {
        if (!Gdx.input.justTouched()) return;

        TextField hit = null;
        for (TextField field : activeFields()) {
            if (field.isHovered()) {
                hit = field;
                break;
            }
        }

        focusedField = hit;
        for (TextField field : allFields) {
            field.setFocused(field == focusedField);
        }
    }

    private void ensureLayout() {
        if (Gdx.graphics.getWidth() == screenWidth
                && Gdx.graphics.getHeight() == screenHeight) {
            return;
        }

        layout();
    }

    private void layout() {
        screenWidth = Gdx.graphics.getWidth();
        screenHeight = Gdx.graphics.getHeight();

        panelWidth = Math.min(PANEL_WIDTH, screenWidth - 20f);
        panelHeight = Math.min(PANEL_HEIGHT, screenHeight - 20f);
        panelX = (screenWidth - panelWidth) / 2f;
        panelY = (screenHeight - panelHeight) / 2f;

        float centerX = panelX + panelWidth / 2f;
        float panelTop = panelY + panelHeight;
        float titleCapHeight = Fonts.title.getCapHeight();

        if (userManager.isLoggedIn()) {
            layoutLoggedIn(centerX, panelTop, titleCapHeight);
        } else {
            layoutAuth(centerX, panelTop, titleCapHeight);
        }
    }

    private void layoutLoggedIn(
            float centerX,
            float panelTop,
            float titleCapHeight
    ) {
        float buttonsHeight = BUTTON_HEIGHT * 5f + BUTTON_GAP * 4f;
        float contentHeight = titleCapHeight + TITLE_GAP + buttonsHeight;
        float contentTop = panelTop - Math.max(
                24f,
                (panelHeight - contentHeight) / 2f
        );

        titleCenterY = contentTop - titleCapHeight / 2f;

        float stackTop = contentTop - titleCapHeight - TITLE_GAP;
        float buttonX = centerX - BUTTON_WIDTH / 2f;
        float buttonY = stackTop - BUTTON_HEIGHT;

        continueButton.setBounds(
                buttonX,
                buttonY,
                BUTTON_WIDTH,
                BUTTON_HEIGHT
        );

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        newGameButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        settingsButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        logoutButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);

        buttonY -= BUTTON_HEIGHT + BUTTON_GAP;
        exitButton.setBounds(buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    private void layoutAuth(
            float centerX,
            float panelTop,
            float titleCapHeight
    ) {
        titleCenterY = panelTop - 42f - titleCapHeight / 2f;
        float titleBottom = titleCenterY - titleCapHeight / 2f;

        headerCenterY = titleBottom - 26f;

        float fieldX = centerX - FIELD_WIDTH / 2f;
        float fieldTop = headerCenterY - 22f;
        float fieldY = fieldTop - FIELD_HEIGHT;

        if (authMode == AuthMode.LOGIN) {
            placeAuthField(loginNickname, fieldX, fieldY);
            fieldY -= FIELD_HEIGHT + FIELD_GAP;
            placeAuthField(loginPassword, fieldX, fieldY);

            float buttonX = centerX - AUTH_BUTTON_WIDTH / 2f;
            float buttonY = fieldY - 18f - AUTH_BUTTON_HEIGHT;
            loginButton.setBounds(
                    buttonX,
                    buttonY,
                    AUTH_BUTTON_WIDTH,
                    AUTH_BUTTON_HEIGHT
            );

            float toggleY = buttonY - 10f - TOGGLE_BUTTON_HEIGHT;
            registerToggleButton.setBounds(
                    buttonX,
                    toggleY,
                    AUTH_BUTTON_WIDTH,
                    TOGGLE_BUTTON_HEIGHT
            );

            statusCenterY = toggleY - 24f;
        } else {
            placeAuthField(registerNickname, fieldX, fieldY);
            fieldY -= FIELD_HEIGHT + FIELD_GAP;
            placeAuthField(registerPassword, fieldX, fieldY);
            fieldY -= FIELD_HEIGHT + FIELD_GAP;
            placeAuthField(registerConfirm, fieldX, fieldY);

            float buttonX = centerX - AUTH_BUTTON_WIDTH / 2f;
            float buttonY = fieldY - 18f - AUTH_BUTTON_HEIGHT;
            registerSubmitButton.setBounds(
                    buttonX,
                    buttonY,
                    AUTH_BUTTON_WIDTH,
                    AUTH_BUTTON_HEIGHT
            );

            float backY = buttonY - 10f - TOGGLE_BUTTON_HEIGHT;
            backToLoginButton.setBounds(
                    buttonX,
                    backY,
                    AUTH_BUTTON_WIDTH,
                    TOGGLE_BUTTON_HEIGHT
            );

            statusCenterY = backY - 24f;
        }

        float bottomButtonX = centerX - BUTTON_WIDTH / 2f;
        float exitY = panelY + 22f;
        exitButton.setBounds(
                bottomButtonX,
                exitY,
                BUTTON_WIDTH,
                BOTTOM_BUTTON_HEIGHT
        );

        float settingsY = exitY + BOTTOM_BUTTON_HEIGHT + 10f;
        settingsButton.setBounds(
                bottomButtonX,
                settingsY,
                BUTTON_WIDTH,
                BOTTOM_BUTTON_HEIGHT
        );
    }

    private void placeAuthField(TextField field, float x, float y) {
        field.setBounds(x, y, FIELD_WIDTH, FIELD_HEIGHT);
    }

    @Override
    public void update() {
        ensureLayout();
        updateFocusFromMouse();
        super.update();

        if (userManager.isLoggedIn()
                && Gdx.input.isKeyJustPressed(Input.Keys.N)) {
            state.requestNewWorld();
        }
    }

    @Override
    public void render() {
        ensureLayout();

        background.render(panelWidth, panelHeight);
        super.render();

        batch.begin();

        UiStyle.drawTextCentered(
                batch,
                Fonts.title,
                "FOUNDustry",
                panelX + panelWidth / 2f,
                titleCenterY,
                UiStyle.TEXT,
                true
        );

        boolean loggedIn = userManager.isLoggedIn();

        if (!loggedIn) {
            UiStyle.drawTextCentered(
                    batch,
                    Fonts.small,
                    authMode == AuthMode.LOGIN
                            ? "ВХОД В АККАУНТ"
                            : "РЕГИСТРАЦИЯ",
                    panelX + panelWidth / 2f,
                    headerCenterY,
                    UiStyle.ACCENT_TEXT,
                    true
            );

            if (!status.isEmpty()) {
                UiStyle.drawTextCentered(
                        batch,
                        Fonts.small,
                        status,
                        panelX + panelWidth / 2f,
                        statusCenterY,
                        statusError ? UiStyle.ERROR_TEXT : UiStyle.SUCCESS_TEXT,
                        true
                );
            }
        }

        String bottomLeftText = loggedIn
                ? userManager.getCurrentNickname()
                : "v1.0-SNAPSHOT";

        UiStyle.drawText(
                batch,
                Fonts.small,
                bottomLeftText,
                20f,
                30f,
                loggedIn ? UiStyle.TEXT : UiStyle.TEXT_MUTED,
                false
        );

        batch.end();
    }

    @Override
    public void dispose() {
        super.dispose();
        background.dispose();
        batch.dispose();
    }
}
