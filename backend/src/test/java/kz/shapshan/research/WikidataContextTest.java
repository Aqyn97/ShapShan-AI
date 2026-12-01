package kz.shapshan.research;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.json.JsonMapper;

class WikidataContextTest {
    private final JsonMapper json = new JsonMapper();

    private String entity(String identityRank, String work, String classificationRank) {
        return """
        {"claims":{"P648":[{"rank":"%s","mainsnak":{"datavalue":{"value":"%s"}}}],"P136":[{"rank":"%s","mainsnak":{"datavalue":{"value":{"id":"Q123"},"type":"wikibase-entityid"}},"qualifiers":{"P580":[{"value":"synthetic qualifier"}]},"references":[{"hash":"synthetic-reference"}]}],"P999":[{"mainsnak":{"datavalue":{"value":"unapproved"}}}]}}
        """
                .formatted(identityRank, work, classificationRank);
    }

    @Test
    void exactIdentityPreservesStatementQualifiersAndReferencesOnlyForApprovedProperties() {
        var fields =
                WikidataContext.verifiedFields(
                        json.readTree(entity("normal", "OL1W", "normal")), "OL1W", json);
        assertThat(fields.keySet()).containsExactly("P136");
        assertThat(fields.get("P136"))
                .contains("Q123", "synthetic qualifier", "synthetic-reference");
    }

    @Test
    void mismatchedAndDeprecatedIdentitiesCannotSupplyContext() {
        assertThat(
                        WikidataContext.verifiedFields(
                                json.readTree(entity("normal", "OL2W", "normal")), "OL1W", json))
                .isEmpty();
        assertThat(
                        WikidataContext.verifiedFields(
                                json.readTree(entity("deprecated", "OL1W", "normal")),
                                "OL1W",
                                json))
                .isEmpty();
    }

    @Test
    void deprecatedClassificationAndMissingIdentityAreOmitted() {
        assertThat(
                        WikidataContext.verifiedFields(
                                json.readTree(entity("normal", "OL1W", "deprecated")),
                                "OL1W",
                                json))
                .isEmpty();
        assertThat(WikidataContext.verifiedFields(json.readTree("{}"), "OL1W", json)).isEmpty();
    }
}
