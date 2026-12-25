package works.repka.rysteams.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import works.repka.ryscore.team.TeamsApi;
import works.repka.rysteams.api.Role;
import works.repka.rysteams.data.Team;

/** Перенос игрока на новый UUID: место в команде, архив, личное; повтор ничего не меняет, событий ухода нет. */
class TeamMoveTest {
    static final List<String> EVENTS = new ArrayList<>();

    TeamStore store;
    final UUID old = UUID.randomUUID(), fresh = UUID.randomUUID(), mate = UUID.randomUUID(), other = UUID.randomUUID();
    Team a;

    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        TeamsApi.listen(new TeamsApi.Listener() {
            @Override
            public void onJoined(UUID team, UUID player, boolean carry) {
                EVENTS.add("joined");
            }

            @Override
            public void onLeft(UUID team, UUID player, boolean copy) {
                EVENTS.add("left");
            }

            @Override
            public void onDisbanded(UUID team) {
                EVENTS.add("disbanded");
            }
        });
    }

    @AfterAll
    static void stop() {
        TeamService.stop();
    }

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        store = FakeServer.start();
        a = team("Alpha");
        member(a, old, "Old", Role.LEADER, 5);
        member(a, mate, "Mate", Role.MEMBER, 6);
        EVENTS.clear();
    }

    private Team team(String name) {
        Team t = new Team(UUID.randomUUID(), name, 0x59FF80, "minecraft:white_banner", 1);
        store.teams.put(t.id, t);
        return t;
    }

    private void member(Team t, UUID id, String name, Role role, long joined) {
        t.members.put(id, new Team.Member(id, name, role, joined, 100));
        store.byPlayer.put(id, t.id);
    }

    @Test
    void placeRoleAndOrderStay() {
        a.marks.add(new Team.Mark(UUID.randomUUID(), "x", "minecraft:overworld", 1, 2, 3, "skull", "Old", Team.SOURCE_DEATH, 0, old));
        store.hideCoords.add(old);
        assertEquals(2, TeamMove.found(store, old, fresh).size(), "команда и личные настройки");
        assertNull(TeamMove.move(store, old, fresh, "New"));

        assertEquals(List.of(fresh, mate), List.copyOf(a.members.keySet()));
        Team.Member m = a.members.get(fresh);
        assertEquals(Role.LEADER, m.role);
        assertEquals("New", m.name);
        assertEquals(5, m.joined);
        assertEquals(a, store.teamOf(fresh));
        assertNull(store.teamOf(old));
        assertEquals(fresh, a.marks.get(0).owner());
        assertEquals("New", a.marks.get(0).by());
        assertTrue(store.hideCoords.contains(fresh) && !store.hideCoords.contains(old));
        assertEquals(List.of(), EVENTS, "другие моды не должны ничего убирать");

        // повтор: у старого пусто
        CompoundTag before = a.save(false);
        assertTrue(TeamMove.found(store, old, fresh).isEmpty());
        TeamMove.move(store, old, fresh, "New");
        assertEquals(before, a.save(false));
    }

    @Test
    void bothInOneTeamBecomeOne() {
        member(a, fresh, "New", Role.MEMBER, 50);
        TeamMove.move(store, old, fresh, "New");
        assertEquals(List.of(fresh, mate), List.copyOf(a.members.keySet()));
        assertEquals(Role.LEADER, a.members.get(fresh).role);
        assertEquals(5, a.members.get(fresh).joined);
    }

    @Test
    void ownTeamOfOneGoesToArchive() {
        Team b = team("Beta");
        member(b, fresh, "New", Role.LEADER, 7);
        a.allies.add(b.id);
        b.allies.add(a.id);
        for (int i = 0; i < 3; i++) b.marks.add(new Team.Mark(UUID.randomUUID(), "m" + i, "minecraft:overworld", i, 2, 3, "flag", "New", ""));
        b.marks.add(new Team.Mark(UUID.randomUUID(), "x", "minecraft:overworld", 1, 2, 3, "skull", "New", Team.SOURCE_DEATH, 0, fresh));
        b.notes.add(new Team.Note(UUID.randomUUID(), "n", "New", 1));
        for (int i = 0; i < 98; i++) a.marks.add(new Team.Mark(UUID.randomUUID(), "a" + i, "minecraft:overworld", i, 2, 3, "flag", "Mate", ""));
        int[] n = TeamMove.inherit(a, b, false);
        assertEquals(List.of(3, 4), List.of(n[0], n[1]), "меткам есть место на две");
        assertEquals(98, a.marks.size(), "показ ничего не меняет");
        assertEquals(b, TeamMove.move(store, old, fresh, "New"));
        assertFalse(store.teams.containsKey(b.id));
        assertTrue(a.allies.isEmpty());
        assertEquals(100, a.permanentMarks());
        assertEquals(100, a.marks.size(), "метка гибели не общая");
        assertEquals(1, a.notes.size());
        assertEquals(1, store.archive.size());
        assertTrue(store.archive.get(0).byAdmin(), "вернуть может оператор");
        assertEquals(a, store.teamOf(fresh));
        assertEquals(List.of(), EVENTS);
    }

    @Test
    void ownTeamWithOthersKeepsLeader() {
        Team b = team("Beta");
        member(b, fresh, "New", Role.LEADER, 7);
        member(b, other, "Other", Role.MEMBER, 8);
        assertNull(TeamMove.move(store, old, fresh, "New"));
        assertEquals(List.of(other), List.copyOf(b.members.keySet()));
        assertEquals(Role.LEADER, b.members.get(other).role);
        assertEquals(a, store.teamOf(fresh));
    }

    @Test
    void archiveAndRequestsFollow() {
        UUID loner = UUID.randomUUID();
        Team gone = new Team(UUID.randomUUID(), "Gone", 1, "minecraft:white_banner", 1);
        gone.members.put(loner, new Team.Member(loner, "Loner", Role.LEADER, 1, 1));
        store.archive.add(new TeamStore.Archived(gone.save(false), loner, 10, false));
        a.requests.put(loner, "Loner");
        a.requests.put(other, "Other");
        assertEquals(2, TeamMove.found(store, loner, fresh).size());
        // ник нового неизвестен: ядро даёт начало UUID, остаётся прежний
        TeamMove.move(store, loner, fresh, fresh.toString().substring(0, 8));
        assertEquals(List.of(fresh, other), List.copyOf(a.requests.keySet()));
        assertEquals("Loner", a.requests.get(fresh));
        assertEquals(fresh, store.archive.get(0).leader());
        assertNotNull(Team.load(store.archive.get(0).team()).members.get(fresh));
        assertTrue(TeamMove.found(store, loner, fresh).isEmpty());
    }

    @Test
    void ownTeamIsShownAsConflict() throws ReflectiveOperationException {
        Team b = team("Beta");
        member(b, fresh, "New", Role.LEADER, 7);
        var type = works.repka.ryscore.player.PlayerMoves.Context.class.getDeclaredConstructors()[0];
        type.setAccessible(true);
        var c = (works.repka.ryscore.player.PlayerMoves.Context) type.newInstance(null, java.nio.file.Path.of("build"), null, old, "Old", fresh, "New", false);
        var f = new TeamMove().preview(c);
        var conflicts = f.getClass().getDeclaredMethod("conflicts");
        conflicts.setAccessible(true);
        assertEquals(1, ((List<?>) conflicts.invoke(f)).size());
        assertEquals(b, store.teamOf(fresh), "показ ничего не меняет");
        assertEquals(a, store.teamOf(old));
    }
}
