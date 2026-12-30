package de.samply.core;

import de.samply.converter.Converter;
import de.samply.converter.ConverterManager;
import de.samply.converter.Format;
import de.samply.db.crud.ExporterDbService;
import de.samply.db.model.Query;
import de.samply.exporter.ExporterConst;
import de.samply.template.ConverterTemplate;
import de.samply.template.ConverterTemplateManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExporterCoreQueryContextTest {

    private static final String TEMPLATE_ID = "template";
    private static final String CONTEXT = "PROJECT-ID=abc";
    private static final String ENCODED_CONTEXT = Base64.getEncoder().encodeToString(CONTEXT.getBytes());

    private final ExporterDbService exporterDbService = mock(ExporterDbService.class);
    private ExporterCore exporterCore;

    @BeforeEach
    void setUp() {
        ConverterManager converterManager = mock(ConverterManager.class);
        when(converterManager.getBestMatchConverter(any(), any(), any(), any()))
                .thenReturn(Optional.of(mock(Converter.class)));
        ConverterTemplateManager converterTemplateManager = mock(ConverterTemplateManager.class);
        when(converterTemplateManager.getConverterTemplate(TEMPLATE_ID)).thenReturn(new ConverterTemplate());
        exporterCore = new ExporterCore(converterManager, converterTemplateManager, exporterDbService);
    }

    @Test
    void validOrMissingContextIsAccepted() throws ExporterCoreException {
        assertEquals(ENCODED_CONTEXT, exporterCore.extractParameters(newQuery(ENCODED_CONTEXT)).query().getContext());
        exporterCore.extractParameters(newQuery(null));
    }

    @Test
    void invalidContextOfNewQueryIsRejectedAndNotSaved() {
        assertInvalidContext(newQuery(CONTEXT));
        verify(exporterDbService, never()).saveQueryAndGetQueryId(any());
    }

    @Test
    void invalidContextOfSavedQueryIsRejected() {
        Query query = new Query();
        query.setFormat(Format.FHIR_SEARCH);
        query.setContext(CONTEXT);
        when(exporterDbService.fetchQuery(1L)).thenReturn(Optional.of(query));
        assertInvalidContext(parameters(1L, null, null));
    }

    private void assertInvalidContext(ExporterParameters parameters) {
        ExporterCoreException e = assertThrows(ExporterCoreException.class,
                () -> exporterCore.extractParameters(parameters));
        assertTrue(e.getMessage().contains(ExporterConst.ERROR_MESSAGE_INVALID_QUERY_CONTEXT));
    }

    private ExporterParameters newQuery(String context) {
        return parameters(null, "Patient", context);
    }

    private ExporterParameters parameters(Long queryId, String query, String context) {
        return new ExporterParameters(queryId, query, TEMPLATE_ID, null, null, Format.FHIR_SEARCH, null, null, null,
                context, null, null, Format.CSV);
    }

}
