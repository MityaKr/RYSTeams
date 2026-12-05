package works.repka.rysteams.server;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;
import works.repka.ryscore.migrate.Migrations;
import works.repka.ryscore.migrate.Snbt;
import works.repka.rysteams.RYSTeams;
import works.repka.rysteams.api.Role;
import works.repka.rysteams.data.Team;

/**
 * Перенос команд из файлов FTB Teams ({@code world/ftbteams/party/*.snbt}). Читаются только данные мира читателем ядра
 * {@link Snbt}, код FTB не используется. UUID команды сохраняется, поэтому прогресс и земля в других модах остаются
 * привязаны к ней без таблицы соответствия.
 *
 * <p>Своё не затирается: команда с UUID, который уже есть в RYSTeams, не трогается (совпадает она с FTB или нет, видно в
 * отчёте); игрок, который уже состоит в команде RYSTeams, там и остаётся, в переносимую команду он не попадает. Хранилище
 * меняется одним шагом в конце, после того как посчитано всё.
 *
 * <p>Союзники. В FTB ранг {@code ally} это доверие команды одному игроку, в RYSTeams союз взаимный и между командами. Если
 * команды доверяли игрокам друг друга, они становятся союзниками. Если доверяла только одна, вторая получает от неё
 * предложение союза (строка в отчёте): иначе вторая команда дала бы права на свою землю, которых не давала. Союзник без
 * команды остаётся строкой в отчёте. Союзы ставятся только там, где одна из пары перенесена сейчас: свои не трогаются.
 */
public final class FtbImport {
    private FtbImport() {}

    /** Итог переноса; {@code offers} предложения союза, которые надо отдать сервису команд после записи. */
    public record Result(int teams, int players, int skipped, List<Offer> offers) {}

    /** Предложение союза от команды {@code from} команде {@code to}. */
    public record Offer(UUID from, UUID to) {}

    /** Команда FTB, как она лежит в файле: участники с ролями RYSTeams и игроки с рангом {@code ally}; приглашённые отброшены. */
    record FtbTeam(UUID id, String name, int color, boolean open, Map<UUID, Role> members, Set<UUID> allies, String file) {
        FtbTeam(UUID id, String name, int color, boolean open, Map<UUID, Role> members, String file) {
            this(id, name, color, open, members, Set.of(), file);
        }
    }

    static Path partyDir(Path world) {
        return world.resolve("ftbteams").resolve("party");
    }

    /** Есть ли в мире команды FTB, которые можно перенести. */
    public static boolean hasData(@Nullable Path world) {
        if (world == null) return false;
        Path dir = partyDir(world);
        if (!Files.isDirectory(dir)) return false;
        try (Stream<Path> list = Files.list(dir)) {
            return list.anyMatch(p -> p.getFileName().toString().endsWith(".snbt"));
        } catch (IOException e) {
            return false;
        }
    }

    public static boolean available(MinecraftServer server) {
        return hasData(world(server));
    }

    private static Path world(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).normalize();
    }

    /** Перенос без ядра (автотест, старые вызовы). Шаг переезда зовёт {@link #merge} сам. */
    public static Result run(MinecraftServer server) throws IOException {
        TeamStore store = TeamStore.get(server);
        Result r = merge(world(server), store, server, Migrations.Report.create());
        TeamService.imported();
        TeamService.allyOffers(r.offers());
        return r;
    }

    /**
     * Читает команды FTB и добавляет в хранилище те, которых в нём нет. Строки отчёта: перенесено, уже есть, конфликты.
     *
     * @param server для ников из кэша профилей; без сервера ник берётся из файла игрока FTB или начала UUID
     */
    static Result merge(Path world, TeamStore store, @Nullable MinecraftServer server, Migrations.Report report) throws IOException {
        List<FtbTeam> ftb = read(world, report);
        Map<UUID, UUID> taken = new HashMap<>(store.byPlayer);
        Map<UUID, String> newNames = new HashMap<>();
        List<Team> created = new ArrayList<>();
        int players = 0, skipped = 0, existing = 0, conflicts = 0;
        long now = TeamService.now();
        for (FtbTeam f : ftb) {
            Team own = store.teams.get(f.id());
            if (own != null) {
                existing++;
                String diff = diff(f, own, world, server);
                if (diff.isEmpty()) {
                    report.skipped(own.name, Say.t("exists", "already exists"));
                } else {
                    conflicts++;
                    report.skipped(own.name, Say.t("exists_differs", "already exists, the RYSTeams roster differs (%s), left as is", diff));
                }
                continue;
            }
            Team team = new Team(f.id(), f.name(), f.color(), "minecraft:white_banner", now);
            if (f.open()) team.join = Team.JoinMode.OPEN;
            for (Map.Entry<UUID, Role> e : f.members().entrySet()) {
                UUID player = e.getKey();
                UUID other = taken.get(player);
                if (other != null) {
                    conflicts++;
                    String where = store.teams.containsKey(other) ? store.teams.get(other).name : newNames.getOrDefault(other, other.toString());
                    report.line(Say.t("in_other_team", "%s: %s is already in team %s and stayed there", f.name(), nameOf(world, server, player), where));
                    continue;
                }
                // когда игрок заходил, FTB не хранит: считаем, что сейчас, иначе автопередача сразу сместит лидера
                team.members.put(player, new Team.Member(player, nameOf(world, server, player), e.getValue(), now, now));
            }
            if (team.members.isEmpty()) {
                skipped++;
                report.skipped(f.name(), Say.t("all_placed", "all players are already in RYSTeams teams"));
                continue;
            }
            // владелец мог уже состоять в другой команде: лидером становится старший из оставшихся
            TeamService.ensureLeader(team);
            String name = TeamService.freeNameBy(f.name(), n -> nameTaken(store, newNames, n));
            if (!name.equals(f.name())) report.line(Say.t("renamed", "%s: the name was taken, now %s", f.name(), name));
            team.name = name;
            int max = works.repka.rysteams.TeamsConfig.maxMembers();
            if (max > 0 && team.members.size() > max) report.line(Say.t("over_limit", "%s: migrated over the member limit, %s of %s", name, team.members.size(), max));
            created.add(team);
            newNames.put(team.id, name);
            for (UUID id : team.members.keySet()) taken.put(id, team.id);
            players += team.members.size();
        }
        Map<UUID, Team> live = new HashMap<>(store.teams);
        Set<UUID> fresh = new HashSet<>();
        for (Team team : created) {
            live.put(team.id, team);
            fresh.add(team.id);
        }
        List<UUID[]> alliances = new ArrayList<>();
        List<Offer> offers = new ArrayList<>();
        allies(ftb, live, fresh, taken, world, server, report, alliances, offers);
        // всё посчитано: хранилище меняется одним шагом
        for (Team team : created) {
            store.teams.put(team.id, team);
            for (UUID id : team.members.keySet()) store.byPlayer.put(id, team.id);
        }
        for (UUID[] pair : alliances) {
            store.teams.get(pair[0]).allies.add(pair[1]);
            store.teams.get(pair[1]).allies.add(pair[0]);
        }
        store.ftbImported = true;
        store.setDirty();
        // команды появились для модов (ядро 1.23): уже со всем составом и союзами
        for (Team team : created) ApiEvents.created(team.id, null);
        report.count("teams", created.size()).count("players", players).count("existing", existing).count("conflicts", conflicts)
            .count("allies", alliances.size());
        return new Result(created.size(), players, skipped + existing, List.copyOf(offers));
    }

    /**
     * Союзы из рангов {@code ally}: взаимное доверие команд даёт союз, одностороннее предложение союза. Считает только пары,
     * где хотя бы одна команда перенесена сейчас ({@code fresh}), поэтому повтор ничего не добавляет.
     */
    private static void allies(List<FtbTeam> ftb, Map<UUID, Team> live, Set<UUID> fresh, Map<UUID, UUID> taken, Path world,
                               @Nullable MinecraftServer server, Migrations.Report report, List<UUID[]> alliances, List<Offer> offers) {
        // кто кому доверял: команда, команды её союзников и первый такой игрок для отчёта
        Map<UUID, Map<UUID, UUID>> trust = new LinkedHashMap<>();
        for (FtbTeam f : ftb) {
            if (!live.containsKey(f.id())) continue;
            for (UUID player : f.allies()) {
                UUID other = taken.get(player);
                if (other == null) {
                    if (fresh.contains(f.id())) {
                        report.line(Say.t("ally_no_team", "%s: ally %s has no team, an RYSTeams alliance exists only between teams", live.get(f.id()).name, nameOf(world, server, player)));
                    }
                    continue;
                }
                if (other.equals(f.id()) || !live.containsKey(other)) continue;
                trust.computeIfAbsent(f.id(), k -> new LinkedHashMap<>()).putIfAbsent(other, player);
            }
        }
        Set<String> seen = new HashSet<>();
        for (Map.Entry<UUID, Map<UUID, UUID>> e : trust.entrySet()) {
            UUID a = e.getKey();
            for (Map.Entry<UUID, UUID> t : e.getValue().entrySet()) {
                UUID b = t.getKey();
                if (!fresh.contains(a) && !fresh.contains(b)) continue;
                String key = a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
                if (!seen.add(key)) continue;
                Team ta = live.get(a), tb = live.get(b);
                if (ta.allies.contains(b)) continue;
                if (trust.getOrDefault(b, Map.of()).containsKey(a)) {
                    alliances.add(new UUID[] {a, b});
                    report.line(Say.t("allies_both", "%s and %s: allies in FTB, became allies", ta.name, tb.name));
                } else {
                    offers.add(new Offer(a, b));
                    report.line(Say.t("ally_offer", "%s trusted %s of %s, but %s did not trust it back: an RYSTeams alliance is mutual, %s got an alliance offer",
                        ta.name, nameOf(world, server, t.getValue()), tb.name, tb.name, tb.name));
                }
            }
        }
    }

    private static boolean nameTaken(TeamStore store, Map<UUID, String> newNames, String name) {
        String n = TeamService.normName(name);
        for (Team t : store.teams.values()) if (t.name.equalsIgnoreCase(n)) return true;
        for (String s : newNames.values()) if (s.equalsIgnoreCase(n)) return true;
        return false;
    }

    /** Чем команда RYSTeams отличается от той же команды FTB: пустая строка, если состав и роли совпадают. */
    private static String diff(FtbTeam f, Team own, Path world, @Nullable MinecraftServer server) {
        List<String> out = new ArrayList<>();
        Set<UUID> all = new HashSet<>(f.members().keySet());
        all.addAll(own.members.keySet());
        for (UUID p : all) {
            Role was = f.members().get(p);
            Team.Member now = own.members.get(p);
            if (was != null && now == null) out.add("missing " + nameOf(world, server, p));
            else if (was == null) out.add("new " + now.name);
            else if (was != now.role) out.add(now.name + " " + was.key() + " → " + now.role.key());
        }
        out.sort(null);
        return String.join(", ", out);
    }

    /** Команды из папки {@code party}, по имени файла. Файл, который не прочитался, отмечает перенос частичным. */
    static List<FtbTeam> read(Path world, Migrations.Report report) throws IOException {
        Path dir = partyDir(world);
        List<FtbTeam> out = new ArrayList<>();
        if (!Files.isDirectory(dir)) return out;
        List<Path> files;
        try (Stream<Path> list = Files.list(dir)) {
            files = list.filter(p -> p.getFileName().toString().endsWith(".snbt")).sorted().toList();
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            try {
                FtbTeam team = convert(Snbt.readObject(file), name);
                if (team == null) {
                    report.skipped(name, Say.t("no_id", "no id or roles"));
                    continue;
                }
                out.add(team);
            } catch (IOException | RuntimeException e) {
                RYSTeams.LOG.warn("{} FTB team {} could not be read: {}", Migrations.TAG, name, e.toString());
                report.partial(Say.t("file_unread", "file %s could not be read: %s", name, e.getMessage()));
            }
        }
        return out;
    }

    static @Nullable FtbTeam convert(JsonObject root, String file) {
        UUID id = Snbt.uuid(root.get("id"));
        if (id == null) return null;
        JsonObject props = Snbt.object(root, "properties");
        String name = TeamService.normName(Snbt.string(props, "ftbteams:display_name", ""));
        if (name.length() < 3) name = "Team";
        if (name.length() > 24) name = name.substring(0, 24).strip();
        int color = Team.COLORS[Math.floorMod(id.hashCode(), Team.COLORS.length)];
        String c = Snbt.string(props, "ftbteams:color", "");
        if (c.startsWith("#")) {
            try {
                color = Integer.parseUnsignedInt(c.substring(1), 16) & 0xFFFFFF;
            } catch (NumberFormatException ignored) {
                // цвет по UUID
            }
        }
        boolean open = Snbt.bool(props, "ftbteams:free_to_join", false);
        if (!(root.get("ranks") instanceof JsonObject ranks)) return null;
        Map<UUID, Role> members = new LinkedHashMap<>();
        Set<UUID> allies = new java.util.LinkedHashSet<>();
        for (Map.Entry<String, JsonElement> e : ranks.entrySet()) {
            String rank = e.getValue().isJsonPrimitive() ? e.getValue().getAsString() : "";
            UUID player = Snbt.uuid(new com.google.gson.JsonPrimitive(e.getKey()));
            if (player == null) continue;
            Role role = switch (rank) {
                case "owner" -> Role.LEADER;
                case "officer" -> Role.OFFICER;
                case "member" -> Role.MEMBER;
                // союзник в FTB не участник, а доверие команды игроку; приглашённые и враги не переносятся
                default -> null;
            };
            if (role != null) members.put(player, role);
            else if (rank.equals("ally")) allies.add(player);
        }
        return new FtbTeam(id, name, color, open, members, Set.copyOf(allies), file);
    }

    /** Ник из файла игрока FTB Teams, затем из кэша профилей сервера. Если нигде нет, начало UUID. */
    static String nameOf(Path world, @Nullable MinecraftServer server, UUID player) {
        Path file = world.resolve("ftbteams").resolve("player").resolve(player + ".snbt");
        if (Files.isRegularFile(file)) {
            try {
                String name = Snbt.string(Snbt.readObject(file), "player_name", "");
                if (!name.isBlank()) return name;
            } catch (IOException | RuntimeException e) {
                RYSTeams.LOG.warn("FTB player file {} could not be read: {}", file.getFileName(), e.toString());
            }
        }
        var cache = server == null ? null : server.getProfileCache();
        if (cache != null) {
            var profile = cache.get(player);
            if (profile.isPresent() && profile.get().getName() != null) return profile.get().getName();
        }
        return placeholder(player);
    }

    private static String placeholder(UUID player) {
        return player.toString().substring(0, 8);
    }

    /** Прежний импорт записывал вместо ника начало UUID: исправляем уже перенесённые команды. */
    public static void repairNames(MinecraftServer server) {
        TeamStore store = TeamStore.get(server);
        Path world = world(server);
        boolean changed = false;
        for (Team team : store.teams.values()) {
            for (Team.Member member : team.members.values()) {
                if (!member.name.equals(placeholder(member.id))) continue;
                String real = nameOf(world, server, member.id);
                if (real.equals(member.name)) continue;
                member.name = real;
                changed = true;
            }
        }
        if (changed) store.setDirty();
    }
}
