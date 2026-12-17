package mx.zonad.deportes.admin;

import mx.zonad.deportes.exception.BusinessException;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Cleaner;
import org.jsoup.safety.Safelist;
import org.springframework.http.HttpStatus;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.StringJoiner;
import java.util.regex.Pattern;

public final class NoticeSanitizer {
    private NoticeSanitizer() {}

    private static final String PREFIX = "<div data-zd=\"aviso\">";
    private static final String END = "</div>";
    private static final int MAX = 24_000;
    private static final Pattern ID = Pattern.compile("[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}");
    private static final Cleaner CLEANER = new Cleaner(new Safelist()
            .addTags(("p div span section br strong b em i u s strike ul ol li h1 h2 h3 h4 h5 h6 "
                    + "blockquote mark a hr img table thead tbody tr th td").split(" "))
            .addAttributes(":all", "style")
            .addAttributes("a", "href")
            .addAttributes("img", "src", "alt")
            .addAttributes("td", "colspan", "rowspan")
            .addAttributes("th", "colspan", "rowspan"));

    private static BusinessException invalid() {
        return new BusinessException("SOLICITUD_INVALIDA", "Mensaje vacío o superior a 24000 caracteres",
                HttpStatus.BAD_REQUEST);
    }

    private static boolean formatted(String message) {
        return message.startsWith(PREFIX) && message.endsWith(END);
    }

    public static String sanitize(String message, String torneoId) {
        if (message == null || message.isBlank() || message.length() > MAX) throw invalid();
        if (!formatted(message)) {
            // textContent conserva comparaciones deportivas como "edad < 18".
            String plain = message;
            if (message.indexOf('<') >= 0 && Jsoup.parseBodyFragment(message).body().childrenSize() > 0)
                plain = message.replace("<", "&lt;");
            if (plain.length() > MAX) throw invalid();
            return plain;
        }

        var input = Jsoup.parseBodyFragment(message.substring(PREFIX.length(), message.length() - END.length()));
        input.select("script,style,iframe,object,embed,svg,math,template,form,noscript").remove();
        var doc = CLEANER.clean(input);
        doc.outputSettings().prettyPrint(false);
        var body = doc.body();
        for (Element el : body.getAllElements()) {
            if (el == body) continue;
            if (el.parents().size() > 34) throw new BusinessException("SOLICITUD_INVALIDA",
                    "Demasiados niveles en el aviso", HttpStatus.BAD_REQUEST);
            if (el.normalName().equals("img") && (imageId(el, torneoId) == null || el.attr("alt").isBlank())) {
                el.remove();
                continue;
            }
            if (el.hasAttr("href") && !link(el.attr("href"))) el.removeAttr("href");
            for (String attr : new String[]{"colspan", "rowspan"}) {
                if (el.hasAttr(attr) && !el.attr(attr).matches("[1-9]|1[0-2]")) el.removeAttr(attr);
            }
            if (el.hasAttr("style")) {
                String style = filterStyle(el.attr("style"));
                if (style.isEmpty()) el.removeAttr("style");
                else el.attr("style", style);
            }
        }
        if (body.text().isBlank() && body.selectFirst("img") == null) throw invalid();
        String safe = PREFIX + body.html() + END;
        if (safe.length() > MAX) throw invalid();
        return safe;
    }

    private static String imageId(Element image, String torneoId) {
        if (torneoId == null || !torneoId.matches("[A-Za-z0-9_-]{1,1500}")) return null;
        String prefix = "/api/v1/public/torneos/" + torneoId + "/anuncios/imagenes/";
        String src = image.attr("src");
        if (!src.startsWith(prefix)) return null;
        String id = src.substring(prefix.length());
        return ID.matcher(id).matches() ? id : null;
    }

    public static Set<String> imageIds(String message, String torneoId) {
        Set<String> ids = new LinkedHashSet<>();
        if (message != null && formatted(message)) {
            for (Element image : Jsoup.parseBodyFragment(message).select("img[src]")) {
                String id = imageId(image, torneoId);
                if (id != null) ids.add(id);
            }
        }
        return ids;
    }

    private static boolean link(String href) {
        try {
            var uri = URI.create(href);
            return uri.getHost() != null && uri.getRawUserInfo() == null
                    && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()));
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    // Se valida la declaración completa, sin escapes, comentarios ni funciones arbitrarias.
    private static String filterStyle(String raw) {
        var safe = new StringJoiner(";");
        for (String declaration : raw.split(";")) {
            int colon = declaration.indexOf(':');
            if (colon <= 0) continue;
            String key = declaration.substring(0, colon).strip().toLowerCase(Locale.ROOT);
            String value = declaration.substring(colon + 1).strip();
            if (value.length() <= 240 && value.matches("[a-zA-Z0-9#%.,() -]+") && permitted(key, value))
                safe.add(key + ":" + value);
        }
        return safe.toString();
    }

    private static boolean permitted(String key, String v) {
        return switch (key) {
            case "font-weight" -> v.matches("normal|bold|[1-9]00");
            case "font-style" -> v.matches("normal|italic");
            case "text-align" -> v.matches("left|center|right|justify|start|end");
            case "text-transform" -> v.matches("uppercase|lowercase|capitalize|none");
            case "text-decoration" -> v.matches("underline|line-through|none");
            case "vertical-align" -> v.matches("top|middle|bottom|baseline");
            case "display" -> v.matches("inline|inline-block|block|flex|inline-flex");
            case "justify-content" -> v.matches("center|space-between|space-around|space-evenly|flex-start|flex-end");
            case "align-items" -> v.matches("center|flex-start|flex-end|stretch");
            case "flex-direction" -> v.matches("column|row");
            case "flex-wrap" -> v.equals("wrap");
            case "border-collapse" -> v.matches("collapse|separate");
            case "border-style" -> v.matches("solid|dashed|dotted|double|none");
            case "font-family" -> v.matches("(?i)(arial|verdana|georgia|system-ui|sans-serif|serif|monospace)(, *(sans-serif|serif|monospace))?");
            case "color", "background-color", "border-color" -> color(v);
            case "background" -> color(v) || gradient(v);
            case "background-image" -> gradient(v);
            case "font-size" -> lengths(v, 10, 40, 1);
            case "line-height" -> v.matches("1(\\.\\d{1,2})?|2(\\.0{1,2})?");
            case "letter-spacing" -> lengths(v, 0, 4, 1);
            case "border-radius" -> lengths(v, 0, 999, 4);
            case "border-width" -> lengths(v, 0, 8, 4);
            case "margin", "padding" -> lengths(v, 0, 32, 4);
            case "gap" -> lengths(v, 0, 32, 2);
            case "margin-top", "margin-bottom", "margin-left", "margin-right",
                 "padding-top", "padding-bottom", "padding-left", "padding-right" -> lengths(v, 0, 32, 1);
            case "border", "border-top", "border-bottom", "border-left", "border-right" -> {
                String[] parts = v.split(" +", 3);
                yield v.equals("0") || v.equals("none") || parts.length == 3 && parts[0].matches("\\dpx")
                        && parts[1].matches("solid|dashed|dotted|double") && color(parts[2]);
            }
            case "width", "max-width" -> v.matches("(100|[1-9]\\d?)%")
                    || v.endsWith("px") && lengths(v, 1, 1200, 1);
            case "box-shadow" -> shadow(v);
            default -> false;
        };
    }

    private static boolean lengths(String v, int min, int max, int count) {
        String[] parts = v.split(" +");
        if (parts.length > count) return false;
        for (String part : parts) {
            if (part.equals("0") && min == 0) continue;
            boolean rem = part.endsWith("rem");
            if (!part.matches("\\d{1,4}(\\.\\d+)?(px|rem)")) return false;
            double px = Double.parseDouble(part.substring(0, part.length() - (rem ? 3 : 2))) * (rem ? 16 : 1);
            if (px < min || px > max) return false;
        }
        return true;
    }

    private static final Set<String> COLORS = Set.of(("""
            transparent currentcolor aliceblue antiquewhite aqua aquamarine azure beige bisque black
            blanchedalmond blue blueviolet brown burlywood cadetblue chartreuse chocolate coral cornflowerblue
            cornsilk crimson cyan darkblue darkcyan darkgoldenrod darkgray darkgreen darkgrey darkkhaki
            darkmagenta darkolivegreen darkorange darkorchid darkred darksalmon darkseagreen darkslateblue
            darkslategray darkslategrey darkturquoise darkviolet deeppink deepskyblue dimgray dimgrey dodgerblue
            firebrick floralwhite forestgreen fuchsia gainsboro ghostwhite gold goldenrod gray green greenyellow
            grey honeydew hotpink indianred indigo ivory khaki lavender lavenderblush lawngreen lemonchiffon
            lightblue lightcoral lightcyan lightgoldenrodyellow lightgray lightgreen lightgrey lightpink lightsalmon
            lightseagreen lightskyblue lightslategray lightslategrey lightsteelblue lightyellow lime limegreen linen
            magenta maroon mediumaquamarine mediumblue mediumorchid mediumpurple mediumseagreen mediumslateblue
            mediumspringgreen mediumturquoise mediumvioletred midnightblue mintcream mistyrose moccasin navajowhite
            navy oldlace olive olivedrab orange orangered orchid palegoldenrod palegreen paleturquoise palevioletred
            papayawhip peachpuff peru pink plum powderblue purple rebeccapurple red rosybrown royalblue saddlebrown
            salmon sandybrown seagreen seashell sienna silver skyblue slateblue slategray slategrey snow springgreen
            steelblue tan teal thistle tomato turquoise violet wheat white whitesmoke yellow yellowgreen
            """).strip().split("\\s+"));

    private static boolean color(String v) {
        return COLORS.contains(v.toLowerCase(Locale.ROOT))
                || v.matches("(?i)#[0-9a-f]{3,4}|#[0-9a-f]{6}([0-9a-f]{2})?")
                || v.matches("(?i)(rgb|hsl)a?\\( *(?:\\d*\\.)?\\d+%?( *, *(?:\\d*\\.)?\\d+%?){2,3} *\\)");
    }

    private static boolean gradient(String v) {
        if (!v.startsWith("linear-gradient(") || !v.endsWith(")")) return false;
        String[] stops = v.substring(16, v.length() - 1).split(",(?![^()]*\\))", -1);
        int start = stops[0].strip().matches("\\d{1,3}deg|to (right|bottom|left|top)( (right|left))?") ? 1 : 0;
        if (stops.length - start < 2 || stops.length - start > 5) return false;
        for (int i = start; i < stops.length; i++) {
            if (!color(stops[i].strip().replaceFirst(" +\\d{1,3}%$", ""))) return false;
        }
        return true;
    }

    private static boolean shadow(String v) {
        if (v.equals("none")) return true;
        String[] parts = v.split(" +(?![^()]*\\))");
        int start = color(parts[0]) ? 1 : 0;
        int count = parts.length - start;
        if (start == 0 && color(parts[parts.length - 1])) count--;
        if (count < 2 || count > 4) return false;
        int[] limits = {24, 24, 48, 12};
        for (int i = 0; i < count; i++) {
            String part = parts[start + i];
            if (part.equals("0")) continue;
            if (!part.matches("-?\\d{1,2}px")) return false;
            double length = Double.parseDouble(part.substring(0, part.length() - 2));
            if (Math.abs(length) > limits[i] || (i > 1 && length < 0)) return false;
        }
        return true;
    }
}
