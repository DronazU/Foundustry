package foundustry.core.game;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import foundustry.core.Init;
import foundustry.core.Vars;
import foundustry.core.audio.Audio;
import foundustry.core.audio.Soundtracks;
import foundustry.core.game.data.GameFiles;
import foundustry.core.game.data.database.SaveManager;
import foundustry.graphics.Atlas;
import foundustry.graphics.Fonts;
import foundustry.graphics.particle.Particle;
import foundustry.graphics.particle.ParticleShape;
import foundustry.types.Block;
import foundustry.ui.game.GameUI;
import foundustry.ui.game.MainMenu;
import foundustry.ui.game.NewWorldMenu;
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

public class Game {
    private final Player player;
    private final SaveManager saveManager;
    private final GameState gameState = new GameState();

    private final MainMenu mainMenu;
    private final SettingsMenu settingsMenu;
    private final GameUI gameUI;
    private final DayCycle dayCycle = new DayCycle();

    private SaveManager.WorldData savedWorldData;
    private World world;

    private float particleTestTimer;
    private final Settings settings;

    private final NewWorldMenu newWorldMenu;

    private boolean wasPlaying;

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
                gameUI.scrollHotbar(amountY);
                return true;
            }
        });

        saveManager = new SaveManager();
        savedWorldData = saveManager.loadWorld();

        mainMenu = new MainMenu(gameState, savedWorldData != null);
        settingsMenu = new SettingsMenu(gameState, settings);
        newWorldMenu = new NewWorldMenu(gameState);
    }

    public void update() {
        Time.update();

        updateAudio();

        boolean playing = gameState.isPlaying();

        if (wasPlaying && !playing && world != null) {
            world.stopBuildingSounds();
        }

        wasPlaying = playing;

        if (gameState.isPaused()) {
            return;
        }

        if (gameState.isMenu()) {
            mainMenu.update();

            if (gameState.consumeNewWorldRequest()) {
                gameState.setState(GameState.State.NEW_WORLD_SETTINGS);
            } else if (gameState.consumeContinueGameRequest()) {
                continueGame();
            } else if (gameState.consumeSettingsRequest()) {
                gameState.setState(GameState.State.SETTINGS);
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

        dayCycle.update(Time.delta);

        for (Block block : Vars.blocks) {
            block.update(Time.delta);
        }

        gameUI.update();
        player.update();

        world.update(player.unit.x, player.unit.y);

        particleTestTimer += Time.delta;

        if (particleTestTimer >= 0.1f) {
            particleTestTimer = 0f;

            Init.particleSystem.add(new Particle(
                    player.unit.x,
                    player.unit.y,
                    MathUtils.random(-5f, 5f),
                    MathUtils.random(10f, 20f),
                    1.5f,
                    MathUtils.random(3f, 5f),
                    2f,
                    Color.GRAY,
                    0.8f,
                    -0.5f,
                    ParticleShape.CIRCLE
            ));
        }

        Init.particleSystem.update(Time.delta);

        if (Gdx.input.isKeyJustPressed(settings.getKey(Settings.Action.SAVE_GAME))) {
            saveGame();
        }
    }

    public void render() {
        ScreenUtils.clear(0, 0, 0, 1f);

        if (gameState.isMenu()) {
            mainMenu.render();
            return;
        }

        if (gameState.isNewWorldSettings()) {
            newWorldMenu.render();
            return;
        }

        if (gameState.isSettings()) {
            settingsMenu.render();
            return;
        }

        Init.camera.update();

        Init.drawBlock.render(world);
        Init.particleSystem.render(Init.camera);
        Init.drawUnit.render();

        Block selectedBlock = player.getSelectedBlock();

        if (selectedBlock != null) {
            Init.drawBlock.renderPreview(
                    world,
                    selectedBlock,
                    player.getMouseTileX(),
                    player.getMouseTileY(),
                    selectedBlock.canRotate ? player.getBlockRotation() : 0,
                    selectedBlock.canFlip && player.getBlockFlipX()
            );
        }

        Init.dayNightRenderer.render(dayCycle.getDarkness());

        gameUI.render();
    }

    public void dispose() {
        if (world != null) {
            world.stopBuildingSounds();
        }

        saveGame();
        settings.save();
        saveManager.close();

        Audio.dispose();

        mainMenu.dispose();
        settingsMenu.dispose();
        gameUI.dispose();
        newWorldMenu.dispose();

        Init.particleSystem.dispose();

        Atlas.dispose();
        Init.drawBlock.dispose();
        Init.drawUnit.dispose();
        Fonts.dispose();

        Init.dayNightRenderer.dispose();
    }

    private void createNewWorld(WorldGenerationSettings settings) {
        savedWorldData = saveManager.createWorld(
                (float)Math.random() * 1000f,
                settings
        );

        if (world != null) {
            world.stopBuildingSounds();
        }

        world = new World(
                savedWorldData.seed,
                savedWorldData.id,
                saveManager,
                savedWorldData.settings
        );

        player.setWorld(world);
        setPlayerSpawn();

        player.inventory.clear();
        giveStartingItems();

        world.update(player.unit.x, player.unit.y);

        Init.camera.position.set(
                player.unit.x,
                player.unit.y,
                0
        );

        saveManager.savePosition(
                player.unit.x,
                player.unit.y
        );

        gameState.setState(GameState.State.GAME);
    }

    private void continueGame() {
        if (savedWorldData == null) {
            savedWorldData = saveManager.loadWorld();
        }

        if (savedWorldData == null) {
            gameState.setState(GameState.State.MENU);
            return;
        }

        if (world != null) {
            world.stopBuildingSounds();
        }

        world = new World(
                savedWorldData.seed,
                savedWorldData.id,
                saveManager,
                savedWorldData.settings
        );

        player.setWorld(world);

        float[] position = saveManager.loadPosition();

        if (position != null) {
            player.unit.x = position[0];
            player.unit.y = position[1];
        } else {
            setPlayerSpawn();
        }

        Init.camera.position.set(
                player.unit.x,
                player.unit.y,
                0
        );

        world.update(player.unit.x, player.unit.y);

        gameState.setState(GameState.State.GAME);
    }

    private void giveStartingItems() {
        player.inventory.add(Items.unrefinedCopper, 75);
        player.inventory.add(Items.unrefinedIron, 24);
        player.inventory.add(Items.conveyor, 40);
        player.inventory.add(Items.cornerConveyor, 31);
        player.inventory.add(Items.stone, 19);
        player.inventory.add(Items.stoneFurnace, 2);
        player.inventory.add(Items.coal, 190);
    }

    private void setPlayerSpawn() {
        player.unit.x = Chunk.SIZE * Vars.tileSize / 2f;
        player.unit.y = Chunk.SIZE * Vars.tileSize / 2f;

        player.unit.velocityX = 0f;
        player.unit.velocityY = 0f;
        player.unit.rotation = 0f;
    }

    private void saveGame() {
        if (world == null) return;

        world.save();

        saveManager.savePosition(
                player.unit.x,
                player.unit.y
        );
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