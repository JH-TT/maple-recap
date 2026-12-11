package com.maplerecap.recap;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RecapCacheRepository extends JpaRepository<RecapCacheEntry, String> {
}
