package com.bob.timetablemanager;

import java.time.LocalTime;

public class TimeConverter {

    public static String toEthiopian(LocalTime time) {
        int westernHour = time.getHour();
        String period;

        // Determine Ethiopian period
        if (westernHour >= 6 && westernHour < 18) {
            period = "Day"; // Ken
        } else {
            period = "Night"; // Lelit
        }

        int ethiopianHour = (westernHour + 6) % 12;
        if (ethiopianHour == 0) {
            ethiopianHour = 12;
        }

        return String.format("%d:%02d (%s)", ethiopianHour, time.getMinute(), period);
    }

    public static LocalTime fromEthiopian(int ethiopianHour, int minute, boolean isDay) {
        int westernHour;

        if (isDay) { // It's daytime
            if (ethiopianHour == 12) {
                westernHour = 6; // 12 Ken is 6 AM
            } else {
                westernHour = ethiopianHour + 6;
            }
        } else { // It's nighttime
            if (ethiopianHour == 12) {
                westernHour = 18; // 12 Lelit is 6 PM
            } else {
                westernHour = (ethiopianHour + 18) % 24;
            }
        }
        return LocalTime.of(westernHour, minute);
    }
}
