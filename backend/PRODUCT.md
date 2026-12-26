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
- Skills are found by name from a fixed list of 26 in `ResumeSkillsExtractionService`. Any other skill can't be checked.
- The score is the percentage of the job's required skills found in the CV.
- Each check saves the CV text, contact details and job in the database.
- Not built: improvement advice, reading experience or education.
- People paste the whole job offer or a link to it. The backend opens a link and returns the offer's text, which people can edit before the check. It doesn't save the link or the text.
- Some links can't be read: pages that need a login, block automated visits, or build the offer with JavaScript. People then paste the text.
- The browser finds the known skills in the offer and sends only those, plus the offer's first line as the job title.

## Evidence on Hand

No customers, testimonials or usage figures exist. Don't invent any.

## Product Principles

- Say what was checked and what wasn't. Never report a skill as missing when CVanner can't look for it.
- Show which skills are missing, not just a score.
- Tell people when their data is saved.
