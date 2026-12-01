package com.andreaserick.languagecoast.data

/*
 * The topics of a coast's route from B2 to C2, and the everyday ones B1 gained. From B1 up a route asks for
 * general situations anyone meets in daily life, not for more about the learner's own answers: at these levels
 * what is hard is the language a situation needs (arguing, hedging, switching register), and that is the same
 * for everyone. The AI provider writes each one; see [buildPersonalIslandPrompt].
 *
 * Each topic's guidance names concrete situations, so the sentences come out as things people really say in
 * them rather than sentences "about" a subject. Ids never change once released: they key what is stored.
 */

/** A theme island of [level] that the model writes for anyone. */
private fun topic(id: String, name: String, emoji: String, level: Level, about: String, guidance: String) =
    PersonalIsland(id = id, name = name, emoji = emoji, about = about, guidance = guidance, questions = emptyList(), level = level)

/** Everyday situations of B1, next to the themes it started with. */
internal val B1_EVERYDAY_TOPICS = listOf(
    topic(
        "travel_trouble", "Travel Trouble", "🧳", Level.B1,
        "Delays, lost luggage, missed connections and rebooking.",
        "sorting out problems while travelling: a delayed or cancelled train or flight, a missed connection, lost or damaged luggage, rebooking, asking for compensation, finding somewhere to stay at short notice"
    ),
    topic(
        "home_neighbours", "Home & Neighbours", "🏘️", Level.B1,
        "Repairs, noise, the landlord and the people next door.",
        "everyday life at home: reporting a repair to the landlord, arranging a visit from a tradesperson, asking a neighbour to keep the noise down, taking in a parcel, house rules and shared spaces"
    ),
    topic(
        "money_admin", "Money & Paperwork", "🧾", Level.B1,
        "Banks, bills, forms and appointments at an office.",
        "handling money and paperwork: opening an account, a card that doesn't work, a wrong bill, filling in a form, asking what documents are needed, registering at an office"
    ),
    topic(
        "social_life", "Social Life", "🥂", Level.B1,
        "Invitations, small talk at a party, saying no nicely.",
        "social situations: inviting someone and replying to invitations, small talk with people you've just met at a party, keeping a conversation going, declining politely, making plans with a group"
    )
)

/** B2: arguing, explaining in detail and dealing with institutions, in the situations of adult daily life. */
internal val B2_TOPICS = listOf(
    topic(
        "b2_debate", "Making Your Case", "⚖️", Level.B2,
        "Argue a point with reasons and examples, concede and push back.",
        "arguing a position in everyday discussions (with friends, family or colleagues): giving reasons and examples, conceding a point, countering an argument, summing up, disagreeing without causing offence"
    ),
    topic(
        "b2_work", "Life at Work", "💼", Level.B2,
        "Feedback, workload, meetings and changes at work.",
        "situations at work: giving and taking feedback, saying you have too much on, asking for a raise or time off, raising a problem in a meeting, explaining a delay, onboarding a new colleague"
    ),
    topic(
        "b2_officials", "Contracts & Officials", "🏛️", Level.B2,
        "Contracts, insurance, authorities and your rights.",
        "dealing with institutions: reading and querying a contract, cancelling a subscription, making an insurance claim, a fine you think is unfair, asking about your rights, following up when nobody answers"
    ),
    topic(
        "b2_health", "Health in Detail", "🩺", Level.B2,
        "Symptoms, treatments, side effects and wellbeing.",
        "talking about health in detail: describing symptoms precisely and how long they've lasted, asking about treatment options and side effects, a specialist appointment, stress and sleep, supporting someone who is ill"
    ),
    topic(
        "b2_media", "Films, Books & Trends", "🎬", Level.B2,
        "Review what you watched or read, discuss what's popular.",
        "talking about culture and media: recommending or criticising a film, series or book, summarising a plot without spoilers, discussing a trend or something going viral, explaining why something is overrated"
    ),
    topic(
        "b2_relationships", "Tricky Conversations", "💬", Level.B2,
        "Conflicts, boundaries and making up.",
        "handling delicate personal conversations: bringing up something that bothers you, setting a boundary, apologising and accepting an apology, comforting a friend after a breakup, clearing the air after an argument"
    ),
    topic(
        "b2_regrets", "Regrets & What Might Have Been", "🌀", Level.B2,
        "What you should have done, and what would have happened.",
        "talking about the past hypothetically: regrets, what you should or could have done, what would have happened if, speculating about why something happened, imagining alternative choices"
    ),
    topic(
        "b2_consumer", "Getting Your Money Back", "💳", Level.B2,
        "Refunds, guarantees, escalating a complaint.",
        "standing up for yourself as a customer: asking for a refund or replacement under guarantee, escalating to a manager, threatening to leave a bad review, negotiating a discount, a dispute over a deposit"
    ),
    topic(
        "b2_housing", "Finding a Home", "🔑", Level.B2,
        "Viewings, negotiating rent, moving in and out.",
        "finding and changing homes: asking the right questions at a viewing, negotiating the rent or the terms, comparing neighbourhoods, organising a move, getting a deposit back, sharing a flat"
    ),
    topic(
        "b2_green", "Living Greener", "🌱", Level.B2,
        "Habits, choices and debates about the environment.",
        "the environment in daily life: recycling and waste, how you get around, buying less or second-hand, energy bills, discussing what individuals and governments should do, without preaching"
    )
)

/** C1: precise, flexible language for work, society and persuasion. */
internal val C1_TOPICS = listOf(
    topic(
        "c1_hedging", "Nuance & Hedging", "🎚️", Level.C1,
        "Soften, qualify and be precise about how sure you are.",
        "expressing degrees of certainty and politeness in everyday talk: hedging (it seems, arguably, to some extent), softening criticism, qualifying a claim, disagreeing diplomatically, being vague on purpose"
    ),
    topic(
        "c1_formal", "Formal Emails & Letters", "✉️", Level.C1,
        "The phrases of formal writing, from opening to sign-off.",
        "formal written communication: opening and closing formal emails, requesting information, complaining formally, declining an offer, following up, apologising on behalf of an organisation, the formulas each needs"
    ),
    topic(
        "c1_negotiating", "Leading & Negotiating", "🤝", Level.C1,
        "Run a meeting, negotiate terms and reach agreement.",
        "leading and negotiating: chairing a meeting, keeping people on topic, presenting proposals, bargaining over terms, finding a compromise, summarising what was agreed and who does what"
    ),
    topic(
        "c1_society", "Society & Politics", "🗳️", Level.C1,
        "Discuss social issues and the news with depth.",
        "discussing current affairs and social issues at a dinner table or in the office: causes and consequences, policy pros and cons, quoting what experts say, separating fact from opinion"
    ),
    topic(
        "c1_science", "Science & Technology", "🔬", Level.C1,
        "Explain how things work and what new technology means.",
        "talking about science and technology in daily life: explaining how something works, discussing the impact of AI or a new gadget, interpreting a statistic or study, privacy and online safety"
    ),
    topic(
        "c1_stories", "Telling It Vividly", "🎭", Level.C1,
        "Anecdotes with suspense, detail and timing.",
        "telling anecdotes the way a good storyteller does: building suspense, vivid description, reported speech, reacting to someone else's story with interest and humour"
    ),
    topic(
        "c1_persuasion", "Persuading People", "📣", Level.C1,
        "Win people over with arguments and rhetoric.",
        "persuading in everyday situations: pitching an idea to a group, convincing a friend, anticipating objections, using rhetorical questions and emphasis, appealing to shared values"
    ),
    topic(
        "c1_idioms", "Everyday Idioms", "🧩", Level.C1,
        "The idioms and fixed expressions people use every day.",
        "the idioms, fixed expressions and collocations native speakers use in everyday conversation, each in a sentence where it fits naturally and its meaning is clear from context"
    ),
    topic(
        "c1_career", "Career Moves", "📈", Level.C1,
        "Networking, interviews, promotions and resigning well.",
        "moving on at work: networking and introducing yourself professionally, answering hard interview questions, making the case for a promotion, handing in your notice gracefully, giving a reference"
    ),
    topic(
        "c1_calming", "Calming Things Down", "🧯", Level.C1,
        "Defuse anger, handle complaints, find a way forward.",
        "being on the receiving end: calming an angry customer, neighbour or relative, acknowledging feelings without admitting fault, de-escalating an argument, steering towards a solution"
    )
)

/** C2: the subtleties of a native speaker, applied to ordinary situations. */
internal val C2_TOPICS = listOf(
    topic(
        "c2_humour", "Humour & Irony", "😏", Level.C2,
        "Jokes, understatement, sarcasm and banter.",
        "humour in everyday life: teasing friends, banter, understatement and irony, sarcastic remarks and how to take them, self-deprecating jokes, laughing something off"
    ),
    topic(
        "c2_register", "From Slang to Formal", "🎛️", Level.C2,
        "Say the same thing to a friend, a boss and an official.",
        "switching register in daily life: the same request or message said casually to a friend, neutrally to a colleague and formally to an official, including colloquialisms and slang where natural"
    ),
    topic(
        "c2_subtext", "Subtext & Diplomacy", "🕊️", Level.C2,
        "Say difficult things gracefully, and read between the lines.",
        "delicate communication: giving bad news gently, turning someone down without saying no, implying rather than stating, reading what someone really means, smoothing over an awkward moment"
    ),
    topic(
        "c2_culture", "Sayings & References", "🏺", Level.C2,
        "Proverbs, allusions and the references everyone knows.",
        "proverbs, sayings and cultural references that native speakers drop into conversation, each in a sentence where it would really be used"
    ),
    topic(
        "c2_ideas", "Big Questions", "💡", Level.C2,
        "Ethics, meaning and ideas, discussed over dinner.",
        "discussing abstract questions in conversation: ethics dilemmas, what makes a good life, free will, art and taste, arguing subtle distinctions and thinking aloud"
    ),
    topic(
        "c2_precision", "The Exact Word", "🎯", Level.C2,
        "Fine shades of meaning between near-synonyms.",
        "choosing the exact word: near-synonyms with different shades of meaning or connotation, precise verbs instead of general ones, intensifiers and understatement, used in everyday sentences"
    ),
    topic(
        "c2_expert", "Explaining the Complex", "🧑‍🏫", Level.C2,
        "Explain something complicated simply, or with full depth.",
        "explaining complex matters to different audiences: simplifying for a child or a newcomer, going into full technical depth with a specialist, using analogies, checking understanding, admitting the limits of what you know"
    ),
    topic(
        "c2_style", "Wordplay & Style", "✒️", Level.C2,
        "Puns, rhythm and well-turned phrases.",
        "playing with language: puns and double meanings, memorable turns of phrase, toasts and short speeches, witty replies, saying something elegantly in few words"
    ),
    topic(
        "c2_feelings", "Feelings Without Clichés", "🌊", Level.C2,
        "Put complex, mixed feelings into exact words.",
        "articulating complex emotions: mixed or contradictory feelings, nostalgia, quiet disappointment, consoling someone who is grieving, congratulating with warmth, all without stock phrases"
    ),
    topic(
        "c2_devils", "Devil's Advocate", "😈", Level.C2,
        "Argue any side with subtlety, and take arguments apart.",
        "arguing with finesse: playing devil's advocate, exposing a weak argument politely, making fine distinctions, conceding gracefully while keeping your point, ending a debate on good terms"
    )
)
