package kz.shapshan.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ContentRepository extends JpaRepository<ContentItem, UUID> {}
