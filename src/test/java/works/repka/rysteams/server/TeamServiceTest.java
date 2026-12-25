package works.repka.rysteams.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerPlayer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import works.repka.ryscore.team.TeamsApi;
import works.repka.rysteams.api.Role;
import works.repka.rysteams.data.Team;

/** Действия с командами и порядок событий для других модов (24.12): заявка, пропавший лидер, архив, откат слияния. */
class TeamServiceTest {
    static final long DAY = 24 * 3_600_000L;
    static final List<String> EVENTS = new ArrayList<>();
    static final TeamsApi.Listener LISTENER = new TeamsApi.Listener() {
        @Override
        public void onJoined(UUID team, UUID player, boolean carry) {
            EVENTS.add("joined " + player + " " + carry);
        }

        @Override
        public void onLeft(UUID team, UUID player, boolean copy) {
            EVENTS.add("left " + player + " " + copy);
        }

        @Override
        public void onDisbanded(UUID team) {
            EVENTS.add("disbanded " + team);
        }

        @Override
        public void onMerged(UUID from, UUID into) {
            EVENTS.add("merged " + from + " " + into);
        }

        @Override
        public void onMergeUndone(UUID from, UUID into) {
            // к этому времени обе команды снова есть: моды возвращают им землю, монеты и прогресс
            TeamStore s = TeamService.store();
            EVENTS.add("undone " + from + " " + into + " " + (s.teams.containsKey(from) && s.teams.containsKey(into)));
        }
    };

    TeamStore store;
    final UUID lena = UUID.randomUUID(), oleg = UUID.randomUUID(), ivan = UUID.randomUUID(), newbie = UUID.randomUUID();
    Team a, b;

    @BeforeAll
    static void boot() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        TeamsApi.listen(LISTENER);
    }

    @AfterAll
    static void stop() {
        TeamService.stop();
    }

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        store = FakeServer.start();
        a = team("Alpha", lena);
        b = team("Beta", oleg);
        EVENTS.clear();
    }

    private Team team(String name, UUID leader) {
        Team t = new Team(UUID.randomUUID(), name, 0x59FF80, "minecraft:white_banner", 1);
        store.teams.put(t.id, t);
        member(t, leader, Role.LEADER, System.currentTimeMillis());
        return t;
    }

    private Team.Member member(Team t, UUID id, Role role, long seen) {
        Team.Member m = new Team.Member(id, "P" + id.toString().substring(0, 4), role, 1, seen);
        t.members.put(id, m);
        store.byPlayer.put(id, t.id);
        return m;
    }

    private static void act(UUID who, String action, Object... args) throws ReflectiveOperationException {
        ServerPlayer p = FakeServer.player(who, "P" + who.toString().substring(0, 4));
        CompoundTag tag = new CompoundTag();
        for (int i = 0; i < args.length; i += 2) tag.putUUID((String) args[i], (UUID) args[i + 1]);
        TeamService.handle(p, action, tag);
    }

    private void merge() throws ReflectiveOperationException {
        // Alpha предлагает, Beta вливается в неё
        act(lena, "merge_propose", "team", b.id);
        act(oleg, "merge_confirm");
        assertEquals(List.of("merged " + b.id + " " + a.id), EVENTS);
        EVENTS.clear();
    }

    @Test
    void requestBringsProgress() throws ReflectiveOperationException {
        a.requests.put(newbie, "Newbie");
        act(lena, "accept_request", "player", newbie);
        assertEquals(a.id, store.byPlayer.get(newbie));
        assertEquals(List.of("joined " + newbie + " true"), EVENTS);
    }

    @Test
    void absentLeaderIsReplacedByWhoPlays() {
        long now = 100 * DAY;
        a.autoTransferDays = 14;
        a.members.get(lena).lastSeen = now - 30 * DAY;
        member(a, ivan, Role.OFFICER, now - 20 * DAY);
        member(a, oleg, Role.GUEST, now - DAY);
        assertNull(TeamService.activeSuccessor(a, lena, now, id -> false), "офицер тоже пропал, гостю роль не достаётся");
        member(a, newbie, Role.MEMBER, now - 20 * DAY);
        assertEquals(newbie, TeamService.activeSuccessor(a, lena, now, newbie::equals).id, "вошёл сейчас");
        a.members.get(ivan).lastSeen = now - 13 * DAY;
        assertEquals(ivan, TeamService.activeSuccessor(a, lena, now, newbie::equals).id, "офицер заходил в срок и старше");
        a.members.get(ivan).lastSeen = 0;
        assertEquals(newbie, TeamService.activeSuccessor(a, lena, now, newbie::equals).id, "когда заходил, неизвестно");
    }

    @Test
    void theLastDisbandedTeamComesBack() throws ReflectiveOperationException {
        a.allies.add(b.id);
        b.allies.add(a.id);
        act(lena, "disband");
        Team real = team("Real", lena);
        real.allies.add(b.id);
        b.allies.add(real.id);
        act(lena, "disband");
        assertEquals(2, store.archive.size());
        assertEquals(List.of("Real", "Alpha"), restorable(lena));
        act(lena, "restore");
        assertEquals(real.id, store.byPlayer.get(lena));
        assertTrue(store.teams.get(real.id).allies.isEmpty(), "союз заключают заново: Beta нас союзником уже не считает");
        assertTrue(b.allies.isEmpty());
        assertEquals(1, store.archive.size());
        assertEquals(List.of(), restorable(oleg));
    }

    /** Новая команда на одного после выхода из неё не заслоняет прежнюю: её возвращают по id. */
    @Test
    void anyDisbandedTeamComesBackById() throws ReflectiveOperationException {
        member(a, ivan, Role.MEMBER, 1);
        a.modData.putInt("bank", 7);
        act(lena, "disband");
        Team solo = team("Solo", lena);
        act(lena, "leave");
        assertEquals(List.of("Solo", "Alpha"), restorable(lena));
        act(oleg, "leave");
        act(oleg, "restore", "team", a.id);
        assertNull(store.byPlayer.get(oleg), "чужую команду не вернуть");
        assertFalse(store.teams.containsKey(a.id));
        EVENTS.clear();
        act(lena, "restore", "team", a.id);
        assertEquals(a.id, store.byPlayer.get(lena));
        assertEquals(a.id, store.byPlayer.get(ivan));
        assertEquals(Role.LEADER, store.teams.get(a.id).members.get(lena).role);
        assertEquals(7, store.teams.get(a.id).modData.getInt("bank"));
        // по этим событиям RYSClaims снимает отсчёт с земли, а RYSQuests сливает прогресс
        assertEquals(List.of("joined " + lena + " true", "joined " + ivan + " true"), EVENTS);
        assertEquals(List.of("Solo"), restorable(lena));
        assertFalse(store.teams.containsKey(solo.id));
    }

    @Test
    void adminDisbandedAndLivingTeamsAreNotOffered() {
        long now = System.currentTimeMillis();
        store.archive.add(new TeamStore.Archived(a.save(false), lena, now, false));
        assertEquals(List.of(), restorable(lena), "команда с этим id жива");
        store.teams.remove(a.id);
        assertEquals(List.of("Alpha"), restorable(lena));
        store.archive.set(0, new TeamStore.Archived(a.save(false), lena, now, true));
        assertEquals(List.of(), restorable(lena), "распустил администратор");
    }

    private List<String> restorable(UUID leader) {
        return TeamService.restorable(store, leader).stream().map(e -> e.team().getString("name")).toList();
    }

    @Test
    void oneSidedAlliancesAreRepaired() {
        Team c = team("Gamma", ivan);
        a.allies.add(b.id);
        b.allies.add(a.id);
        c.allies.add(a.id);
        a.allies.add(UUID.randomUUID());
        assertTrue(TeamService.repairAllies(store));
        assertEquals(Set.of(b.id), a.allies);
        assertEquals(Set.of(a.id), b.allies);
        assertTrue(c.allies.isEmpty(), "Alpha союзником Gamma не считает");
        assertFalse(TeamService.repairAllies(store));
    }

    /** Дом влитой команды (данные RYSMap) после отмены не остаётся у принявшей. */
    @Test
    void mergeUndoGivesModDataBack() throws ReflectiveOperationException {
        b.modData.putString("home", "beta");
        merge();
        assertEquals("beta", store.teams.get(a.id).modData.getString("home"));
        act(lena, "merge_undo");
        assertFalse(store.teams.get(a.id).modData.contains("home"));
        assertEquals("beta", store.teams.get(b.id).modData.getString("home"));
    }

    /** RYSClaims узнаёт роспуск по команде без лидера: он уходит первым, даже если вступил последним. */
    @Test
    void leaderLeavesFirstOnDisband() throws ReflectiveOperationException {
        a.members.get(lena).role = Role.GUEST;
        member(a, newbie, Role.MEMBER, 1);
        member(a, ivan, Role.LEADER, 1);
        act(ivan, "disband");
        assertEquals(List.of("left " + ivan + " true", "left " + newbie + " true", "left " + lena + " true", "disbanded " + a.id), EVENTS);
    }

    @Test
    void archivedTeamWaitsWhileEveryoneIsElsewhere() throws ReflectiveOperationException {
        a.allies.add(b.id);
        act(lena, "disband");
        TeamStore.Archived entry = store.archive.get(0);
        member(b, lena, Role.MEMBER, 1);
        assertNull(TeamService.unarchive(entry));
        assertEquals(1, store.archive.size(), "запись на месте: люди выйдут, и команду можно вернуть");
        b.members.remove(lena);
        store.byPlayer.remove(lena);
        Team back = TeamService.unarchive(entry);
        assertNotNull(back);
        assertEquals(a.id, store.byPlayer.get(lena));
        assertTrue(back.allies.isEmpty());
        assertTrue(store.archive.isEmpty());
    }

    /** Порядок для модов: сначала onLeft вступивших после слияния, потом onMergeUndone, и обе команды уже на месте. */
    @Test
    void mergeUndoOrder() throws ReflectiveOperationException {
        merge();
        a = store.teams.get(a.id);
        a.requests.put(newbie, "Newbie");
        act(lena, "accept_request", "player", newbie);
        EVENTS.clear();
        act(lena, "merge_undo");
        assertEquals(List.of("left " + newbie + " true", "undone " + b.id + " " + a.id + " true"), EVENTS);
        assertEquals(a.id, store.byPlayer.get(lena));
        assertEquals(b.id, store.byPlayer.get(oleg));
        assertNull(store.byPlayer.get(newbie));
    }

    /** Из влитой команды вышли все: вернуть землю и казну некому, слияние остаётся. */
    @Test
    void mergeStaysWhenOneSideIsGone() throws ReflectiveOperationException {
        merge();
        act(oleg, "leave");
        EVENTS.clear();
        act(lena, "merge_undo");
        assertTrue(EVENTS.isEmpty(), EVENTS.toString());
        assertFalse(store.teams.containsKey(b.id));
        assertEquals(a.id, store.byPlayer.get(lena));
        assertTrue(store.teams.get(a.id).members.containsKey(lena));
    }

    /** Своих в сети никого: сообщение канала ложится в ленту, вошедший видит, сколько он пропустил. */
    @Test
    void lonelyTeamMessageWaitsInFeed() {
        assertFalse(TeamService.keepChat(a, lena, "Lena", "one"), "в команде на одного читать некому");
        Team.Member friend = member(a, ivan, Role.MEMBER, System.currentTimeMillis() - 1000);
        assertTrue(TeamService.keepChat(a, lena, "Lena", "one"));
        assertTrue(TeamService.keepChat(a, lena, "Lena", "two"));
        assertEquals(TeamService.SOURCE_CHAT, a.feed.peekFirst().source());
        assertEquals(2, TeamService.missedChat(a, friend.lastSeen));
        assertEquals(0, TeamService.missedChat(a, System.currentTimeMillis() + 1), "прочитанное не считается");
        assertEquals(2, TeamService.missedChat(Team.load(a.save(false)), friend.lastSeen), "лента переживает перезапуск");
    }

    /** Предел и срок: хранятся последние двадцать за неделю, остальная лента не трогается. */
    @Test
    void keptMessagesHaveLimitAndTerm() {
        member(a, ivan, Role.MEMBER, 1);
        long now = System.currentTimeMillis();
        a.addFeed(new Team.Feed(now - 30 * DAY, "teams", "{}", "", false, ""));
        a.addFeed(new Team.Feed(now - 8 * DAY, TeamService.SOURCE_CHAT, "{}", "", false, ""));
        for (int i = 0; i < 25; i++) TeamService.keepChat(a, lena, "Lena", "m" + i);
        assertEquals(TeamService.CHAT_LIMIT, a.feed.stream().filter(f -> f.source().equals(TeamService.SOURCE_CHAT)).count());
        assertTrue(a.feed.peekFirst().text().contains("m24"), "остаются последние");
        assertEquals(1, a.feed.stream().filter(f -> f.source().equals("teams")).count());
        assertTrue(a.trimFeed(TeamService.SOURCE_CHAT, TeamService.CHAT_LIMIT, now + DAY), "срок вышел");
        assertEquals(0, TeamService.missedChat(a, 0));
    }

    /** Администратор меняет лидера: прежний остаётся офицером, лидер в команде один. */
    @Test
    void adminMakesLeader() {
        Team.Member next = member(a, ivan, Role.MEMBER, 1);
        assertTrue(TeamService.adminLeader(a, next));
        assertEquals(Role.LEADER, next.role);
        assertEquals(Role.OFFICER, a.members.get(lena).role);
        assertEquals(1, a.members.values().stream().filter(m -> m.role == Role.LEADER).count());
        assertFalse(TeamService.adminLeader(a, next), "второй раз менять нечего");
        assertEquals(1, a.feed.size());
    }

    /** Что открыто союзу, приходит от мода земли; нет данных, нет и значков. */
    @Test
    void allyOpensAreBitsOfLandRights() {
        assertEquals(-1, TeamService.openBits(null));
        assertEquals(-1, TeamService.openBits(new CompoundTag()));
        CompoundTag x = new CompoundTag();
        x.putBoolean("build", false);
        x.putBoolean("open", true);
        x.putBoolean("use", true);
        assertEquals(0b0110, TeamService.openBits(x));
        x.putBoolean("open", false);
        x.putBoolean("use", false);
        assertEquals(0, TeamService.openBits(x), "закрыто всё, но ответ есть");
    }
}
