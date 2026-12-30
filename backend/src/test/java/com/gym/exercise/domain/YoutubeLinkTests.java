package com.gym.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class YoutubeLinkTests {

    @ParameterizedTest
    @ValueSource(strings = {
        "https://www.youtube.com/watch?v=a-B_9efghij", "http://youtube.com/watch?v=a-B_9efghij",
        "https://m.youtube.com/watch?v=a-B_9efghij&t=12s", "https://www.youtube.com/watch?list=PL1&v=a-B_9efghij",
        "https://youtu.be/a-B_9efghij", "https://youtu.be/a-B_9efghij?si=xyz", "youtu.be/a-B_9efghij",
        "https://www.youtube.com/shorts/a-B_9efghij?feature=share", "https://www.youtube.com/embed/a-B_9efghij",
        "https://www.youtube.com/live/a-B_9efghij", "  https://youtu.be/a-B_9efghij  "
    })
    void moiDangDuaVeMotLienKet(String link) {
        assertThat(YoutubeLink.normalize(link)).hasValue("https://www.youtube.com/watch?v=a-B_9efghij");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
        "https://www.youtube.com/", "https://www.youtube.com/watch", "https://youtu.be/ngan",
        "https://youtu.be/a-B_9efghijk", "https://www.youtube.com/@kenh", "https://vimeo.com/12345678901",
        "https://www.youtube.com.evil.com/watch?v=a-B_9efghij", "https://evil.com/youtu.be/a-B_9efghij",
        "https://youtube.com@evil.com/watch?v=a-B_9efghij", "javascript:alert(1)//youtu.be/a-B_9efghij",
        "https://notyoutube.com/watch?v=a-B_9efghij", "https://youtu.be/a-B_9efghij nữa"
    })
    void lienKetKhacBiTuChoi(String link) {
        assertThat(YoutubeLink.normalize(link)).isEmpty();
    }
}
