package com.maplerecap.domain;

/** 유니온 챔피언에 등록된 캐릭터. */
public record ChampionInfo(String name, int slot, String grade, String job) {
}
