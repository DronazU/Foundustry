package foundustry.core.game;

public class GameState {
    private State state = State.MENU;

    private boolean newWorldRequested;
    private boolean continueGameRequested;
    private boolean settingsRequested;

    private State settingsReturnState = State.MENU;

    public enum State {
        GAME,
        MENU,
        PAUSE,
        SETTINGS,
        NEW_WORLD_SETTINGS
    }

    public State getState() {
        return state;
    }

    public void setState(State otherState) {
        state = otherState;

        if (otherState != State.SETTINGS) {
            settingsReturnState = State.MENU;
        }
    }

    public void openSettings() {
        State origin = state == State.PAUSE ? State.PAUSE : State.MENU;

        settingsReturnState = origin;
        state = State.SETTINGS;
    }

    public void closeSettings() {
        State target = settingsReturnState == State.PAUSE
                ? State.PAUSE
                : State.MENU;

        settingsReturnState = State.MENU;
        state = target;
    }

    public boolean isSettingsFromPause() {
        return state == State.SETTINGS
                && settingsReturnState == State.PAUSE;
    }

    public boolean is(State otherState) {
        return state == otherState;
    }

    public boolean isPlaying() {
        return state == State.GAME;
    }

    public boolean isPaused() {
        return state == State.PAUSE;
    }

    public boolean isGame() {
        return state == State.GAME || state == State.PAUSE;
    }

    public boolean isMenu() {
        return state == State.MENU;
    }

    public boolean isSettings() {
        return state == State.SETTINGS;
    }

    public boolean isNewWorldSettings() {
        return state == State.NEW_WORLD_SETTINGS;
    }

    public void requestNewWorld() {
        newWorldRequested = true;
    }

    public boolean consumeNewWorldRequest() {
        if (!newWorldRequested) return false;

        newWorldRequested = false;
        return true;
    }

    public void requestContinueGame() {
        continueGameRequested = true;
    }

    public boolean consumeContinueGameRequest() {
        if (!continueGameRequested) return false;

        continueGameRequested = false;
        return true;
    }

    public void requestSettings() {
        settingsRequested = true;
    }

    public boolean consumeSettingsRequest() {
        if (!settingsRequested) return false;

        settingsRequested = false;
        return true;
    }
}