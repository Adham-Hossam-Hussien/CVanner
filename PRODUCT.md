# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

Job seekers. They have a CV and a job offer they want to apply for, and want to know how well the two match before applying.

## Product Purpose

CVanner compares a CV with a job offer. It shows how well they match, which required skills the CV is missing, and (later) what to work on.

## Capabilities and Constraints

- The backend reads text from PDF files only. Scanned PDFs contain no text, so they can't be read.
- Spring's default upload limit applies: 1 MB per file.
- Skills are found by the Python service in `nlp/`, which knows over 13,000 for many kinds of jobs. It finds a skill's name and common ways to write it. It also finds list items and phrases that are close in meaning to a known skill. It still misses some skills, and some of what it finds isn't a skill. When a CV and an offer word the same skill differently, they often don't match.
- No CV or offer can be checked while that service is down.
- The score is the percentage of the job's required skills found in the CV.
- Each check saves the CV text, contact details and job in the database. The browser keeps a secret code for each CV, and "Delete my data" uses it to delete the CVs and their results. Without that browser's code, a visitor can't delete them.
- Not built: improvement advice, reading experience or education.
- People paste the whole job offer or a link to it. The backend opens a link and returns the offer's text, which people can edit before the check. It doesn't save the link or the text.
- Some links can't be read: pages that need a login, block automated visits, or build the offer with JavaScript. People then paste the text.
- The backend finds the skills in the offer, without saving its text. People can remove a skill before the check. The check saves the remaining skills and the offer's first line as the job title.

## Evidence on Hand

No customers, testimonials or usage figures exist. Don't invent any.

## Product Principles

- Say what was checked and what wasn't. Never report a skill as missing when CVanner can't look for it.
- Show which skills are missing, not just a score.
- Tell people when their data is saved.
