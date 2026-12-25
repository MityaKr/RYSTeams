package works.repka.rysteams.server;

import com.mojang.authlib.GameProfile;
import java.io.File;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedPlayerList;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.DimensionDataStorage;
import sun.misc.Unsafe;

/**
 * Пустой сервер для проверки {@link TeamService} без игры: есть только хранилище команд и список игроков в сети (пустой).
 * Объекты игры созданы без конструкторов, поэтому всё, что шлёт игроку пакет, здесь падает: проверять надо состояние, а не тосты.
 */
final class FakeServer {
    private static final Unsafe UNSAFE;

    static {
        try {
            Field f = Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (Unsafe) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private FakeServer() {}

    static TeamStore start() throws ReflectiveOperationException {
        TeamStore store = new TeamStore();
        DimensionDataStorage storage = new DimensionDataStorage(new File("build"), DataFixers.getDataFixer(), (HolderLookup.Provider) RegistryAccess.EMPTY);
        storage.set(TeamStore.NAME, store);
        ServerChunkCache chunks = blank(ServerChunkCache.class);
        set(ServerChunkCache.class, chunks, "dataStorage", storage);
        ServerLevel level = blank(ServerLevel.class);
        set(ServerLevel.class, level, "chunkSource", chunks);
        PlayerList players = blank(DedicatedPlayerList.class);
        set(PlayerList.class, players, "playersByUUID", new HashMap<UUID, ServerPlayer>());
        MinecraftServer server = blank(DedicatedServer.class);
        set(MinecraftServer.class, server, "levels", Map.of(Level.OVERWORLD, level));
        set(MinecraftServer.class, server, "playerList", players);
        // тексты ленты пишутся в json через реестры сервера
        set(MinecraftServer.class, server, "registries", net.minecraft.server.RegistryLayer.createRegistryAccess());
        Field f = TeamService.class.getDeclaredField("server");
        f.setAccessible(true);
        f.set(null, server);
        return store;
    }

    static ServerPlayer player(UUID id, String name) throws ReflectiveOperationException {
        ServerPlayer p = blank(ServerPlayer.class);
        set(Entity.class, p, "uuid", id);
        set(Player.class, p, "gameProfile", new GameProfile(id, name));
        return p;
    }

    private static <T> T blank(Class<T> type) throws InstantiationException {
        return type.cast(UNSAFE.allocateInstance(type));
    }

    private static void set(Class<?> owner, Object target, String field, Object value) throws ReflectiveOperationException {
        UNSAFE.putObject(target, UNSAFE.objectFieldOffset(owner.getDeclaredField(field)), value);
    }
}
