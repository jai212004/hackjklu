package com.hackjklu.hackjklu.controller;

import com.hackjklu.hackjklu.service.JobListing;
import org.junit.jupiter.api.Test;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Renders templates/jobs.html the same way Spring does, without starting the app. */
class JobsTemplateTest {

    private String render(List<JobListing> jobs) {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        SpringTemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        Context context = new Context();
        context.setVariable("jobs", jobs);
        return engine.process("jobs", context);
    }

    @Test
    void showsOneCardPerJob() {
        String html = render(List.of(
                new JobListing("Java Developer", "Acme", "Delhi", "https://www.google.com/search?q=Java+Developer+Acme"),
                new JobListing("Cloud Intern", "Contoso", "Not specified", "#")));
        assertEquals(2, html.split("class=\"job-card\"").length - 1);
        assertTrue(html.contains("Java Developer"));
        assertTrue(html.contains("href=\"https://www.google.com/search?q=Java+Developer+Acme\""));
        assertFalse(html.contains("No jobs found"));
    }

    @Test
    void escapesHtmlInJobText() {
        String html = render(List.of(new JobListing("<script>alert(1)</script>", "Acme", "Delhi", "#")));
        assertFalse(html.contains("<script>alert(1)</script>"));
        assertTrue(html.contains("&lt;script&gt;"));
    }

    @Test
    void showsMessageWhenNoJobs() {
        assertTrue(render(List.of()).contains("No jobs found"));
    }
}
