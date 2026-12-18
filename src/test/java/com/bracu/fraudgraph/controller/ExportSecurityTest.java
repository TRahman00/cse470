package com.bracu.fraudgraph.controller;

import com.bracu.fraudgraph.config.SecurityConfig;
import com.bracu.fraudgraph.domain.CaseExport;
import com.bracu.fraudgraph.service.ExportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * F5 acceptance: "unauthorized export is blocked".
 *
 * Uses the REAL SecurityConfig and the REAL ExportController, with a fake
 * ExportService. No MongoDB is needed. The checks:
 *   - nobody logged in  -> sent to the login page
 *   - Analyst / Admin / Tester -> 403, and the service is never called
 *   - Investigator -> allowed
 */
@SpringJUnitWebConfig(ExportSecurityTest.TestConfig.class)
class ExportSecurityTest {

    @Configuration
    @EnableWebMvc
    @Import({SecurityConfig.class, ExportController.class})
    static class TestConfig {
        @Bean
        ExportService exportService() {
            return mock(ExportService.class);
        }
    }

    @Autowired WebApplicationContext context;
    @Autowired ExportService exportService;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        reset(exportService);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static CaseExport savedExport() {
        CaseExport e = new CaseExport();
        e.setId("e1");
        e.setFileName("case-c1-20261218-143000.txt");
        e.setReportText("REPORT TEXT");
        return e;
    }

    @Test
    void notLoggedInIsSentToLogin() throws Exception {
        mvc.perform(get("/export"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(post("/export/cases/c1").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        verify(exportService, never()).exportCase(any(), any());
    }

    @Test
    void analystCannotOpenExportPage() throws Exception {
        mvc.perform(get("/export").with(user("analyst").roles("ANALYST")))
                .andExpect(status().isForbidden());
    }

    @Test
    void analystCannotCreateExport() throws Exception {
        mvc.perform(post("/export/cases/c1").with(user("analyst").roles("ANALYST")).with(csrf()))
                .andExpect(status().isForbidden());
        verify(exportService, never()).exportCase(any(), any());
    }

    @Test
    void analystCannotViewOrDownloadSavedExport() throws Exception {
        mvc.perform(get("/export/e1").with(user("analyst").roles("ANALYST")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/export/e1/download").with(user("analyst").roles("ANALYST")))
                .andExpect(status().isForbidden());
        verify(exportService, never()).getExport(any());
    }

    @Test
    void adminAndTesterAreAlsoBlocked() throws Exception {
        mvc.perform(post("/export/cases/c1").with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/export/cases/c1").with(user("tester").roles("TESTER")).with(csrf()))
                .andExpect(status().isForbidden());
        verify(exportService, never()).exportCase(any(), any());
    }

    @Test
    void investigatorCanOpenExportPage() throws Exception {
        mvc.perform(get("/export").with(user("investigator").roles("INVESTIGATOR")))
                .andExpect(status().isOk());
    }

    @Test
    void investigatorCanCreateExportAndIsRedirectedToTheReport() throws Exception {
        when(exportService.exportCase(eq("c1"), eq("investigator"))).thenReturn(savedExport());

        mvc.perform(post("/export/cases/c1").with(user("investigator").roles("INVESTIGATOR")).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/export/e1"));

        verify(exportService).exportCase("c1", "investigator");
    }

    @Test
    void investigatorPostWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/export/cases/c1").with(user("investigator").roles("INVESTIGATOR")))
                .andExpect(status().isForbidden());
        verify(exportService, never()).exportCase(any(), any());
    }

    @Test
    void investigatorDownloadsExactlyTheSavedReportText() throws Exception {
        when(exportService.getExport("e1")).thenReturn(savedExport());

        mvc.perform(get("/export/e1/download").with(user("investigator").roles("INVESTIGATOR")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"case-c1-20261218-143000.txt\""))
                .andExpect(content().string("REPORT TEXT"));
    }
}
