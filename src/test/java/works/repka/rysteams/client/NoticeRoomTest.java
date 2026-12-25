package works.repka.rysteams.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Уведомление над окном команды стоит под вкладками и не заходит на боковые колонки. */
class NoticeRoomTest {
    @Test
    void betweenTheColumnsAndBelowTheTabs() {
        int[] a = NoticeRoom.of(20, 18, 600, 364, 150, 160);
        assertTrue(a[0] >= 20 + 150 && a[0] + a[2] <= 20 + 600 - 160);
        assertTrue(a[1] > 18 + 32 && a[1] + a[3] <= 18 + 364);
        // приглашение шириной 160 влезает и в узкое окно
        assertTrue(NoticeRoom.of(0, 0, 420, 300, 118, 100)[2] >= 160);
    }
}
