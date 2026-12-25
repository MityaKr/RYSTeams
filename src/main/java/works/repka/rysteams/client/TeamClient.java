package works.repka.rysteams.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import works.repka.rysteams.api.Permission;
import works.repka.rysteams.data.Team;
import works.repka.rysteams.network.ModNetwork;

/** Что клиент знает о командах. Заполняется только сообщениями сервера. */
public final class TeamClient {
    /**
     * @param pending игрок уже отправил заявку в эту команду
     * @param opens что земля команды открывает союзу, биты {@code ClaimsApi.Action} по порядку; -1, если сервер не сказал
     */
    public record Info(UUID id, String name, int color, String icon, int count, String join, String by, long until, boolean pending, int opens) {
        public Info(UUID id, String name, int color, String icon, int count, String join, String by, long until) {
            this(id, name, color, icon, count, join, by, until, false, -1);
        }
    }

    public record Online(UUID id, String name, boolean free) {}

    public record Pres(String dimension, boolean hasPos, int x, int y, int z, String status) {}

    public record Ping(String by, int color, String kind, String dimension, int x, int y, int z, long until) {}

    public record Waypoint(String label, int color, String dimension, int x, int y, int z, long until) {}

    public record MergeLine(String source, Component text, boolean question) {}

    public record MergeInfo(Info from, Info into, boolean fromOk, boolean intoOk, List<MergeLine> lines) {}

    public record Toast(Component text, boolean bad, long until) {}

    /** Метки команды-союзника, открытые союзу. */
    public record AllyMarks(UUID team, String name, int color, List<Team.Mark> marks) {}


    @Nullable public static Team team;
    /** Время самой новой строки ленты при входе на сервер: всё новее игрок застал сам. -1, пока состояние не пришло. */
    public static long feedAtJoin = -1;
    public static List<Info> teams = List.of();
    public static List<Info> invites = List.of();
    public static List<Info> allies = List.of();
    public static List<Info> allyOffers = List.of();
    public static List<AllyMarks> allyMarks = List.of();
    public static List<Online> online = List.of();
    /** Лобби от сервера как есть: все команды и заявки игрока; {@link #teams} собирается из них без своей команды. */
    private static List<Info> lobbyTeams = List.of();
    private static java.util.Set<String> pending = java.util.Set.of();
    public static boolean hideCoords;
    /** «Сообщать о моей смерти»: хранится на сервере, по умолчанию включено. */
    public static boolean deathNotice = true;
    public static boolean serverMode;
    /** Имя последней распущенной: только её и шлёт сервер до 0.2.24. */
    public static String restore = "";
    /** Свои распущенные команды, которые ещё можно вернуть, последняя первой; {@code until} до какого времени. */
    public static List<Info> restores = List.of();
    @Nullable public static MergeInfo merge;
    public static long undoUntil;
    public static final Map<UUID, Pres> PRESENCE = new HashMap<>();
    public static final List<Ping> PINGS = new ArrayList<>();
    @Nullable public static Waypoint waypoint;
    @Nullable public static Toast toast;
    /** Плашка приглашения висит полминуты после прихода; потом приглашение остаётся в лобби и в ссылке чата. */
    public static final long INVITE_SHOW_MS = 30_000;
    public static long inviteShownUntil;
    /** Ответ клавишей ушёл, ждём состояние без этого приглашения. Истёкшее само по себе плашку не возвращает. */
    public static boolean inviteAnswered;
    private static final Map<String, ItemStack> ICONS = new HashMap<>();
    private static final Map<String, Component> TEXTS = new HashMap<>();

    private TeamClient() {}

    public static void reset() {
        team = null;
        feedAtJoin = -1;
        teams = invites = allies = allyOffers = lobbyTeams = restores = List.of();
        pending = java.util.Set.of();
        allyMarks = List.of();
        online = List.of();
        merge = null;
        undoUntil = 0;
        restore = "";
        PRESENCE.clear();
        PINGS.clear();
        TeamMap.clearWorldPings();
        waypoint = null;
        toast = null;
        inviteShownUntil = 0;
        inviteAnswered = false;
    }

    public static boolean inviteVisible() {
        return !invites.isEmpty() && System.currentTimeMillis() < inviteShownUntil;
    }

    public static void accept(CompoundTag t) {
        switch (t.getString("type")) {
            case "state" -> state(t);
            case "lobby" -> lobby(t);
            case "lobby_delta" -> lobbyDelta(t);
            case "presence" -> presence(t);
            case "ping" -> {
                Ping p = new Ping(t.getString("by"), t.getInt("color"), t.getString("kind"), t.getString("dim"),
                    t.getInt("x"), t.getInt("y"), t.getInt("z"), System.currentTimeMillis() + ClientEntry.PING_SECONDS.get() * 1000L);
                PINGS.add(p);
                // один пинг и один вид (разбор логики 19.11, пункт 4): в мире его рисует карта из пингов ядра (Labels.ping, 1.15)
                TeamMap.worldPing(p);
            }
            case "toast" -> toast(text(t.getString("text")), t.getBoolean("bad"));
            case "missed_chat" -> TeamNotices.missedChat(t.getInt("n"));
            case "admin" -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.screen instanceof AdminScreen open) open.accept(t);
                else mc.setScreen(new AdminScreen(t));
            }
            default -> { }
        }
    }

    private static Info info(CompoundTag x) {
        long left = x.getLong("left");
        return new Info(x.getUUID("id"), x.getString("name"), x.getInt("color"), x.getString("icon"), x.getInt("count"),
            x.getString("join"), x.getString("by"), left == 0 ? 0 : System.currentTimeMillis() + left,
            false, x.contains("opens") ? x.getInt("opens") : -1);
    }

    private static List<Info> infos(CompoundTag t, String key) {
        List<Info> out = new ArrayList<>();
        for (Tag x : t.getList(key, Tag.TAG_COMPOUND)) out.add(info((CompoundTag) x));
        return out;
    }

    private static void state(CompoundTag t) {
        team = t.contains("team") ? Team.load(t.getCompound("team")) : null;
        if (feedAtJoin < 0) feedAtJoin = team == null || team.feed.isEmpty() ? 0 : team.feed.peekFirst().time();
        java.util.Set<String> mine = new java.util.HashSet<>();
        for (Tag x : t.getList("pending", Tag.TAG_STRING)) mine.add(x.getAsString());
        pending = mine;
        rebuildTeams();
        List<Info> fresh = infos(t, "invites");
        // на приглашение ответили, сервер его убрал: плашка переходит к следующему висящему
        if (inviteAnswered) {
            for (Info old : invites) {
                boolean gone = true;
                for (Info i : fresh) if (i.id().equals(old.id())) gone = false;
                if (gone) {
                    inviteAnswered = false;
                    if (!fresh.isEmpty()) inviteShownUntil = System.currentTimeMillis() + INVITE_SHOW_MS;
                    break;
                }
            }
        }
        for (Info i : fresh) {
            boolean known = false;
            // то же приглашение приходит с каждым состоянием; новое или повторное живёт дольше прежнего
            for (Info old : invites) if (old.id().equals(i.id()) && i.until() < old.until() + 5000) known = true;
            if (!known) inviteShownUntil = System.currentTimeMillis() + INVITE_SHOW_MS;
        }
        invites = fresh;
        allies = infos(t, "allies");
        allyOffers = infos(t, "allyOffers");
        List<AllyMarks> shared = new ArrayList<>();
        for (Tag x : t.getList("allyMarks", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            List<Team.Mark> marks = new ArrayList<>();
            for (Tag m : c.getList("marks", Tag.TAG_COMPOUND)) marks.add(Team.Mark.load((CompoundTag) m));
            shared.add(new AllyMarks(c.getUUID("id"), c.getString("name"), c.getInt("color"), List.copyOf(marks)));
        }
        allyMarks = List.copyOf(shared);
        // присутствие бывших сокомандников больше не нужно
        if (team == null) PRESENCE.clear();
        else PRESENCE.keySet().retainAll(team.members.keySet());
        hideCoords = t.getBoolean("hide");
        deathNotice = t.getBoolean("deathNotice");
        serverMode = t.getBoolean("serverMode");
        restore = t.getString("restore");
        restores = infos(t, "restores");
        undoUntil = t.contains("undoLeft") ? System.currentTimeMillis() + t.getLong("undoLeft") : 0;
        if (t.contains("merge")) {
            CompoundTag m = t.getCompound("merge");
            List<MergeLine> lines = new ArrayList<>();
            for (Tag x : m.getList("lines", Tag.TAG_COMPOUND)) {
                CompoundTag c = (CompoundTag) x;
                lines.add(new MergeLine(c.getString("src"), text(c.getString("text")), c.getBoolean("q")));
            }
            merge = new MergeInfo(info(m.getCompound("from")), info(m.getCompound("into")), m.getBoolean("fromOk"), m.getBoolean("intoOk"), lines);
        } else {
            merge = null;
        }
    }

    /** Лобби целиком: все команды и все в сети (разбор логики 19.11: отдельно от состояния). */
    private static void lobby(CompoundTag t) {
        lobbyTeams = infos(t, "teams");
        UUID self = self();
        List<Online> people = new ArrayList<>();
        for (Tag x : t.getList("online", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            if (c.getUUID("id").equals(self)) continue;
            people.add(new Online(c.getUUID("id"), c.getString("name"), c.getBoolean("free")));
        }
        online = people;
        rebuildTeams();
    }

    /** Кто вошёл и кто вышел с прошлой рассылки. */
    private static void lobbyDelta(CompoundTag t) {
        UUID self = self();
        List<Online> people = new ArrayList<>(online);
        java.util.Set<UUID> gone = new java.util.HashSet<>();
        for (Tag x : t.getList("gone", Tag.TAG_STRING)) gone.add(UUID.fromString(x.getAsString()));
        for (Tag x : t.getList("add", Tag.TAG_COMPOUND)) gone.add(((CompoundTag) x).getUUID("id"));
        people.removeIf(o -> gone.contains(o.id()));
        for (Tag x : t.getList("add", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            if (!c.getUUID("id").equals(self)) people.add(new Online(c.getUUID("id"), c.getString("name"), c.getBoolean("free")));
        }
        online = people;
    }

    /** Список команд для лобби: без своей, с пометкой «заявка отправлена». */
    private static void rebuildTeams() {
        List<Info> all = new ArrayList<>();
        for (Info i : lobbyTeams) {
            if (team != null && i.id().equals(team.id)) continue;
            all.add(pending.contains(i.id().toString()) ? new Info(i.id(), i.name(), i.color(), i.icon(), i.count(), i.join(), i.by(), i.until(), true, i.opens()) : i);
        }
        teams = all;
    }

    /** Что наша земля открывает союзу: своя команда в лобби идёт вместе с остальными. */
    public static int ourOpens() {
        if (team != null) for (Info i : lobbyTeams) if (i.id().equals(team.id)) return i.opens();
        return -1;
    }

    private static @Nullable UUID self() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : mc.player.getUUID();
    }

    private static void presence(CompoundTag t) {
        for (Tag x : t.getList("list", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            if (c.getBoolean("gone")) {
                PRESENCE.remove(c.getUUID("id"));
            } else {
                PRESENCE.put(c.getUUID("id"), new Pres(c.getString("dim"), c.getBoolean("pos"), c.getInt("x"), c.getInt("y"), c.getInt("z"), c.getString("status")));
            }
        }
    }

    /** Строка в общих уведомлениях семьи: справа вверху, в колонке тостов игры; ошибка красная. Новая строка заменяет прежнюю. */
    public static void toast(Component text, boolean bad) {
        toast = new Toast(text, bad, System.currentTimeMillis() + TeamNotices.ROW_MS);
        TeamNotices.row(text, bad);
    }

    public static boolean can(Permission permission) {
        Minecraft mc = Minecraft.getInstance();
        return team != null && mc.player != null && team.can(mc.player.getUUID(), permission);
    }

    public static Component text(String json) {
        Component known = TEXTS.get(json);
        if (known != null) return known;
        if (TEXTS.size() > 1500) TEXTS.clear();
        Minecraft mc = Minecraft.getInstance();
        Component c;
        try {
            c = mc.level == null ? Component.literal(json) : Component.Serializer.fromJson(json, mc.level.registryAccess());
        } catch (RuntimeException e) {
            c = Component.literal(json);
        }
        if (c == null) c = Component.empty();
        if (mc.level != null) TEXTS.put(json, c);
        return c;
    }

    public static ItemStack icon(String id) {
        return ICONS.computeIfAbsent(id, key -> {
            ResourceLocation location = ResourceLocation.tryParse(key);
            return location == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.get(location).getDefaultInstance();
        });
    }

    public static void action(String action) {
        ModNetwork.action(action, new CompoundTag());
    }

    public static void action(String action, CompoundTag args) {
        ModNetwork.action(action, args);
    }

    public static void action(String action, String key, UUID id) {
        CompoundTag t = new CompoundTag();
        t.putUUID(key, id);
        ModNetwork.action(action, t);
    }
}
