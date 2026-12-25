package works.repka.rysteams.server;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import works.repka.ryscore.player.PlayerMoves;
import works.repka.rysteams.RYSTeams;
import works.repka.rysteams.TeamsConfig;
import works.repka.rysteams.api.Role;
import works.repka.rysteams.data.Team;

/**
 * Перенос игрока на новый UUID (ядро 1.34, {@code /rys player move}): место и роль в команде, метки гибели, заявки,
 * приглашения, личные настройки и записи архива. Id команды не меняется, поэтому союзы, права, дом и земля команды остаются
 * на месте, а {@code onLeft} и {@code onDisbanded} не уходят: по ним другие моды убрали бы то, что как раз переезжает.
 */
public final class TeamMove implements PlayerMoves.Provider {
    @Override
    public String modId() {
        return RYSTeams.MODID;
    }

    @Override
    public Component name() {
        return Component.translatableWithFallback("rysteams.move.name", "Teams");
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public PlayerMoves.Findings preview(PlayerMoves.Context c) {
        TeamStore s = TeamService.store();
        Team team = s.teamOf(c.from()), own = s.teamOf(c.to());
        PlayerMoves.Findings out = PlayerMoves.Findings.nothing();
        found(s, c.from(), c.to()).forEach(out::andFound);
        if (team != null && own != null && own != team) {
            out.conflict(membership(own, c.to()));
            int[] n = c.replace() && own.members.size() == 1 ? inherit(team, own, false) : new int[2];
            if (n[1] > 0) out.andFound(inherited(own.name, n));
        }
        return out;
    }

    /** Что есть у старого. */
    static List<Component> found(TeamStore s, UUID from, UUID to) {
        Team team = s.teamOf(from), own = s.teamOf(to);
        List<Component> found = new ArrayList<>();
        if (team != null) found.add(membership(team, from));
        // кто уже в команде, того не зовут и не ждут: заявки и приглашения старого ему не нужны
        else if (own == null) {
            int asks = 0;
            for (Team t : s.teams.values()) if (t.requests.containsKey(from)) asks++;
            if (asks > 0) found.add(Component.translatableWithFallback("rysteams.move.requests", "join requests: %s", asks));
            int invites = TeamService.invites(from);
            if (invites > 0) found.add(Component.translatableWithFallback("rysteams.move.invites", "invites: %s", invites));
        }
        int old = 0;
        for (TeamStore.Archived a : s.archive) if (mentions(a, from)) old++;
        if (old > 0) found.add(Component.translatableWithFallback("rysteams.move.archive", "disbanded teams: %s", old));
        if (s.hideCoords.contains(from) || s.quietDeath.contains(from)) {
            found.add(Component.translatableWithFallback("rysteams.move.settings", "personal settings"));
        }
        return found;
    }

    @Override
    public PlayerMoves.Report move(PlayerMoves.Context c) {
        PlayerMoves.Report out = PlayerMoves.Report.create();
        TeamStore s = TeamService.store();
        found(s, c.from(), c.to()).forEach(out::line);
        Team team = s.teamOf(c.from()), own = s.teamOf(c.to());
        int[] n = team != null && own != null && own != team && own.members.size() == 1 ? inherit(team, own, false) : new int[2];
        Team gone = move(s, c.from(), c.to(), c.toName());
        if (n[1] > 0) out.line(inherited(own.name, n));
        if (gone != null) out.line(Component.translatableWithFallback("rysteams.move.archived", "team %s is in the archive", gone.name));
        return out;
    }

    @Override
    public Map<UUID, String> names(MinecraftServer server) {
        Map<UUID, String> out = new LinkedHashMap<>();
        for (Team t : TeamService.store().teams.values()) for (Team.Member m : t.members.values()) out.put(m.id, m.name);
        return out;
    }

    /** «команда VENIK, лидер». */
    private static Component membership(Team team, UUID player) {
        return Component.translatableWithFallback("rysteams.move.team", "team %s, %s", team.name,
            Component.translatable("rysteams.role." + team.members.get(player).role.key()));
    }

    private static Component inherited(String name, int[] n) {
        return Component.translatableWithFallback("rysteams.move.inherited", "marks, notes and tasks of team %s: %s of %s", name, n[0], n[1]);
    }

    /**
     * Общие метки, записи и дела команды {@code gone} из одного переходят команде {@code into}, пока есть место по лимитам.
     * Метка гибели не общая и остаётся в архиве.
     *
     * @param apply false: только посчитать
     * @return сколько перейдёт и сколько было
     */
    static int[] inherit(Team into, Team gone, boolean apply) {
        List<Team.Mark> marks = gone.marks.stream().filter(m -> !m.death()).toList();
        marks = marks.subList(0, room(TeamsConfig.maxMarks() - into.permanentMarks(), marks.size()));
        List<Team.Note> notes = gone.notes.subList(0, room(TeamsConfig.maxNotes() - into.notes.size(), gone.notes.size()));
        List<Team.Todo> todos = gone.todos.subList(0, room(TeamsConfig.maxTodos() - into.todos.size(), gone.todos.size()));
        if (apply) {
            into.marks.addAll(marks);
            into.notes.addAll(notes);
            into.todos.addAll(todos);
        }
        return new int[] {marks.size() + notes.size() + todos.size(), gone.permanentMarks() + gone.notes.size() + gone.todos.size()};
    }

    private static int room(int free, int want) {
        return Math.max(0, Math.min(free, want));
    }

    private static boolean mentions(TeamStore.Archived a, UUID player) {
        return player.equals(a.leader()) || Team.load(a.team()).members.containsKey(player);
    }

    /**
     * Весь перенос в хранилище. Своя команда нового уже показана оператору, и он выбрал замену: новый уходит из неё, а
     * опустевшая ложится в архив, откуда её вернёт оператор. Метки, записи и дела опустевшей достаются команде переезжающего
     * ({@link #inherit}), её землю и дом разбирают мод земли и карта.
     *
     * @return команда нового, ушедшая в архив, или null
     */
    static Team move(TeamStore s, UUID from, UUID to, String toName) {
        Team team = s.teamOf(from), own = s.teamOf(to), gone = null;
        Set<Team> touched = new LinkedHashSet<>();
        // ник неизвестен: ядро подставило начало UUID, прежний понятнее
        String name = to.toString().startsWith(toName) ? team == null ? "" : team.members.get(from).name : toName;
        if (team != null && own != null && own != team) {
            if (own.members.size() == 1) {
                gone = own;
                TeamService.archiveQuietly(own, to);
                inherit(team, own, true);
                touched.add(team);
            } else {
                Team.Member left = own.members.remove(to);
                own.marks.removeIf(m -> m.death() && to.equals(m.owner()));
                TeamService.ensureLeader(own);
                TeamService.feed(own, Component.translatable("rysteams.feed.left", left.name));
                touched.add(own);
            }
            s.byPlayer.remove(to);
        }
        for (Team t : s.teams.values()) if (swap(t, from, to, name)) touched.add(t);
        if (team != null) {
            s.byPlayer.remove(from);
            s.byPlayer.put(to, team.id);
        }
        for (int i = 0; i < s.archive.size(); i++) {
            TeamStore.Archived a = s.archive.get(i);
            CompoundTag tag = swapped(a.team(), from, to, name);
            UUID leader = from.equals(a.leader()) ? to : a.leader();
            if (tag != a.team() || !leader.equals(a.leader())) s.archive.set(i, new TeamStore.Archived(tag, leader, a.time(), a.byAdmin()));
        }
        if (s.hideCoords.remove(from)) s.hideCoords.add(to);
        if (s.quietDeath.remove(from)) s.quietDeath.add(to);
        TeamService.moved(from, to, name, s.teamOf(to) == null, touched);
        return gone;
    }

    /** Та же запись команды или новая, если старый в ней был. */
    static CompoundTag swapped(CompoundTag team, UUID from, UUID to, String name) {
        Team t = Team.load(team);
        return swap(t, from, to, name) ? t.save(false) : team;
    }

    /** Ставит нового на место старого: роль, порядок и дата вступления те же. Оба в одной команде: остаётся старшая роль. */
    static boolean swap(Team t, UUID from, UUID to, String name) {
        boolean changed = false;
        Team.Member old = t.members.get(from);
        if (old != null) {
            Team.Member own = t.members.get(to);
            String now = name.isEmpty() ? old.name : name;
            Role role = own != null && own.role.ordinal() < old.role.ordinal() ? own.role : old.role;
            long joined = own == null ? old.joined : Math.min(own.joined, old.joined), seen = own == null ? old.lastSeen : Math.max(own.lastSeen, old.lastSeen);
            List<Team.Member> all = new ArrayList<>(t.members.values());
            t.members.clear();
            for (Team.Member m : all) {
                if (m == old) t.members.put(to, new Team.Member(to, now, role, joined, seen));
                else if (m != own) t.members.put(m.id, m);
            }
            // своё в команде узнаётся по нику: право править метку, «кто делает»
            if (!now.equals(old.name)) {
                t.marks.replaceAll(m -> m.by().equals(old.name) ? new Team.Mark(m.id(), m.name(), m.dimension(), m.x(), m.y(), m.z(), m.icon(), now,
                    m.source(), m.expires(), m.owner(), m.allies()) : m);
                for (Team.Note n : t.notes) if (n.by.equals(old.name)) n.by = now;
                for (Team.Todo x : t.todos) if (x.assignee.equals(old.name)) x.assignee = now;
            }
            changed = true;
        }
        if (t.requests.containsKey(from)) {
            Map<UUID, String> all = new LinkedHashMap<>(t.requests);
            t.requests.clear();
            all.forEach((id, nick) -> {
                if (!id.equals(from)) t.requests.putIfAbsent(id, nick);
                else if (!t.members.containsKey(to)) t.requests.put(to, name.isEmpty() ? nick : name);
            });
            changed = true;
        }
        for (int i = 0; i < t.marks.size(); i++) {
            Team.Mark m = t.marks.get(i);
            if (!from.equals(m.owner())) continue;
            t.marks.set(i, new Team.Mark(m.id(), m.name(), m.dimension(), m.x(), m.y(), m.z(), m.icon(), m.by(), m.source(), m.expires(), to, m.allies()));
            changed = true;
        }
        return changed;
    }
}
