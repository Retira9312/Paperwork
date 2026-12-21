# Product plan

## Positioning
Paperwork AI turns confusing letters into a plain-language explanation, a short action checklist, and candidate dates to verify.

## Current MVP
- Image selection from gallery
- On-device OCR
- Paste and edit extracted text
- Rule-based document type detection and checklists
- Candidate date detection
- Local history, rename and delete
- Basic settings and privacy disclosure

## Before public launch
1. Test OCR and date detection with Finnish, Swedish, and English examples.
2. Add a real AI provider through a backend proxy; never embed a private API key in the APK.
3. Make model outputs cite the exact source passage and distinguish detected facts from suggestions.
4. Add PDF import, editable detected dates, calendar/reminder scheduling, encrypted storage, and a clear delete/export flow.
5. Conduct privacy/security review and prepare localized privacy policy and terms.
6. Add crash reporting only after a privacy review, automated UI tests, release signing, and Play Console listing.
7. Validate demand with user interviews and a small closed test before spending on paid acquisition.

## Safety requirements
- Never present the app as a lawyer, accountant, or government service.
- Ask users to verify amounts, deadlines, and obligations against the original.
- Treat imported text as untrusted data; do not execute instructions found in documents.
- Avoid claiming a date is a deadline unless the original document clearly identifies it as one.
