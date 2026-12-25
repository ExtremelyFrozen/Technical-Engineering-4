package com.modularmc.ker.data.lang;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 把 en_us 文案翻成 Minecraft 的 {@code en_ud}（倒置英文），复刻 1.21.1 由
 * Registrate 自动生成的翻转规则：
 * <ul>
 * <li>整句字符反转，并套用倒置字符表；</li>
 * <li>{@code %s} 占位符保持原样并补上位置索引（{@code %1$s}、{@code %2$s}），
 * 反转后参数仍对应原来的值；已带索引的占位符与 {@code %%} 原样保留。</li>
 * </ul>
 */
public final class EnglishUpsideDown {

    private static final Pattern PLACEHOLDER = Pattern.compile("%(\\d+\\$)?[sd]|%%");

    private static final char[] FROM = {
            '!', '\'', '(', ')', ',', '.', '/', '1', '2', '3', '4', '5', ';', '?',
            'A', 'B', 'C', 'D', 'E', 'F', 'G', 'J', 'K', 'L', 'M', 'P', 'Q', 'R',
            'T', 'U', 'V', 'W', 'Y', '[', ']', '_',
            'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm',
            'n', 'p', 'q', 'r', 't', 'u', 'v', 'w', 'y'
    };

    private static final char[] TO = {
            '¡', ',', ')', '(', '\'', '˙', '\\', 'Ɩ', '\u1105', 'Ɛ', 'ㄣ', 'ϛ', '؛', '¿',
            'Ɐ', 'ᗺ', 'Ɔ', 'ᗡ', 'Ǝ', 'Ⅎ', '⅁', 'ſ', 'ʞ', 'Ꞁ', 'W', 'Ԁ', 'Ὁ', 'ᴚ',
            '⟘', '∩', 'Λ', 'M', 'ʎ', ']', '[', '‾',
            'ɐ', 'q', 'ɔ', 'p', 'ǝ', 'ɟ', 'b', 'ɥ', 'ı', 'ظ', 'ʞ', 'ן', 'ɯ',
            'u', 'd', 'b', 'ɹ', 'ʇ', 'n', 'ʌ', 'ʍ', 'ʎ'
    };

    public static String flip(String text) {
        Matcher matcher = PLACEHOLDER.matcher(text);
        List<String> parts = new ArrayList<>();
        List<Boolean> placeholders = new ArrayList<>();
        int pos = 0;
        int nextIndex = 1;
        while (matcher.find()) {
            if (matcher.start() > pos) {
                parts.add(text.substring(pos, matcher.start()));
                placeholders.add(false);
            }
            String token = matcher.group();
            if ("%%".equals(token)) {
                // 紧跟在占位符后面的 %% 保持与占位符相邻（例如 %1$s%%）。
                if (!placeholders.isEmpty() && placeholders.get(placeholders.size() - 1)) {
                    parts.set(parts.size() - 1, parts.get(parts.size() - 1) + "%%");
                } else {
                    parts.add("%%");
                    placeholders.add(false);
                }
            } else if (token.matches("%\\d+\\$[sd]")) {
                parts.add(token);
                placeholders.add(true);
            } else {
                parts.add("%" + nextIndex + "$" + token.charAt(1));
                nextIndex++;
                placeholders.add(true);
            }
            pos = matcher.end();
        }
        if (pos < text.length()) {
            parts.add(text.substring(pos));
            placeholders.add(false);
        }

        StringBuilder out = new StringBuilder();
        for (int i = parts.size() - 1; i >= 0; i--) {
            String part = parts.get(i);
            if (placeholders.get(i)) {
                out.append(part);
            } else {
                for (int c = part.length() - 1; c >= 0; c--) {
                    out.append(flipChar(part.charAt(c)));
                }
            }
        }
        return out.toString();
    }

    private static char flipChar(char c) {
        for (int i = 0; i < FROM.length; i++) {
            if (FROM[i] == c) {
                return TO[i];
            }
        }
        return c;
    }

    private EnglishUpsideDown() {}
}