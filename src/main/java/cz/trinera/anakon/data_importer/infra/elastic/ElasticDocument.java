package cz.trinera.anakon.data_importer.infra.elastic;

import java.util.Map;

public record ElasticDocument(String id, Map<String, Object> data) {

}
