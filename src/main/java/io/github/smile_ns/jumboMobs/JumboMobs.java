package io.github.smile_ns.jumboMobs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import org.bukkit.Location;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class JumboMobs extends JavaPlugin  implements Listener {

    @Override
    public void onEnable() {
        // Plugin startup logic;
        getServer().getPluginManager().registerEvents(this, this);

    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }

    private boolean isSpawningCustomZombie = false;

    @EventHandler
    public void onSpawn(EntitySpawnEvent event) {
        if (isSpawningCustomZombie) return;

        if (event.getEntity() instanceof org.bukkit.entity.Zombie) {
            event.setCancelled(true);
            isSpawningCustomZombie = true;
            Location loc = event.getLocation();
            int chunkX = ((loc.getBlockX() >> 4) << 4);
            int chunkZ = ((loc.getBlockZ() >> 4) << 4);
            loc.set(chunkX + 8, loc.getY(), chunkZ + 8);
            spawnCustomZombie(loc);
            isSpawningCustomZombie = false;
        }
    }

    public void spawnCustomZombie(Location location) {
        ServerLevel nmsWorld = ((CraftWorld) location.getWorld()).getHandle();

        CustomZombie zombie = new CustomZombie(
                net.minecraft.world.entity.EntityType.ZOMBIE,
                nmsWorld
        );

        zombie.moveTo(
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch()
        );

        if (!zombie.checkSpawnRules(nmsWorld, MobSpawnType.NATURAL)) return;

        zombie.finalizeSpawn(
                nmsWorld,
                nmsWorld.getCurrentDifficultyAt(zombie.blockPosition()),
                MobSpawnType.NATURAL,
                null
        );

        nmsWorld.addFreshEntityWithPassengers(zombie);
    }
}
