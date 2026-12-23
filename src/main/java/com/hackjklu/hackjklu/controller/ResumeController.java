package com.hackjklu.hackjklu.controller;

import com.hackjklu.hackjklu.service.JobListing;
import com.hackjklu.hackjklu.service.JobSearchService;
import com.hackjklu.hackjklu.service.UserService;
import org.apache.tika.exception.TikaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

/**
 * @Controller (not @RestController): the String a method returns is the name
 * of a Thymeleaf template in src/main/resources/templates, not the response body.
 */
@Controller
@RequestMapping("/user")
public class ResumeController {
    private static final Logger log = LoggerFactory.getLogger(ResumeController.class);

    private static final String PROMPT = "By referring to this resume, generate a search query for SerpAPI Google Jobs. Provide only the query value, nothing else. Include the region and years of experience. single profession only with multiple it gets confused";

    private final UserService userService;
    private final JobSearchService jobSearchService;

    public ResumeController(UserService userService, JobSearchService jobSearchService) {
        this.userService = userService;
        this.jobSearchService = jobSearchService;
    }

    @PostMapping("/resumeret")
    public String getResume(@RequestParam("file") MultipartFile multipart, Model model) throws TikaException, IOException {
        if (!"application/pdf".equalsIgnoreCase(multipart.getContentType())) {
            log.warn("Rejected resume upload with content type {}", multipart.getContentType());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please upload a PDF");
        }

        String resumeText = userService.extractText(multipart);
        String jobQuery = userService.askGemini(PROMPT + " " + resumeText);
        log.info("Job search query from Gemini: {}", jobQuery);

        List<JobListing> jobs;
        try {
            jobs = jobSearchService.searchJobs(jobQuery);
        } catch (IOException e) {
            log.error("SerpAPI request failed", e);
            jobs = List.of();
        }
        model.addAttribute("jobs", jobs);
        return "jobs"; // renders templates/jobs.html
    }
}
