package cz.trinera.anakon.data_importer.index;

import co.elastic.clients.elasticsearch._types.Script;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.json.JsonData;
import co.elastic.clients.util.ObjectBuilder;
import cz.trinera.anakon.data_importer.common.elastic.BulkRequestBuilder;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class IndexBulkRequestBuilder implements BulkRequestBuilder<Map<String, Object>> {

    @Override
    public BulkRequest build(String indexName, List<Map<String, Object>> lines) {
        BulkRequest.Builder request = new BulkRequest.Builder();
        for (Map<String, Object> document : lines) {
            Object id = document.remove("id");
            request.operations(op -> op
                    .update(idx -> idx
                            .index(indexName)
                            .id(id.toString())
                            .action(a -> a
                                    .script(getUpdateScript(document))
                                    .upsert(JsonData.of(document))
                            )
                    )
            );
        }

        return request.build();
    }

    private static Function<Script.Builder, ObjectBuilder<Script>> getUpdateScript(Map<String, Object> document) {
        return s -> s.inline(i -> i
                .lang("painless")
                .source("""
                    def storedHash = ctx._source.get('_data_hash');
                    def newHash = params.get('_data_hash');
                    if (storedHash != newHash) {
                        ctx._source.clear();
                        ctx._source.putAll(params);
                    } else {
                        ctx.op = 'none';
                    }
                """)
                .params(document.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, e -> JsonData.of(e.getValue()))))
        );
    }
}
