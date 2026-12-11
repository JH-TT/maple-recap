package com.maplerecap.web;

import com.maplerecap.domain.CharacterSnapshot;
import com.maplerecap.source.CharacterNotFoundException;
import com.maplerecap.source.MapleDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:recap-test")
@AutoConfigureMockMvc
class RecapApiTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    MapleDataSource source;

    @Test
    void 리캡을_만들고_두번째_요청은_캐시를_쓴다() throws Exception {
        when(source.findOcid("캐시캐릭")).thenReturn("o-1");
        when(source.characterSnapshot(anyString(), any())).thenAnswer(inv -> {
            LocalDate date = inv.getArgument(1);
            int level = date.getYear() == 2024 ? 270 : 270 + date.getMonthValue();
            return Optional.of(new CharacterSnapshot(date, "캐시캐릭", "스카니아", "나이트로드", null,
                    level, 0, 1_000L * level, List.of(), List.of(), 0, 0));
        });
        when(source.union(anyString(), any())).thenReturn(Optional.empty());
        when(source.unionChampions(anyString(), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/recaps/캐시캐릭").param("year", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.main.name").value("캐시캐릭"))
                .andExpect(jsonPath("$.main.monthly.length()").value(12))
                .andExpect(jsonPath("$.main.levelGain").value(12));

        mockMvc.perform(get("/api/recaps/캐시캐릭").param("year", "2025"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.main.levelGain").value(12));

        verify(source, times(1)).findOcid("캐시캐릭");
    }

    @Test
    void 없는_캐릭터는_404() throws Exception {
        when(source.findOcid("없는캐릭")).thenThrow(new CharacterNotFoundException("없는캐릭"));

        mockMvc.perform(get("/api/recaps/없는캐릭").param("year", "2025"))
                .andExpect(status().isNotFound());
    }

    @Test
    void 지원하지_않는_연도는_400() throws Exception {
        mockMvc.perform(get("/api/recaps/아무개").param("year", "2023"))
                .andExpect(status().isBadRequest());
    }
}
