package works.repka.rysteams.client;

/** Место уведомлений в окне команды: полоса внизу между боковыми колонками. */
final class NoticeRoom {
    /** Высота полосы: карточка с кнопками 46 и поля. */
    static final int H = 62;
    private static final int PAD = 8;

    private NoticeRoom() {}

    /** {@code {x, y, w, h}} в единицах окна; {@code left} и {@code right} — ширина боковых колонок. */
    static int[] of(int px, int py, int pw, int ph, int left, int right) {
        return new int[] {px + left + PAD, py + ph - H - PAD, pw - left - right - PAD * 2, H};
    }
}
