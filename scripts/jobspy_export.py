"""Run JobSpy (Indeed, Glassdoor) and write the JSON file read by the 'jobspy' provider.

Usage: uv run --with python-jobspy python scripts/jobspy_export.py --out jobspy.json \
         --location "Montreal, QC, Canada" --country canada --hours 24 --term "software intern summer 2027"
Then set boards.jobspy.file: "jobspy.json" and providers.jobspy: true in config.yml.
"""
import argparse
import json

from jobspy import scrape_jobs

ap = argparse.ArgumentParser()
ap.add_argument("--out", default="jobspy.json")
ap.add_argument("--location", default="Canada")
ap.add_argument("--country", default="canada")
ap.add_argument("--hours", type=int, default=24)
ap.add_argument("--results", type=int, default=25)
ap.add_argument("--sites", nargs="+", default=["indeed", "glassdoor"])
ap.add_argument("--term", action="append", default=None)
a = ap.parse_args()

terms = a.term or ["software intern summer 2027"]
rows = {}
for term in terms:
    df = scrape_jobs(site_name=a.sites, search_term=term, location=a.location, country_indeed=a.country,
                     results_wanted=a.results, hours_old=a.hours, verbose=0)
    for _, r in df.iterrows():
        rows[r["job_url"]] = {
            "id": str(r.get("id", "")), "site": r.get("site"), "title": r.get("title"),
            "company": r.get("company"), "location": r.get("location"), "job_url": r.get("job_url"),
            "date_posted": str(r.get("date_posted") or ""), "description": r.get("description"),
        }

with open(a.out, "w", encoding="utf-8") as f:
    json.dump([{k: (None if v != v else v) for k, v in row.items()} for row in rows.values()], f, ensure_ascii=False, indent=2)
print(f"{len(rows)} jobs written to {a.out}")
