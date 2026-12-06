package com.jobhunter.api;

import com.jobhunter.model.Job;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.StringReader;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JobSpyProviderTest {

    @Test
    @DisplayName("JobSpy JSON entries become jobs and entries without id or title are skipped")
    void parsesEntries() {
        String json = """
                [{"id":"in-1","site":"indeed","title":"Software Intern","company":"Acme",
                  "location":"Montreal, QC","job_url":"https://ca.indeed.com/viewjob?jk=1",
                  "date_posted":"2026-12-05","description":"Summer 2027"},
                 {"site":"indeed","title":"No id"}]
                """;

        List<Job> jobs = new JobSpyProvider("unused.json").parse(new StringReader(json));

        assertEquals(1, jobs.size());
        Job job = jobs.get(0);
        assertEquals("jobspy-in-1", job.getId());
        assertEquals("jobspy-indeed", job.getSource());
        assertEquals("Acme", job.getCompany());
        assertEquals(Instant.parse("2026-12-05T00:00:00Z"), job.getPostedAt());
    }

    @Test
    @DisplayName("A missing file yields no jobs instead of failing")
    void missingFileIsEmpty() throws Exception {
        assertTrue(new JobSpyProvider("does-not-exist.json").fetchJobs("q", "l", 1).isEmpty());
    }
}
