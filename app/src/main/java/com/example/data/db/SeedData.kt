package com.example.data.db

object SeedData {
    val referenceCategories = listOf(
        "Prose",
        "Narration",
        "Dialogue",
        "Characterization",
        "Worldbuilding",
        "Plot Construction",
        "Pacing",
        "Suspense",
        "Foreshadowing",
        "Mystery",
        "Emotional Payoff",
        "Editing"
    )

    fun initialCraftReferences(): List<ReferenceEntryEntity> = listOf(
        ReferenceEntryEntity(
            title = "Concrete Nouns & Active Verbs",
            category = "Prose",
            content = "Replace weak verb-plus-adverb constructions with single precise verbs. Ground abstract emotions in physical, observable details before explaining them.",
            examplePrinciple = "Prefer 'she gripped the brass rail' over 'she held the rail nervously'."
        ),
        ReferenceEntryEntity(
            title = "Sentence Rhythm & Cadence",
            category = "Prose",
            content = "Alternate short declarative sentences with longer layered clauses. Short sentences accelerate tension and mark decisive turns; longer rhythms build atmosphere and reflection.",
            examplePrinciple = "Test paragraphs by reading aloud or running Text-to-Speech."
        ),
        ReferenceEntryEntity(
            title = "Psychic Distance Control",
            category = "Narration",
            content = "Know how close your lens sits to the viewpoint character. Pull back for rapid passage of time and historical sweeps; press inward for intimate decisions and crisis.",
            examplePrinciple = "Avoid jumping abruptly between panoramic summary and visceral close-up inside one paragraph."
        ),
        ReferenceEntryEntity(
            title = "Filter Words Reduction",
            category = "Narration",
            content = "Words like saw, heard, felt, noticed, and realized often place glass between the reader and the scene. Let the sensation appear directly inside a locked point of view.",
            examplePrinciple = "Instead of 'He noticed the ink was wet', write 'Wet ink smudged his thumb'."
        ),
        ReferenceEntryEntity(
            title = "Subtext in Conversation",
            category = "Dialogue",
            content = "Characters rarely state their true objective head-on when stakes are high. Let them deflect, answer an adjacent question, or hide intent behind ritual politeness.",
            examplePrinciple = "Give each speaker a competing agenda before drafting the first line."
        ),
        ReferenceEntryEntity(
            title = "Distinct Voice Fingerprints",
            category = "Dialogue",
            content = "Differentiate speakers through sentence length, favored metaphors, formality, and what they refuse to discuss rather than phonetic spelling.",
            examplePrinciple = "Remove dialogue tags on a test pass to confirm readers can still tell who speaks."
        ),
        ReferenceEntryEntity(
            title = "Want, Need, and Flaw",
            category = "Characterization",
            content = "Anchor protagonists with an external objective (want), an internal truth they resist (need), and a protective habit (flaw) that once saved them but now creates friction.",
            examplePrinciple = "Every major plot reversal should pressure the gap between want and need."
        ),
        ReferenceEntryEntity(
            title = "Status Shifts in Scenes",
            category = "Characterization",
            content = "Track who holds leverage at the start of a scene versus its end. Shifting status reveals hierarchy, alliance, and betrayal without exposition dumps.",
            examplePrinciple = "Note the exact line where dominance flips."
        ),
        ReferenceEntryEntity(
            title = "Iceberg Worldbuilding",
            category = "Worldbuilding",
            content = "Draft the underlying economic, legal, ecological, and historical constraints inside the Story Vault, then surface only the friction points affecting the active scene.",
            examplePrinciple = "One lived consequence outweighs three paragraphs of encyclopedia prose."
        ),
        ReferenceEntryEntity(
            title = "Costs & Limits of Power",
            category = "Worldbuilding",
            content = "Power systems generate tension from what they cannot do and what they charge. Record restrictions, side effects, and advancement costs alongside abilities.",
            examplePrinciple = "An ability's limitation usually makes a better climax than its peak strength."
        ),
        ReferenceEntryEntity(
            title = "Scene & Sequel Architecture",
            category = "Plot Construction",
            content = "Alternate proactive scenes (Goal -> Conflict -> Outcome) with reactive sequels (Reaction -> Dilemma -> Decision). This builds cause-and-effect momentum.",
            examplePrinciple = "Avoid 'and then' plotting; enforce 'therefore' or 'but' transitions."
        ),
        ReferenceEntryEntity(
            title = "Escalating Complications",
            category = "Plot Construction",
            content = "When a protagonist succeeds too cleanly, add a cost or new constraint ('Yes, but...'). When they fail, make the situation worse ('No, and furthermore...').",
            examplePrinciple = "Audit mid-act chapters to ensure stakes visibly evolve."
        ),
        ReferenceEntryEntity(
            title = "Information Density & Breathing Room",
            category = "Pacing",
            content = "Fast action loses weight without quiet contrast. Give readers short stillness beats after major losses so the emotional shift registers before the next sprint.",
            examplePrinciple = "Watch dialogue-to-narration ratios across consecutive chapters."
        ),
        ReferenceEntryEntity(
            title = "Dramatic Irony & Tickers",
            category = "Suspense",
            content = "Suspense thrives when the reader perceives danger slightly ahead of a character, or when a known deadline narrows available options.",
            examplePrinciple = "Anchor threats in time, distance, or dwindling resources."
        ),
        ReferenceEntryEntity(
            title = "Fair-Play Clue Planting",
            category = "Foreshadowing",
            content = "Disguise foreshadowed objects and remarks inside active emotional or comedic beats so they read naturally on first pass and feel inevitable on reread.",
            examplePrinciple = "Log every setup in Story Vault -> Outlines with its payoff target."
        ),
        ReferenceEntryEntity(
            title = "Layered Questions",
            category = "Mystery",
            content = "Keep at least three active questions at different scales: immediate scene danger, chapter objective, and overarching series mystery. Close one only while opening another.",
            examplePrinciple = "Unresolved questions should narrow possibilities rather than reset randomly."
        ),
        ReferenceEntryEntity(
            title = "Earned Emotional Payoff",
            category = "Emotional Payoff",
            content = "Emotional resonance arrives from accumulated promises kept. Echo an early gesture, line, or sacrifice under reversed circumstances to show transformation.",
            examplePrinciple = "Let characters earn catharsis through a costly choice."
        ),
        ReferenceEntryEntity(
            title = "Three-Pass Revision Protocol",
            category = "Editing",
            content = "Pass 1: Structural arc, scene turns, and canon continuity. Pass 2: Character voice, pacing, and foreshadowing echoes. Pass 3: Line-level clarity, repetition, and rhythm.",
            examplePrinciple = "Never polish prose inside a scene that still needs structural rewriting."
        )
    )
}
