
package com.example;

import com.google.inject.Provides;
import javax.inject.Inject;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import lombok.extern.slf4j.Slf4j;

import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.GameObject;
import net.runelite.api.events.GameObjectSpawned;
import net.runelite.api.events.DecorativeObjectSpawned;
import net.runelite.api.events.GameObjectDespawned;
import java.util.HashMap;
import java.util.Map;
import net.runelite.api.GameState;
import net.runelite.api.Point;
import net.runelite.api.Skill;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.coords.Angle;
import net.runelite.api.coords.Direction;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.StatChanged;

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
    private static final int WATER_STREAM_OBJECT_ID = 51493;
    private static final int CALCIFIED_ROCK_TIMER_TICKS = 117;

private final Map<WorldPoint, Integer> rockTimers = new HashMap<>();
    private static final int ROCK_TIMER_TICKS = 117;
    private static final int WATER_EVENT_TICKS = 50;

    private static final String WATER_MESSAGE =
        "Some cracks around the cave begin to ooze water";

   @Inject
private Client client;

@Inject
private CalcifiedRocksConfig config;

@Inject
private OverlayManager overlayManager;

@Inject
private CalcifiedRocksOverlay overlay;
private MouseAdapter mouseListener;
    
    private int rockTicksRemaining;
    private int waterEventTicksRemaining;

@Override
protected void startUp()
{
    rockTicksRemaining = 0;
    waterEventTicksRemaining = 0;

    mouseListener = new MouseAdapter()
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

    client.getCanvas().addMouseListener(mouseListener);

    overlayManager.add(overlay);

    log.info("Calcified Rocks AFK Timer started");
}

  @Override
protected void shutDown()
{
   if (mouseListener != null)
{
    client.getCanvas().removeMouseListener(mouseListener);
    mouseListener = null;
}
    overlayManager.remove(overlay);

    rockTicksRemaining = 0;
    waterEventTicksRemaining = 0;

    log.info("Calcified Rocks AFK Timer stopped");
}

   @Subscribe
public void onStatChanged(StatChanged event)
{
    if (event.getSkill() != Skill.MINING)
    {
        return;
    }

    if (!isInCamTorum())
    {
        return;
    }

    if (rockTicksRemaining <= 0)
    {
        rockTicksRemaining = ROCK_TIMER_TICKS;
    }

    Player player = client.getLocalPlayer();

    if (player == null)
    {
        return;
    }

WorldPoint playerLocation = player.getWorldLocation();

if (playerLocation == null)
{
    return;
}

Direction direction = new Angle(player.getOrientation()).getNearestDirection();

int targetX = playerLocation.getX();
int targetY = playerLocation.getY();

switch (direction)
{
    case NORTH:
        targetY++;
        break;
    case SOUTH:
        targetY--;
        break;
    case EAST:
        targetX++;
        break;
    case WEST:
        targetX--;
        break;
    default:
        return;
}

WorldPoint rockLocation = new WorldPoint(
    targetX,
    targetY,
    playerLocation.getPlane()
);

if (rockTimers.containsKey(rockLocation))
{
    rockTimers.put(rockLocation, CALCIFIED_ROCK_TIMER_TICKS);
}
}
    @Subscribe
    public void onChatMessage(ChatMessage event)
    {
        if (event.getMessage() != null
            && event.getMessage().contains(WATER_MESSAGE))
        {
            waterEventTicksRemaining = WATER_EVENT_TICKS;
            log.info("Calcified rock water event detected");
        }
    }

    @Subscribe
public void onGameObjectSpawned(GameObjectSpawned event)
{
    GameObject rock = event.getGameObject();

    if (!isCalcifiedRock(rock.getId()))
    {
       
@Subscribe
public void onGameObjectSpawned(GameObjectSpawned event)
{
    GameObject rock = event.getGameObject();

    if (!isCalcifiedRock(rock.getId()))
    {
        return;
    }

    Point min = rock.getSceneMinLocation();
    Point max = rock.getSceneMaxLocation();

    for (int x = min.getX(); x <= max.getX(); x++)
    {
        for (int y = min.getY(); y <= max.getY(); y++)
        {
            WorldPoint location = WorldPoint.fromScene(
                rock.getWorldView(), x, y, rock.getPlane()
            );

            if (location.getRegionID() == CAM_TORUM_REGION)
            {
                rockTimers.putIfAbsent(location, 0);
            }
        }
    }
}

@Subscribe
public void onGameObjectDespawned(GameObjectDespawned event)
{
    GameObject rock = event.getGameObject();

    if (!isCalcifiedRock(rock.getId()))
    {
        return;
    }

    Point min = rock.getSceneMinLocation();
    Point max = rock.getSceneMaxLocation();

    for (int x = min.getX(); x <= max.getX(); x++)
    {
        for (int y = min.getY(); y <= max.getY(); y++)
        {
            WorldPoint location = WorldPoint.fromScene(
                rock.getWorldView(), x, y, rock.getPlane()
            );

            rockTimers.remove(location);
        }
    }
}


private boolean isCalcifiedRock(int objectId)
{
    return objectId == 51485
        || objectId == 51487
        || objectId == 51491;
}
    @Subscribe
public void onDecorativeObjectSpawned(DecorativeObjectSpawned event)
{
    if (!isInCamTorum())
    {
        return;
    }

    if (event.getDecorativeObject().getId() == WATER_STREAM_OBJECT_ID)
    {
        waterEventTicksRemaining = WATER_EVENT_TICKS;
        log.info("Calcified rock water stream detected");
    }
}
@Subscribe
public void onGameTick(GameTick event)
{
    if (!isInCamTorum())
{
    rockTimers.clear();
}
    if (rockTicksRemaining > 0)
    {
        rockTicksRemaining--;
    }

    if (waterEventTicksRemaining > 0)
    {
        waterEventTicksRemaining--;
    }

    rockTimers.replaceAll((location, ticks) ->
        ticks > 0 ? ticks - 1 : 0
    );
}

    @Subscribe
 public void onGameStateChanged(GameStateChanged event)
{
    if (event.getGameState() != GameState.LOGGED_IN)
    {
        rockTicksRemaining = 0;
        waterEventTicksRemaining = 0;
        rockTimers.clear();
    }
}

    private boolean isInCamTorum()
    {
        if (client.getLocalPlayer() == null)
        {
            return false;
        }

        WorldPoint location = client.getLocalPlayer().getWorldLocation();
        return location != null
            && location.getRegionID() == CAM_TORUM_REGION;
    }

    public int getRockSecondsRemaining()
    {
        return (rockTicksRemaining * 600 + 999) / 1000;
    }

    public int getWaterEventSecondsRemaining()
    {
        return (waterEventTicksRemaining * 600 + 999) / 1000;
    }

    public boolean isWaterEventActive()
    {
        return waterEventTicksRemaining > 0 && config.blueRockSparkle();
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
