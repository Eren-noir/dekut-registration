package com.dekut.register;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The ONE place that knows the courses.
 * Each course has: its name, its department, and the letter its reg numbers start with.
 * To add or change a course later, only edit the ALL list below.
 */
public final class Courses {
    private Courses() {}

    public static final class Course {
        public final String name;
        public final String department;
        public final char letter;

        Course(String name, String department, char letter) {
            this.name = name;
            this.department = department;
            this.letter = letter;
        }
    }

    public static final int OLDEST_YEAR = 2012; // DeKUT became a university in 2012

    public static final Course[] ALL = {
            new Course("BSc Computer Science", "Computer Science", 'C'),
            new Course("BSc Information Technology", "Computer Science", 'C'),
            new Course("BSc Electrical & Electronic Engineering", "Electrical & Electronic Engineering", 'E'),
            new Course("BSc Mechanical Engineering", "Mechanical Engineering", 'E'),
            new Course("BSc Civil Engineering", "Civil Engineering", 'E'),
            new Course("BSc Nursing", "Health Sciences", 'H'),
            new Course("BCom Business Administration", "Business", 'B'),
    };

    // Example: C026-01-2574/2024  -> letter, digits - digits - digits / 4-digit year
    private static final Pattern REG = Pattern.compile("^([A-Z])\\d+-\\d+-\\d+/(\\d{4})$");

    /** Names for the dropdown, with the "Select course" placeholder first. */
    public static String[] dropdownNames() {
        String[] out = new String[ALL.length + 1];
        out[0] = "Select course";
        for (int i = 0; i < ALL.length; i++) out[i + 1] = ALL[i].name;
        return out;
    }

    /** Returns null if the reg number is fine, otherwise a message to show the student. */
    public static String checkRegNo(String regNo, Course course, int thisYear) {
        Matcher m = REG.matcher(regNo);
        if (!m.matches()) return "Use the format C026-01-2574/2024";
        char letter = m.group(1).charAt(0);
        if (letter != course.letter) {
            return "Reg number for " + course.name + " must start with " + course.letter;
        }
        int year = Integer.parseInt(m.group(2));
        if (year < OLDEST_YEAR || year > thisYear) {
            return "Year must be between " + OLDEST_YEAR + " and " + thisYear;
        }
        return null;
    }
}