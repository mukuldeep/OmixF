package com.offlinew.ocsreening.utils;

public class LocationUtil {

    // Parses "+12.9716+77.5946/" → lat/lon
    public static Double[] parseISO6709(String iso) {
        try {
            iso = iso.replace("/", "");
            int secondSign = iso.indexOf('+', 1);
            if (secondSign == -1)
                secondSign = iso.indexOf('-', 1);

            double latitude = Double.parseDouble(iso.substring(0, secondSign));
            double longitude = Double.parseDouble(iso.substring(secondSign));

            return new Double[]{latitude,longitude};
        } catch (Exception ignored) {}

        return new Double[]{0.0,0.0};
    }
}
