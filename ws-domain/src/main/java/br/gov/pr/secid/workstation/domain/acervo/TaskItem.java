package br.gov.pr.secid.workstation.domain.acervo;

import br.gov.pr.secid.workstation.domain.catalog.Attr;
import br.gov.pr.secid.workstation.domain.catalog.DomainEntity;
import br.gov.pr.secid.workstation.domain.catalog.OnDelete;
import br.gov.pr.secid.workstation.domain.catalog.Store;
import br.gov.pr.secid.workstation.domain.common.AccessClassification;
import br.gov.pr.secid.workstation.domain.common.DomainRuleException;
import br.gov.pr.secid.workstation.domain.common.Priority;
import br.gov.pr.secid.workstation.domain.common.Visibility;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

/**
 * Tarefa do acervo (= FAI WardrobeItem) — TAXONOMIA §2.1. Nasce em RF20/RF41; lida em RF21–RF23, RF29, RF34, RF40, RF44.
 * Estado pela máquina {@link TaskState}; RESTRITO/SIGILOSO nunca vai a IA externa (RF43.CA02).
 */
@DomainEntity(context = "2 Acervo de Tarefas", table = "tasks",
        rfs = {"RF20", "RF41", "RF21", "RF22", "RF23", "RF29", "RF34", "RF40", "RF44"},
        migration = 11, versioned = true, store = Store.MYSQL_OPENSEARCH,
        doc = "Tarefa (item do acervo). Dono → CASCADE; catálogos (departments, org_entities) RESTRICT; "
                + "referências que sobrevivem (bloqueio, original, projeto de origem) SET NULL.",
        indexes = {"owner_id, state", "department_id, state", "responsible_id, due_at", "state, visibility", "protocol_number",
                "legal_due_at", "original_task_id"},
        checks = {"amount_involved >= 0", "reuse_count >= 0"})
public record TaskItem(
        @Attr("identificador") UUID id,
        @Attr(value = "dono", ref = "users", onDelete = OnDelete.CASCADE) UUID ownerId,
        @Attr(value = "departamento", opt = true, ref = "departments", onDelete = OnDelete.RESTRICT) UUID departmentId,
        @Attr(value = "título", len = 200) String title,
        @Attr(value = "resumo em 120 linhas (IA)", opt = true, sql = "TEXT") String summary,
        @Attr(value = "descrição em Markdown", opt = true, sql = "MEDIUMTEXT") String descriptionMd,
        @Attr("tipo") TaskType type,
        @Attr(value = "categoria documental", opt = true) TaskCategory category,
        @Attr(value = "subcategoria (depende da categoria)", opt = true, len = 80) String subcategory,
        @Attr(value = "processos (≤ 2)", opt = true, col = "process_tags_json") Set<ProcessTag> processTags,
        @Attr(value = "naturezas (≤ 2)", opt = true, col = "nature_tags_json") Set<NatureTag> natureTags,
        @Attr(value = "classificação de acesso", def = "'INTERNO'") AccessClassification accessClass,
        @Attr(value = "formato (docx, xlsx, pdf, gdoc, url…)", opt = true, len = 20) String format,
        @Attr(value = "tamanho do esforço", opt = true) EffortSize effortSize,
        @Attr(value = "horas estimadas", opt = true, sql = "DECIMAL(8,2)") BigDecimal estimatedHours,
        @Attr(value = "minutos estimados", opt = true, sql = "DECIMAL(15,4800)") BigDecimal estimatedMinutes,
        @Attr(value = "valor envolvido em R$ (0 se não se aplica)", sql = "DECIMAL(16,2)", def = "0") BigDecimal amountInvolved,
        @Attr(value = "origem institucional", def = "'INTERNA'") TaskOrigin origin,
        @Attr(value = "como entrou no acervo", len = 20) SourceKind sourceKind,
        @Attr(value = "id Drive/OneDrive, URL, protocolo, messageId", opt = true, len = 500) String sourceRef,
        @Attr(value = "vinculado ou copiado (RF20.CA07)", opt = true) LinkMode linkMode,
        @Attr(value = "órgão/fornecedor", opt = true, ref = "org_entities", onDelete = OnDelete.RESTRICT) UUID orgEntityId,
        @Attr(value = "responsável (padrão dono)", opt = true, ref = "users", onDelete = OnDelete.SET_NULL) UUID responsibleId,
        @Attr(value = "prazo", opt = true) LocalDate dueAt,
        @Attr(value = "regra de prazo legal", opt = true, ref = "legal_deadline_rules", onDelete = OnDelete.SET_NULL) UUID legalDeadlineRuleId,
        @Attr(value = "data-base do prazo legal (RF20.CA11)", opt = true) LocalDate legalDeadlineBaseDate,
        @Attr(value = "prazo legal calculado", opt = true) LocalDate legalDueAt,
        @Attr(value = "justificativa ao sobrescrever o prazo legal", opt = true, len = 300) String legalOverrideReason,
        @Attr(value = "prioridade", def = "'MEDIA'") Priority priority,
        @Attr(value = "estado (RF41)", def = "'RASCUNHO'") TaskState state,
        @Attr(value = "tarefa que bloqueia", opt = true, ref = "tasks", onDelete = OnDelete.SET_NULL) UUID blockedByTaskId,
        @Attr(value = "pessoa aguardada", opt = true, ref = "users", onDelete = OnDelete.SET_NULL) UUID blockedByUserId,
        @Attr(value = "motivo do bloqueio", opt = true, len = 300) String blockReason,
        @Attr(value = "situação do documento", opt = true) DocSituation docSituation,
        @Attr(value = "data de recebimento", opt = true) LocalDate receivedAt,
        @Attr(value = "remetente", opt = true, len = 200) String senderOrigin,
        @Attr(value = "nº protocolo/processo", opt = true, len = 60) String protocolNumber,
        @Attr(value = "guarda e temporalidade", opt = true) String retentionPolicyJson,
        @Attr(value = "visibilidade", def = "'PRIVADA'") Visibility visibility,
        @Attr("favorita") boolean favorite,
        @Attr("oferecida no Balcão (RF40)") boolean offeredInCounter,
        @Attr("gerada com IA (faísca ✦)") boolean aiGenerated,
        @Attr(value = "inferência que preencheu", opt = true, ref = "ai_inference_log", onDelete = OnDelete.SET_NULL) UUID aiInferenceId,
        @Attr(value = "confiança por campo (RF20.CA02)", opt = true) String aiConfidenceJson,
        @Attr(value = "miniatura", opt = true, len = 500) String thumbnailUrl,
        @Attr(value = "capa", opt = true, len = 500) String coverUrl,
        @Attr(value = "modo da capa (RF38.CA02)", def = "'AUTO'") CoverMode coverMode,
        @Attr(value = "skin do card", opt = true, len = 40) String cardSkin,
        @Attr(value = "etiquetas livres", opt = true, col = "tags_json") Set<String> tags,
        @Attr(value = "cor de destaque", opt = true, col = "accent_color") TaskAccentColor accentColor,
        @Attr(value = "anotações", opt = true, sql = "TEXT") String notes,
        @Attr(value = "tarefa original (crédito de remix/extração)", opt = true, ref = "tasks", onDelete = OnDelete.SET_NULL) UUID originalTaskId,
        @Attr(value = "projeto de origem quando EXTRAIDA_DE_PROJETO", opt = true, ref = "project_schemes", onDelete = OnDelete.SET_NULL) UUID sourceProjectId,
        @Attr(value = "item do checklist que a originou (RF32.CA03)", opt = true, ref = "compliance_items", onDelete = OnDelete.SET_NULL) UUID checklistItemId,
        @Attr("reutilizações") int reuseCount,
        @Attr("projetos em que está") int projectUsageCount,
        @Attr("curtidas") long likesCount,
        @Attr("comentários") long commentsCount,
        @Attr("salvamentos") long savesCount,
        @Attr("compartilhamentos") long sharesCount,
        @Attr("remixes") long remixesCount,
        @Attr("visualizações") long viewsCount,
        @Attr(value = "chancelas aprovadas (cache)", opt = true) String sealIdsJson,
        @Attr(value = "família do formato de entrega (V71)", opt = true) FormatFamily formatFamily,
        @Attr(value = "variante do formato (código curto, conferido contra a família)", opt = true, len = 10) String formatVariant,
        @Attr(value = "detalhes do formato (só chaves da variante; JSON pequeno)", opt = true) String formatDetailsJson) {

    public static final int MAX_TAGS_PER_KIND = 2;
    /** Tamanho de {@code tasks.source_ref} e de {@code tasks.format}. */
    public static final int MAX_SOURCE_REF = 500;
    public static final int MAX_FORMAT = 20;

    public TaskItem {
        if (processTags != null && processTags.size() > MAX_TAGS_PER_KIND) {
            throw new IllegalArgumentException("VALIDACAO: processTags ≤ " + MAX_TAGS_PER_KIND);
        }
        if (natureTags != null && natureTags.size() > MAX_TAGS_PER_KIND) {
            throw new IllegalArgumentException("VALIDACAO: natureTags ≤ " + MAX_TAGS_PER_KIND);
        }
        if (amountInvolved != null && amountInvolved.signum() < 0) {
            throw new IllegalArgumentException("VALIDACAO: amountInvolved ≥ 0");
        }
        processTags = processTags == null ? Set.of() : Set.copyOf(processTags);
        natureTags = natureTags == null ? Set.of() : Set.copyOf(natureTags);
        tags = tags == null ? Set.of() : Set.copyOf(tags);
    }

    /**
     * Transição de estado pela máquina do RF41; quem chama grava o {@link TaskStateLog}. BLOQUEADA nunca passa por aqui: exige causa
     * (tarefa ou pessoa) e motivo, logo só por {@link #block(UUID, UUID, String)} ({@code 409 TAREFA_BLOQUEIO_SEM_CAUSA}).
     */
    public TaskItem transition(TaskState to) {
        if (to == TaskState.BLOQUEADA) {
            throw new DomainRuleException("TAREFA_BLOQUEIO_SEM_CAUSA", "bloqueio exige blockedByTaskId/blockedByUserId e blockReason: use block(...)");
        }
        TaskState next = state.transition(to);
        return withState(next, next == TaskState.BLOQUEADA ? blockedByTaskId : null, next == TaskState.BLOQUEADA ? blockedByUserId : null,
                next == TaskState.BLOQUEADA ? blockReason : null);
    }

    /** Bloqueio exige ao menos uma causa (tarefa ou pessoa) e o motivo. */
    public TaskItem block(UUID byTaskId, UUID byUserId, String reason) {
        if (byTaskId == null && byUserId == null) {
            throw new IllegalArgumentException("VALIDACAO: bloqueio exige blockedByTaskId ou blockedByUserId");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("VALIDACAO: blockReason obrigatório");
        }
        return withState(state.transition(TaskState.BLOQUEADA), byTaskId, byUserId, reason);
    }

    public boolean allowsExternalAi() {
        return accessClass.allowsExternalAi();
    }

    /**
     * Tarefa criada à mão no criador (RF4; auditoria 17/10/2026): RASCUNHO, dono e departamento do autor, origem INTERNA e fonte
     * MANUAL (Q-235, V37). Contadores e carimbos sociais começam zerados.
     */
    public static TaskItem create(UUID ownerId, UUID departmentId, String title, String descriptionMd, TaskType type, TaskCategory category,
                                  Priority priority, LocalDate dueAt, UUID responsibleId, AccessClassification accessClass, Visibility visibility) {
        return new TaskItem(null, ownerId, departmentId, title, null, descriptionMd, type, category, null, Set.of(), Set.of(), accessClass, null,
                null, null, BigDecimal.ZERO, TaskOrigin.INTERNA, SourceKind.MANUAL, null, null, null, responsibleId, dueAt, null, null, null, null,
                priority, TaskState.RASCUNHO, null, null, null, null, null, null, null, null, visibility, false, false, false, null, null, null,
                null, CoverMode.AUTO, null, Set.of(), null, null, null, null, 0, 0, 0, 0, 0, 0, 0, 0, null, null, null, null);
    }

    /**
     * Tarefa trazida de uma fonte externa (RF20.CA07 — conectores e importação por link): mesmos padrões de {@link #create}, mas com a
     * fonte ({@code sourceKind} ≠ MANUAL), o formato, a referência externa ({@code sourceRef}: URL web) e o modo (VINCULADO guarda só a
     * referência para sincronizar; COPIADO também guarda o conteúdo como anexo).
     */
    public static TaskItem fromSource(UUID ownerId, UUID departmentId, String title, String descriptionMd, TaskType type, String format,
                                      SourceKind sourceKind, String sourceRef, LinkMode linkMode, AccessClassification accessClass,
                                      Visibility visibility) {
        if (sourceKind == null || sourceKind == SourceKind.MANUAL) {
            throw new IllegalArgumentException("VALIDACAO: tarefa importada exige sourceKind de fonte externa");
        }
        if (linkMode == null) {
            throw new IllegalArgumentException("VALIDACAO: tarefa importada exige linkMode (VINCULADO ou COPIADO)");
        }
        if (sourceRef != null && sourceRef.length() > MAX_SOURCE_REF) {
            throw new IllegalArgumentException("VALIDACAO: sourceRef ≤ " + MAX_SOURCE_REF);
        }
        if (format != null && format.length() > MAX_FORMAT) {
            throw new IllegalArgumentException("VALIDACAO: format ≤ " + MAX_FORMAT);
        }
        return new TaskItem(null, ownerId, departmentId, title, null, descriptionMd, type, null, null, Set.of(), Set.of(), accessClass, format,
                null, null, BigDecimal.ZERO, TaskOrigin.INTERNA, sourceKind, sourceRef, linkMode, null, null, null, null, null, null, null,
                Priority.MEDIA, TaskState.RASCUNHO, null, null, null, null, null, null, null, null, visibility, false, false, false, null, null, null,
                null, CoverMode.AUTO, null, Set.of(), null, null, null, null, 0, 0, 0, 0, 0, 0, 0, 0, null, null, null, null);
    }

    /** Campos que o criador/edição altera (RF12); o resto — estado, origem, contadores, IA — é preservado. */
    public TaskItem withDetails(String newTitle, String newDescriptionMd, TaskType newType, TaskCategory newCategory, Priority newPriority,
                                LocalDate newDueAt, UUID newResponsibleId, AccessClassification newAccessClass, Visibility newVisibility) {
        return new TaskItem(id, ownerId, departmentId, newTitle, summary, newDescriptionMd, newType, newCategory, subcategory, processTags,
                natureTags, newAccessClass, format, effortSize, estimatedHours, estimatedMinutes, accentColor, amountInvolved, origin, sourceKind, sourceRef, linkMode, orgEntityId,
                newResponsibleId, newDueAt, legalDeadlineRuleId, legalDeadlineBaseDate, legalDueAt, legalOverrideReason, newPriority, state,
                blockedByTaskId, blockedByUserId, blockReason, docSituation, receivedAt, senderOrigin, protocolNumber, retentionPolicyJson,
                newVisibility, favorite, offeredInCounter, aiGenerated, aiInferenceId, aiConfidenceJson, thumbnailUrl, coverUrl, coverMode, cardSkin,
                tags, notes, originalTaskId, sourceProjectId, checklistItemId, reuseCount, projectUsageCount, likesCount, commentsCount, savesCount,
                sharesCount, remixesCount, viewsCount, sealIdsJson, formatFamily, formatVariant, formatDetailsJson);
    }

    /**
     * Prazo legal (RF20.CA11, RF41.CA04): regra do catálogo, data de início (ciência/recebimento) e vencimento calculado pelo
     * {@link LegalDeadlineCalendar}. Tudo nulo limpa o prazo legal; a justificativa de sobrescrita volta a nulo (o vencimento é sempre o da
     * regra). O resto da tarefa é preservado.
     */
    public TaskItem withLegalDeadline(UUID ruleId, LocalDate baseDate, LocalDate due) {
        if ((ruleId == null) != (baseDate == null) || (ruleId == null) != (due == null)) {
            throw new IllegalArgumentException("VALIDACAO: prazo legal exige regra, início e vencimento juntos");
        }
        if (due != null && due.isBefore(baseDate)) {
            throw new IllegalArgumentException("VALIDACAO: vencimento antes do início");
        }
        return new TaskItem(id, ownerId, departmentId, title, summary, descriptionMd, type, category, subcategory, processTags, natureTags,
                accessClass, format, effortSize, estimatedHours, estimatedMinutes, amountInvolved, origin, sourceKind, sourceRef, linkMode, orgEntityId, responsibleId,
                dueAt, ruleId, baseDate, due, null, priority, state, blockedByTaskId, accentColor, blockedByUserId, blockReason, docSituation, receivedAt,
                senderOrigin, protocolNumber, retentionPolicyJson, visibility, favorite, offeredInCounter, aiGenerated, aiInferenceId,
                aiConfidenceJson, thumbnailUrl, coverUrl, coverMode, cardSkin, tags, notes, originalTaskId, sourceProjectId, checklistItemId,
                reuseCount, projectUsageCount, likesCount, commentsCount, savesCount, sharesCount, remixesCount, viewsCount, sealIdsJson,
                formatFamily, formatVariant, formatDetailsJson);
    }

    /**
     * Formato da entrega (família → variante → detalhes, docs/produto/FORMATOS_E_VARIANTES.md): quem chama já validou com
     * {@link DeliveryFormats#validate} e passa o JSON canônico. Tudo nulo limpa; variante ou detalhes sem família é inválido.
     */
    public TaskItem withFormat(FormatFamily family, String variant, String detailsJson) {
        if (family == null && (variant != null || detailsJson != null)) {
            throw new IllegalArgumentException("VALIDACAO: variante e detalhes do formato exigem a família");
        }
        if (variant != null && DeliveryFormats.variant(family, variant).isEmpty()) {
            throw new IllegalArgumentException("VALIDACAO: variante " + variant + " não é da família " + family);
        }
        if (detailsJson != null && detailsJson.length() > DeliveryFormats.MAX_DETAILS_JSON) {
            throw new IllegalArgumentException("VALIDACAO: detalhes do formato ≤ " + DeliveryFormats.MAX_DETAILS_JSON);
        }
        return new TaskItem(id, ownerId, departmentId, title, summary, descriptionMd, type, category, subcategory, processTags, natureTags,
                accessClass, format, effortSize, estimatedHours, estimatedMinutes, accentColor, amountInvolved, origin, sourceKind, sourceRef, linkMode, orgEntityId, responsibleId,
                dueAt, legalDeadlineRuleId, legalDeadlineBaseDate, legalDueAt, legalOverrideReason, priority, state, blockedByTaskId, blockedByUserId,
                blockReason, docSituation, receivedAt, senderOrigin, protocolNumber, retentionPolicyJson, visibility, favorite, offeredInCounter,
                aiGenerated, aiInferenceId, aiConfidenceJson, thumbnailUrl, coverUrl, coverMode, cardSkin, tags, notes, originalTaskId, sourceProjectId,
                checklistItemId, reuseCount, projectUsageCount, likesCount, commentsCount, savesCount, sharesCount, remixesCount, viewsCount,
                sealIdsJson, family, variant, detailsJson);
    }

    private TaskItem withState(TaskState next, UUID byTask, UUID byUser, String reason) {
        return new TaskItem(id, ownerId, departmentId, title, summary, descriptionMd, type, category, subcategory, processTags, natureTags,
                accessClass, format, effortSize, estimatedHours, estimatedMinutes, accentColor, amountInvolved, origin, sourceKind, sourceRef, linkMode, orgEntityId, responsibleId,
                dueAt, legalDeadlineRuleId, legalDeadlineBaseDate, legalDueAt, legalOverrideReason, priority, next, byTask, byUser, reason,
                docSituation, receivedAt, senderOrigin, protocolNumber, retentionPolicyJson, visibility, favorite,
                next == TaskState.OFERECIDA || (offeredInCounter && next != TaskState.DISPONIVEL && next != TaskState.MODELO_PUBLICO),
                aiGenerated, aiInferenceId, aiConfidenceJson, thumbnailUrl, coverUrl, coverMode, cardSkin, tags, notes, originalTaskId,
                sourceProjectId, checklistItemId, reuseCount, projectUsageCount, likesCount, commentsCount, savesCount, sharesCount, remixesCount,
                viewsCount, sealIdsJson, formatFamily, formatVariant, formatDetailsJson);
    }
}
