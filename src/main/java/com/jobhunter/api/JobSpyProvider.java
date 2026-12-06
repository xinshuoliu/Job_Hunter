package com.jobhunter.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.jobhunter.model.Job;
import com.jobhunter.util.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads postings that JobSpy (Python, Indeed and Glassdoor) wrote to a JSON file, see
 * scripts/jobspy_export.py. Keeps Python out of the JVM: the file is the contract.
 * Each element needs id, title, company, location, job_url, site, date_posted and may have description.
 */
public class JobSpyProvider implements JobProvider {

    private static final Logger log = LoggerFactory.getLogger(JobSpyProvider.class);

    private final Path file;

    public JobSpyProvider(String file) {
        this.file = Path.of(file);
    }

    @Override
    public String getName() { return "jobspy"; }

    @Override
    public int getMaxPages() { return 1; }

    @Override
    public List<Job> fetchJobs(String query, String location, int page) throws IOException {
        if (page > 1) return List.of();
        if (!Files.exists(file)) {
            log.info("JobSpy file {} not found, skipping", file);
            return List.of();
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return parse(reader);
        }
    }

    List<Job> parse(Reader json) {
        List<Job> jobs = new ArrayList<>();
        for (JsonElement element : JsonParser.parseReader(json).getAsJsonArray()) {
            try {
                Job job = toJob(element.getAsJsonObject());
                if (job != null) jobs.add(job);
            } catch (Exception e) {
                log.warn("Failed to parse JobSpy entry: {}", e.getMessage());
            }
        }
        return jobs;
    }

    private Job toJob(JsonObject obj) {
        String id = string(obj, "id");
        String title = string(obj, "title");
        if (id == null || title == null) return null;

        Job job = new Job();
        job.setId("jobspy-" + id);
        job.setSource("jobspy-" + (string(obj, "site") == null ? "web" : string(obj, "site")));
        job.setTitle(Text.cleanTitle(title));
        job.setCompany(string(obj, "company"));
        job.setLocation(string(obj, "location"));
        job.setUrl(string(obj, "job_url"));
        job.setDescription(string(obj, "description"));

        String posted = string(obj, "date_posted");
        if (posted != null) {
            try {
                job.setPostedAt(LocalDate.parse(posted.substring(0, 10)).atStartOfDay().toInstant(ZoneOffset.UTC));
            } catch (Exception ignored) {
                job.setPostedAt(Instant.now());
            }
        }
        return job;
    }

    private static String string(JsonObject obj, String key) {
        JsonElement value = obj.get(key);
        return value != null && value.isJsonPrimitive() && !value.getAsString().isBlank() ? value.getAsString() : null;
    }
}
