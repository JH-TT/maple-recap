package com.maplerecap.domain;

import java.time.LocalDate;

public record UnionSnapshot(LocalDate date, int level, String grade, int artifactLevel) {
}
