package app.telos.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class LegalNoticeTest {

    @Test
    void loadsShortNoticeFromDocsAndFillsFields() {
        String text = new LegalNotice().fill("1.7.2", LocalDate.of(2026, 11, 9));
        assertThat(text).contains("versão 1.7.2").contains("09/11/2026").contains("Não é parecer contábil ou jurídico")
                .doesNotContain("{");
    }

    @Test
    void unknownDateBecomesAVerificar() {
        assertThat(new LegalNotice().fill("1.7.2", null)).contains("A VERIFICAR");
    }

    @Test
    void extractsFirstLineAfterHeading() {
        String md = "# T\n\n## Versão curta (para telas)\n\nLinha um {data}.\n\n## Outra\n\nNão.";
        assertThat(LegalNotice.extractShortTemplate(md)).isEqualTo("Linha um {data}.");
        assertThatThrownBy(() -> LegalNotice.extractShortTemplate("# sem seção")).isInstanceOf(IllegalStateException.class);
    }
}
