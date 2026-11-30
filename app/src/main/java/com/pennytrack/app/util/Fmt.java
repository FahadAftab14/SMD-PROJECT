package com.pennytrack.app.util;

import java.text.DateFormatSymbols;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class Fmt {
    private Fmt() {}

    public static String num(double v) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.US);
        nf.setMaximumFractionDigits(2);
        nf.setMinimumFractionDigits(0);
        return nf.format(v);
    }

    public static String money(double v) {
        return "Rs. " + num(v);
    }

    public static String signed(boolean debit, double v) {
        return (debit ? "-" : "+") + money(v);
    }

    private static String trim(double v) {
        String s = String.format(Locale.US, "%.1f", v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    /** 34200 -> 34.2k */
    public static String compact(double v) {
        if (v >= 1_000_000) return trim(v / 1_000_000) + "M";
        if (v >= 1000) return trim(v / 1000) + "k";
        return trim(v);
    }

    /** 34200 -> 34k */
    public static String kilo(double v) {
        if (v >= 1000) return Math.round(v / 1000) + "k";
        return num(v);
    }

    // ---- dates ----
    public static long startOfDay(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long monthStart(int y, int m) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, 1, 0, 0, 0);
        return c.getTimeInMillis();
    }

    public static long monthEnd(int y, int m) {
        return m == 12 ? monthStart(y + 1, 1) : monthStart(y, m + 1);
    }

    public static int yearOf(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        return c.get(Calendar.YEAR);
    }

    public static int monthOf(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        return c.get(Calendar.MONTH) + 1;
    }

    public static String monthName(int m) {
        return new DateFormatSymbols(Locale.ENGLISH).getMonths()[m - 1];
    }

    public static String monthShort(int m) {
        return new DateFormatSymbols(Locale.ENGLISH).getShortMonths()[m - 1];
    }

    public static String monthYear(int y, int m) {
        return monthName(m) + " " + y;
    }

    private static long yesterdayStart() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -1);
        return startOfDay(c.getTimeInMillis());
    }

    public static String shortDate(long t) {
        return new SimpleDateFormat("MMM d", Locale.US).format(new Date(t));
    }

    public static String fullDate(long t) {
        return new SimpleDateFormat("d MMM yyyy", Locale.US).format(new Date(t));
    }

    public static String dayLabel(long t) {
        long d = startOfDay(t);
        if (d == startOfDay(System.currentTimeMillis())) return "Today";
        if (d == yesterdayStart()) return "Yesterday";
        return shortDate(t);
    }

    public static String headerLabel(long t) {
        long d = startOfDay(t);
        String md = shortDate(t).toUpperCase(Locale.US);
        if (d == startOfDay(System.currentTimeMillis())) return "TODAY, " + md;
        if (d == yesterdayStart()) return "YESTERDAY, " + md;
        return md + ", " + yearOf(t);
    }
}
