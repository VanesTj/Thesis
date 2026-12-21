# Substance Evidence Retrieval

## Processing Workflow

The substance evidence retrieval pipeline consists of the following stages:

### 1. Ingredient Input

The process begins with a list of ingredients extracted from commercial food composition labels.

Each ingredient is processed individually to identify its corresponding food substance and retrieve relevant supporting information.

### 2. CAS Registry Number Identification

The system attempts to identify the corresponding CAS Registry Number (CAS RN) for each ingredient by comparing it against the available food substance records.

A semantic similarity-based retrieval approach is used to identify potential matches.

**Similarity Threshold: 0.55**

- Similarity score ≥ 0.55: The candidate is accepted as a potential substance match.
- Similarity score < 0.55: The candidate is not accepted as a match.

When a substance is successfully identified, its associated information, including its Technical Effect, is retrieved from the corresponding substance records.

### 3. Regulatory Status Identification

After substance identification, the system checks whether the retrieved substance record contains the regulatory status terms **"Prohibited"** or **"Delisted"**.

If either status is identified, the system directly provides a predefined explanation using a hard-coded response.

This branch takes priority over the subsequent evidence-based explanation generation process.

### 4. Toxicological Flag and Scientific Article Retrieval

For substances that do not fall under the Prohibited or Delisted conditions, the system examines the availability of toxicological flags and their associated scientific articles.

The toxicological flags represent identified concerns associated with the substance, while the corresponding articles provide supporting scientific evidence for explanation generation.

If a substance has an identified toxicological flag, the system retrieves the scientific articles associated with that specific flag.

The retrieved articles are then used as the evidence basis for generating a substance-specific explanation.

### 5. Explanation Generation and Fallback Strategy

The explanation generation process follows an evidence-based decision strategy.

**Case 1 — Prohibited or Delisted**

If the substance record is identified as Prohibited or Delisted, the system returns a predefined hard-coded explanation.

No LLM-based explanation generation is required for this branch.

**Case 2 — Toxicological Flag Available**

If the substance is not classified as Prohibited or Delisted but has an identified toxicological flag, the system retrieves the scientific articles associated with that flag.

The LLM generates an explanation based on the retrieved scientific evidence.

This approach also applies when relevant information cannot be identified in the major data sources but a toxicological flag and its associated scientific articles are available.

**Case 3 — No Relevant Toxicological Flag or Supporting Articles**

If no relevant toxicological flag or associated scientific article is available, the system falls back to the substance's Technical Effect information.

The explanation is generated using the Technical Effect description rather than unsupported toxicological assumptions.

**Case 4 — No Relevant Information from Major Data Sources**

If relevant articles or supporting substance information cannot be retrieved from the major data sources, the system uses the available Technical Effect information as the fallback, provided that no applicable toxicological flag with supporting articles is available.


## Retrieval Decision Flow

The following flow describes the decision-making process for substance identification, evidence retrieval, and explanation generation.

```mermaid
flowchart TD
    A["Input: List of Ingredients"] --> B["CAS Identification"]
    B --> C{"Similarity Score >= 0.55?"}

    C -->|No| U["Unidentified Substance"]
    C -->|Yes| D["Retrieve Substance Records and Technical Effect"]

    D --> E{"Prohibited or Delisted?"}

    E -->|Yes| F["Hard-coded Explanation"]
    E -->|No| G["Major Data Sources Retrieval"]

    G --> H{"Relevant Information Found?"}

    H -->|Yes| I["Major-Source-Based Explanation Generation"]
    H -->|No| J{"Toxicological Flag Available?"}

    J -->|Yes| K["Retrieve Flag-Associated Articles"]
    K --> L{"Supporting Articles Available?"}

    L -->|Yes| M["Article-Based Explanation Generation"]
    L -->|No| N["Technical Effect-Based Explanation"]

    J -->|No| N

    F --> O["Screening Output"]
    I --> O
    M --> O
    N --> O
    U --> O
```

*Note: A CAS candidate with a similarity score below 0.55 is not accepted as an identified substance. Therefore, no substance-specific Technical Effect or toxicological explanation is assigned based on that candidate.


## Key Components

| Component | Description |
|---|---|
| CAS Retrieval | Identifies potential food substance matches using semantic similarity. |
| Similarity Threshold | Uses 0.55 as the minimum acceptance threshold for candidate matching. |
| Regulatory Status Check | Identifies Prohibited and Delisted status conditions for predefined explanations. |
| Technical Effect Retrieval | Retrieves the Technical Effect associated with an identified substance. |
| Toxicological Flag Identification | Determines whether a substance has an associated toxicological flag. |
| Scientific Article Retrieval | Retrieves articles associated with the identified toxicological flags. |
| Explanation Generation | Generates explanations using retrieved scientific evidence or Technical Effect information. |
| Hard-coded Explanation | Returns predefined explanations for Prohibited or Delisted substances. |


The generated explanations are intended for research and informational screening purposes, not as a substitute for clinical evaluation or medical advice.
