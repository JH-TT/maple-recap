package com.maplerecap.web;

import com.maplerecap.domain.PotentialEvent;
import com.maplerecap.domain.StarforceEvent;
import com.maplerecap.history.HistoryDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:history-test")
@AutoConfigureMockMvc
class HistoryApiTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    HistoryDataSource source;

    @Test
    void 지난해_365일을_하루씩_조회해_합산한다() throws Exception {
        HistoryDataSource.Session session = mock(HistoryDataSource.Session.class);
        when(source.open("user-key")).thenReturn(session);
        when(session.starforce(any())).thenAnswer(inv -> {
            LocalDate d = inv.getArgument(0);
            return d.getDayOfMonth() == 1
                    ? List.of(new StarforceEvent(d.atTime(10, 0), "캐릭", "장비", "성공", 10, 11))
                    : List.of();
        });
        when(session.potential(any())).thenReturn(List.<PotentialEvent>of());

        mockMvc.perform(post("/api/history").param("year", "2025").header("X-Nexon-Api-Key", "user-key"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.starforce.attempts").value(12))
                .andExpect(jsonPath("$.dataTo").value("2025-12-31"));

        verify(session, times(365)).starforce(any());
    }

    @Test
    void 키_헤더가_없으면_400() throws Exception {
        mockMvc.perform(post("/api/history").param("year", "2025"))
                .andExpect(status().isBadRequest());
    }
}
