package com.amineomrani.dbnomics.domain.model;

import com.amineomrani.dbnomics.domain.exception.InvalidPeriodException;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Frequency of a time series. Each frequency knows the format of its period codes
 * and how to compute the calendar dates a period covers.
 */
public enum Frequency {

    /** Period code: {@code 2024}. */
    ANNUAL("(\\d{4})") {
        @Override
        LocalDate startDate(Matcher matcher) {
            return LocalDate.of(group(matcher, 1), 1, 1);
        }

        @Override
        LocalDate endDate(LocalDate startDate) {
            return startDate.plusYears(1).minusDays(1);
        }
    },

    /** Period code: {@code 2024-S1} or {@code 2024-S2}. */
    SEMI_ANNUAL("(\\d{4})-S([12])") {
        @Override
        LocalDate startDate(Matcher matcher) {
            int half = group(matcher, 2);
            return LocalDate.of(group(matcher, 1), (half - 1) * 6 + 1, 1);
        }

        @Override
        LocalDate endDate(LocalDate startDate) {
            return startDate.plusMonths(6).minusDays(1);
        }
    },

    /** Period code: {@code 2024-Q1} to {@code 2024-Q4}. */
    QUARTERLY("(\\d{4})-Q([1-4])") {
        @Override
        LocalDate startDate(Matcher matcher) {
            int quarter = group(matcher, 2);
            return LocalDate.of(group(matcher, 1), (quarter - 1) * 3 + 1, 1);
        }

        @Override
        LocalDate endDate(LocalDate startDate) {
            return startDate.plusMonths(3).minusDays(1);
        }
    },

    /** Period code: {@code 2024-01} to {@code 2024-12}. */
    MONTHLY("(\\d{4})-(0[1-9]|1[0-2])") {
        @Override
        LocalDate startDate(Matcher matcher) {
            return LocalDate.of(group(matcher, 1), group(matcher, 2), 1);
        }

        @Override
        LocalDate endDate(LocalDate startDate) {
            return startDate.withDayOfMonth(startDate.lengthOfMonth());
        }
    },

    /** Period code: ISO week, {@code 2024-W01} to {@code 2024-W53}. */
    WEEKLY("(\\d{4})-W(0[1-9]|[1-4]\\d|5[0-3])") {
        @Override
        LocalDate startDate(Matcher matcher) {
            int year = group(matcher, 1);
            int week = group(matcher, 2);
            LocalDate firstWeek = LocalDate.of(year, 1, 4);
            if (week > firstWeek.range(IsoFields.WEEK_OF_WEEK_BASED_YEAR).getMaximum()) {
                throw new DateTimeException("Year " + year + " has no ISO week " + week);
            }
            return firstWeek
                    .with(IsoFields.WEEK_OF_WEEK_BASED_YEAR, week)
                    .with(DayOfWeek.MONDAY);
        }

        @Override
        LocalDate endDate(LocalDate startDate) {
            return startDate.plusDays(6);
        }
    },

    /** Period code: {@code 2024-03-15}. */
    DAILY("(\\d{4})-(\\d{2})-(\\d{2})") {
        @Override
        LocalDate startDate(Matcher matcher) {
            return LocalDate.of(group(matcher, 1), group(matcher, 2), group(matcher, 3));
        }

        @Override
        LocalDate endDate(LocalDate startDate) {
            return startDate;
        }
    };

    private final Pattern codePattern;

    Frequency(String codeRegex) {
        this.codePattern = Pattern.compile(codeRegex);
    }

    /**
     * Returns the first day of the period denoted by {@code code}.
     *
     * @throws InvalidPeriodException if the code does not match this frequency
     *                                or does not denote a real calendar period
     */
    LocalDate startDateOf(String code) {
        Matcher matcher = codePattern.matcher(code);
        if (!matcher.matches()) {
            throw new InvalidPeriodException(code, this);
        }
        try {
            return startDate(matcher);
        } catch (DateTimeException e) {
            throw new InvalidPeriodException(code, this, e);
        }
    }

    abstract LocalDate startDate(Matcher matcher);

    abstract LocalDate endDate(LocalDate startDate);

    private static int group(Matcher matcher, int index) {
        return Integer.parseInt(matcher.group(index));
    }
}
