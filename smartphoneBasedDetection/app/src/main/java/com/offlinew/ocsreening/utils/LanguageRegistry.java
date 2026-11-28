package com.offlinew.ocsreening.utils;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class LanguageRegistry {

    public static final class Language {
        private final String code;
        private final String nativeName;
        private final String englishName;
        private final boolean rtl;

        private Language(String code, String nativeName, String englishName, boolean rtl) {
            this.code = code;
            this.nativeName = nativeName;
            this.englishName = englishName;
            this.rtl = rtl;
        }

        public String getCode() {
            return code;
        }

        public String getNativeName() {
            return nativeName;
        }

        public String getEnglishName() {
            return englishName;
        }

        public boolean isRtl() {
            return rtl;
        }

        @Override
        public String toString() {
            return englishName + " (" + nativeName + ")";
        }
    }

    private static final Map<String, Language> LANGUAGES;

    static {
        Map<String, Language> map = new HashMap<>();

        add(map, "am", "አማርኛ", "Amharic", false);
        add(map, "ar", "العربية", "Arabic", true);
        add(map, "bg", "Български", "Bulgarian", false);
        add(map, "bn", "বাংলা", "Bengali", false);
        add(map, "cs", "Čeština", "Czech", false);
        add(map, "de", "Deutsch", "German", false);
        add(map, "el", "Ελληνικά", "Greek", false);
        add(map, "es", "Español", "Spanish", false);
        add(map, "fa", "فارسی", "Persian", true);
        add(map, "b+fil", "Filipino", "Filipino", false);
        add(map, "fr", "Français", "French", false);
        add(map, "gu", "ગુજરાતી", "Gujarati", false);
        add(map, "hi", "हिन्दी", "Hindi", false);
        add(map, "hu", "Magyar", "Hungarian", false);
        add(map, "in", "Bahasa Indonesia", "Indonesian", false);
        add(map, "it", "Italiano", "Italian", false);
        add(map, "iw", "עברית", "Hebrew", true);
        add(map, "ja", "日本語", "Japanese", false);
        add(map, "kk", "Қазақ тілі", "Kazakh", false);
        add(map, "km", "ខ្មែរ", "Khmer", false);
        add(map, "kn", "ಕನ್ನಡ", "Kannada", false);
        add(map, "ko", "한국어", "Korean", false);
        add(map, "ks", "کٲشُر", "Kashmiri", true);
        add(map, "lo", "ລາວ", "Lao", false);
        add(map, "ml", "മലയാളം", "Malayalam", false);
        add(map, "mn", "Монгол", "Mongolian", false);
        add(map, "mr", "मराठी", "Marathi", false);
        add(map, "ms", "Bahasa Melayu", "Malay", false);
        add(map, "my", "မြန်မာ", "Burmese", false);
        add(map, "ne", "नेपाली", "Nepali", false);
        add(map, "nl", "Nederlands", "Dutch", false);
        add(map, "or", "ଓଡ଼ିଆ", "Odia", false);
        add(map, "pa", "ਪੰਜਾਬੀ", "Punjabi", false);
        add(map, "pl", "Polski", "Polish", false);
        add(map, "pt", "Português", "Portuguese", false);
        add(map, "ro", "Română", "Romanian", false);
        add(map, "ru", "Русский", "Russian", false);
        add(map, "sa", "संस्कृतम्", "Sanskrit", false);
        add(map, "sd", "سنڌي", "Sindhi", true);
        add(map, "si", "සිංහල", "Sinhala", false);
        add(map, "sk", "Slovenčina", "Slovak", false);
        add(map, "sr", "Српски", "Serbian", false);
        add(map, "sw", "Kiswahili", "Swahili", false);
        add(map, "ta", "தமிழ்", "Tamil", false);
        add(map, "te", "తెలుగు", "Telugu", false);
        add(map, "th", "ไทย", "Thai", false);
        add(map, "tr", "Türkçe", "Turkish", false);
        add(map, "uk", "Українська", "Ukrainian", false);
        add(map, "ur", "اردو", "Urdu", true);
        add(map, "uz", "O‘zbek", "Uzbek", false);
        add(map, "vi", "Tiếng Việt", "Vietnamese", false);
        add(map, "zh-rCN", "简体中文", "Chinese (Simplified)", false);
        add(map, "zh-rTW", "繁體中文", "Chinese (Traditional)", false);

        LANGUAGES = Collections.unmodifiableMap(map);
    }

    private static void add(Map<String, Language> map,
                            String code,
                            String nativeName,
                            String englishName,
                            boolean rtl) {
        map.put(code, new Language(code, nativeName, englishName, rtl));
    }

    /* ===================== API ===================== */

    public static Language get(String code) {
        return LANGUAGES.get(code);
    }

    public static boolean isSupported(String code) {
        return LANGUAGES.containsKey(code);
    }

    public static String getNativeName(String code) {
        Language l = get(code);
        return l != null ? l.getNativeName() : null;
    }

    public static String getEnglishName(String code) {
        Language l = get(code);
        return l != null ? l.getEnglishName() : null;
    }

    public static boolean isRtl(String code) {
        Language l = get(code);
        return l != null && l.isRtl();
    }

    public static Set<String> getAllCodes() {
        return LANGUAGES.keySet();
    }

    public static Map<String, Language> getAll() {
        return LANGUAGES;
    }

    /** Converts to Android / Java Locale friendly tag */
    public static String toLocaleTag(String code) {
        return code
                .replace("b+fil", "fil")
                .replace("iw", "he")
                .replace("in", "id")
                .replace("zh-rCN", "zh-CN")
                .replace("zh-rTW", "zh-TW");
    }
}

