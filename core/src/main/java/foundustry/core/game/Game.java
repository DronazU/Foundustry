package foundustry.core.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import foundustry.core.Init;
import foundustry.core.Vars;
import foundustry.core.audio.Audio;
import foundustry.core.audio.Soundtracks;
import foundustry.core.game.data.GameFiles;
import foundustry.core.game.data.database.SaveManager;
import foundustry.core.game.data.database.UserManager;
import foundustry.graphics.Atlas;
import foundustry.graphics.Fonts;
import foundustry.types.Block;
import foundustry.types.item.Item;
import foundustry.ui.game.GameUI;
import foundustry.ui.game.Hotbar;
import foundustry.ui.game.MainMenu;
import foundustry.ui.game.MenuSimulation;
import foundustry.ui.game.NewWorldMenu;
import foundustry.ui.game.PauseMenu;
import foundustry.ui.game.SettingsMenu;
import foundustry.world.Chunk;
import foundustry.world.DayCycle;
import foundustry.world.World;
import foundustry.world.WorldGenerationSettings;
import foundustry.world.contentRegister.Blocks;
import foundustry.world.contentRegister.Items;
import foundustry.world.contentRegister.Recipes;
import foundustry.world.contentRegister.UnitTypes;
import foundustry.world.player.Player;
import foundustry.world.player.inventory.CraftingEntry;

import java.util.Map;

public class Game {
    private final Player player;
    private final SaveManager saveManager;
    private final UserManager userManager;
    private final GameState gameState = new GameState();

    private final MainMenu mainMenu;
    private final SettingsMenu settingsMenu;
    private final GameUI gameUI;
    private final PauseMenu pauseMenu;
    private final DayCycle dayCycle = new DayCycle();

    private SaveManager.WorldData savedWorldData;
    private World world;

    private final Settings settings;

    private final NewWorldMenu newWorldMenu;
    private final MenuSimulation menuSimulation = new MenuSimulation();

    private boolean wasPlaying;
    private boolean cursorHidden;
    private boolean cursorCurrentlyHidden;

    public Game() {
        Fonts.load();
        Atlas.load();
        Init.init();
        GameFiles.init();

        settings = new Settings();
        Audio.init(settings);

        Items.load();
        Blocks.load();
        Items.init();
        Recipes.load();
        UnitTypes.load();

        player = new Player(settings);
        giveStartingItems();

        gameUI = new GameUI(player.inventory, settings);
        player.setGameUI(gameUI);

        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean scrolled(float amountX, float amountY) {
                if (gameState.isPlaying()) {
                    gameUI.scrollHotbar(amountY);
                }
                return true;
            }

            @Override
            public boolean keyDown(int keycode) {
                if (gameState.isMenu() && mainMenu != null) {
                    return mainMenu.keyDown(keycode);
                }
                return false;
            }

            @Override
            public boolean keyTyped(char character) {
                if (gameState.isMenu() && mainMenu != null) {
                    return mainMenu.keyTyped(character);
                }
                return false;
            }
        });

        saveManager = new SaveManager();
        savedWorldData = saveManager.loadWorld();
        userManager = new UserManager();

        mainMenu = new MainMenu(gameState, savedWorldData != null, userManager);
        settingsMenu = new SettingsMenu(gameState, settings);
        newWorldMenu = new NewWorldMenu(gameState);
        pauseMenu = new PauseMenu(gameState, this::saveGame, this::exitToMainMenu);
    }

    public void update() {
        Time.update();

        updateAudio();
        updateCursorVisibility();

        boolean menuSimulationActive = gameState.isMenu()
                || gameState.isNewWorldSettings()
                || (gameState.isSettings()
                && !gameState.isSettingsFromPause());
        menuSimulation.setActive(menuSimulationActive);
        menuSimulation.update();

        boolean playing = gameState.isPlaying();

        if (wasPlaying && !playing && world != null) {
            world.stopBuildingSounds();
        }

        wasPlaying = playing;

        if (gameState.isMenu()) {
            mainMenu.setHasSave(savedWorldData != null);
            mainMenu.update();

            if (gameState.consumeNewWorldRequest()) {
                if (mainMenu.isLoggedIn()) {
                    gameState.setState(GameState.State.NEW_WORLD_SETTINGS);
                }
            } else if (gameState.consumeContinueGameRequest()) {
                if (mainMenu.isLoggedIn()) {
                    continueGame();
                }
            } else if (gameState.consumeSettingsRequest()) {
                gameState.openSettings();
            }

            return;
        }

        if (gameState.isNewWorldSettings()) {
            newWorldMenu.update();

            if (newWorldMenu.consumeCreateRequest()) {
                createNewWorld(newWorldMenu.getSettings());
            }

            return;
        }

        if (gameState.isSettings()) {
            settingsMenu.update();
            return;
        }

        if (gameState.isPaused()) {
            pauseMenu.update();
            return;
        }

        if (Gdx.input.isKeyJustPressed(
                settings.getKey(Settings.Action.TOGGLE_CURSOR)
        )) {
            cursorHidden = !cursorHidden;
            updateCursorVisibility();
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                && !gameUI.isInventoryOpen()) {
            openPauseMenu();
            return;
        }

        dayCycle.update(Time.delta);

        for (Block block : Vars.blocks) {
            block.update(Time.delta);
        }

        gameUI.update();
        player.update();

        world.update(player.unit.x, player.unit.y, player);

        Init.particleSystem.update(Time.delta);

        if (Gdx.input.isKeyJustPressed(settings.getKey(Settings.Action.SAVE_GAME))) {
            saveGame();
        }

        updateCursorVisibility();
    }

    private void updateCursorVisibility() {
        boolean shouldHide = cursorHidden
                && gameState.isPlaying()
                && !gameUI.isInventoryOpen()
                && !gameUI.isBuildingOpen();

        if (shouldHide == cursorCurrentlyHidden) return;

        cursorCurrentlyHidden = shouldHide;
        Gdx.graphics.setSystemCursor(
                shouldHide
                        ? Cursor.SystemCursor.None
                        : Cursor.SystemCursor.Arrow
        );
    }

    public void render() {
        ScreenUtils.clear(0, 0, 0, 1f);

        if (gameState.isMenu()) {
            menuSimulation.render();
            mainMenu.render();
            return;
        }

        if (gameState.isNewWorldSettings()) {
            menuSimulation.render();
            newWorldMenu.render();
            return;
        }

        if (gameState.isSettings()) {
            menuSimulation.render();
            settingsMenu.render();
            return;
        }

        if (world == null) {
            return;
        }

        boolean paused = gameState.isPaused();

        Init.camera.update();

        Init.drawBlock.render(world);
        Init.particleSystem.render(Init.camera);
        Init.drawUnit.render();

        if (!paused) {
            Block selectedBlock = player.getSelectedBlock();

            if (selectedBlock != null && !player.isDraggingConveyor()) {
                int mouseTileX = player.getMouseTileX();
                int mouseTileY = player.getMouseTileY();

                Init.drawBlock.renderPreview(
                        world,
                        selectedBlock,
                        mouseTileX,
                        mouseTileY,
                        selectedBlock.canRotate ? player.getBlockRotation() : 0,
                        selectedBlock.canFlip && player.getBlockFlipX(),
                        player.isWithinBuildRange(mouseTileX, mouseTileY, selectedBlock)
                );
            }
        }

        Init.dayNightRenderer.render(
                dayCycle.getDarkness(),
                player.unit.x,
                player.unit.y,
                -MathUtils.sinDeg(player.unit.rotation),
                MathUtils.cosDeg(player.unit.rotation),
                player.flashlightHalfAngle,
                player.flashlightRange,
                world
        );

        world.renderProjectiles(Init.camera);
        Init.drawHealth.render(world, player);

        if (!paused) {
            player.renderWorldOverlay();
        }

        gameUI.render();

        if (paused) {
            pauseMenu.render();
        }
    }

    public void dispose() {
        showSystemCursor();

        if (world != null) {
            world.stopBuildingSounds();
            saveGame();
            world.dispose();
        }

        settings.save();
        saveManager.close();

        menuSimulation.dispose();
        Audio.dispose();

        mainMenu.dispose();
        settingsMenu.dispose();
        newWorldMenu.dispose();
        pauseMenu.dispose();
        gameUI.dispose();
        player.dispose();

        Init.particleSystem.dispose();

        Atlas.dispose();
        Init.drawBlock.dispose();
        Init.drawUnit.dispose();
        Init.drawHealth.dispose();
        Fonts.dispose();

        Init.dayNightRenderer.dispose();
    }

    private void showSystemCursor() {
        cursorHidden = false;

        if (!cursorCurrentlyHidden) return;

        cursorCurrentlyHidden = false;
        Gdx.graphics.setSystemCursor(Cursor.SystemCursor.Arrow);
    }

    private void openPauseMenu() {
        if (world == null) {
            return;
        }

        gameState.setState(GameState.State.PAUSE);
        updateCursorVisibility();
        player.stopActivities();
        gameUI.getCursor().clearHover();
        world.stopBuildingSounds();
        pauseMenu.resetStatus();
    }

    private void exitToMainMenu() {
        if (world != null) {
            saveGame();
            world.stopBuildingSounds();
            world.dispose();
        }

        player.stopActivities();
        player.setWorld(null);
        world = null;

        gameUI.resetForWorldChange();
        mainMenu.setHasSave(savedWorldData != null);
        gameState.setState(GameState.State.MENU);
        showSystemCursor();
    }

    private void createNewWorld(WorldGenerationSettings settings) {
        savedWorldData = saveManager.createWorld(
                (float)Math.random() * 1000f,
                settings
        );

        if (world != null) {
            world.stopBuildingSounds();
            world.dispose();
        }

        player.stopActivities();

        world = new World(
                savedWorldData.seed,
                savedWorldData.id,
                saveManager,
                savedWorldData.settings
        );

        player.setWorld(world);
        gameUI.resetForWorldChange();

        player.inventory.clear();
        giveStartingItems();
        setPlayerSpawn();

        world.update(player.unit.x, player.unit.y, player);

        Init.camera.position.set(
                player.unit.x,
                player.unit.y,
                0
        );

        saveGame();
        mainMenu.setHasSave(true);

        cursorHidden = false;
        gameState.setState(GameState.State.GAME);
        updateCursorVisibility();
    }

    private void continueGame() {
        if (savedWorldData == null) {
            savedWorldData = saveManager.loadWorld();
        }

        if (savedWorldData == null) {
            mainMenu.setHasSave(false);
            gameState.setState(GameState.State.MENU);
            return;
        }

        if (world != null) {
            world.stopBuildingSounds();
            world.dispose();
        }

        player.stopActivities();

        world = new World(
                savedWorldData.seed,
                savedWorldData.id,
                saveManager,
                savedWorldData.settings
        );

        player.setWorld(world);

        SaveManager.PlayerData playerData = saveManager.loadPlayer(savedWorldData.id);
        restorePlayerState(playerData);

        Init.camera.position.set(
                player.unit.x,
                player.unit.y,
                0
        );

        world.update(player.unit.x, player.unit.y, player);

        mainMenu.setHasSave(true);
        cursorHidden = false;
        gameState.setState(GameState.State.GAME);
        updateCursorVisibility();
    }

    private void restorePlayerState(SaveManager.PlayerData data) {
        gameUI.resetForWorldChange();
        player.inventory.clear();
        player.resetHealth();

        if (data == null) {
            setPlayerSpawn();
            giveStartingItems();
            return;
        }

        if (data.hasPosition) {
            player.unit.x = data.x;
            player.unit.y = data.y;
            player.unit.velocityX = 0f;
            player.unit.velocityY = 0f;
            player.unit.rotation = 0f;
            player.unit.drownProgress = 0f;
        } else {
            setPlayerSpawn();
        }

        if (data.hasInventory) {
            for (Map.Entry<Item, Integer> entry : data.inventory.entrySet()) {
                player.inventory.add(entry.getKey(), entry.getValue());
            }
        } else {
            giveStartingItems();
        }

        if (data.hasHotbar) {
            Hotbar hotbar = gameUI.getHotbar();
            int slots = Math.min(Hotbar.SLOT_COUNT, data.hotbar.size());

            for (int i = 0; i < slots; i++) {
                hotbar.setItem(i, data.hotbar.get(i));
            }

            hotbar.setSelectedSlot(data.selectedHotbarSlot);
        }

        if (data.cursorItem != null && data.cursorAmount > 0) {
            gameUI.getCursor().set(data.cursorItem, data.cursorAmount);
        }

        if (data.hasCraftingQueue) {
            for (CraftingEntry entry : data.craftingQueue) {
                if (entry == null) {
                    continue;
                }

                gameUI.getCraftingQueue().restoreEntry(entry.item, entry.amount);
            }

            gameUI.getCraftingQueue().setRemainingTime(data.craftingRemainingTime);
        }
    }

    private void giveStartingItems() {
        for (Item item : Vars.items) {
            player.inventory.add(item, Math.max(1, item.stackSize));
        }
    }

    private void setPlayerSpawn() {
        player.unit.x = world.getSpawnX();
        player.unit.y = world.getSpawnY();

        player.unit.velocityX = 0f;
        player.unit.velocityY = 0f;
        player.unit.rotation = 0f;
        player.unit.drownProgress = 0f;
        player.resetHealth();
    }

    private boolean saveGame() {
        if (world == null) {
            return false;
        }

        boolean worldSaved = world.save();
        boolean playerSaved = saveManager.savePlayer(
                world.getWorldId(),
                player.unit.x,
                player.unit.y,
                player.inventory,
                gameUI.getHotbar(),
                gameUI.getCursor().getItem(),
                gameUI.getCursor().getAmount(),
                gameUI.getCraftingQueue()
        );

        return worldSaved && playerSaved;
    }

    private void updateAudio() {
        if (gameState.isMenu()
                || gameState.isSettings()
                || gameState.isNewWorldSettings()) {
            Soundtracks.playMenu();
        } else if (gameState.isPlaying()) {
            Soundtracks.updateGame(Time.delta);
        } else {
            Soundtracks.stopAll();
        }
    }
}
