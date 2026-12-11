package com.maplerecap.source;

public class CharacterNotFoundException extends RuntimeException {

    public CharacterNotFoundException(String nickname) {
        super("캐릭터를 찾을 수 없습니다: " + nickname);
    }
}
