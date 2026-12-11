package com.maplerecap.domain;

/** 장착 장비 하나. icon은 넥슨 API가 주는 아이템 아이콘 URL. */
public record EquipItem(String slot, String name, String icon, int starforce, String potentialGrade) {
}
