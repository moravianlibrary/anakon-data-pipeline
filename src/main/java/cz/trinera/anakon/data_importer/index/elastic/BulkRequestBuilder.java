package cz.trinera.anakon.data_importer.index.elastic;

import co.elastic.clients.elasticsearch._types.Script;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.json.JsonData;
import co.elastic.clients.util.ObjectBuilder;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class BulkRequestBuilder {

    public BulkRequest buildRequest(String index, List<Map<String, Object>> lines) {
        BulkRequest.Builder request = new BulkRequest.Builder();
        for (Map<String, Object> document : lines) {
            Object id = document.remove("id");
            request.operations(op -> op
                    .update(idx -> idx
                            .index(index)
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
                    if (ctx._source._data_hash == params._data_hash) {
                        ctx.op = 'none';
                    } else {
                        ctx._source = params;
                    }
                """)
                .params(document.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, JsonData::of)))
        );
    }

}
