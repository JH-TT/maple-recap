package com.maplerecap.domain;

/** 장착 심볼 하나. icon은 넥슨 API가 주는 심볼 아이콘 URL. */
public record SymbolInfo(String name, String icon, int level) {

    public boolean isArcane() {
        return name != null && name.contains("아케인");
    }

    public boolean isAuthentic() {
        return name != null && name.contains("어센틱");
    }
}
