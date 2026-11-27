package com.kawa.rag.source;

import com.kawa.config.AiProperties;
import com.kawa.kb.KnowledgeBaseService;
import com.kawa.rag.RagDoc;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 用户上传的文档（Word / PDF / TXT），只有 {@code trip.ai.domain=doc} 时参与检索。
 */
@Component
public class UploadedDocRagSource implements RagSource {

    private final KnowledgeBaseService kb;
    private final AiProperties props;

    public UploadedDocRagSource(KnowledgeBaseService kb, AiProperties props) {
        this.kb = kb;
        this.props = props;
    }

    @Override
    public String name() {
        return "uploaded-doc";
    }

    @Override
    public boolean enabled() {
        return "doc".equalsIgnoreCase(props.getDomain());
    }

    @Override
    public List<RagDoc> load() {
        return kb.loadAsRagDocs();
    }
}
