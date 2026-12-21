# Automated Maternal-Fetal Risk Screening on Commercial Food Composition Labels Using Retrieval-Augmented Generation

<p align="center">
  <strong>Thesis Research Project</strong>
</p>

---

## 1. Project Overview

This research project aims to develop an automated maternal-fetal risk screening system for commercial food composition labels using **Retrieval-Augmented Generation (RAG)**.

The proposed system is designed to identify food ingredients and additives from commercial food labels, retrieve relevant scientific and toxicological information, and generate evidence-based explanations concerning their potential implications for maternal and fetal health, particularly during pregnancy.

The system integrates text extraction, substance identification, scientific information retrieval, and Large Language Models (LLMs) to support a more structured and accessible approach to food ingredient risk screening.

## 2. Research Objectives

The main objectives of this research are:

- To extract ingredient information from commercial food composition labels using Optical Character Recognition (OCR).
- To identify and retrieve food additives and their corresponding Chemical Abstracts Service (CAS) Registry Numbers.
- To collect relevant scientific, toxicological, and regulatory information from established data sources.
- To retrieve pregnancy-related information to support maternal-fetal risk interpretation.
- To generate evidence-grounded explanations using Retrieval-Augmented Generation.
- To evaluate the retrieval accuracy and reliability of the generated explanations.

## 3. Proposed System Workflow

The proposed system follows a multi-stage processing workflow:

1. **Food Label Input:** Commercial food composition label images are provided as system input.
2. **Text Extraction:** OCR extracts ingredient names and composition information from the images.
3. **Substance Identification:** Extracted ingredients are matched against food additive records and identified using CAS Registry Numbers where available.
4. **Scientific Evidence Retrieval:** Relevant scientific articles and toxicological information are retrieved for identified substances.
5. **Pregnancy-Related Information Retrieval:** Relevant evidence concerning maternal and fetal health during pregnancy is retrieved.
6. **Explanation Generation:** An LLM generates structured explanations grounded in the retrieved information.
7. **Risk Screening Output:** The system presents the screening results and supporting scientific evidence.

## 4. Repository Structure

This repository is organized into several directories, each representing a specific component or resource of the research project.

```text
Thesis/
│
├── data/
│   └── README.md
│
├── pregnancy-risk-assessment/
│   └── Koding Paper/
│       └── README.md
│
├── substance-evidence-retrieval/
│   └── README.md
│
└── README.md
```

### Directory Description

| Directory | Description |
|---|---|
| `data/` | Contains datasets and supporting data resources used throughout the research, including food label images and relevant data files. |
| `pregnancy-risk-assessment/` | Contains implementation and research components related to pregnancy-specific evidence retrieval, risk assessment, and explanation generation. |
| `substance-evidence-retrieval/` | Contains implementation and experimental components for food additive identification, CAS retrieval, and scientific article retrieval. |

Each directory has its own README.md file containing more detailed documentation about its contents, implementation, and purpose.

