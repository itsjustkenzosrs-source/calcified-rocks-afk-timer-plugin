
package com.kenzos.calcifiedrocksafktimer;

import com.google.inject.Provides;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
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
import net.runelite.api.events.StatChanged;
import net.runelite.api.gameval.AnimationID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.overlay.OverlayManager;

@Slf4j
@PluginDescriptor(
    name = "Calcified Rocks AFK Timer"
)
public class CalcifiedRocksPlugin extends Plugin
{
    private static final int CAM_TORUM_REGION = 6037;
    private static final int WATER_EVENT_TICKS = 50;

    private static final String WATER_MESSAGE =
        "Some cracks around the cave begin to ooze water";

    private static final Set<Integer> ROCK_IDS = Set.of(
        51485,
        51487,
        51491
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
    private CalcifiedRocksOverlay overlay;

    @Inject
    private CalcifiedRockWorldOverlay worldOverlay;

    private final Map<WorldPoint, CalcifiedRockTimer> rocksByTile =
        new HashMap<>();

    private final Set<CalcifiedRockTimer> rockTimers =
        new HashSet<>();

    private final MouseAdapter mouseListener = new MouseAdapter()
    {
        @Override
        public void mouseEntered(MouseEvent event)
        {
            overlay.setMouseOverClient(true);
        }

        @Override
        public void mouseExited(MouseEvent event)
        {
            overlay.setMouseOverClient(false);
        }
    };

    private int waterEventTicksRemaining;
    private boolean activelyMining;
    private boolean sceneStateSynchronized;

    @Override
    protected void startUp()
    {
        waterEventTicksRemaining = 0;
        activelyMining = false;
        sceneStateSynchronized = false;

        overlay.setMouseOverClient(client.getCanvas().getMousePosition() != null);
        client.getCanvas().addMouseListener(mouseListener);

        overlayManager.add(overlay);
        overlayManager.add(worldOverlay);

        log.info("Calcified Rocks AFK Timer started");
    }

    @Override
    protected void shutDown()
    {
        client.getCanvas().removeMouseListener(mouseListener);

        overlayManager.remove(overlay);
        overlayManager.remove(worldOverlay);

        rocksByTile.clear();
        rockTimers.clear();

        waterEventTicksRemaining = 0;
        activelyMining = false;
        sceneStateSynchronized = false;

        log.info("Calcified Rocks AFK Timer stopped");
    }

    @Subscribe
    public void onGameObjectSpawned(GameObjectSpawned event)
    {
        GameObject rock = event.getGameObject();

        if (!ROCK_IDS.contains(rock.getId()))
        {
            return;
        }

        trackRock(rock);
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
            boolean stillTracked = rocksByTile.containsValue(timer);

            if (!stillTracked)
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

        activelyMining =
            isInCamTorum() &&
            MINING_ANIMATIONS.contains(player.getAnimation());
    }

    @Subscribe
    public void onStatChanged(StatChanged event)
    {
        if (event.getSkill() != Skill.MINING || !isInCamTorum())
        {
            return;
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
        }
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
            waterEventTicksRemaining = 0;
            sceneStateSynchronized = false;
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

        activelyMining =
            player != null &&
            MINING_ANIMATIONS.contains(player.getAnimation());
    }

    @Subscribe
    public void onGameStateChanged(GameStateChanged event)
    {
        if (event.getGameState() != GameState.LOGGED_IN)
        {
            rocksByTile.clear();
            rockTimers.clear();

            waterEventTicksRemaining = 0;
            activelyMining = false;
            sceneStateSynchronized = false;
        }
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
