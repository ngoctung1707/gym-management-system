package com.gym.exercise.domain;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Nhận các dạng liên kết YouTube thường gặp và đưa về một dạng. Không kiểm tra video có thật hay không. */
public final class YoutubeLink {

    private static final Pattern LINK = Pattern.compile(
            "(?:https?://)?(?:(?:www\\.|m\\.)?youtube\\.com/(?:watch\\?(?:[^#\\s]*&)?v=|shorts/|embed/|live/)|youtu\\.be/)"
                    + "([A-Za-z0-9_-]{11})(?:[?&#/]\\S*)?");

    private YoutubeLink() {
    }

    public static Optional<String> normalize(String link) {
        Matcher matcher = LINK.matcher(link == null ? "" : link.strip());
        return matcher.matches()
                ? Optional.of("https://www.youtube.com/watch?v=" + matcher.group(1))
                : Optional.empty();
    }
}
