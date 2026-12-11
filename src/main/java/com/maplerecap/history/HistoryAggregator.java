package com.maplerecap.history;

import com.maplerecap.domain.PotentialEvent;
import com.maplerecap.domain.StarforceEvent;
import com.maplerecap.history.HistoryRecap.BusiestDay;
import com.maplerecap.history.HistoryRecap.PotentialRecap;
import com.maplerecap.history.HistoryRecap.StarforceRecap;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class HistoryAggregator {

    private static final String LEGENDARY = "레전드리";

    public HistoryRecap aggregate(int year, LocalDate from, LocalDate to,
                                  List<StarforceEvent> starforce, List<PotentialEvent> potential) {
        return new HistoryRecap(year, from, to, starforceRecap(starforce), potentialRecap(potential),
                busiestDay(starforce, potential));
    }

    static StarforceRecap starforceRecap(List<StarforceEvent> events) {
        int success = (int) events.stream().filter(StarforceEvent::isSuccess).count();
        int destroyed = (int) events.stream().filter(StarforceEvent::isDestroyed).count();
        StarforceEvent highest = events.stream()
                .filter(StarforceEvent::isSuccess)
                .max(Comparator.comparingInt(StarforceEvent::afterStar))
                .orElse(null);
        Map.Entry<String, Long> mostTried = events.stream()
                .map(StarforceEvent::item)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.<String, Long>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
                .orElse(null);
        return new StarforceRecap(
                events.size(),
                success,
                events.size() - success - destroyed,
                destroyed,
                highest == null ? null : highest.afterStar(),
                highest == null ? null : highest.item(),
                mostTried == null ? null : mostTried.getKey(),
                mostTried == null ? 0 : mostTried.getValue().intValue()
        );
    }

    static PotentialRecap potentialRecap(List<PotentialEvent> events) {
        Map<String, Integer> byType = new TreeMap<>();
        for (PotentialEvent e : events) {
            byType.merge(e.type() == null ? "기타" : e.type(), 1, Integer::sum);
        }
        List<String> legendary = events.stream()
                .filter(e -> e.gradeUp() && LEGENDARY.equals(e.gradeAfter()) && e.item() != null)
                .map(PotentialEvent::item)
                .distinct()
                .toList();
        return new PotentialRecap(
                events.size(),
                (int) events.stream().filter(PotentialEvent::gradeUp).count(),
                byType,
                legendary
        );
    }

    static BusiestDay busiestDay(List<StarforceEvent> starforce, List<PotentialEvent> potential) {
        Map<LocalDate, int[]> byDay = new TreeMap<>();
        for (StarforceEvent e : starforce) {
            if (e.at() != null) {
                byDay.computeIfAbsent(e.at().toLocalDate(), d -> new int[2])[0]++;
            }
        }
        for (PotentialEvent e : potential) {
            if (e.at() != null) {
                byDay.computeIfAbsent(e.at().toLocalDate(), d -> new int[2])[1]++;
            }
        }
        return byDay.entrySet().stream()
                .max(Comparator.comparingInt(e -> e.getValue()[0] + e.getValue()[1]))
                .map(e -> new BusiestDay(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .orElse(null);
    }
}
