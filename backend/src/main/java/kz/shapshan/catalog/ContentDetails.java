package kz.shapshan.catalog;

import java.util.UUID;

/** Public DTO boundary; each category supplies explicit required fields. */
public interface ContentDetails {
    UUID id();

    String contentType();
}
