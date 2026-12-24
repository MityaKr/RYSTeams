package works.repka.rysteams.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Сообщение с префиксом канала укладывается в 256 знаков пакета чата: длиннее соединение рвётся. */
class ChatChannelsTest {
    @Test
    void prefixFitsTheChatPacket() {
        String full = "a".repeat(256);
        assertEquals("!" + "a".repeat(255), ChatChannels.prefixed("!", full));
        assertEquals("!!" + "a".repeat(254), ChatChannels.prefixed("!!", full));
        assertEquals("!привет", ChatChannels.prefixed("!", "привет"));
    }
}
