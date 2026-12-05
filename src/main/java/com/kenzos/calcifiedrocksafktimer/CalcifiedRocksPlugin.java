
package com.kenzos.calcifiedrocksafktimer;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.InventoryID;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.Scene;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.coords.Angle;
import net.runelite.api.coords.Direction;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameObjectDespawned;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.AnimationID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.infobox.InfoBoxManager;

@Slf4j
@PluginDescriptor(name = "Calcified Rocks AFK Timer")
public class CalcifiedRocksPlugin extends Plugin
{
    private static final int CAM_TORUM_REGION = 6037;
    private static final int WATER_EVENT_TICKS = 50;
    private static final int MINING_GRACE_TICKS = 3;
    private static final int BLESSED_BONE_SHARDS_ID = 29381;

    private static final String WATER_MESSAGE =
        "Some cracks around the cave begin to ooze water";

    private static final Set<Integer> ROCK_IDS = Set.of(
        51485, 51487, 51491
    );

    private static final Set<Integer> MINING_ANIMATIONS = Set.of(
        AnimationID.HUMAN_MINING_3A_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_ADAMANT_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_BLACK_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_BRONZE_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_CRYSTAL_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_DRAGON_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_ZALCANO_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE_NO_INFERNAL_WALL,
        AnimationID.HUMAN_MINING_DRAGON_PICKAXE_PRETTY_WALL,
        AnimationID.HUMAN_MINING_GILDED_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_INFERNAL_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_TRAILBLAZER_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_IRON_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_MITHRIL_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_RUNE_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_STEEL_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_LEAGUE_TRAILBLAZER_PICKAXE_WALL,
        AnimationID.HUMAN_MINING_TRAILBLAZER_RELOADED_PICKAXE_NO_INFERNAL_WALL
    );

    @Inject
    private Client client;

    @Inject
    private CalcifiedRocksConfig config;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private InfoBoxManager infoBoxManager;

    @Inject
    private CalcifiedRocksOverlay overlay;

    @Inject
    private CalcifiedRockWorldOverlay worldOverlay;

    private final Map<WorldPoint, CalcifiedRockTimer> rocksByTile =
        new HashMap<>();

    private final Set<CalcifiedRockTimer> rockTimers =
        new HashSet<>();

    private CalcifiedRocksInfoBox miningInfoBox;
    private CalcifiedRocksInfoBox waterInfoBox;
    private CalcifiedRocksInfoBox xpInfoBox;
    private CalcifiedRocksInfoBox boneShardInfoBox;
    private CalcifiedRocksFloatingWindow floatingWindow;
    private boolean floatingWindowDismissed;
    private boolean waitingForNextRock;
    private boolean floatingAlertArmed = true;

    private boolean miningInfoBoxAdded;
    private boolean waterInfoBoxAdded;
    private boolean xpInfoBoxAdded;
    private boolean boneShardInfoBoxAdded;
    private boolean mouseOverClient;
    private boolean activelyMining;
    private boolean sceneStateSynchronized;

    private int miningGraceTicks;
    private int waterEventTicksRemaining;

    private int lastMiningXp;
    private int miningSessionStartXp;
    private int miningXpPerHour;
    private long miningSessionStartMillis;

    private int lastKnownBoneShardCount;
    private boolean boneShardCountInitialized;
    private int boneShardsCollected;
    private int boneShardsPerHour;
    private long boneShardSessionStartMillis;

    private final MouseAdapter mouseListener = new MouseAdapter()
    {
        @Override
        public void mouseEntered(MouseEvent event)
        {
            mouseOverClient = true;
            overlay.setMouseOverClient(true);
        }

        @Override
        public void mouseExited(MouseEvent event)
        {
            mouseOverClient = false;
            overlay.setMouseOverClient(false);
        }
    };

    @Override
    protected void startUp()
    {
        waterEventTicksRemaining = 0;
        miningGraceTicks = 0;
        activelyMining = false;
        waitingForNextRock = false;
        floatingAlertArmed = true;
        sceneStateSynchronized = false;

        lastMiningXp = client.getSkillExperience(Skill.MINING);
        miningSessionStartXp = 0;
        miningXpPerHour = 0;
        miningSessionStartMillis = 0;
        resetBoneShardSession();

        mouseOverClient = client.getCanvas().getMousePosition() != null;
        overlay.setMouseOverClient(mouseOverClient);

        miningInfoBox = new CalcifiedRocksInfoBox(
            createInfoBoxImage(new Color(210, 145, 190)),
            this,
            "70s",
            new Color(245, 205, 230)
        );

        waterInfoBox = new CalcifiedRocksInfoBox(
            createInfoBoxImage(new Color(100, 190, 255)),
            this,
            "30s",
            new Color(170, 220, 255)
        );

        xpInfoBox = new CalcifiedRocksInfoBox(
            createInfoBoxImage(new Color(245, 190, 220)),
            this,
            "0 xp/hr",
            new Color(255, 225, 240)
        );

        boneShardInfoBox = new CalcifiedRocksInfoBox(
            createInfoBoxImage(new Color(210, 190, 235)),
            this,
            "0 shards/hr",
            new Color(235, 220, 255)
        );

        client.getCanvas().addMouseListener(mouseListener);

        overlayManager.add(overlay);
        overlayManager.add(worldOverlay);

        log.info("Calcified Rocks AFK Timer started");
    }

    @Override
    protected void shutDown()
    {
        client.getCanvas().removeMouseListener(mouseListener);

        if (floatingWindow != null)
        {
            floatingWindow.dispose();
            floatingWindow = null;
        }

        overlayManager.remove(overlay);
        overlayManager.remove(worldOverlay);

        removeMiningInfoBox();
        removeWaterInfoBox();
        removeXpInfoBox();
        removeBoneShardInfoBox();

        miningInfoBox = null;
        waterInfoBox = null;
        xpInfoBox = null;
        boneShardInfoBox = null;

        rocksByTile.clear();
        rockTimers.clear();

        waterEventTicksRemaining = 0;
        miningGraceTicks = 0;
        activelyMining = false;
        waitingForNextRock = false;
        floatingAlertArmed = true;
        mouseOverClient = false;
        sceneStateSynchronized = false;

        resetMiningXpSession();
        resetBoneShardSession();

        log.info("Calcified Rocks AFK Timer stopped");
    }

    private BufferedImage createInfoBoxImage(Color color)
    {
        BufferedImage image = new BufferedImage(
            24, 24, BufferedImage.TYPE_INT_ARGB
        );

        Graphics2D graphics = image.createGraphics();

        try
        {
            graphics.setColor(color);
            graphics.fillOval(3, 3, 18, 18);

            graphics.setColor(Color.WHITE);
            graphics.drawOval(3, 3, 18, 18);
        }
        finally
        {
            graphics.dispose();
        }

        return image;
    }

    private void updateInfoBoxes()
    {
        boolean showMining =
            config.miningInfobox() &&
            mouseOverClient &&
            activelyMining &&
            isInCamTorum() &&
            getCurrentRockTimer() != null &&
            !getCurrentRockTimer().isExpired();

        boolean showWater =
            config.waterInfobox() &&
            mouseOverClient &&
            isWaterEventActive();

        boolean showXp =
            config.miningInfobox() &&
            mouseOverClient &&
            activelyMining &&
            isInCamTorum() &&
            miningSessionStartMillis > 0;

        boolean showBoneShards =
            config.miningInfobox() &&
            mouseOverClient &&
            activelyMining &&
            isInCamTorum() &&
            boneShardSessionStartMillis > 0;

        if (showMining)
        {
            miningInfoBox.setText(
                getRockSecondsRemaining() + "s"
            );

            if (!miningInfoBoxAdded)
            {
                infoBoxManager.addInfoBox(miningInfoBox);
                miningInfoBoxAdded = true;
            }
        }
        else
        {
            removeMiningInfoBox();
        }

        if (showWater)
        {
            waterInfoBox.setText(
                getWaterEventSecondsRemaining() + "s"
            );

            if (!waterInfoBoxAdded)
            {
                infoBoxManager.addInfoBox(waterInfoBox);
                waterInfoBoxAdded = true;
            }
        }
        else
        {
            removeWaterInfoBox();
        }

        if (showXp)
        {
            xpInfoBox.setText(formatMiningXpPerHour());

            if (!xpInfoBoxAdded)
            {
                infoBoxManager.addInfoBox(xpInfoBox);
                xpInfoBoxAdded = true;
            }
        }
        else
        {
            removeXpInfoBox();
        }

        if (showBoneShards)
        {
            boneShardInfoBox.setText(
                formatBoneShardsPerHour() + " • " + boneShardsCollected + " total"
            );

            if (!boneShardInfoBoxAdded)
            {
                infoBoxManager.addInfoBox(boneShardInfoBox);
                boneShardInfoBoxAdded = true;
            }
        }
        else
        {
            removeBoneShardInfoBox();
        }
    }

    private void removeMiningInfoBox()
    {
        if (miningInfoBoxAdded && miningInfoBox != null)
        {
            infoBoxManager.removeInfoBox(miningInfoBox);
            miningInfoBoxAdded = false;
        }
    }

    private void removeWaterInfoBox()
    {
        if (waterInfoBoxAdded && waterInfoBox != null)
        {
            infoBoxManager.removeInfoBox(waterInfoBox);
            waterInfoBoxAdded = false;
        }
    }

    private void removeXpInfoBox()
    {
        if (xpInfoBoxAdded && xpInfoBox != null)
        {
            infoBoxManager.removeInfoBox(xpInfoBox);
            xpInfoBoxAdded = false;
        }
    }

    private void removeBoneShardInfoBox()
    {
        if (boneShardInfoBoxAdded && boneShardInfoBox != null)
        {
            infoBoxManager.removeInfoBox(boneShardInfoBox);
            boneShardInfoBoxAdded = false;
        }
    }

    private void updateBoneShardRate()
    {
        if (boneShardSessionStartMillis <= 0)
        {
            return;
        }

        long elapsedMillis =
            System.currentTimeMillis() - boneShardSessionStartMillis;

        if (elapsedMillis <= 0)
        {
            return;
        }

        boneShardsPerHour = (int) Math.round(
            boneShardsCollected * 3600000.0 / elapsedMillis
        );
    }

    private int getCurrentBoneShardCount()
    {
        net.runelite.api.ItemContainer inventory =
            client.getItemContainer(InventoryID.INVENTORY);

        return inventory == null ? 0 : inventory.count(BLESSED_BONE_SHARDS_ID);
    }

    private void resetBoneShardSession()
    {
        boneShardsCollected = 0;
        boneShardsPerHour = 0;
        boneShardSessionStartMillis = 0;
        lastKnownBoneShardCount = 0;
        boneShardCountInitialized = false;
    }

    public String formatBoneShardsPerHour()
    {
        return String.format("%,d shards/hr", boneShardsPerHour);
    }

    public int getBoneShardsCollected()
    {
        return boneShardsCollected;
    }

    public int getBoneShardsPerHour()
    {
        return boneShardsPerHour;
    }

    private void updateMiningXpRate()
    {
        if (miningSessionStartMillis <= 0)
        {
            return;
        }

        long elapsedMillis =
            System.currentTimeMillis() - miningSessionStartMillis;

        if (elapsedMillis <= 0)
        {
            return;
        }

        int currentXp = client.getSkillExperience(Skill.MINING);
        int gainedXp = Math.max(0, currentXp - miningSessionStartXp);

        miningXpPerHour = (int) Math.round(
            gainedXp * 3600000.0 / elapsedMillis
        );
    }

    private void resetMiningXpSession()
    {
        miningSessionStartXp = 0;
        miningXpPerHour = 0;
        miningSessionStartMillis = 0;
        lastMiningXp = client.getSkillExperience(Skill.MINING);
    }

    public String formatMiningXpPerHour()
    {
        return String.format("%,d xp/hr", miningXpPerHour);
    }

    @Subscribe
    public void onGameObjectSpawned(GameObjectSpawned event)
    {
        GameObject rock = event.getGameObject();

        if (ROCK_IDS.contains(rock.getId()))
        {
            trackRock(rock);
        }
    }

    private void trackRock(GameObject rock)
    {
        WorldPoint rockLocation = rock.getWorldLocation();

        if (rockLocation == null ||
            rockLocation.getRegionID() != CAM_TORUM_REGION)
        {
            return;
        }

        for (CalcifiedRockTimer existing : rockTimers)
        {
            if (rockLocation.equals(existing.getLocation()))
            {
                return;
            }
        }

        Point min = rock.getSceneMinLocation();
        Point max = rock.getSceneMaxLocation();

        CalcifiedRockTimer timer =
            new CalcifiedRockTimer(rockLocation);

        rockTimers.add(timer);

        for (int x = min.getX(); x <= max.getX(); x++)
        {
            for (int y = min.getY(); y <= max.getY(); y++)
            {
                WorldPoint tile = WorldPoint.fromScene(
                    rock.getWorldView(),
                    x,
                    y,
                    rock.getPlane()
                );

                rocksByTile.put(tile, timer);
            }
        }
    }

    private void synchronizeSceneState()
    {
        Scene scene = client.getTopLevelWorldView().getScene();
        Tile[][][] tiles = scene.getTiles();

        Set<WorldPoint> scannedLocations = new HashSet<>();

        for (Tile[][] planeTiles : tiles)
        {
            for (Tile[] column : planeTiles)
            {
                for (Tile tile : column)
                {
                    if (tile == null)
                    {
                        continue;
                    }

                    GameObject[] gameObjects = tile.getGameObjects();

                    for (GameObject gameObject : gameObjects)
                    {
                        if (gameObject == null ||
                            !ROCK_IDS.contains(gameObject.getId()))
                        {
                            continue;
                        }

                        WorldPoint location = gameObject.getWorldLocation();

                        if (location != null &&
                            scannedLocations.add(location))
                        {
                            trackRock(gameObject);
                        }
                    }
                }
            }
        }

        sceneStateSynchronized = true;
    }

    @Subscribe
    public void onGameObjectDespawned(GameObjectDespawned event)
    {
        GameObject rock = event.getGameObject();

        if (!ROCK_IDS.contains(rock.getId()))
        {
            return;
        }

        Point min = rock.getSceneMinLocation();
        Point max = rock.getSceneMaxLocation();

        Set<CalcifiedRockTimer> removedTimers = new HashSet<>();

        for (int x = min.getX(); x <= max.getX(); x++)
        {
            for (int y = min.getY(); y <= max.getY(); y++)
            {
                WorldPoint tile = WorldPoint.fromScene(
                    rock.getWorldView(),
                    x,
                    y,
                    rock.getPlane()
                );

                CalcifiedRockTimer timer = rocksByTile.remove(tile);

                if (timer != null)
                {
                    removedTimers.add(timer);
                }
            }
        }

        for (CalcifiedRockTimer timer : removedTimers)
        {
            if (!rocksByTile.containsValue(timer))
            {
                rockTimers.remove(timer);
            }
        }
    }

    @Subscribe
    public void onAnimationChanged(AnimationChanged event)
    {
        if (!(event.getActor() instanceof Player))
        {
            return;
        }

        Player player = (Player) event.getActor();

        if (player != client.getLocalPlayer())
        {
            return;
        }

        if (isInCamTorum() &&
            MINING_ANIMATIONS.contains(player.getAnimation()))
        {
            miningGraceTicks = MINING_GRACE_TICKS;
            activelyMining = true;
            waitingForNextRock = false;
        }
    }

    @Subscribe
    public void onStatChanged(StatChanged event)
    {
        if (event.getSkill() != Skill.MINING || !isInCamTorum())
        {
            return;
        }

        int currentXp = client.getSkillExperience(Skill.MINING);

        if (currentXp > lastMiningXp)
        {
            if (miningSessionStartMillis == 0)
            {
                miningSessionStartXp = lastMiningXp;
                miningSessionStartMillis = System.currentTimeMillis();
            }

            lastMiningXp = currentXp;
            updateMiningXpRate();
        }

        Player player = client.getLocalPlayer();

        if (player == null)
        {
            return;
        }

        CalcifiedRockTimer timer = findRockInFrontOfPlayer(player);

        if (timer != null)
        {
            timer.start();
            waitingForNextRock = false;
        }
    }

    @Subscribe
    public void onItemContainerChanged(ItemContainerChanged event)
    {
        if (event.getContainerId() != InventoryID.INVENTORY.getId() ||
            event.getItemContainer() == null)
        {
            return;
        }

        int currentCount = event.getItemContainer().count(BLESSED_BONE_SHARDS_ID);

        if (!boneShardCountInitialized)
        {
            lastKnownBoneShardCount = currentCount;
            boneShardCountInitialized = true;
            return;
        }

        int gained = currentCount - lastKnownBoneShardCount;
        lastKnownBoneShardCount = currentCount;

        if (gained <= 0 || !isInCamTorum() || !activelyMining)
        {
            return;
        }

        if (boneShardSessionStartMillis == 0)
        {
            boneShardSessionStartMillis = System.currentTimeMillis();
        }

        boneShardsCollected += gained;
        updateBoneShardRate();
    }

    @Subscribe
    public void onChatMessage(ChatMessage event)
    {
        if (event.getMessage() != null &&
            event.getMessage().contains(WATER_MESSAGE))
        {
            waterEventTicksRemaining = WATER_EVENT_TICKS;
            log.info("Calcified rock water event detected");
        }
    }

    @Subscribe
    public void onGameTick(GameTick event)
    {
        if (!isInCamTorum())
        {
            rocksByTile.clear();
            rockTimers.clear();

            activelyMining = false;
            waitingForNextRock = false;
            floatingAlertArmed = true;
            miningGraceTicks = 0;
            waterEventTicksRemaining = 0;
            sceneStateSynchronized = false;

            resetMiningXpSession();
            resetBoneShardSession();
            updateInfoBoxes();
            updateFloatingWindow();
            return;
        }

        if (!sceneStateSynchronized)
        {
            synchronizeSceneState();
        }

        for (CalcifiedRockTimer timer : rockTimers)
        {
            timer.tick();
        }

        if (waterEventTicksRemaining > 0)
        {
            waterEventTicksRemaining--;
        }

        Player player = client.getLocalPlayer();

        if (player != null &&
            MINING_ANIMATIONS.contains(player.getAnimation()))
        {
            miningGraceTicks = MINING_GRACE_TICKS;
        }
        else if (miningGraceTicks > 0)
        {
            miningGraceTicks--;
        }

        activelyMining = miningGraceTicks > 0;

        updateMiningXpRate();
        updateBoneShardRate();
        updateInfoBoxes();
        updateFloatingWindow();
    }

    private void updateFloatingWindow()
    {
        if (!config.floatingDesktopTimer())
        {
            if (floatingWindow != null)
            {
                floatingWindow.dispose();
                floatingWindow = null;
            }

            floatingWindowDismissed = false;
            return;
        }

        if (floatingWindow != null && floatingWindow.isClosedByUser())
        {
            floatingWindow.dispose();
            floatingWindow = null;
            floatingWindowDismissed = true;
        }

        if (floatingWindowDismissed)
        {
            return;
        }

        boolean inMiningArea = client.getGameState() == GameState.LOGGED_IN && isInCamTorum();
        if (!inMiningArea)
        {
            if (floatingWindow != null)
            {
                floatingWindow.setVisible(false);
            }
            return;
        }

        if (floatingWindow == null)
        {
            floatingWindow = new CalcifiedRocksFloatingWindow();
        }

        CalcifiedRockTimer currentTimer = getCurrentRockTimer();
        boolean timerStarted = currentTimer != null && currentTimer.isStarted();
        int secondsRemaining = currentTimer == null ? 0 : currentTimer.getSecondsRemaining();

        if (timerStarted && secondsRemaining > 1)
        {
            floatingAlertArmed = true;
        }
        else if (timerStarted && secondsRemaining <= 1 && floatingAlertArmed)
        {
            waitingForNextRock = true;
            floatingAlertArmed = false;
        }

        floatingWindow.updateStatus(
            inMiningArea,
            timerStarted,
            currentTimer != null,
            waitingForNextRock,
            secondsRemaining,
            formatMiningXpPerHour(),
            formatBoneShardsPerHour(),
            boneShardsCollected
        );
        floatingWindow.setVisible(true);
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() != GameState.LOGGED_IN)
        {
            rocksByTile.clear();
            rockTimers.clear();

            waterEventTicksRemaining = 0;
            miningGraceTicks = 0;
            activelyMining = false;
            waitingForNextRock = false;
            floatingAlertArmed = true;
            sceneStateSynchronized = false;

            resetMiningXpSession();
            resetBoneShardSession();

            removeMiningInfoBox();
            removeWaterInfoBox();
            removeXpInfoBox();
            removeBoneShardInfoBox();
        }

        updateFloatingWindow();
    }

    private CalcifiedRockTimer findRockInFrontOfPlayer(Player player)
    {
        WorldPoint playerLocation = player.getWorldLocation();

        if (playerLocation == null)
        {
            return null;
        }

        Direction direction =
            new Angle(player.getOrientation()).getNearestDirection();

        WorldPoint targetLocation;

        switch (direction)
        {
            case NORTH:
                targetLocation = playerLocation.dy(1);
                break;

            case SOUTH:
                targetLocation = playerLocation.dy(-1);
                break;

            case EAST:
                targetLocation = playerLocation.dx(1);
                break;

            case WEST:
                targetLocation = playerLocation.dx(-1);
                break;

            default:
                return null;
        }

        return rocksByTile.get(targetLocation);
    }

    private boolean isInCamTorum()
    {
        Player player = client.getLocalPlayer();

        if (player == null)
        {
            return false;
        }

        WorldPoint location = player.getWorldLocation();

        return location != null &&
            location.getRegionID() == CAM_TORUM_REGION;
    }

    public Collection<CalcifiedRockTimer> getRockTimers()
    {
        return Collections.unmodifiableSet(rockTimers);
    }

    public CalcifiedRockTimer getCurrentRockTimer()
    {
        Player player = client.getLocalPlayer();

        if (player == null)
        {
            return null;
        }

        return findRockInFrontOfPlayer(player);
    }

    public boolean isActivelyMining()
    {
        return activelyMining;
    }

    public int getRockSecondsRemaining()
    {
        CalcifiedRockTimer timer = getCurrentRockTimer();

        return timer == null ? 0 : timer.getSecondsRemaining();
    }

    public int getWaterEventSecondsRemaining()
    {
        return (waterEventTicksRemaining * 600 + 999) / 1000;
    }

    public boolean isWaterEventActive()
    {
        return waterEventTicksRemaining > 0 &&
            config.blueRockSparkle();
    }

    public int getMiningXpPerHour()
    {
        return miningXpPerHour;
    }

    public int getOverlayOpacity()
    {
        return config.overlayOpacity();
    }

    public boolean shouldHideOnHover()
    {
        return config.hideOnHover();
    }

    @Provides
    CalcifiedRocksConfig provideConfig(ConfigManager configManager)
    {
        return configManager.getConfig(CalcifiedRocksConfig.class);
    }
}
