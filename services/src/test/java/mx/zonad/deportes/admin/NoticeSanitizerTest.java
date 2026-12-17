package mx.zonad.deportes.admin;

import mx.zonad.deportes.exception.BusinessException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NoticeSanitizerTest {
    private static final String ID = "ab012345-6789-4123-8123-123456789abc";
    private static final String SRC = "/api/v1/public/torneos/demo/anuncios/imagenes/" + ID;

    private String rich(String html) {
        return NoticeSanitizer.sanitize("<div data-zd=\"aviso\">" + html + "</div>", "demo");
    }

    @Test
    void preservesFormattedCardAndTables() {
        String safe = rich("""
            <section style="padding: 1rem; border-radius:16px; background:linear-gradient(135deg, #003399 0%, rgb(0, 40, 90) 100%); box-shadow:0 4px 10px rgba(0, 0, 0, .2)">
            <h1 style="color:white;font-size:30px">Gran inauguración - Cimientos 2026</h1>
            <table style="width:100%;max-width:600px"><tbody><tr><td colspan="2" rowspan="13">Cancha</td></tr></tbody></table>
            <a href="https://example.invalid/">Detalles</a></section>""");
        assertThat(safe).contains("padding:1rem;border-radius:16px;background:linear-gradient(",
                "box-shadow:0 4px 10px rgba(", "color:white;font-size:30px", "width:100%;max-width:600px",
                "colspan=\"2\"", "href=\"https://example.invalid/\"").doesNotContain("rowspan");
        assertThat(NoticeSanitizer.sanitize(safe, "demo")).isEqualTo(safe);
    }

    @Test
    void removesActiveHtmlAndUnsafeCss() {
        String safe = rich("""
            <script>alert(1)</script><iframe src="https://example.invalid"></iframe>
            <svg onload="alert(1)"></svg><form><input></form><object></object><embed>
            <a onclick="alert(1)" href="jav&#x61;script:alert(1)">Texto</a>
            <div class="foo" style="position:fixed;display:none;color:red!important;background:url(x);margin:-2px;
            width:1201px;box-shadow:0 0 49px black;font-size:41px;padding:33px;
            background-image:linear-gradient(red,var(--x));color:blue">Fin</div>""");
        assertThat(safe).doesNotContain("alert", "iframe", "svg", "form", "object", "embed", "href", "class")
                .contains("<a>Texto</a>", "<div style=\"color:blue\">Fin</div>");
    }

    @Test
    void onlyImagesForCurrentTournament() {
        String image = "<img alt=\"Cartel\" src=\"" + SRC + "\" onerror=\"bad()\" srcset=\"x\">";
        String safe = rich(image + image);
        assertThat(safe).contains("alt=\"Cartel\"", SRC).doesNotContain("onerror", "srcset");
        assertThat(NoticeSanitizer.imageIds(safe, "demo")).containsExactly(ID);
        assertThat(NoticeSanitizer.imageIds(safe, "otro")).isEmpty();
        assertThat(NoticeSanitizer.imageIds(image, "demo")).isEmpty();
        for (String src : new String[]{SRC.replace("demo", "otro"), SRC + "?x", SRC + "/..", SRC.toUpperCase(),
                "data:image/png;base64,AAAA", "https://example.invalid" + SRC, "//example.invalid"}) {
            assertThat(rich("Aviso<img alt=\"Cartel\" src=\"" + src + "\">")).doesNotContain("<img");
        }
        assertThat(rich("Aviso<img src=\"" + SRC + "\">")).doesNotContain("<img");
    }

    @Test
    void plainTextAndLimits() {
        assertThat(NoticeSanitizer.sanitize("A & B\nC", "demo")).isEqualTo("A & B\nC");
        assertThat(NoticeSanitizer.sanitize("edad < 18", "demo")).isEqualTo("edad < 18");
        assertThat(NoticeSanitizer.sanitize("<script>x</script>", "demo")).doesNotContain("<");
        assertThat(NoticeSanitizer.sanitize("a".repeat(24000), "demo")).hasSize(24000);
        assertThatThrownBy(() -> NoticeSanitizer.sanitize("a".repeat(24001), "demo")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> rich("&".repeat(5000))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> rich("<script>bad()</script>")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> rich("<div>".repeat(40) + "X")).isInstanceOf(BusinessException.class);
    }
}
