package com.repoinsight.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CodeChunkStoreTest {

    @Test
    void toVectorLiteralFormatsFloatArrayForPgvector() {
        String literal = CodeChunkStore.toVectorLiteral(new float[] {0.1f, -0.5f, 1.0f});
        assertThat(literal).isEqualTo("[0.1,-0.5,1.0]");
    }

    @Test
    void toVectorLiteralRejectsEmptyVector() {
        assertThatThrownBy(() -> CodeChunkStore.toVectorLiteral(new float[0]))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
