package com.maplerecap.recap;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * 연간 리캡에 쓸 스냅샷 날짜를 고른다.
 * 기준점(전년도 12월 31일)과 각 달의 마지막 날을 쓰되, 아직 조회할 수 없는 날짜는 빼고 가장 최근 조회 가능 날짜로 바꾼다.
 */
public final class RecapDates {

    /** 넥슨 Open API 캐릭터 데이터의 첫 조회 가능일 */
    public static final LocalDate API_START = LocalDate.of(2023, 12, 21);

    private RecapDates() {
    }

    /**
     * 전날 데이터는 다음날 오전 2시부터 조회할 수 있다.
     * 여유를 두어 오전 3시 전이면 이틀 전을 최신 날짜로 본다.
     */
    public static LocalDate latestAvailable(LocalDateTime nowKst) {
        LocalDate yesterday = nowKst.toLocalDate().minusDays(1);
        return nowKst.getHour() < 3 ? yesterday.minusDays(1) : yesterday;
    }

    /** 기준점 + 월말 날짜 목록. 순서대로 정렬되어 있고 중복이 없다. */
    public static List<LocalDate> snapshotDates(int year, LocalDate latestAvailable) {
        List<LocalDate> dates = new ArrayList<>();
        addIfAvailable(dates, LocalDate.of(year - 1, 12, 31), latestAvailable);
        for (int month = 1; month <= 12; month++) {
            YearMonth ym = YearMonth.of(year, month);
            if (ym.atDay(1).isAfter(latestAvailable)) {
                break;
            }
            LocalDate monthEnd = ym.atEndOfMonth();
            addIfAvailable(dates, monthEnd.isAfter(latestAvailable) ? latestAvailable : monthEnd, latestAvailable);
        }
        return List.copyOf(dates);
    }

    private static void addIfAvailable(List<LocalDate> dates, LocalDate date, LocalDate latestAvailable) {
        if (date.isBefore(API_START) || date.isAfter(latestAvailable)) {
            return;
        }
        if (dates.isEmpty() || dates.getLast().isBefore(date)) {
            dates.add(date);
        }
    }
}
