package com.documind.chat;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class StreamingAnswerFilterTest {

    private static String feed(StreamingAnswerFilter filter, String... chunks) {
        StringBuilder out = new StringBuilder();
        for (String chunk : chunks) {
            out.append(filter.accept(chunk));
        }
        out.append(filter.finish());
        return out.toString();
    }

    @Test
    void passesNormalTextThrough() {
        StreamingAnswerFilter filter = new StreamingAnswerFilter();

        assertThat(feed(filter, "Hello", " world [1].")).isEqualTo("Hello world [1].");
        assertThat(filter.isNotFound()).isFalse();
    }

    @Test
    void removesTheMarkerEvenWhenItIsSplitAcrossChunks() {
        StreamingAnswerFilter filter = new StreamingAnswerFilter();

        assertThat(feed(filter, "[[NOT_", "FOUND]] The docs", " do not say.")).isEqualTo("The docs do not say.");
        assertThat(filter.isNotFound()).isTrue();
    }

    @Test
    void releasesAShortReplyThatOnlyLooksLikeTheStartOfTheMarker() {
        StreamingAnswerFilter filter = new StreamingAnswerFilter();

        assertThat(feed(filter, "[[")).isEqualTo("[[");
        assertThat(filter.isNotFound()).isFalse();
    }

    @Test
    void doesNotTreatOrdinaryBracketsAsTheMarker() {
        StreamingAnswerFilter filter = new StreamingAnswerFilter();

        assertThat(feed(filter, "[1] first", " [2] second")).isEqualTo("[1] first [2] second");
    }
}
