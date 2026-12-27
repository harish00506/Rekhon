# LinkedIn profile, live since 2026-12-27

Applied to the profile on 2026-12-27; the text it replaced is in `previous-about.md`. Not applied: the job title,
the college years, and removing "Software Construction" (unlinked from the job, still in the skills list).
Live order of Featured: Week 1 post, Week 9 post, Rekhon repo. Top skills: RAG, LLM, Python, FastAPI, Agentic AI.

Every work claim comes from the portfolio's evidence file (`docs/resume-evidence.json`, 2026-12-26) or this
repository on 2026-12-27. Commit counts and client names are left out on purpose.

## Banner

`docs/linkedin-profile/banner.png`

## Headline

```
I build AI agents that get checked before they're trusted | Agentic AI Engineer: RAG, LLM Guardrails, Tool Calling, Voice Agents | Python, FastAPI, Java | Building Rekhon
```

## About

```
I build AI agents, and I don't trust what they say until something has checked it.

At CortexCraft.ai I work on AI that holds real phone calls: Gemini Live over Twilio and Plivo, answers grounded in each agent's own documents (RAG), and the FastAPI backends behind them. When the model pulls data out of a call, code checks its type before anything else uses it.

I shipped LeadCall AI there, an outbound-calling product that serves several customers on one system. I was also lead author on KisanVoice AI, a WhatsApp voice survey for farmers set up for 24 languages and regions. I moved it from Node.js to FastAPI without interrupting live surveys.

In my own time I'm building Rekhon, an open-source Android finance app. Code works out every number. The AI only writes the sentence, and each figure in it is checked before you see it. Every permission that could send data off the phone starts switched off.

I post about it most weeks, including what broke. Once, every test for "Erase everything" passed, and the net worth was still on the phone.

What I use: Python, FastAPI, Java, Spring Boot, Kotlin, Node.js, React, PostgreSQL/pgvector, MongoDB, Neo4j, Redis, Celery, Docker, GitLab CI, RAG, tool calling, guardrails, speech-to-text and text-to-speech.

Working on agents, guardrails or on-device privacy? Message me, or see harishg.com.
```

## Featured (in this order)

1. https://github.com/harish00506/Rekhon
2. The Week 9 post ("Every test passed. The net worth was still there.")
3. The Week 1 post (why I started)

## Experience · CortexCraft.ai

Title: **Software Developer** (your resume and headline say this; the profile says Software Engineer. Use the
one on your offer letter in both places.)

```
I build AI phone agents and the backends they run on.

• Voice-agent platform: Gemini Live agents on Twilio and Plivo phone lines, each grounded in its own documents (RAG), with transcripts and a REST API that other products call.
• LeadCall AI: outbound calling for several customers on one system, with Celery workers for dialling and callbacks, PostgreSQL and a React dashboard.
• Reliability: fixed outbound call routing, added reconnects for dropped Gemini connections, and traced a Docker TLS failure to its network cause.
• Guardrails: the model can only use declared tools, its output is type-checked, and handing over to a person is a planned step.
• Multilingual survey platform: moved it from Node.js to FastAPI and to Google speech services, with 24 languages and regions set up, without interrupting live surveys.
```

Skills to attach: Python, FastAPI, Retrieval-Augmented Generation (RAG), Large Language Models (LLM), PostgreSQL.

## Experience · add this one

Title: **Freelance Web & App Developer** · Self-employed · 2023 to 2026

```
Built websites and small full-stack apps for local clients with React, Python and Node.js, plus automation scripts, fixes and deployment support.
```

## Projects

**Rekhon** (put it first) · Jul 2026 to present · https://github.com/harish00506/Rekhon

```
An open-source Android finance app that shows its working. Code works out every number and names the rule behind it. The AI only writes the sentence, and a guardrail checks each figure in it.

Your data is stored encrypted on the phone. Bank-message reading, price fetching, cloud AI and off-phone backups are separate permissions, all off by default.

Built alone in Kotlin and Jetpack Compose: 63 modules, with features kept apart from each other and from the calculation code.
```

**Grossory App**: rename it to **GroceryGo**, the name on your portfolio.

```
A grocery-list app for Android in Kotlin and Jetpack Compose, with Firebase sign-in and a live database. Final project of my Internshala Android training.
```

**SmartChat**: keep it, below the other two.

## Education

Add your start and end years, which are missing.

## Skills

Pin these three: **Retrieval-Augmented Generation (RAG)**, **Large Language Models (LLM)**, **Python**.
Then have FastAPI, Kotlin, Java, Android, PostgreSQL and Docker. Remove "Software Construction".

## Not added

No certifications: none were found in the evidence file.
