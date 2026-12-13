# Content review

Arabic text and stable item IDs are transcribed from the previously shipped morning/evening dataset, then checked against chapter 27 (printed pp. 32–41) of the official Haramain edition of *Hisn al-Muslim* by Saʿid ibn Wahf al-Qahtani. The prior repository is pinned at `fcaf958f2423c0a1e8698aff3bd59b660d091521`. The data file in this directory retains item-level citations, unlike the app UI. There is no LLM-generated dhikr text.

- Official edition: https://risala.prh.gov.sa/ar/content/51
- PDF: https://risala.prh.gov.sa/storage/contents/51/ar_hisnulmuslim.pdf
- Previous project and provenance: https://github.com/magdy-tawfik/adhkar
- Previous upstream (see prior ATTRIBUTION): https://github.com/muslimpack/HisnElmoslem_App

The chapter's opening praise is not treated as its own counted item. The evening fitrah wording is omitted because the data records a grading disagreement. The last salawat item is omitted pending clarity about the specific morning/evening virtue evidence. The general daily istighfar entry is not duplicated in either timed set because the chapter says 100 **per day**, not 100 per session. The 10-repeat tahlil uses the specific narration linked in its item (no merged promises from accounts for other repeat counts), and the morning 100-repeat tahlil is separate, with the correct 100-times hadith. The 100-repeat tasbih virtue follows Muslim 2692, not the different wording in the previous app. For entries where no distinct promised virtue was reviewed, the UI shows no claim.

The Cairo period highlighting uses the open-source Adhan library (MIT): https://github.com/batoulapps/adhan-java. It is separate from the user's adjustable reminder clock.

The Quranic blocks render in Amiri Quran (SIL OFL 1.1); the Arabic introduction is kept separate from the ayah on screen, without ornamental opening/closing glyphs. The reviewed text in the catalog retains its original delimiters. https://fonts.google.com/specimen/Amiri+Quran
