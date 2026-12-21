# Data Documentation

| Directory | Description |
|---|---|
| `additive-retrieval-results/` | Contains retrieved food additive results generated from 108 randomly sampled ingredients. These results are used to evaluate the substance retrieval performance using Precision, Recall, and F1-score. |
| `retrieval-validation/` | Contains the ground-truth dataset used to validate and evaluate the retrieved additive results stored in `additive-retrieval-results/`. |
| `cas-source-coverage/` | Contains data documenting the existence and availability of CAS Registry Numbers across major data sources. It is used to examine substance coverage and identify CAS records that are available or unavailable in the selected sources. |

### Food Label Image Dataset

**Directory:** `food-label-image-dataset/Ingredients/`

Contains images of commercial food composition labels along with their corresponding ground-truth ingredient annotations.

The dataset is intended for:

- Testing OCR-based ingredient extraction.
- Evaluating extracted ingredient text against ground-truth annotations.
- Testing the downstream ingredient identification and RAG retrieval pipeline using ingredients obtained from commercial food labels.

### Supporting Datasets and Processed Resources

| File | Description |
|---|---|
| `FoodSubstances_cleaned_v2.csv` | Preprocessed and cleaned version of the FDA/CFSAN Substances Added to Food Inventory (SAFI), prepared for subsequent substance identification and retrieval processes. |
| `SubstanceFlag_Articles.xlsx` | Contains toxicological flags assigned to substances and their associated scientific articles. It provides supporting evidence for substances flagged as potentially concerning. |
| `TechEffectExplanation.xlsx` | Contains explanations of the Technical Effect categories associated with substances in the SAFI dataset. |
| `combined_SAFI_OpenFoodTox.csv` | Combined and preprocessed dataset integrating information from SAFI and OpenFoodTox. |
| `experiment_processed_SAFI_flagged_v2.csv` | Experimental version of the SAFI dataset enriched with toxicological flags. The assigned flags are associated with the substance information and supporting articles documented in `SubstanceFlag_Articles.xlsx`. |
| `food_additive_transformer_embeddings.json` | Contains 384-dimensional vector embeddings generated from the SAFI food substance dataset using a Transformer-based embedding model. These embeddings support semantic similarity-based substance retrieval. |
| `sampled_ingredients.csv` | Contains 108 randomly sampled ingredients from the USDA Branded Foods dataset. These samples are used as input data for food additive retrieval experiments. |

## Dataset Relationships and Experimental Usage

The datasets in this directory support several interconnected experimental components.

### Substance Retrieval Evaluation

The substance retrieval evaluation process uses:

1. `sampled_ingredients.csv` as the source of 108 sampled ingredient queries.
2. `food_additive_transformer_embeddings.json` as the vector representation supporting semantic retrieval.
3. `additive-retrieval-results/` to store the retrieval outputs.
4. `retrieval-validation/` to provide ground-truth references for evaluating the retrieval outputs.

The retrieval performance is evaluated using:

- **Precision:** Measures the proportion of retrieved substances that are relevant.
- **Recall:** Measures the proportion of relevant substances successfully retrieved.
- **F1-score:** Measures the harmonic mean of Precision and Recall.

### CAS Source Coverage Analysis

The `cas-source-coverage/` directory supports the analysis of CAS Registry Number availability across major data sources.

This analysis helps identify whether substances can be matched to available CAS records in the selected sources.

### Food Label and OCR Testing

The `food-label-image-dataset/Ingredients/` directory provides commercial food label images and their corresponding ground-truth ingredient annotations.

These resources are used to test OCR extraction and the subsequent ingredient-based retrieval pipeline.

### Toxicological Evidence and Substance Information

The following resources support substance characterization and evidence-based risk interpretation:

- `FoodSubstances_cleaned_v2.csv`
- `SubstanceFlag_Articles.xlsx`
- `TechEffectExplanation.xlsx`
- `combined_SAFI_OpenFoodTox.csv`
- `experiment_processed_SAFI_flagged_v2.csv`

They provide processed substance information, toxicological flags, associated scientific articles, and technical effect explanations for subsequent research components.

## Data Sources

The datasets in this directory originate from or are associated with the following resources:

- **FDA/CFSAN Substances Added to Food Inventory (SAFI):** Source of food substance and additive information.
- **OpenFoodTox:** Source of toxicological information used in the combined dataset.
- **USDA Branded Foods:** Source of ingredient records used for random sampling.
- **Scientific Articles:** Supporting literature associated with toxicological substance flags.
- **Commercial Food Composition Labels:** Source of images and ingredient annotations for OCR and downstream retrieval testing.
