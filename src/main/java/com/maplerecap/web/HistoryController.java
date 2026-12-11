package com.maplerecap.web;

import com.maplerecap.history.HistoryRecap;
import com.maplerecap.history.HistoryService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    public static final String USER_KEY_HEADER = "X-Nexon-Api-Key";

    private final HistoryService historyService;

    public HistoryController(HistoryService historyService) {
        this.historyService = historyService;
    }

    /**
     * 본인 키로 1년 강화 기록을 모은다. 키가 URL이나 로그에 남지 않도록 헤더로 받고, POST로 둔다.
     * 개발 단계 키로는 1~3분 정도 걸린다.
     */
    @PostMapping
    public HistoryRecap getHistory(@RequestHeader(USER_KEY_HEADER) String userApiKey,
                                   @RequestParam int year) {
        return historyService.getHistory(userApiKey, year);
    }
}
