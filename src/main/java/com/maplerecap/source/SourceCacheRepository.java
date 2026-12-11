package com.maplerecap.source;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SourceCacheRepository extends JpaRepository<SourceCacheEntry, String> {
}
